/*
 * 轻账 - 本地记账应用
 *
 * 作者: StarLeaf·Roxy (星河一叶Roxy)
 * 邮箱: ck_xuv@vip.qq.com
 * 日期: 2026-12-30
 * 协议: Apache License 2.0
 *
 * 文件: BackupCodecTest.kt
 * 说明: 备份编解码单元测试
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private fun sampleData() = BackupData(
        books = listOf(
            Book(id = 1, name = "日常账本", createdAt = 1000L),
            Book(id = 2, name = "旅行账本", createdAt = 2000L)
        ),
        accounts = listOf(
            Account(id = 1, name = "支付宝", type = AccountType.ALIPAY, sortOrder = 0),
            Account(id = 2, name = "现金", type = AccountType.CASH, initialBalance = 5000L, sortOrder = 1)
        ),
        categories = listOf(
            Category(
                id = 1,
                name = "餐饮",
                iconKey = "restaurant",
                colorIndex = 0,
                kind = TxnKind.EXPENSE,
                sortOrder = 0,
                isPreset = true
            ),
            Category(
                id = 2,
                name = "自定义收入",
                iconKey = "more_income",
                colorIndex = 5,
                kind = TxnKind.INCOME,
                sortOrder = 0
            )
        ),
        txns = listOf(
            Txn(
                id = 1,
                bookId = 1,
                accountId = 1,
                categoryId = 1,
                kind = TxnKind.EXPENSE,
                amount = 1234L,
                time = 1700000000000L,
                note = "午餐",
                counterparty = "美团",
                source = TxnSource.IMPORT,
                status = TxnStatus.CONFIRMED,
                externalId = "ext-1",
                createdAt = 1700000001000L
            ),
            Txn(
                id = 2,
                bookId = 2,
                accountId = 2,
                toAccountId = 1,
                kind = TxnKind.TRANSFER,
                amount = 5000L,
                time = 1700000002000L,
                source = TxnSource.MANUAL,
                status = TxnStatus.PENDING
            )
        )
    )

    @Test
    fun `round trip keeps all fields`() {
        val original = sampleData()
        val encoded = BackupCodec.encode(original, appVersion = "1.0.2", exportedAt = 999L)
        val decoded = BackupCodec.decode(encoded)

        assertEquals(original.books, decoded.books)
        assertEquals(original.accounts, decoded.accounts)
        assertEquals(original.categories, decoded.categories)
        assertEquals(original.txns, decoded.txns)
        assertNull(decoded.txns[1].categoryId)
        assertNull(decoded.txns[1].externalId)
        assertEquals(1L, decoded.txns[1].toAccountId)
    }

    @Test
    fun `rejects non backup json`() {
        val error = assertThrows(BackupException::class.java) {
            BackupCodec.decode("{\"hello\": 1}")
        }
        assertTrue(error.message!!.contains("不是轻账导出的备份文件"))
    }

    @Test
    fun `rejects empty books`() {
        val encoded = BackupCodec.encode(
            sampleData().copy(books = emptyList()),
            appVersion = "1.0.2"
        )
        val error = assertThrows(BackupException::class.java) {
            BackupCodec.decode(encoded)
        }
        assertTrue(error.message!!.contains("缺少账本"))
    }

    @Test
    fun `rejects duplicate ids`() {
        val original = sampleData()
        val encoded = BackupCodec.encode(
            original.copy(accounts = listOf(original.accounts[0], original.accounts[0])),
            appVersion = "1.0.2"
        )
        val error = assertThrows(BackupException::class.java) {
            BackupCodec.decode(encoded)
        }
        assertTrue(error.message!!.contains("ID 重复"))
    }
}
