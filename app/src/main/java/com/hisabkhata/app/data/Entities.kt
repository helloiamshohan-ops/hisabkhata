package com.hisabkhata.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

fun newUuid(): String = UUID.randomUUID().toString()

@Entity(tableName = "shops")
data class Shop(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = newUuid(),
    val name: String,
    val ownerName: String = "",
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "persons")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = newUuid(),
    val name: String,
    val phone: String = "",
    val address: String = "",
    val relation: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** kind: "INCOME" or "EXPENSE" */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = newUuid(),
    val name: String,
    val kind: String,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Single ledger entry. Money is ALWAYS Long poisha (1 taka = 100 poisha).
 * Balances are never stored; they are derived from these rows.
 * type is a TxType name (see domain/Finance.kt).
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = Shop::class, parentColumns = ["id"], childColumns = ["shopId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Person::class, parentColumns = ["id"], childColumns = ["personId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index("shopId"), Index("personId"), Index("categoryId"),
        Index("epochDay"), Index("type"), Index(value = ["uuid"], unique = true)
    ]
)
data class LedgerTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = newUuid(),
    val type: String,
    val amountPoisha: Long,
    val epochDay: Long,
    val shopId: Long? = null,
    val personId: Long? = null,
    val categoryId: Long? = null,
    val paymentMethod: String = "নগদ",
    val note: String = "",
    val dueEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(
            entity = LedgerTransaction::class, parentColumns = ["id"],
            childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("transactionId"), Index(value = ["uuid"], unique = true)]
)
data class TransactionItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = newUuid(),
    val transactionId: Long,
    val name: String,
    val quantity: Double,
    val unit: String = "",
    val unitPricePoisha: Long,
    val totalPoisha: Long
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(entity = Person::class, parentColumns = ["id"], childColumns = ["personId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Shop::class, parentColumns = ["id"], childColumns = ["shopId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("personId"), Index("shopId"), Index(value = ["uuid"], unique = true)]
)
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = newUuid(),
    val title: String,
    val note: String = "",
    val triggerAtMillis: Long,
    val advanceDays: Int = 0,
    val personId: Long? = null,
    val shopId: Long? = null,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_log", indices = [Index("createdAt")])
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = newUuid(),
    val action: String,      // CREATE / UPDATE / DELETE / IMPORT / EXPORT
    val entity: String,      // shop / person / transaction / category / reminder
    val entityId: Long,
    val detail: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

val PAYMENT_METHODS = listOf("নগদ", "বিকাশ", "নগদ অ্যাকাউন্ট", "রকেট", "ব্যাংক", "অন্যান্য")

val DEFAULT_INCOME_CATEGORIES = listOf(
    "বেতন", "ব্যবসার আয়", "দোকান বিক্রি", "ফ্রিল্যান্সিং",
    "ভাড়া", "কমিশন", "উপহার", "অন্যান্য আয়"
)

val DEFAULT_EXPENSE_CATEGORIES = listOf(
    "বাজার", "খাবার", "বাসা ভাড়া", "বিদ্যুৎ বিল", "গ্যাস বিল", "পানি বিল",
    "যাতায়াত", "চিকিৎসা", "শিক্ষা", "পোশাক", "পরিবারের খরচ",
    "মোবাইল ও ইন্টারনেট", "বিনোদন", "ব্যবসায়িক খরচ", "অন্যান্য"
)
