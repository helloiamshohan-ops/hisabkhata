package com.hisabkhata.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkhata.app.data.AppDatabase
import com.hisabkhata.app.data.AppSettings
import com.hisabkhata.app.data.Backup
import com.hisabkhata.app.data.Category
import com.hisabkhata.app.data.LedgerTransaction
import com.hisabkhata.app.data.Person
import com.hisabkhata.app.data.PurchaseItemInput
import com.hisabkhata.app.data.Reminder
import com.hisabkhata.app.data.ReminderScheduler
import com.hisabkhata.app.data.Repository
import com.hisabkhata.app.data.SettingsStore
import com.hisabkhata.app.data.Shop
import com.hisabkhata.app.data.ThemeMode
import com.hisabkhata.app.data.TransactionItem
import com.hisabkhata.app.domain.FinanceTx
import com.hisabkhata.app.domain.TxType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppState(
    val loaded: Boolean = false,
    val shops: List<Shop> = emptyList(),
    val persons: List<Person> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<LedgerTransaction> = emptyList(),
    val items: List<TransactionItem> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val settings: AppSettings = AppSettings()
) {
    val financeTxs: List<FinanceTx> by lazy {
        transactions.mapNotNull { tx ->
            runCatching {
                FinanceTx(
                    TxType.valueOf(tx.type), tx.amountPoisha, tx.epochDay,
                    tx.shopId, tx.personId, tx.categoryId
                )
            }.getOrNull()
        }
    }

    fun shopName(id: Long?): String? = shops.firstOrNull { it.id == id }?.name
    fun personName(id: Long?): String? = persons.firstOrNull { it.id == id }?.name
    fun categoryName(id: Long?): String? = categories.firstOrNull { it.id == id }?.name
    fun itemsFor(txId: Long): List<TransactionItem> = items.filter { it.transactionId == txId }
}

/**
 * Manual dependency injection (documented deviation from Hilt to keep the
 * build simple and reliable): database, repository and settings are created
 * here and exposed through one immutable StateFlow.
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    val repository = Repository(db)
    private val settingsStore = SettingsStore(app)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val state: StateFlow<AppState> = combine(
        repository.shops,
        repository.persons,
        repository.categories,
        repository.transactions,
        repository.items,
        repository.reminders,
        settingsStore.settings
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        AppState(
            loaded = true,
            shops = values[0] as List<Shop>,
            persons = values[1] as List<Person>,
            categories = values[2] as List<Category>,
            transactions = values[3] as List<LedgerTransaction>,
            items = values[4] as List<TransactionItem>,
            reminders = values[5] as List<Reminder>,
            settings = values[6] as AppSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())

    init {
        viewModelScope.launch { repository.seedDefaultCategoriesIfNeeded() }
    }

    fun showMessage(msg: String) { _message.value = msg }
    fun clearMessage() { _message.value = null }

    private fun run(success: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (success != null) _message.value = success
            } catch (e: Exception) {
                _message.value = "সমস্যা হয়েছে: ${e.message ?: "আবার চেষ্টা করুন"}"
            }
        }
    }

    // Shops / persons / categories
    fun addShop(
        name: String, owner: String, phone: String, address: String,
        note: String, openingDuePoisha: Long, epochDay: Long,
        onCreated: (Long) -> Unit = {}
    ) = run("দোকান যোগ হয়েছে") {
        val id = repository.addShop(name, owner, phone, address, note, openingDuePoisha, epochDay)
        onCreated(id)
    }

    fun updateShop(shop: Shop) = run("দোকানের তথ্য হালনাগাদ হয়েছে") { repository.updateShop(shop) }
    fun deleteShop(shop: Shop) = run("দোকান মুছে ফেলা হয়েছে") { repository.deleteShop(shop) }

    fun addPerson(
        name: String, phone: String, address: String, relation: String, note: String,
        onCreated: (Long) -> Unit = {}
    ) = run("ব্যক্তি যোগ হয়েছে") {
        val id = repository.addPerson(name, phone, address, relation, note)
        onCreated(id)
    }

    fun updatePerson(person: Person) =
        run("ব্যক্তির তথ্য হালনাগাদ হয়েছে") { repository.updatePerson(person) }

    fun deletePerson(person: Person) =
        run("ব্যক্তি মুছে ফেলা হয়েছে") { repository.deletePerson(person) }

    fun addCategory(name: String, kind: String, onCreated: (Long) -> Unit = {}) =
        run("বিভাগ যোগ হয়েছে") {
            val id = repository.addCategory(name, kind)
            onCreated(id)
        }

    fun updateCategory(category: Category) =
        run("বিভাগ হালনাগাদ হয়েছে") { repository.updateCategory(category) }

    fun deleteCategory(category: Category) =
        run("বিভাগ মুছে ফেলা হয়েছে") { repository.deleteCategory(category) }

    // Transactions
    fun addTransaction(tx: LedgerTransaction, onDone: () -> Unit = {}) =
        run("লেনদেন সংরক্ষিত হয়েছে") {
            repository.addTransaction(tx)
            onDone()
        }

    fun addPurchase(
        shopId: Long, epochDay: Long, items: List<PurchaseItemInput>,
        paidPoisha: Long, paymentMethod: String, note: String, onDone: () -> Unit = {}
    ) = run("কেনাকাটা সংরক্ষিত হয়েছে") {
        repository.addPurchase(shopId, epochDay, items, paidPoisha, paymentMethod, note)
        onDone()
    }

    fun updateTransaction(tx: LedgerTransaction, onDone: () -> Unit = {}) =
        run("লেনদেন হালনাগাদ হয়েছে") {
            repository.updateTransaction(tx)
            onDone()
        }

    fun deleteTransaction(tx: LedgerTransaction) =
        run("লেনদেন মুছে ফেলা হয়েছে") { repository.deleteTransaction(tx) }

    // Reminders
    fun addReminder(reminder: Reminder, onDone: () -> Unit = {}) =
        run("মনে করিয়ে দেওয়া সেট হয়েছে") {
            val id = repository.addReminder(reminder)
            ReminderScheduler.schedule(getApplication(), reminder.copy(id = id))
            onDone()
        }

    fun updateReminder(reminder: Reminder) = run("মনে করিয়ে দেওয়া হালনাগাদ হয়েছে") {
        repository.updateReminder(reminder)
        if (reminder.isDone) ReminderScheduler.cancel(getApplication(), reminder)
        else ReminderScheduler.schedule(getApplication(), reminder)
    }

    fun deleteReminder(reminder: Reminder) = run("মনে করিয়ে দেওয়া মুছে ফেলা হয়েছে") {
        ReminderScheduler.cancel(getApplication(), reminder)
        repository.deleteReminder(reminder)
    }

    // Settings
    fun setUserName(name: String) = run("নাম সংরক্ষিত হয়েছে") { settingsStore.setUserName(name) }
    fun setProfileImageUri(uri: String?) = run("প্রোফাইল ছবি হালনাগাদ হয়েছে") {
        settingsStore.setProfileImageUri(uri)
    }
    fun setThemeMode(mode: ThemeMode) = run { settingsStore.setThemeMode(mode) }
    fun setBanglaDigits(v: Boolean) = run { settingsStore.setBanglaDigits(v) }
    fun setWeekStartSaturday(v: Boolean) = run { settingsStore.setWeekStartSaturday(v) }
    fun completeOnboarding() = run { settingsStore.setOnboardingDone() }
    fun setPin(pin: String) = run("পিন সেট হয়েছে") { settingsStore.setPin(pin) }
    fun clearPin() = run("পিন বন্ধ করা হয়েছে") { settingsStore.clearPin() }
    fun verifyPin(pin: String): Boolean = settingsStore.verifyPin(pin, state.value.settings)

    // Export / import (suspend helpers called from UI with SAF streams)
    suspend fun buildCsv(): String {
        val s = state.value
        repository.auditExport("csv")
        return Backup.buildCsv(s.transactions, s.shops, s.persons, s.categories)
    }

    suspend fun buildJsonBackup(): String {
        repository.auditExport("json")
        return Backup.buildJson(repository)
    }

    fun buildPdf(): ByteArray {
        val s = state.value
        return Backup.buildPdf(
            getApplication(), s.transactions, s.shops, s.persons,
            s.categories, s.settings.banglaDigits
        )
    }

    suspend fun importJson(text: String): String {
        val result = Backup.importJson(repository, text)
        // Re-schedule any imported future reminders.
        repository.allReminders()
            .filter { !it.isDone && it.triggerAtMillis > System.currentTimeMillis() }
            .forEach { ReminderScheduler.schedule(getApplication(), it) }
        return "ব্যাকআপ ফিরিয়ে আনা হয়েছে: দোকান ${result.shops}, ব্যক্তি ${result.persons}, " +
            "লেনদেন ${result.transactions}, মনে করিয়ে দেওয়া ${result.reminders}" +
            if (result.skippedDuplicates > 0)
                " (আগে থেকেই ছিল বলে বাদ: ${result.skippedDuplicates})" else ""
    }
}
