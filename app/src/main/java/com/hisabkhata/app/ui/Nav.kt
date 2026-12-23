package com.hisabkhata.app.ui

import com.hisabkhata.app.domain.TxType

enum class Tab(val label: String) {
    HOME("মূলপাতা"),
    KHATA("খাতা"),
    TRANSACTIONS("লেনদেন"),
    REPORTS("প্রতিবেদন"),
    MORE("আরও")
}

/** Simple explicit navigation state (documented alternative to Navigation Compose). */
sealed interface Screen {
    data class Main(val tab: Tab) : Screen
    data object Onboarding : Screen
    data class ShopDetail(val shopId: Long) : Screen
    data class PersonDetail(val personId: Long) : Screen
    data class ShopForm(val shopId: Long? = null) : Screen
    data class PersonForm(val personId: Long? = null) : Screen
    data class TxForm(
        val type: TxType,
        val shopId: Long? = null,
        val personId: Long? = null,
        val editingTxId: Long? = null
    ) : Screen
    data class PurchaseForm(val shopId: Long? = null) : Screen
    data object Categories : Screen
    data object Reminders : Screen
    data object ReminderForm : Screen
    data object Settings : Screen
    data object About : Screen
}
