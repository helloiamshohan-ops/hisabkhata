package com.hisabkhata.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkhata.app.data.LedgerTransaction
import com.hisabkhata.app.data.PAYMENT_METHODS
import com.hisabkhata.app.data.PurchaseItemInput
import com.hisabkhata.app.domain.Money
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.ui.AppState
import com.hisabkhata.app.ui.AppViewModel
import com.hisabkhata.app.ui.Screen
import com.hisabkhata.app.ui.components.AmountField
import com.hisabkhata.app.ui.components.BanglaTextField
import com.hisabkhata.app.ui.components.DateField
import com.hisabkhata.app.ui.components.SelectorField
import com.hisabkhata.app.ui.components.TopBar
import com.hisabkhata.app.ui.components.fmtMoney
import java.time.LocalDate
import java.time.ZoneId

private fun todayDhaka(): LocalDate = LocalDate.now(ZoneId.of("Asia/Dhaka"))

private fun poishaToInput(poisha: Long): String {
    val taka = poisha / 100
    val p = (poisha % 100).toInt()
    return if (p == 0) taka.toString() else "$taka.${p.toString().padStart(2, '0')}"
}

/** Which extra fields a transaction type needs. */
private enum class Party { NONE, SHOP, PERSON }

private fun partyFor(type: TxType): Party = when (type) {
    TxType.SHOP_PURCHASE, TxType.SHOP_PAYMENT -> Party.SHOP
    TxType.LENT, TxType.LENT_RECOVERY, TxType.BORROWED, TxType.BORROWED_REPAYMENT,
    TxType.RECEIVABLE_CREATE, TxType.RECEIVABLE_SETTLEMENT,
    TxType.PAYABLE_CREATE, TxType.PAYABLE_SETTLEMENT -> Party.PERSON
    TxType.INCOME, TxType.EXPENSE -> Party.NONE
}

private fun needsDueDate(type: TxType): Boolean = type in setOf(
    TxType.LENT, TxType.BORROWED, TxType.RECEIVABLE_CREATE, TxType.PAYABLE_CREATE
)

private fun formTitle(type: TxType): String = when (type) {
    TxType.INCOME -> "নতুন আয়"
    TxType.EXPENSE -> "নতুন খরচ"
    TxType.SHOP_PURCHASE -> "দোকানে বাকি"
    TxType.SHOP_PAYMENT -> "বাকি পরিশোধ"
    TxType.LENT -> "টাকা ধার দিলাম"
    TxType.BORROWED -> "টাকা ধার নিলাম"
    TxType.LENT_RECOVERY -> "টাকা ফেরত পেলাম"
    TxType.BORROWED_REPAYMENT -> "টাকা ফেরত দিলাম"
    TxType.RECEIVABLE_CREATE -> "নতুন পাওনা"
    TxType.RECEIVABLE_SETTLEMENT -> "পাওনা আদায়"
    TxType.PAYABLE_CREATE -> "নতুন দেনা"
    TxType.PAYABLE_SETTLEMENT -> "দেনা পরিশোধ"
}

@Composable
fun TxFormScreen(
    vm: AppViewModel,
    state: AppState,
    screen: Screen.TxForm,
    onBack: () -> Unit
) {
    val editing = screen.editingTxId?.let { id ->
        state.transactions.firstOrNull { it.id == id }
    }
    val type = editing?.let { runCatching { TxType.valueOf(it.type) }.getOrNull() }
        ?: screen.type
    val bangla = state.settings.banglaDigits

    var amount by remember(screen.editingTxId) {
        mutableStateOf(editing?.let { poishaToInput(it.amountPoisha) } ?: "")
    }
    var date by remember(screen.editingTxId) {
        mutableStateOf(
            editing?.let { LocalDate.ofEpochDay(it.epochDay) } ?: todayDhaka()
        )
    }
    var dueDate by remember(screen.editingTxId) {
        mutableStateOf<LocalDate?>(editing?.dueEpochDay?.let { LocalDate.ofEpochDay(it) })
    }
    var shopId by remember(screen.editingTxId) {
        mutableStateOf(editing?.shopId ?: screen.shopId)
    }
    var personId by remember(screen.editingTxId) {
        mutableStateOf(editing?.personId ?: screen.personId)
    }
    var categoryId by remember(screen.editingTxId) {
        mutableStateOf(editing?.categoryId)
    }
    var method by remember(screen.editingTxId) {
        mutableStateOf(editing?.paymentMethod ?: "নগদ")
    }
    var note by remember(screen.editingTxId) { mutableStateOf(editing?.note ?: "") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var partyError by remember { mutableStateOf<String?>(null) }
    var showNewShop by remember { mutableStateOf(false) }
    var showNewPerson by remember { mutableStateOf(false) }
    var showNewCategory by remember { mutableStateOf(false) }

    val party = partyFor(type)
    val categories = state.categories.filter {
        it.kind == if (type == TxType.INCOME) "INCOME" else "EXPENSE"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = if (editing != null) "লেনদেন সম্পাদনা" else formTitle(type),
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AmountField(amount, { amount = it; amountError = null }, error = amountError)

            if (party == Party.SHOP) {
                SelectorField(
                    label = "দোকান",
                    options = state.shops,
                    selected = state.shops.firstOrNull { it.id == shopId },
                    optionLabel = { it.name },
                    onSelect = { shopId = it.id; partyError = null },
                    error = partyError
                )
                OutlinedButton(
                    onClick = { showNewShop = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন দোকান যোগ করুন")
                }
            }
            if (party == Party.PERSON) {
                SelectorField(
                    label = "ব্যক্তি",
                    options = state.persons,
                    selected = state.persons.firstOrNull { it.id == personId },
                    optionLabel = { it.name },
                    onSelect = { personId = it.id; partyError = null },
                    error = partyError
                )
                OutlinedButton(
                    onClick = { showNewPerson = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন ব্যক্তি যোগ করুন")
                }
            }
            if (type == TxType.INCOME || type == TxType.EXPENSE) {
                SelectorField(
                    label = if (type == TxType.INCOME) "আয়ের ধরন" else "খরচের ধরন",
                    options = categories,
                    selected = categories.firstOrNull { it.id == categoryId },
                    optionLabel = { it.name },
                    onSelect = { categoryId = it.id }
                )
                OutlinedButton(
                    onClick = { showNewCategory = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন ধরন যোগ করুন")
                }
            }

            DateField("তারিখ", date, bangla, { if (it != null) date = it })
            if (needsDueDate(type)) {
                DateField(
                    "ফেরত/পরিশোধের শেষ তারিখ (ঐচ্ছিক)", dueDate, bangla,
                    { dueDate = it }, clearable = true
                )
            }

            Text("মাধ্যম", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PAYMENT_METHODS.take(3).forEach { m ->
                    FilterChip(
                        selected = method == m, onClick = { method = m },
                        label = { Text(m) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PAYMENT_METHODS.drop(3).forEach { m ->
                    FilterChip(
                        selected = method == m, onClick = { method = m },
                        label = { Text(m) }
                    )
                }
            }

            BanglaTextField(
                note, { note = it },
                label = when (type) {
                    TxType.INCOME -> "উৎস / বিবরণ (ঐচ্ছিক)"
                    TxType.EXPENSE -> "কোথায় খরচ / বিবরণ (ঐচ্ছিক)"
                    else -> "নোট / কারণ (ঐচ্ছিক)"
                },
                singleLine = false
            )

            Button(
                onClick = {
                    val poisha = Money.parseToPoisha(amount)
                    when {
                        poisha == null -> amountError =
                            "সঠিক পরিমাণ লিখুন (বাংলা বা ইংরেজি সংখ্যা চলবে)"
                        poisha <= 0 -> amountError = "পরিমাণ শূন্যের বেশি হতে হবে"
                        party == Party.SHOP && shopId == null ->
                            partyError = "দোকান বেছে নিন"
                        party == Party.PERSON && personId == null ->
                            partyError = "ব্যক্তি বেছে নিন"
                        else -> {
                            val tx = LedgerTransaction(
                                id = editing?.id ?: 0,
                                uuid = editing?.uuid ?: com.hisabkhata.app.data.newUuid(),
                                type = type.name,
                                amountPoisha = poisha,
                                epochDay = date.toEpochDay(),
                                shopId = if (party == Party.SHOP) shopId else null,
                                personId = if (party == Party.PERSON) personId else null,
                                categoryId = if (type == TxType.INCOME ||
                                    type == TxType.EXPENSE) categoryId else null,
                                paymentMethod = method,
                                note = note.trim(),
                                dueEpochDay = if (needsDueDate(type))
                                    dueDate?.toEpochDay() else editing?.dueEpochDay,
                                createdAt = editing?.createdAt ?: System.currentTimeMillis()
                            )
                            if (editing != null) vm.updateTransaction(tx) { onBack() }
                            else vm.addTransaction(tx) { onBack() }
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text(if (editing != null) "হালনাগাদ করুন" else "সংরক্ষণ করুন")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showNewShop) {
        QuickCreateDialog(
            title = "নতুন দোকান",
            label = "দোকানের নাম",
            onDismiss = { showNewShop = false },
            onCreate = { name ->
                vm.addShop(name, "", "", "", "", 0, todayDhaka().toEpochDay()) { id ->
                    shopId = id
                }
                showNewShop = false
            }
        )
    }
    if (showNewPerson) {
        QuickCreateDialog(
            title = "নতুন ব্যক্তি",
            label = "ব্যক্তির নাম",
            onDismiss = { showNewPerson = false },
            onCreate = { name ->
                vm.addPerson(name, "", "", "", "") { id -> personId = id }
                showNewPerson = false
            }
        )
    }
    if (showNewCategory) {
        QuickCreateDialog(
            title = "নতুন ধরন",
            label = "ধরনের নাম",
            onDismiss = { showNewCategory = false },
            onCreate = { name ->
                vm.addCategory(
                    name, if (type == TxType.INCOME) "INCOME" else "EXPENSE"
                ) { id -> categoryId = id }
                showNewCategory = false
            }
        )
    }
}

@Composable
fun QuickCreateDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            BanglaTextField(name, { name = it; error = null }, label = label, error = error)
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) error = "নাম লিখুন" else onCreate(name.trim())
                },
                shape = RoundedCornerShape(12.dp)
            ) { Text("যোগ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

// ---------------- Multi-item shop purchase ----------------

private data class ItemRow(
    var name: String = "",
    var quantity: String = "1",
    var unit: String = "",
    var unitPrice: String = ""
)

@Composable
fun PurchaseFormScreen(
    vm: AppViewModel,
    state: AppState,
    screen: Screen.PurchaseForm,
    onBack: () -> Unit
) {
    val bangla = state.settings.banglaDigits
    var shopId by remember { mutableStateOf(screen.shopId) }
    var date by remember { mutableStateOf(todayDhaka()) }
    var paid by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("নগদ") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showNewShop by remember { mutableStateOf(false) }
    val rows = remember { mutableStateListOf(ItemRow()) }
    // Bump to recompute totals when a row field changes.
    var revision by remember { mutableStateOf(0) }

    fun rowTotal(row: ItemRow): Long {
        val qty = Money.toEnglishDigits(row.quantity).toDoubleOrNull() ?: return 0
        val price = Money.parseToPoisha(row.unitPrice) ?: return 0
        if (qty <= 0) return 0
        return com.hisabkhata.app.domain.Finance.itemTotalPoisha(qty, price)
    }
    val total = remember(revision) { rows.sumOf { rowTotal(it) } }
    val paidPoisha = if (paid.isBlank()) 0L else (Money.parseToPoisha(paid) ?: -1L)

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(title = "দোকানে কেনাকাটা / বাকি", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SelectorField(
                label = "দোকান",
                options = state.shops,
                selected = state.shops.firstOrNull { it.id == shopId },
                optionLabel = { it.name },
                onSelect = { shopId = it.id; error = null }
            )
            OutlinedButton(
                onClick = { showNewShop = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("নতুন দোকান যোগ করুন")
            }
            DateField("তারিখ", date, bangla, { if (it != null) date = it })

            Text("পণ্যের তালিকা", style = MaterialTheme.typography.titleMedium)
            rows.forEachIndexed { index, row ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "পণ্য ${if (bangla) Money.toBanglaDigits((index + 1).toString()) else (index + 1).toString()}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (rows.size > 1) {
                            IconButton(onClick = { rows.removeAt(index); revision++ }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "পণ্যটি বাদ দিন",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    BanglaTextField(
                        row.name, { row.name = it; revision++ },
                        label = "পণ্যের নাম (যেমন: চাল)"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BanglaTextField(
                            row.quantity, { row.quantity = it; revision++ },
                            label = "পরিমাণ", keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        BanglaTextField(
                            row.unit, { row.unit = it; revision++ },
                            label = "একক (কেজি/লিটার)",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    AmountField(
                        row.unitPrice, { row.unitPrice = it; revision++ },
                        label = "একক মূল্য (৳)"
                    )
                    Text(
                        "এই পণ্যের মোট: ${fmtMoney(rowTotal(row), bangla)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                HorizontalDivider()
            }
            OutlinedButton(
                onClick = { rows.add(ItemRow()); revision++ },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("আরেকটি পণ্য যোগ করুন")
            }

            Text(
                "আজকের মোট কেনাকাটা: ${fmtMoney(total, bangla)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            AmountField(
                paid, { paid = it },
                label = "আজ কত টাকা দিলেন? (না দিলে খালি রাখুন)"
            )
            if (paidPoisha > 0) {
                val remaining = total - paidPoisha
                Text(
                    when {
                        remaining > 0 -> "এই কেনাকাটা থেকে বাকি থাকবে: ${fmtMoney(remaining, bangla)}"
                        remaining < 0 -> "অতিরিক্ত জমা থাকবে: ${fmtMoney(-remaining, bangla)}"
                        else -> "পুরো টাকা পরিশোধ হয়ে যাবে।"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text("পরিশোধের মাধ্যম", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PAYMENT_METHODS.take(3).forEach { m ->
                    FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PAYMENT_METHODS.drop(3).forEach { m ->
                    FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                }
            }
            BanglaTextField(note, { note = it }, label = "নোট (ঐচ্ছিক)", singleLine = false)
            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = {
                    val items = rows.mapNotNull { row ->
                        val qty = Money.toEnglishDigits(row.quantity).toDoubleOrNull()
                        val price = Money.parseToPoisha(row.unitPrice)
                        if (row.name.isBlank() || qty == null || qty <= 0 ||
                            price == null || price <= 0
                        ) null
                        else PurchaseItemInput(row.name.trim(), qty, row.unit.trim(), price)
                    }
                    error = when {
                        shopId == null -> "দোকান বেছে নিন"
                        items.isEmpty() || items.size != rows.size ->
                            "প্রতিটি পণ্যের নাম, পরিমাণ ও একক মূল্য ঠিকমতো লিখুন"
                        total <= 0 -> "মোট মূল্য শূন্যের বেশি হতে হবে"
                        paidPoisha < 0 -> "পরিশোধের পরিমাণ সঠিক নয়"
                        else -> null
                    }
                    if (error == null) {
                        vm.addPurchase(
                            shopId!!, date.toEpochDay(), items,
                            paidPoisha, method, note
                        ) { onBack() }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("সংরক্ষণ করুন") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showNewShop) {
        QuickCreateDialog(
            title = "নতুন দোকান", label = "দোকানের নাম",
            onDismiss = { showNewShop = false },
            onCreate = { name ->
                vm.addShop(name, "", "", "", "", 0, todayDhaka().toEpochDay()) { id ->
                    shopId = id
                }
                showNewShop = false
            }
        )
    }
}

// ---------------- Shop / Person forms ----------------

@Composable
fun ShopFormScreen(
    vm: AppViewModel,
    state: AppState,
    screen: Screen.ShopForm,
    onBack: () -> Unit
) {
    val editing = screen.shopId?.let { id -> state.shops.firstOrNull { it.id == id } }
    var name by remember(screen.shopId) { mutableStateOf(editing?.name ?: "") }
    var owner by remember(screen.shopId) { mutableStateOf(editing?.ownerName ?: "") }
    var phone by remember(screen.shopId) { mutableStateOf(editing?.phone ?: "") }
    var address by remember(screen.shopId) { mutableStateOf(editing?.address ?: "") }
    var note by remember(screen.shopId) { mutableStateOf(editing?.note ?: "") }
    var openingDue by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(title = if (editing != null) "দোকান সম্পাদনা" else "নতুন দোকান", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BanglaTextField(name, { name = it; nameError = null },
                label = "দোকানের নাম *", error = nameError)
            BanglaTextField(owner, { owner = it }, label = "মালিকের নাম (ঐচ্ছিক)")
            BanglaTextField(phone, { phone = it }, label = "ফোন নম্বর (ঐচ্ছিক)",
                keyboardType = KeyboardType.Phone)
            BanglaTextField(address, { address = it }, label = "ঠিকানা (ঐচ্ছিক)")
            if (editing == null) {
                AmountField(openingDue, { openingDue = it },
                    label = "আগের বাকি থাকলে লিখুন (ঐচ্ছিক)")
                Text(
                    "আগের বাকি আলাদা লেনদেন হিসেবে যোগ হবে, যাতে হিসাবের ইতিহাস ঠিক থাকে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BanglaTextField(note, { note = it }, label = "নোট (ঐচ্ছিক)", singleLine = false)
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = "দোকানের নাম লিখুন"
                    } else if (editing != null) {
                        vm.updateShop(
                            editing.copy(
                                name = name.trim(), ownerName = owner.trim(),
                                phone = phone.trim(), address = address.trim(),
                                note = note.trim()
                            )
                        )
                        onBack()
                    } else {
                        val opening = if (openingDue.isBlank()) 0L
                            else (Money.parseToPoisha(openingDue) ?: -1L)
                        if (opening < 0) {
                            vm.showMessage("আগের বাকির পরিমাণ সঠিক নয়")
                        } else {
                            vm.addShop(
                                name, owner, phone, address, note,
                                opening, todayDhaka().toEpochDay()
                            )
                            onBack()
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("সংরক্ষণ করুন") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun PersonFormScreen(
    vm: AppViewModel,
    state: AppState,
    screen: Screen.PersonForm,
    onBack: () -> Unit
) {
    val editing = screen.personId?.let { id -> state.persons.firstOrNull { it.id == id } }
    var name by remember(screen.personId) { mutableStateOf(editing?.name ?: "") }
    var phone by remember(screen.personId) { mutableStateOf(editing?.phone ?: "") }
    var address by remember(screen.personId) { mutableStateOf(editing?.address ?: "") }
    var relation by remember(screen.personId) { mutableStateOf(editing?.relation ?: "") }
    var note by remember(screen.personId) { mutableStateOf(editing?.note ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(title = if (editing != null) "ব্যক্তি সম্পাদনা" else "নতুন ব্যক্তি", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BanglaTextField(name, { name = it; nameError = null },
                label = "ব্যক্তির নাম *", error = nameError)
            BanglaTextField(phone, { phone = it }, label = "মোবাইল নম্বর (ঐচ্ছিক)",
                keyboardType = KeyboardType.Phone)
            BanglaTextField(relation, { relation = it },
                label = "সম্পর্ক (যেমন: বন্ধু, আত্মীয়) (ঐচ্ছিক)")
            BanglaTextField(address, { address = it }, label = "ঠিকানা (ঐচ্ছিক)")
            BanglaTextField(note, { note = it }, label = "অতিরিক্ত তথ্য / নোট (ঐচ্ছিক)",
                singleLine = false)
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = "ব্যক্তির নাম লিখুন"
                    } else if (editing != null) {
                        vm.updatePerson(
                            editing.copy(
                                name = name.trim(), phone = phone.trim(),
                                address = address.trim(), relation = relation.trim(),
                                note = note.trim()
                            )
                        )
                        onBack()
                    } else {
                        vm.addPerson(name, phone, address, relation, note)
                        onBack()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("সংরক্ষণ করুন") }
            Spacer(Modifier.height(24.dp))
        }
    }
}
