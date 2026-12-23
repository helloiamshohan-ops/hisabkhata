package com.hisabkhata.app.data

import androidx.room.withTransaction
import com.hisabkhata.app.domain.Finance
import com.hisabkhata.app.domain.TxType
import kotlinx.coroutines.flow.Flow

data class PurchaseItemInput(
    val name: String,
    val quantity: Double,
    val unit: String,
    val unitPricePoisha: Long
) {
    val totalPoisha: Long get() = Finance.itemTotalPoisha(quantity, unitPricePoisha)
}

/**
 * Repository: the only write path into the database.
 * Multi-step financial operations run inside a Room transaction so a failure
 * can never leave a half-written purchase/payment behind.
 */
class Repository(private val db: AppDatabase) {

    val shops: Flow<List<Shop>> = db.shopDao().observeAll()
    val persons: Flow<List<Person>> = db.personDao().observeAll()
    val categories: Flow<List<Category>> = db.categoryDao().observeAll()
    val transactions: Flow<List<LedgerTransaction>> = db.transactionDao().observeAll()
    val items: Flow<List<TransactionItem>> = db.transactionDao().observeAllItems()
    val reminders: Flow<List<Reminder>> = db.reminderDao().observeAll()

    suspend fun seedDefaultCategoriesIfNeeded() {
        if (db.categoryDao().count() == 0) {
            val defaults = DEFAULT_INCOME_CATEGORIES.map {
                Category(name = it, kind = "INCOME", isDefault = true)
            } + DEFAULT_EXPENSE_CATEGORIES.map {
                Category(name = it, kind = "EXPENSE", isDefault = true)
            }
            db.categoryDao().insertAll(defaults)
        }
    }

    private suspend fun audit(action: String, entity: String, entityId: Long, detail: String = "") {
        db.auditDao().insert(AuditLog(action = action, entity = entity, entityId = entityId, detail = detail))
    }

    // ---- Shops ----
    suspend fun addShop(
        name: String, ownerName: String, phone: String, address: String,
        note: String, openingDuePoisha: Long, openingEpochDay: Long
    ): Long = db.withTransaction {
        val id = db.shopDao().insert(
            Shop(name = name.trim(), ownerName = ownerName.trim(), phone = phone.trim(),
                address = address.trim(), note = note.trim())
        )
        audit("CREATE", "shop", id, name)
        if (openingDuePoisha > 0) {
            val txId = db.transactionDao().insert(
                LedgerTransaction(
                    type = TxType.SHOP_PURCHASE.name,
                    amountPoisha = openingDuePoisha,
                    epochDay = openingEpochDay,
                    shopId = id,
                    note = "প্রাথমিক বাকি"
                )
            )
            audit("CREATE", "transaction", txId, "প্রাথমিক বাকি")
        }
        id
    }

    suspend fun updateShop(shop: Shop) = db.withTransaction {
        db.shopDao().update(shop)
        audit("UPDATE", "shop", shop.id, shop.name)
    }

    suspend fun deleteShop(shop: Shop) = db.withTransaction {
        audit("DELETE", "shop", shop.id, shop.name)
        db.shopDao().delete(shop) // cascades to its transactions + items
    }

    // ---- Persons ----
    suspend fun addPerson(
        name: String, phone: String, address: String, relation: String, note: String
    ): Long = db.withTransaction {
        val id = db.personDao().insert(
            Person(name = name.trim(), phone = phone.trim(), address = address.trim(),
                relation = relation.trim(), note = note.trim())
        )
        audit("CREATE", "person", id, name)
        id
    }

    suspend fun updatePerson(person: Person) = db.withTransaction {
        db.personDao().update(person)
        audit("UPDATE", "person", person.id, person.name)
    }

    suspend fun deletePerson(person: Person) = db.withTransaction {
        audit("DELETE", "person", person.id, person.name)
        db.personDao().delete(person)
    }

    // ---- Categories ----
    suspend fun addCategory(name: String, kind: String): Long = db.withTransaction {
        val id = db.categoryDao().insert(Category(name = name.trim(), kind = kind))
        audit("CREATE", "category", id, name)
        id
    }

    suspend fun updateCategory(category: Category) = db.withTransaction {
        db.categoryDao().update(category)
        audit("UPDATE", "category", category.id, category.name)
    }

    suspend fun deleteCategory(category: Category) = db.withTransaction {
        audit("DELETE", "category", category.id, category.name)
        db.categoryDao().delete(category) // transactions keep history, categoryId -> NULL
    }

    // ---- Transactions ----
    suspend fun addTransaction(tx: LedgerTransaction): Long = db.withTransaction {
        require(tx.amountPoisha > 0) { "পরিমাণ শূন্যের বেশি হতে হবে" }
        val id = db.transactionDao().insert(tx)
        audit("CREATE", "transaction", id, "${tx.type} ${tx.amountPoisha}")
        id
    }

    /**
     * Multi-item shop purchase. If paidPoisha > 0 a separate SHOP_PAYMENT entry
     * is written in the same DB transaction (partial / full / excess payment).
     * Excess payment is never discarded: it makes the derived due negative,
     * which the UI shows as জমা (customer credit).
     */
    suspend fun addPurchase(
        shopId: Long,
        epochDay: Long,
        items: List<PurchaseItemInput>,
        paidPoisha: Long,
        paymentMethod: String,
        note: String
    ): Long = db.withTransaction {
        require(items.isNotEmpty()) { "অন্তত একটি পণ্য যোগ করুন" }
        val total = items.sumOf { it.totalPoisha }
        require(total > 0) { "মোট মূল্য শূন্যের বেশি হতে হবে" }
        require(paidPoisha >= 0) { "পরিশোধের পরিমাণ ঋণাত্মক হতে পারে না" }
        val txId = db.transactionDao().insert(
            LedgerTransaction(
                type = TxType.SHOP_PURCHASE.name,
                amountPoisha = total,
                epochDay = epochDay,
                shopId = shopId,
                paymentMethod = paymentMethod,
                note = note.trim()
            )
        )
        db.transactionDao().insertItems(items.map {
            TransactionItem(
                transactionId = txId, name = it.name.trim(), quantity = it.quantity,
                unit = it.unit.trim(), unitPricePoisha = it.unitPricePoisha,
                totalPoisha = it.totalPoisha
            )
        })
        audit("CREATE", "transaction", txId, "SHOP_PURCHASE $total")
        if (paidPoisha > 0) {
            val payId = db.transactionDao().insert(
                LedgerTransaction(
                    type = TxType.SHOP_PAYMENT.name,
                    amountPoisha = paidPoisha,
                    epochDay = epochDay,
                    shopId = shopId,
                    paymentMethod = paymentMethod,
                    note = "কেনাকাটার সময় পরিশোধ"
                )
            )
            audit("CREATE", "transaction", payId, "SHOP_PAYMENT $paidPoisha")
        }
        txId
    }

    suspend fun updateTransaction(tx: LedgerTransaction) = db.withTransaction {
        require(tx.amountPoisha > 0) { "পরিমাণ শূন্যের বেশি হতে হবে" }
        db.transactionDao().update(tx.copy(updatedAt = System.currentTimeMillis()))
        audit("UPDATE", "transaction", tx.id, "${tx.type} ${tx.amountPoisha}")
    }

    suspend fun deleteTransaction(tx: LedgerTransaction) = db.withTransaction {
        audit("DELETE", "transaction", tx.id, "${tx.type} ${tx.amountPoisha}")
        db.transactionDao().delete(tx) // items cascade; balances are derived so they recalculate
    }

    // ---- Reminders ----
    suspend fun addReminder(reminder: Reminder): Long = db.withTransaction {
        val id = db.reminderDao().insert(reminder)
        audit("CREATE", "reminder", id, reminder.title)
        id
    }

    suspend fun updateReminder(reminder: Reminder) = db.withTransaction {
        db.reminderDao().update(reminder)
        audit("UPDATE", "reminder", reminder.id, reminder.title)
    }

    suspend fun deleteReminder(reminder: Reminder) = db.withTransaction {
        audit("DELETE", "reminder", reminder.id, reminder.title)
        db.reminderDao().delete(reminder)
    }

    // ---- Raw access for backup/export ----
    suspend fun allShops() = db.shopDao().getAll()
    suspend fun allPersons() = db.personDao().getAll()
    suspend fun allCategories() = db.categoryDao().getAll()
    suspend fun allTransactions() = db.transactionDao().getAll()
    suspend fun allItems() = db.transactionDao().getAllItems()
    suspend fun allReminders() = db.reminderDao().getAll()

    suspend fun auditExport(detail: String) = audit("EXPORT", "backup", 0, detail)
    suspend fun auditImport(detail: String) = audit("IMPORT", "backup", 0, detail)

    /** Used only by backup restore; runs as one DB transaction. */
    suspend fun <T> inTransaction(block: suspend () -> T): T = db.withTransaction { block() }
    fun database(): AppDatabase = db
}
