/*
 * 轻账 - 本地记账应用
 *
 * 作者: StarLeaf·Roxy (星河一叶Roxy)
 * 邮箱: ck_xuv@vip.qq.com
 * 日期: 2026-12-30
 * 协议: Apache License 2.0
 *
 * 文件: BackupCodec.kt
 * 说明: 全量数据备份的 JSON 编解码
 */

package com.starleaf.qingzhang.backup

import com.starleaf.qingzhang.data.Account
import com.starleaf.qingzhang.data.AccountType
import com.starleaf.qingzhang.data.Book
import com.starleaf.qingzhang.data.Category
import com.starleaf.qingzhang.data.Txn
import com.starleaf.qingzhang.data.TxnKind
import com.starleaf.qingzhang.data.TxnSource
import com.starleaf.qingzhang.data.TxnStatus
import org.json.JSONArray
import org.json.JSONObject

data class BackupData(
    val books: List<Book>,
    val accounts: List<Account>,
    val categories: List<Category>,
    val txns: List<Txn>
)

data class RestoreSummary(
    val books: Int,
    val accounts: Int,
    val categories: Int,
    val txns: Int
)

class BackupException(message: String) : Exception(message)

object BackupCodec {
    const val FORMAT = "qingzhang-backup"
    const val SCHEMA = 1
    const val MAX_BYTES = 20 * 1024 * 1024

    fun encode(
        data: BackupData,
        appVersion: String,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("schema", SCHEMA)
        root.put("appVersion", appVersion)
        root.put("exportedAt", exportedAt)
        root.put("books", JSONArray().apply {
            data.books.forEach { put(bookJson(it)) }
        })
        root.put("accounts", JSONArray().apply {
            data.accounts.forEach { put(accountJson(it)) }
        })
        root.put("categories", JSONArray().apply {
            data.categories.forEach { put(categoryJson(it)) }
        })
        root.put("txns", JSONArray().apply {
            data.txns.forEach { put(txnJson(it)) }
        })
        return root.toString(2)
    }

    fun decode(text: String): BackupData {
        val raw = text.removePrefix("\uFEFF").trim()
        if (raw.isEmpty()) throw BackupException("备份文件是空的")
        val root = try {
            JSONObject(raw)
        } catch (e: Exception) {
            throw BackupException("不是有效的轻账备份文件")
        }
        if (root.optString("format") != FORMAT) {
            throw BackupException("不是轻账导出的备份文件")
        }
        val schema = root.optInt("schema", 0)
        if (schema < 1 || schema > SCHEMA) {
            throw BackupException("备份文件版本不受支持（schema=$schema）")
        }

        val books = parseList(root.optJSONArray("books"), "账本") { parseBook(it) }
        val accounts = parseList(root.optJSONArray("accounts"), "账户") { parseAccount(it) }
        val categories = parseList(root.optJSONArray("categories"), "分类") { parseCategory(it) }
        val txns = parseList(root.optJSONArray("txns"), "流水") { parseTxn(it) }

        if (books.isEmpty()) throw BackupException("备份文件缺少账本数据")
        if (accounts.isEmpty()) throw BackupException("备份文件缺少账户数据")

        ensureUniqueIds(books.map { it.id }, "账本")
        ensureUniqueIds(accounts.map { it.id }, "账户")
        ensureUniqueIds(categories.map { it.id }, "分类")
        ensureUniqueIds(txns.map { it.id }, "流水")

        return BackupData(books, accounts, categories, txns)
    }

    private fun <T> parseList(
        array: JSONArray?,
        label: String,
        parse: (JSONObject) -> T
    ): List<T> {
        if (array == null) return emptyList()
        return (0 until array.length()).map { index ->
            val obj = array.optJSONObject(index)
                ?: throw BackupException("$label 数据第 ${index + 1} 项格式不正确")
            parse(obj)
        }
    }

    private fun ensureUniqueIds(ids: List<Long>, label: String) {
        val seen = HashSet<Long>(ids.size)
        ids.forEach { id ->
            if (id <= 0) throw BackupException("$label 记录 ID 无效")
            if (!seen.add(id)) throw BackupException("$label 记录 ID 重复：$id")
        }
    }

    private fun parseBook(obj: JSONObject): Book = Book(
        id = requireId(obj, "账本"),
        name = obj.optString("name").trim().ifBlank { "未命名账本" },
        createdAt = obj.optLong("createdAt", 0L)
    )

    private fun parseAccount(obj: JSONObject): Account = Account(
        id = requireId(obj, "账户"),
        name = obj.optString("name").trim().ifBlank { "未命名账户" },
        type = enumValue(obj.optString("type"), AccountType.OTHER),
        initialBalance = obj.optLong("initialBalance", 0L),
        sortOrder = obj.optInt("sortOrder", 0)
    )

    private fun parseCategory(obj: JSONObject): Category = Category(
        id = requireId(obj, "分类"),
        name = obj.optString("name").trim().ifBlank { "未命名分类" },
        iconKey = obj.optString("iconKey").trim().ifBlank { "more" },
        colorIndex = obj.optInt("colorIndex", 0),
        kind = enumValue(obj.optString("kind"), TxnKind.EXPENSE),
        sortOrder = obj.optInt("sortOrder", 0),
        isPreset = obj.optBoolean("isPreset", false)
    )

    private fun parseTxn(obj: JSONObject): Txn = Txn(
        id = requireId(obj, "流水"),
        bookId = obj.optLong("bookId", 0L),
        accountId = obj.optLong("accountId", 0L),
        toAccountId = nullableLong(obj, "toAccountId"),
        categoryId = nullableLong(obj, "categoryId"),
        kind = enumValue(obj.optString("kind"), TxnKind.EXPENSE),
        amount = obj.optLong("amount", 0L),
        time = obj.optLong("time", 0L),
        note = obj.optString("note"),
        counterparty = obj.optString("counterparty"),
        source = enumValue(obj.optString("source"), TxnSource.MANUAL),
        status = enumValue(obj.optString("status"), TxnStatus.CONFIRMED),
        externalId = nullableString(obj, "externalId"),
        createdAt = obj.optLong("createdAt", 0L)
    )

    private fun requireId(obj: JSONObject, label: String): Long {
        val id = obj.optLong("id", 0L)
        if (id <= 0L) throw BackupException("$label 记录缺少有效 ID")
        return id
    }

    private fun nullableLong(obj: JSONObject, key: String): Long? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val value = obj.optLong(key, 0L)
        return value.takeIf { it > 0L }
    }

    private fun nullableString(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.optString(key).takeIf { it.isNotBlank() }
    }

    private inline fun <reified T : Enum<T>> enumValue(name: String, fallback: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)

    private fun bookJson(book: Book): JSONObject = JSONObject().apply {
        put("id", book.id)
        put("name", book.name)
        put("createdAt", book.createdAt)
    }

    private fun accountJson(account: Account): JSONObject = JSONObject().apply {
        put("id", account.id)
        put("name", account.name)
        put("type", account.type.name)
        put("initialBalance", account.initialBalance)
        put("sortOrder", account.sortOrder)
    }

    private fun categoryJson(category: Category): JSONObject = JSONObject().apply {
        put("id", category.id)
        put("name", category.name)
        put("iconKey", category.iconKey)
        put("colorIndex", category.colorIndex)
        put("kind", category.kind.name)
        put("sortOrder", category.sortOrder)
        put("isPreset", category.isPreset)
    }

    private fun txnJson(txn: Txn): JSONObject = JSONObject().apply {
        put("id", txn.id)
        put("bookId", txn.bookId)
        put("accountId", txn.accountId)
        put("toAccountId", txn.toAccountId ?: JSONObject.NULL)
        put("categoryId", txn.categoryId ?: JSONObject.NULL)
        put("kind", txn.kind.name)
        put("amount", txn.amount)
        put("time", txn.time)
        put("note", txn.note)
        put("counterparty", txn.counterparty)
        put("source", txn.source.name)
        put("status", txn.status.name)
        put("externalId", txn.externalId ?: JSONObject.NULL)
        put("createdAt", txn.createdAt)
    }
}
