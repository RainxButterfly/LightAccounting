/*
 * 轻账 - 本地记账应用
 *
 * 作者: StarLeaf·Roxy (星河一叶Roxy)
 * 邮箱: ck_xuv@vip.qq.com
 * 日期: 2026-10-31
 * 协议: Apache License 2.0
 *
 * 文件: AppRepository.kt
 * 说明: 数据仓库，统一读写与记账规则
 */

package com.starleaf.qingzhang.data

import androidx.room.withTransaction
import com.starleaf.qingzhang.backup.BackupData
import com.starleaf.qingzhang.backup.RestoreSummary
import com.starleaf.qingzhang.importer.BillRow
import com.starleaf.qingzhang.importer.ImportCommit
import com.starleaf.qingzhang.logic.CategoryRules
import kotlinx.coroutines.flow.Flow

class AppRepository(private val db: AppDatabase) {

    private val bookDao = db.bookDao()
    private val accountDao = db.accountDao()
    private val categoryDao = db.categoryDao()
    private val txnDao = db.txnDao()

    fun observeBooks(): Flow<List<Book>> = bookDao.observeAll()
    fun observeAccounts(): Flow<List<Account>> = accountDao.observeAll()
    fun observeAccountDeltas(): Flow<List<AccountDelta>> = txnDao.observeAccountDeltas()
    fun observeCategories(): Flow<List<Category>> = categoryDao.observeAll()
    fun observeMonth(bookId: Long, start: Long, end: Long): Flow<List<Txn>> =
        txnDao.observeRange(bookId, start, end)

    fun observePending(): Flow<List<Txn>> = txnDao.observePending()

    suspend fun seedIfNeeded() {
        db.withTransaction {
            if (bookDao.count() > 0) return@withTransaction

            bookDao.insert(Book(name = Seed.DEFAULT_BOOK_NAME))
            Seed.accounts.forEachIndexed { index, preset ->
                accountDao.insert(
                    Account(name = preset.name, type = preset.type, sortOrder = index)
                )
            }

            var expenseOrder = 0
            var incomeOrder = 0
            Seed.categories.forEach { preset ->
                val order = if (preset.kind == TxnKind.INCOME) incomeOrder++ else expenseOrder++
                categoryDao.insert(
                    Category(
                        name = preset.name,
                        iconKey = preset.iconKey,
                        colorIndex = preset.colorIndex,
                        kind = preset.kind,
                        sortOrder = order,
                        isPreset = true
                    )
                )
            }
        }
    }

    suspend fun firstBookId(): Long? = bookDao.all().firstOrNull()?.id

    suspend fun insertTxn(txn: Txn): Long = txnDao.insert(txn)

    suspend fun updateTxn(txn: Txn) = txnDao.update(txn)

    suspend fun deleteTxn(id: Long) = txnDao.deleteById(id)

    suspend fun txnById(id: Long): Txn? = txnDao.byId(id)

    suspend fun addBook(name: String): Long =
        bookDao.insert(Book(name = name.trim()))

    suspend fun renameBook(book: Book, newName: String) =
        bookDao.update(book.copy(name = newName.trim()))

    suspend fun deleteBook(id: Long): Boolean = db.withTransaction {
        if (bookDao.count() <= 1) {
            false
        } else {
            txnDao.deleteByBook(id)
            bookDao.delete(id)
            true
        }
    }

    suspend fun addAccount(name: String, type: AccountType, initialBalance: Long): Long {
        val order = accountDao.all().size
        return accountDao.insert(
            Account(
                name = name.trim(),
                type = type,
                initialBalance = initialBalance,
                sortOrder = order
            )
        )
    }

    suspend fun updateAccount(account: Account) = accountDao.update(account)

    suspend fun deleteAccount(id: Long): Boolean {
        if (txnDao.countForAccount(id) > 0) return false
        accountDao.delete(id)
        return true
    }

    suspend fun addCategory(name: String, kind: TxnKind, iconKey: String, colorIndex: Int): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val categories = categoryDao.all()
        if (categories.any { it.kind == kind && it.name == trimmed }) return false
        val order = categories.count { it.kind == kind }
        categoryDao.insert(
            Category(
                name = trimmed,
                iconKey = iconKey,
                colorIndex = colorIndex,
                kind = kind,
                sortOrder = order
            )
        )
        return true
    }

    suspend fun updateCategory(
        category: Category,
        name: String,
        iconKey: String,
        colorIndex: Int
    ): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val duplicate = categoryDao.all().any {
            it.id != category.id && it.kind == category.kind && it.name == trimmed
        }
        if (duplicate) return false
        categoryDao.update(
            category.copy(name = trimmed, iconKey = iconKey, colorIndex = colorIndex)
        )
        return true
    }

    suspend fun deleteCategory(id: Long): Boolean {
        if (txnDao.countForCategory(id) > 0) return false
        categoryDao.delete(id)
        return true
    }

    suspend fun exportBackup(): BackupData = db.withTransaction {
        BackupData(
            books = bookDao.all(),
            accounts = accountDao.all(),
            categories = categoryDao.all(),
            txns = txnDao.all()
        )
    }

    suspend fun restoreBackup(data: BackupData): RestoreSummary = db.withTransaction {
        txnDao.clear()
        categoryDao.clear()
        accountDao.clear()
        bookDao.clear()

        data.books.forEach { bookDao.insert(it) }
        data.accounts.forEach { accountDao.insert(it) }
        data.categories.forEach { categoryDao.insert(it) }

        val bookIds = data.books.map { it.id }.toSet()
        val accountIds = data.accounts.map { it.id }.toSet()
        val categoryIds = data.categories.map { it.id }.toSet()
        val fallbackBook = data.books.first().id
        val fallbackAccount = data.accounts.first().id

        var inserted = 0
        data.txns.forEach { txn ->
            val accountExists = txn.accountId in accountIds
            val fixed = txn.copy(
                bookId = if (txn.bookId in bookIds) txn.bookId else fallbackBook,
                accountId = if (accountExists) txn.accountId else fallbackAccount,
                toAccountId = txn.toAccountId?.takeIf {
                    it in accountIds && it != (if (accountExists) txn.accountId else fallbackAccount)
                },
                categoryId = txn.categoryId?.takeIf { it in categoryIds }
            )
            val id = txnDao.insert(fixed)
            if (id != -1L) inserted++
        }
        RestoreSummary(
            books = data.books.size,
            accounts = data.accounts.size,
            categories = data.categories.size,
            txns = inserted
        )
    }

    suspend fun confirmPending(id: Long) {
        val txn = txnDao.byId(id) ?: return
        txnDao.update(txn.copy(status = TxnStatus.CONFIRMED))
    }

    suspend fun discardPending(id: Long) = txnDao.deleteById(id)

    suspend fun captureNotification(
        type: AccountType,
        amount: Long,
        kind: TxnKind,
        rawText: String
    ): Boolean {
        val book = bookDao.all().firstOrNull() ?: return false
        val account = accountDao.firstByType(type.name) ?: return false
        val since = System.currentTimeMillis() - 2 * 60 * 1000L
        if (txnDao.countRecentNotification(account.id, amount, since) > 0) return false

        val categoryName = CategoryRules.match(kind, rawText)
        val category = categoryDao.find(categoryName, kind.name)
        txnDao.insert(
            Txn(
                bookId = book.id,
                accountId = account.id,
                categoryId = category?.id,
                kind = kind,
                amount = amount,
                time = System.currentTimeMillis(),
                note = rawText.take(120),
                source = TxnSource.NOTIFICATION,
                status = TxnStatus.PENDING
            )
        )
        return true
    }

    suspend fun commitImport(
        bookId: Long,
        accountId: Long,
        rows: List<BillRow>
    ): ImportCommit = db.withTransaction {
        val accounts = accountDao.all()
        val defaultAccount = accounts.firstOrNull { it.id == accountId }
            ?: accounts.firstOrNull()
            ?: return@withTransaction ImportCommit(imported = 0, duplicates = 0)

        val accountCache = accounts.associateBy { it.name }.toMutableMap()
        var nextAccountOrder = accounts.size

        val categories = categoryDao.all()
        val categoryCache = categories.associateBy { "${it.kind.name}|${it.name}" }.toMutableMap()
        var expenseOrder = categories.count { it.kind == TxnKind.EXPENSE }
        var incomeOrder = categories.count { it.kind == TxnKind.INCOME }

        suspend fun resolveAccount(name: String?): Account {
            val trimmed = name?.trim()?.takeIf { it.isNotBlank() } ?: return defaultAccount
            accountCache[trimmed]?.let { return it }

            val aliasType = when (trimmed) {
                "微信", "微信支付" -> AccountType.WECHAT
                "支付宝", "支付宝账户" -> AccountType.ALIPAY
                "现金" -> AccountType.CASH
                else -> null
            }
            if (aliasType != null) {
                accounts.firstOrNull { it.type == aliasType }?.let {
                    accountCache[trimmed] = it
                    return it
                }
            }

            val draft = Account(
                name = trimmed.take(24),
                type = AccountType.OTHER,
                sortOrder = nextAccountOrder++
            )
            val id = accountDao.insert(draft)
            val stored = draft.copy(id = id)
            accountCache[trimmed] = stored
            return stored
        }

        suspend fun resolveCategory(row: BillRow): Category {
            val fromFile = row.categoryName?.trim()?.takeIf { it.isNotBlank() }
            val name = normalizeCategoryName(
                fromFile ?: CategoryRules.match(
                    row.kind,
                    row.counterparty,
                    row.note,
                    row.typeText
                )
            ).ifBlank {
                if (row.kind == TxnKind.INCOME) "其他收入" else "其他"
            }.take(20)
            val key = "${row.kind.name}|$name"
            categoryCache[key]?.let { return it }

            val order = when (row.kind) {
                TxnKind.INCOME -> incomeOrder++
                else -> expenseOrder++
            }
            val draft = Category(
                name = name,
                iconKey = if (row.kind == TxnKind.INCOME) "more_income" else "more",
                colorIndex = Math.floorMod(name.hashCode(), 22),
                kind = row.kind,
                sortOrder = order
            )
            val id = categoryDao.insert(draft)
            val stored = draft.copy(id = id)
            categoryCache[key] = stored
            return stored
        }

        var imported = 0
        var duplicates = 0

        rows.forEach { row ->
            val category = resolveCategory(row)
            val id = txnDao.insert(
                Txn(
                    bookId = bookId,
                    accountId = resolveAccount(row.accountName).id,
                    categoryId = category.id,
                    kind = row.kind,
                    amount = row.amountCents,
                    time = row.time,
                    note = row.note,
                    counterparty = row.counterparty,
                    source = TxnSource.IMPORT,
                    externalId = row.externalId
                )
            )
            if (id == -1L) duplicates++ else imported++
        }
        ImportCommit(imported = imported, duplicates = duplicates)
    }

    private fun normalizeCategoryName(value: String): String {
        val first = value.split('/', '>', '|', '\\', '＞', '、', '，')
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
        return first ?: value.trim()
    }
}
