package com.hisabkhata.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkhata.app.data.LedgerTransaction
import com.hisabkhata.app.domain.Money
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.domain.formatBanglaDate
import com.hisabkhata.app.ui.AppState
import com.hisabkhata.app.ui.theme.ExpenseColor
import com.hisabkhata.app.ui.theme.IncomeColor
import com.hisabkhata.app.ui.theme.PayableColor
import com.hisabkhata.app.ui.theme.ReceivableColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

fun fmtMoney(poisha: Long, banglaDigits: Boolean): String =
    Money.formatPoisha(poisha, banglaDigits)

fun fmtNum(value: Long, banglaDigits: Boolean): String {
    val s = value.toString()
    return if (banglaDigits) Money.toBanglaDigits(s) else s
}

fun txColor(type: TxType): Color = when (type) {
    TxType.INCOME, TxType.LENT_RECOVERY, TxType.RECEIVABLE_SETTLEMENT -> IncomeColor
    TxType.EXPENSE, TxType.SHOP_PURCHASE -> ExpenseColor
    TxType.LENT, TxType.RECEIVABLE_CREATE -> ReceivableColor
    TxType.BORROWED, TxType.PAYABLE_CREATE -> PayableColor
    TxType.SHOP_PAYMENT, TxType.BORROWED_REPAYMENT, TxType.PAYABLE_SETTLEMENT -> PayableColor
}

fun txIcon(type: TxType): ImageVector = when (type) {
    TxType.INCOME -> Icons.AutoMirrored.Filled.TrendingUp
    TxType.EXPENSE -> Icons.AutoMirrored.Filled.TrendingDown
    TxType.SHOP_PURCHASE -> Icons.Filled.Storefront
    TxType.SHOP_PAYMENT -> Icons.Filled.Payments
    TxType.LENT, TxType.BORROWED -> Icons.Filled.Handshake
    TxType.LENT_RECOVERY, TxType.BORROWED_REPAYMENT -> Icons.Filled.AccountBalanceWallet
    TxType.RECEIVABLE_CREATE, TxType.RECEIVABLE_SETTLEMENT,
    TxType.PAYABLE_CREATE, TxType.PAYABLE_SETTLEMENT -> Icons.AutoMirrored.Filled.ReceiptLong
}

/** Cash direction sign for display: + money in, − money out, "" no cash movement. */
fun txSign(type: TxType): String = when (type) {
    TxType.INCOME, TxType.LENT_RECOVERY, TxType.BORROWED,
    TxType.RECEIVABLE_SETTLEMENT -> "+"
    TxType.EXPENSE, TxType.SHOP_PAYMENT, TxType.LENT,
    TxType.BORROWED_REPAYMENT, TxType.PAYABLE_SETTLEMENT -> "−"
    TxType.SHOP_PURCHASE, TxType.RECEIVABLE_CREATE, TxType.PAYABLE_CREATE -> ""
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(top = 24.dp, bottom = 12.dp)
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    if (onClick != null) {
        Card(
            onClick = onClick, modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp), colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) { content() }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp), colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) { content() }
    }
}

@Composable
fun Avatar(name: String, size: Int = 48) {
    val initial = name.trim().firstOrNull()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        Text(
            initial,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EmptyState(title: String, subtitle: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    AppCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun TxRow(
    tx: LedgerTransaction,
    state: AppState,
    onClick: (() -> Unit)? = null
) {
    val type = runCatching { TxType.valueOf(tx.type) }.getOrNull() ?: return
    val bangla = state.settings.banglaDigits
    val who = state.shopName(tx.shopId) ?: state.personName(tx.personId)
        ?: state.categoryName(tx.categoryId) ?: ""
    val items = state.itemsFor(tx.id)
    val itemSummary = if (items.isNotEmpty())
        items.joinToString(", ") { it.name } else ""
    val subtitle = listOf(
        who,
        formatBanglaDate(LocalDate.ofEpochDay(tx.epochDay), bangla),
        tx.note,
        itemSummary
    ).filter { it.isNotBlank() }.joinToString(" • ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(txColor(type).copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                txIcon(type), contentDescription = type.banglaLabel,
                tint = txColor(type), modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(type.banglaLabel, style = MaterialTheme.typography.titleSmall)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2
                )
            }
            tx.dueEpochDay?.let { due ->
                val overdue = due < LocalDate.now(ZoneId.of("Asia/Dhaka")).toEpochDay()
                Text(
                    (if (overdue) "সময় পেরিয়ে গেছে: " else "শেষ তারিখ: ") +
                        formatBanglaDate(LocalDate.ofEpochDay(due), bangla),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) ExpenseColor else PayableColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            txSign(type) + fmtMoney(tx.amountPoisha, bangla),
            style = MaterialTheme.typography.titleSmall,
            color = txColor(type), fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পেছনে যান")
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title, style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

@Composable
fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "টাকার পরিমাণ (৳)",
    error: String? = null,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("যেমন: ৫০০ বা 500.50") },
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun BanglaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    error: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    banglaDigits: Boolean,
    onDateChange: (LocalDate?) -> Unit,
    clearable: Boolean = false
) {
    var showPicker by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(56.dp)
        ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (date == null) label
                else "$label: ${formatBanglaDate(date, banglaDigits)}"
            )
        }
        if (clearable && date != null) {
            TextButton(onClick = { onDateChange(null) }) { Text("মুছুন") }
        }
    }
    if (showPicker) {
        val initialMillis = (date ?: LocalDate.now(ZoneId.of("Asia/Dhaka")))
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                        onDateChange(picked)
                    }
                    showPicker = false
                }) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectorField(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    error: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selected?.let(optionLabel) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("বেছে নিন") },
            isError = error != null,
            supportingText = { if (error != null) Text(error) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
            if (options.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("কিছুই নেই — আগে যোগ করুন") },
                    onClick = { expanded = false }
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "হ্যাঁ, মুছে ফেলুন",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = ExpenseColor
                )
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
fun StatItem(
    label: String,
    amountPoisha: Long,
    banglaDigits: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(8.dp)) {
        Text(
            label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            fmtMoney(amountPoisha, banglaDigits),
            style = MaterialTheme.typography.titleMedium,
            color = color, fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
