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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkhata.app.domain.Finance
import com.hisabkhata.app.domain.Money
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.domain.formatBanglaDate
import com.hisabkhata.app.ui.AppState
import com.hisabkhata.app.ui.AppViewModel
import com.hisabkhata.app.ui.Screen
import com.hisabkhata.app.ui.components.AppCard
import com.hisabkhata.app.ui.components.Avatar
import com.hisabkhata.app.ui.components.ConfirmDialog
import com.hisabkhata.app.ui.components.EmptyState
import com.hisabkhata.app.ui.components.SectionTitle
import com.hisabkhata.app.ui.components.StatItem
import com.hisabkhata.app.ui.components.TopBar
import com.hisabkhata.app.ui.components.TxRow
import com.hisabkhata.app.ui.components.fmtMoney
import com.hisabkhata.app.ui.components.fmtNum
import com.hisabkhata.app.ui.theme.ExpenseColor
import com.hisabkhata.app.ui.theme.IncomeColor
import com.hisabkhata.app.ui.theme.PayableColor
import com.hisabkhata.app.ui.theme.ReceivableColor
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun KhataScreen(state: AppState, navigate: (Screen) -> Unit) {
    val bangla = state.settings.banglaDigits
    var tab by remember { mutableStateOf(0) } // 0 = shops, 1 = persons
    var query by remember { mutableStateOf("") }
    val txs = state.financeTxs

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            "খাতা", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = tab == 0, onClick = { tab = 0 },
                label = { Text("দোকানের বাকি খাতা") }
            )
            FilterChip(
                selected = tab == 1, onClick = { tab = 1 },
                label = { Text("ব্যক্তিগত ধার-পাওনা") }
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(if (tab == 0) "দোকান খুঁজুন" else "ব্যক্তি খুঁজুন") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "খুঁজুন") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        if (tab == 0) {
            val shops = state.shops.filter {
                query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                    it.ownerName.contains(query, ignoreCase = true) ||
                    it.phone.contains(query)
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (shops.isEmpty()) {
                    item {
                        EmptyState(
                            title = if (state.shops.isEmpty())
                                "এখনো কোনো দোকান যোগ করা হয়নি।" else "কোনো দোকান পাওয়া যায়নি।",
                            subtitle = "যে দোকানে বাকিতে কেনাকাটা করেন, সেটি যোগ করে হিসাব রাখুন।",
                            actionLabel = "দোকান যোগ করুন",
                            onAction = { navigate(Screen.ShopForm()) }
                        )
                    }
                }
                items(shops, key = { it.id }) { shop ->
                    val due = Finance.shopDue(txs, shop.id)
                    AppCard(onClick = { navigate(Screen.ShopDetail(shop.id)) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(shop.name)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(shop.name, style = MaterialTheme.typography.titleMedium)
                                val sub = listOf(shop.ownerName, shop.phone)
                                    .filter { it.isNotBlank() }.joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        sub, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    when {
                                        due > 0 -> "বাকি ${fmtMoney(due, bangla)}"
                                        due < 0 -> "জমা ${fmtMoney(-due, bangla)}"
                                        else -> "বাকি নেই"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        due > 0 -> PayableColor
                                        due < 0 -> IncomeColor
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    when {
                                        due > 0 -> "দিতে হবে"
                                        due < 0 -> "দোকানে জমা আছে"
                                        else -> "হিসাব পরিষ্কার"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
            Button(
                onClick = { navigate(Screen.ShopForm()) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(52.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("নতুন দোকান যোগ করুন")
            }
        } else {
            val persons = state.persons.filter {
                query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                    it.phone.contains(query) || it.relation.contains(query, ignoreCase = true)
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (persons.isEmpty()) {
                    item {
                        EmptyState(
                            title = if (state.persons.isEmpty())
                                "এখনো কোনো ব্যক্তি যোগ করা হয়নি।" else "কোনো ব্যক্তি পাওয়া যায়নি।",
                            subtitle = "যাকে ধার দিয়েছেন বা যার কাছ থেকে ধার নিয়েছেন, তার হিসাব এখানে রাখুন।",
                            actionLabel = "ব্যক্তি যোগ করুন",
                            onAction = { navigate(Screen.PersonForm()) }
                        )
                    }
                }
                items(persons, key = { it.id }) { person ->
                    val lent = Finance.lentOutstanding(txs, person.id)
                    val borrowed = Finance.borrowedOutstanding(txs, person.id)
                    val receivable = Finance.receivableOutstanding(txs, person.id)
                    val payable = Finance.payableOutstanding(txs, person.id)
                    AppCard(onClick = { navigate(Screen.PersonDetail(person.id)) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(person.name)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(person.name, style = MaterialTheme.typography.titleMedium)
                                val sub = listOf(person.relation, person.phone)
                                    .filter { it.isNotBlank() }.joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        sub, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val parts = mutableListOf<String>()
                                if (lent > 0) parts += "ধার পাওনা ${fmtMoney(lent, bangla)}"
                                if (receivable > 0) parts += "পাওনা ${fmtMoney(receivable, bangla)}"
                                if (borrowed > 0) parts += "ধার দিতে হবে ${fmtMoney(borrowed, bangla)}"
                                if (payable > 0) parts += "দেনা ${fmtMoney(payable, bangla)}"
                                Text(
                                    if (parts.isEmpty()) "কোনো বাকি হিসাব নেই"
                                    else parts.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
            Button(
                onClick = { navigate(Screen.PersonForm()) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(52.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("নতুন ব্যক্তি যোগ করুন")
            }
        }
    }
}

@Composable
fun ShopDetailScreen(
    vm: AppViewModel,
    state: AppState,
    shopId: Long,
    navigate: (Screen) -> Unit,
    onBack: () -> Unit
) {
    val shop = state.shops.firstOrNull { it.id == shopId }
    if (shop == null) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            TopBar("দোকান", onBack)
            EmptyState("দোকানটি পাওয়া যায়নি।", "হয়তো মুছে ফেলা হয়েছে।")
        }
        return
    }
    val bangla = state.settings.banglaDigits
    val txs = state.financeTxs
    val due = Finance.shopDue(txs, shop.id)
    val shopTxs = state.transactions.filter { it.shopId == shop.id }
    val totalPurchase = shopTxs.filter { it.type == TxType.SHOP_PURCHASE.name }
        .sumOf { it.amountPoisha }
    val totalPaid = shopTxs.filter { it.type == TxType.SHOP_PAYMENT.name }
        .sumOf { it.amountPoisha }
    val today = LocalDate.now(ZoneId.of("Asia/Dhaka"))
    val todayPurchase = shopTxs.filter {
        it.type == TxType.SHOP_PURCHASE.name && it.epochDay == today.toEpochDay()
    }.sumOf { it.amountPoisha }
    val lastPayment = shopTxs.filter { it.type == TxType.SHOP_PAYMENT.name }
        .maxByOrNull { it.epochDay }
    var showDelete by remember { mutableStateOf(false) }
    var txToDelete by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            TopBar(shop.name, onBack) {
                IconButton(onClick = { navigate(Screen.ShopForm(shop.id)) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "দোকান সম্পাদনা")
                }
                IconButton(onClick = { showDelete = true }) {
                    Icon(
                        Icons.Filled.Delete, contentDescription = "দোকান মুছে ফেলুন",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        item {
            AppCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(shop.name, 56)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(shop.name, style = MaterialTheme.typography.titleLarge)
                            val sub = listOf(shop.ownerName, shop.phone, shop.address)
                                .filter { it.isNotBlank() }.joinToString(" • ")
                            if (sub.isNotBlank()) {
                                Text(
                                    sub, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (shop.note.isNotBlank()) {
                                Text(shop.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        when {
                            due > 0 -> "বর্তমান বাকি: ${fmtMoney(due, bangla)}"
                            due < 0 -> "দোকানে জমা আছে: ${fmtMoney(-due, bangla)}"
                            else -> "কোনো বাকি নেই — হিসাব পরিষ্কার"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            due > 0 -> PayableColor
                            due < 0 -> IncomeColor
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem("মোট কেনাকাটা", totalPurchase, bangla,
                            ExpenseColor, Modifier.weight(1f))
                        StatItem("মোট পরিশোধ", totalPaid, bangla,
                            IncomeColor, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem("আজকের কেনাকাটা", todayPurchase, bangla,
                            MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        Column(modifier = Modifier.weight(1f).padding(8.dp)) {
                            Text(
                                "সর্বশেষ পরিশোধ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                lastPayment?.let {
                                    formatBanglaDate(
                                        LocalDate.ofEpochDay(it.epochDay), bangla
                                    ) + " • " + fmtMoney(it.amountPoisha, bangla)
                                } ?: "এখনো পরিশোধ হয়নি",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (due < 0) {
                        Text(
                            "আপনি বাকির চেয়ে বেশি টাকা দিয়েছেন। অতিরিক্ত " +
                                "${fmtMoney(-due, bangla)} দোকানে জমা হিসেবে আছে — " +
                                "পরের কেনাকাটায় তা কমে যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Button(
                    onClick = { navigate(Screen.PurchaseForm(shop.id)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("কেনাকাটা যোগ করুন") }
                OutlinedButton(
                    onClick = {
                        navigate(Screen.TxForm(TxType.SHOP_PAYMENT, shopId = shop.id))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("বাকি পরিশোধ") }
            }
        }
        item { SectionTitle("আগের হিসাব") }
        if (shopTxs.isEmpty()) {
            item {
                EmptyState(
                    "এখনো কোনো লেনদেন নেই।",
                    "কেনাকাটা যোগ করলে এখানে পুরো ইতিহাস দেখা যাবে।"
                )
            }
        } else {
            item {
                AppCard {
                    Column {
                        shopTxs.forEachIndexed { index, tx ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    TxRow(tx, state) {
                                        val type = runCatching {
                                            TxType.valueOf(tx.type)
                                        }.getOrNull()
                                        if (type != null) navigate(
                                            Screen.TxForm(type, shopId = shop.id,
                                                editingTxId = tx.id)
                                        )
                                    }
                                }
                                IconButton(onClick = { txToDelete = tx.id }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "লেনদেন মুছে ফেলুন",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (index < shopTxs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 72.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(96.dp)) }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "দোকান মুছে ফেলবেন?",
            message = "${shop.name}-এর সব লেনদেনের ইতিহাসও মুছে যাবে। " +
                "এটি ফিরিয়ে আনা যাবে না।",
            onConfirm = {
                vm.deleteShop(shop)
                showDelete = false
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }
    txToDelete?.let { id ->
        val tx = state.transactions.firstOrNull { it.id == id }
        if (tx != null) {
            ConfirmDialog(
                title = "লেনদেন মুছে ফেলবেন?",
                message = "এই লেনদেন মুছলে বাকির হিসাব আবার গণনা করা হবে।",
                onConfirm = {
                    vm.deleteTransaction(tx)
                    txToDelete = null
                },
                onDismiss = { txToDelete = null }
            )
        } else txToDelete = null
    }
}

@Composable
fun PersonDetailScreen(
    vm: AppViewModel,
    state: AppState,
    personId: Long,
    navigate: (Screen) -> Unit,
    onBack: () -> Unit
) {
    val person = state.persons.firstOrNull { it.id == personId }
    if (person == null) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            TopBar("ব্যক্তি", onBack)
            EmptyState("ব্যক্তিকে পাওয়া যায়নি।", "হয়তো মুছে ফেলা হয়েছে।")
        }
        return
    }
    val bangla = state.settings.banglaDigits
    val txs = state.financeTxs
    val lent = Finance.lentOutstanding(txs, person.id)
    val borrowed = Finance.borrowedOutstanding(txs, person.id)
    val receivable = Finance.receivableOutstanding(txs, person.id)
    val payable = Finance.payableOutstanding(txs, person.id)
    val personTxs = state.transactions.filter { it.personId == person.id }
    fun sumOf(type: TxType) = personTxs.filter { it.type == type.name }
        .sumOf { it.amountPoisha }
    val today = LocalDate.now(ZoneId.of("Asia/Dhaka"))
    val oldestOpen = personTxs
        .filter { it.type == TxType.LENT.name || it.type == TxType.BORROWED.name }
        .minByOrNull { it.epochDay }
    var showDelete by remember { mutableStateOf(false) }
    var txToDelete by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            TopBar(person.name, onBack) {
                IconButton(onClick = { navigate(Screen.PersonForm(person.id)) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "ব্যক্তি সম্পাদনা")
                }
                IconButton(onClick = { showDelete = true }) {
                    Icon(
                        Icons.Filled.Delete, contentDescription = "ব্যক্তি মুছে ফেলুন",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        item {
            AppCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(person.name, 56)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(person.name, style = MaterialTheme.typography.titleLarge)
                            val sub = listOf(person.relation, person.phone, person.address)
                                .filter { it.isNotBlank() }.joinToString(" • ")
                            if (sub.isNotBlank()) {
                                Text(
                                    sub, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (person.note.isNotBlank()) {
                                Text(person.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "আমি ধার দিয়েছি",
                        style = MaterialTheme.typography.titleSmall,
                        color = ReceivableColor, fontWeight = FontWeight.Bold
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem("মোট ধার দেওয়া", sumOf(TxType.LENT), bangla,
                            ReceivableColor, Modifier.weight(1f))
                        StatItem("ফেরত পাওয়া", sumOf(TxType.LENT_RECOVERY), bangla,
                            IncomeColor, Modifier.weight(1f))
                        StatItem("এখনো পাওনা", lent, bangla,
                            ReceivableColor, Modifier.weight(1f))
                    }
                    Text(
                        "আমি ধার নিয়েছি",
                        style = MaterialTheme.typography.titleSmall,
                        color = PayableColor, fontWeight = FontWeight.Bold
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem("মোট ধার নেওয়া", sumOf(TxType.BORROWED), bangla,
                            PayableColor, Modifier.weight(1f))
                        StatItem("ফেরত দেওয়া", sumOf(TxType.BORROWED_REPAYMENT), bangla,
                            ExpenseColor, Modifier.weight(1f))
                        StatItem("এখনো দিতে হবে", borrowed, bangla,
                            PayableColor, Modifier.weight(1f))
                    }
                    if (receivable != 0L || payable != 0L ||
                        sumOf(TxType.RECEIVABLE_CREATE) > 0 ||
                        sumOf(TxType.PAYABLE_CREATE) > 0
                    ) {
                        Text(
                            "অন্য পাওনা-দেনা",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatItem("পাওনা বাকি", receivable, bangla,
                                ReceivableColor, Modifier.weight(1f))
                            StatItem("দেনা বাকি", payable, bangla,
                                PayableColor, Modifier.weight(1f))
                        }
                    }
                    if (oldestOpen != null && (lent > 0 || borrowed > 0)) {
                        val days = ChronoUnit.DAYS.between(
                            LocalDate.ofEpochDay(oldestOpen.epochDay), today
                        )
                        if (days > 0) {
                            Text(
                                "সবচেয়ে পুরনো ধারের হিসাব ${fmtNum(days, bangla)} দিন আগের।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        "ধার দেওয়া ও ধার নেওয়া আলাদা হিসাব — একটির সঙ্গে অন্যটি মেশানো হয় না।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            navigate(Screen.TxForm(TxType.LENT, personId = person.id))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("ধার দিলাম") }
                    OutlinedButton(
                        onClick = {
                            navigate(
                                Screen.TxForm(TxType.LENT_RECOVERY, personId = person.id)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("ফেরত পেলাম") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            navigate(Screen.TxForm(TxType.BORROWED, personId = person.id))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("ধার নিলাম") }
                    OutlinedButton(
                        onClick = {
                            navigate(
                                Screen.TxForm(
                                    TxType.BORROWED_REPAYMENT, personId = person.id
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("ফেরত দিলাম") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            navigate(
                                Screen.TxForm(
                                    TxType.RECEIVABLE_CREATE, personId = person.id
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("পাওনা যোগ") }
                    OutlinedButton(
                        onClick = {
                            navigate(
                                Screen.TxForm(TxType.PAYABLE_CREATE, personId = person.id)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("দেনা যোগ") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            navigate(
                                Screen.TxForm(
                                    TxType.RECEIVABLE_SETTLEMENT, personId = person.id
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("পাওনা আদায়") }
                    OutlinedButton(
                        onClick = {
                            navigate(
                                Screen.TxForm(
                                    TxType.PAYABLE_SETTLEMENT, personId = person.id
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("দেনা পরিশোধ") }
                }
            }
        }
        item { SectionTitle("আগের হিসাব") }
        if (personTxs.isEmpty()) {
            item {
                EmptyState(
                    "এখনো কোনো লেনদেন নেই।",
                    "ধার দেওয়া বা নেওয়ার হিসাব যোগ করলে এখানে দেখা যাবে।"
                )
            }
        } else {
            item {
                AppCard {
                    Column {
                        personTxs.forEachIndexed { index, tx ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    TxRow(tx, state) {
                                        val type = runCatching {
                                            TxType.valueOf(tx.type)
                                        }.getOrNull()
                                        if (type != null) navigate(
                                            Screen.TxForm(type, personId = person.id,
                                                editingTxId = tx.id)
                                        )
                                    }
                                }
                                IconButton(onClick = { txToDelete = tx.id }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "লেনদেন মুছে ফেলুন",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (index < personTxs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 72.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(96.dp)) }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "ব্যক্তি মুছে ফেলবেন?",
            message = "${person.name}-এর সব ধার-পাওনার ইতিহাসও মুছে যাবে। " +
                "এটি ফিরিয়ে আনা যাবে না।",
            onConfirm = {
                vm.deletePerson(person)
                showDelete = false
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }
    txToDelete?.let { id ->
        val tx = state.transactions.firstOrNull { it.id == id }
        if (tx != null) {
            ConfirmDialog(
                title = "লেনদেন মুছে ফেলবেন?",
                message = "এই লেনদেন মুছলে ধার-পাওনার হিসাব আবার গণনা করা হবে।",
                onConfirm = {
                    vm.deleteTransaction(tx)
                    txToDelete = null
                },
                onDismiss = { txToDelete = null }
            )
        } else txToDelete = null
    }
}
