package com.hisabkhata.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.hisabkhata.app.domain.Money
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.ui.AppState
import com.hisabkhata.app.ui.AppViewModel
import com.hisabkhata.app.ui.Screen
import com.hisabkhata.app.ui.components.AppCard
import com.hisabkhata.app.ui.components.ConfirmDialog
import com.hisabkhata.app.ui.components.EmptyState
import com.hisabkhata.app.ui.components.TxRow

private enum class SortMode(val label: String) {
    NEWEST("নতুন আগে"),
    OLDEST("পুরনো আগে"),
    AMOUNT_DESC("বড় পরিমাণ আগে"),
    AMOUNT_ASC("ছোট পরিমাণ আগে")
}

@Composable
fun TransactionsScreen(
    vm: AppViewModel,
    state: AppState,
    navigate: (Screen) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TxType?>(null) }
    var sort by remember { mutableStateOf(SortMode.NEWEST) }
    var txToDelete by remember { mutableStateOf<Long?>(null) }

    val filtered = remember(state.transactions, query, typeFilter, sort, state.items) {
        val q = query.trim()
        val qEnglish = Money.toEnglishDigits(q)
        state.transactions.filter { tx ->
            val type = runCatching { TxType.valueOf(tx.type) }.getOrNull()
            if (typeFilter != null && type != typeFilter) return@filter false
            if (q.isBlank()) return@filter true
            val haystacks = listOfNotNull(
                type?.banglaLabel,
                state.shopName(tx.shopId),
                state.personName(tx.personId),
                state.categoryName(tx.categoryId),
                tx.note,
                tx.paymentMethod,
                state.itemsFor(tx.id).joinToString(" ") { it.name }
            )
            haystacks.any { it.contains(q, ignoreCase = true) } ||
                (tx.amountPoisha / 100).toString().contains(qEnglish) ||
                Money.formatPoisha(tx.amountPoisha, true).contains(q) ||
                Money.formatPoisha(tx.amountPoisha, false).contains(qEnglish)
        }.let { list ->
            when (sort) {
                SortMode.NEWEST -> list.sortedWith(
                    compareByDescending<com.hisabkhata.app.data.LedgerTransaction> { it.epochDay }
                        .thenByDescending { it.createdAt }
                )
                SortMode.OLDEST -> list.sortedWith(
                    compareBy<com.hisabkhata.app.data.LedgerTransaction> { it.epochDay }
                        .thenBy { it.createdAt }
                )
                SortMode.AMOUNT_DESC -> list.sortedByDescending { it.amountPoisha }
                SortMode.AMOUNT_ASC -> list.sortedBy { it.amountPoisha }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            "লেনদেন", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("খুঁজুন — নাম, পণ্য, নোট বা টাকার পরিমাণ") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "খুঁজুন") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = typeFilter == null,
                onClick = { typeFilter = null },
                label = { Text("সব") }
            )
            TxType.values().forEach { type ->
                FilterChip(
                    selected = typeFilter == type,
                    onClick = { typeFilter = if (typeFilter == type) null else type },
                    label = { Text(type.banglaLabel) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            SortMode.values().forEach { mode ->
                FilterChip(
                    selected = sort == mode,
                    onClick = { sort = mode },
                    label = { Text(mode.label) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            EmptyState(
                title = if (state.transactions.isEmpty())
                    "এখনো কোনো লেনদেন নেই।" else "কোনো লেনদেন পাওয়া যায়নি।",
                subtitle = if (state.transactions.isEmpty())
                    "আপনার প্রথম লেনদেনটি যোগ করুন।"
                else "খোঁজ বা ছাঁকনি বদলে আবার দেখুন।",
                actionLabel = if (state.transactions.isEmpty())
                    "খরচ যোগ করুন" else null,
                onAction = if (state.transactions.isEmpty()) {
                    { navigate(Screen.TxForm(TxType.EXPENSE)) }
                } else null
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                item {
                    AppCard {
                        Column {
                            filtered.forEachIndexed { index, tx ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        TxRow(tx, state) {
                                            val type = runCatching {
                                                TxType.valueOf(tx.type)
                                            }.getOrNull()
                                            if (type != null) navigate(
                                                Screen.TxForm(
                                                    type, shopId = tx.shopId,
                                                    personId = tx.personId,
                                                    editingTxId = tx.id
                                                )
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
                                if (index < filtered.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 72.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(96.dp)) }
            }
        }
    }

    txToDelete?.let { id ->
        val tx = state.transactions.firstOrNull { it.id == id }
        if (tx != null) {
            ConfirmDialog(
                title = "লেনদেন মুছে ফেলবেন?",
                message = "মুছলে সংশ্লিষ্ট সব হিসাব আবার গণনা করা হবে। " +
                    "এটি ফিরিয়ে আনা যাবে না।",
                onConfirm = {
                    vm.deleteTransaction(tx)
                    txToDelete = null
                },
                onDismiss = { txToDelete = null }
            )
        } else txToDelete = null
    }
}
