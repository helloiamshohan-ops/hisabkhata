package com.hisabkhata.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkhata.app.domain.Finance
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.domain.formatBanglaDate
import com.hisabkhata.app.ui.AppState
import com.hisabkhata.app.ui.AppViewModel
import com.hisabkhata.app.ui.Screen
import com.hisabkhata.app.ui.Tab
import com.hisabkhata.app.ui.components.AppCard
import com.hisabkhata.app.ui.components.Avatar
import com.hisabkhata.app.ui.theme.HeroGradient
import com.hisabkhata.app.ui.components.EmptyState
import com.hisabkhata.app.ui.components.SectionTitle
import com.hisabkhata.app.ui.components.StatItem
import com.hisabkhata.app.ui.components.TxRow
import com.hisabkhata.app.ui.components.fmtMoney
import com.hisabkhata.app.ui.theme.ExpenseColor
import com.hisabkhata.app.ui.theme.IncomeColor
import com.hisabkhata.app.ui.theme.PayableColor
import com.hisabkhata.app.ui.theme.ReceivableColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(vm: AppViewModel, state: AppState, navigate: (Screen) -> Unit) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            vm.setProfileImageUri(uri.toString())
        }
    }
    val bangla = state.settings.banglaDigits
    val zone = ZoneId.of("Asia/Dhaka")
    val today = LocalDate.now(zone)
    val hour = LocalTime.now(zone).hour
    val greeting = when (hour) {
        in 5..11 -> "শুভ সকাল"
        in 12..14 -> "শুভ দুপুর"
        in 15..17 -> "শুভ বিকেল"
        in 18..20 -> "শুভ সন্ধ্যা"
        else -> "শুভ রাত্রি"
    }
    var period by remember { mutableStateOf(Finance.Period.MONTH) }
    val (fromDay, toDay) = Finance.periodRange(
        period, today, state.settings.weekStartSaturday
    )
    val txs = state.financeTxs
    val income = Finance.totalIncome(txs, fromDay, toDay)
    val expense = Finance.totalExpense(txs, fromDay, toDay)
    val netCash = Finance.netCashFlow(txs, fromDay, toDay)
    val shopDue = Finance.totalShopDue(txs)
    val receivable = Finance.totalReceivableAll(txs)
    val payable = Finance.totalPayableAll(txs)
    val lentOut = state.persons.sumOf {
        maxOf(Finance.lentOutstanding(txs, it.id), 0L)
    }
    val borrowedOut = state.persons.sumOf {
        maxOf(Finance.borrowedOutstanding(txs, it.id), 0L)
    }

    // Upcoming / overdue: reminders + due dates on open entries
    val nowMillis = System.currentTimeMillis()
    val upcomingReminders = state.reminders
        .filter { !it.isDone }
        .sortedBy { it.triggerAtMillis }
        .take(5)
    val dueEntries = state.transactions
        .filter { it.dueEpochDay != null }
        .sortedBy { it.dueEpochDay }
        .take(5)
    val recent = state.transactions.take(8)

    // Insights (only from real data)
    val monthRange = Finance.periodRange(Finance.Period.MONTH, today)
    val prevMonthDate = today.minusMonths(1)
    val prevRange = Finance.periodRange(Finance.Period.MONTH, prevMonthDate)
    val thisMonthExpense = Finance.totalExpense(txs, monthRange.first, monthRange.second)
    val prevMonthExpense = Finance.totalExpense(txs, prevRange.first, prevRange.second)
    val expenseByCat = Finance.expenseByCategory(txs, monthRange.first, monthRange.second)
    val topCategory = expenseByCat.maxByOrNull { it.value }
    val collectedMonth = Finance.collected(txs, monthRange.first, monthRange.second)
    val paidMonth = Finance.paidOut(txs, monthRange.first, monthRange.second)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfilePhotoAvatar(
                    uri = state.settings.profileImageUri,
                    name = state.settings.userName.ifBlank { "হিসাবখাতা" },
                    onClick = { photoPicker.launch(arrayOf("image/*")) }
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        greeting + if (state.settings.userName.isNotBlank())
                            ", ${state.settings.userName}" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        "মূলপাতা",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        formatBanglaDate(today, bangla),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { navigate(Screen.Reminders) }
                        .semantics { contentDescription = "মনে করিয়ে দেওয়া দেখুন" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Finance.Period.values().forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.banglaLabel) }
                    )
                }
            }
        }

        item {
            // Hero balance card: net cash flow as the huge number,
            // income/expense as pills, secondary stats in soft cards below.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(HeroGradient))
                    .padding(24.dp)
            ) {
                Column {
                    Text(
                        "নেট নগদ প্রবাহ (${period.banglaLabel})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        fmtMoney(netCash, bangla),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = "আয়",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "আয় ${fmtMoney(income, bangla)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White, maxLines = 1
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.TrendingDown,
                                contentDescription = "খরচ",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "খরচ ${fmtMoney(expense, bangla)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White, maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            AppCard {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem(
                            "দোকানে বাকি", shopDue, bangla, PayableColor,
                            Modifier.weight(1f)
                        )
                        StatItem(
                            "অন্যের কাছে পাওনা", receivable, bangla,
                            ReceivableColor, Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem(
                            "অন্যকে দিতে হবে", payable, bangla,
                            PayableColor, Modifier.weight(1f)
                        )
                        StatItem(
                            "মোট আয়", income, bangla, IncomeColor,
                            Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem(
                            "ধার দেওয়া (এখনো পাওনা)", lentOut, bangla,
                            ReceivableColor, Modifier.weight(1f)
                        )
                        StatItem(
                            "ধার নেওয়া (এখনো দিতে হবে)", borrowedOut, bangla,
                            PayableColor, Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem(
                            "মোট খরচ", expense, bangla, ExpenseColor,
                            Modifier.weight(1f)
                        )
                        Spacer(Modifier.weight(1f))
                    }
                    Text(
                        "নেট নগদ প্রবাহ = হাতে আসা টাকা − হাত থেকে যাওয়া টাকা। " +
                            "দোকানের বাকি কেনাকাটা খরচে ধরা হয়, কিন্তু বাকি পরিশোধ আবার খরচে ধরা হয় না। " +
                            "ধার ফেরত পাওয়া আয় নয়, ধার নেওয়াও আয় নয়।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        item { SectionTitle("দ্রুত যোগ করুন") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction(
                        "নতুন খরচ", Icons.AutoMirrored.Filled.TrendingDown, ExpenseColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.TxForm(TxType.EXPENSE)) }
                    QuickAction(
                        "নতুন আয়", Icons.AutoMirrored.Filled.TrendingUp, IncomeColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.TxForm(TxType.INCOME)) }
                    QuickAction(
                        "দোকানে বাকি", Icons.Filled.Storefront, PayableColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.PurchaseForm()) }
                    QuickAction(
                        "বাকি পরিশোধ", Icons.Filled.Payments, PayableColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.TxForm(TxType.SHOP_PAYMENT)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction(
                        "ধার দিলাম", Icons.Filled.Handshake, ReceivableColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.TxForm(TxType.LENT)) }
                    QuickAction(
                        "ধার নিলাম", Icons.Filled.Handshake, PayableColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.TxForm(TxType.BORROWED)) }
                    QuickAction(
                        "ফেরত পেলাম", Icons.Filled.AccountBalanceWallet, IncomeColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.TxForm(TxType.LENT_RECOVERY)) }
                    QuickAction(
                        "ফেরত দিলাম", Icons.Filled.AccountBalanceWallet, ExpenseColor,
                        Modifier.weight(1f)
                    ) { navigate(Screen.TxForm(TxType.BORROWED_REPAYMENT)) }
                }
            }
        }

        // Weekly spending chart from real last-7-days expense data
        item { SectionTitle("খরচের ধারণা (গত ৭ দিন)") }
        item {
            val dayNames = mapOf(
                java.time.DayOfWeek.SATURDAY to "শনি",
                java.time.DayOfWeek.SUNDAY to "রবি",
                java.time.DayOfWeek.MONDAY to "সোম",
                java.time.DayOfWeek.TUESDAY to "মঙ্গল",
                java.time.DayOfWeek.WEDNESDAY to "বুধ",
                java.time.DayOfWeek.THURSDAY to "বৃহঃ",
                java.time.DayOfWeek.FRIDAY to "শুক্র"
            )
            val last7 = (6 downTo 0).map { back ->
                val day = today.minusDays(back.toLong())
                day to Finance.totalExpense(
                    txs, day.toEpochDay(), day.toEpochDay()
                )
            }
            val peak = last7.maxByOrNull { it.second }
            AppCard {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (peak == null || peak.second <= 0L) {
                        Text(
                            "গত ৭ দিনে কোনো খরচের হিসাব নেই।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "সবচেয়ে বেশি খরচ: ${dayNames[peak.first.dayOfWeek]} — " +
                                fmtMoney(peak.second, bangla),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ExpenseColor
                        )
                        Spacer(Modifier.height(16.dp))
                        val peakColor = ExpenseColor
                        val barColor = MaterialTheme.colorScheme.primary
                            .copy(alpha = 0.35f)
                        val chartDesc = last7.joinToString("; ") { (day, amount) ->
                            "${dayNames[day.dayOfWeek]} ${fmtMoney(amount, bangla)}"
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .semantics { contentDescription = chartDesc }
                        ) {
                            val maxValue = peak.second.toFloat()
                            val slot = size.width / last7.size
                            val barWidth = slot * 0.52f
                            last7.forEachIndexed { index, (_, amount) ->
                                val h = if (maxValue > 0f) {
                                    (size.height - 12f) *
                                        (amount.toFloat() / maxValue)
                                } else 0f
                                val minH = 10f
                                val barH = maxOf(h, minH)
                                drawRoundRect(
                                    color = if (amount == peak.second &&
                                        amount > 0L
                                    ) peakColor else barColor,
                                    topLeft = Offset(
                                        slot * index + (slot - barWidth) / 2f,
                                        size.height - barH
                                    ),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(
                                        barWidth / 2f, barWidth / 2f
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            last7.forEach { (day, amount) ->
                                Text(
                                    dayNames[day.dayOfWeek] ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (amount == peak.second &&
                                        amount > 0L
                                    ) FontWeight.Bold else FontWeight.Normal,
                                    color = if (amount == peak.second &&
                                        amount > 0L
                                    ) ExpenseColor
                                    else MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style
                                        .TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            last7.joinToString(" • ") { (day, amount) ->
                                "${dayNames[day.dayOfWeek]} " +
                                    fmtMoney(amount, bangla)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (upcomingReminders.isNotEmpty() || dueEntries.isNotEmpty()) {
            item { SectionTitle("আসন্ন পরিশোধ ও মনে করিয়ে দেওয়া") }
            item {
                AppCard {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        dueEntries.forEach { tx ->
                            val due = tx.dueEpochDay!!
                            val overdue = due < today.toEpochDay()
                            val type = runCatching { TxType.valueOf(tx.type) }.getOrNull()
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (overdue) Icons.Filled.WarningAmber
                                    else Icons.Filled.Schedule,
                                    contentDescription = if (overdue)
                                        "সময় পেরিয়ে গেছে" else "আসন্ন",
                                    tint = if (overdue) ExpenseColor else PayableColor
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        (type?.banglaLabel ?: "") + " — " +
                                            (state.personName(tx.personId) ?: ""),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        (if (overdue) "সময় পেরিয়ে গেছে: " else "শেষ তারিখ: ") +
                                            formatBanglaDate(LocalDate.ofEpochDay(due), bangla),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (overdue) ExpenseColor
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    fmtMoney(tx.amountPoisha, bangla),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                        upcomingReminders.forEach { reminder ->
                            val overdue = reminder.triggerAtMillis < nowMillis
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Notifications,
                                    contentDescription = "মনে করিয়ে দেওয়া",
                                    tint = if (overdue) ExpenseColor else ReceivableColor
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        reminder.title,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        java.time.Instant.ofEpochMilli(reminder.triggerAtMillis)
                                            .atZone(zone)
                                            .format(
                                                DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a")
                                            ) + if (overdue) " (সময় পেরিয়ে গেছে)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (overdue) ExpenseColor
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.transactions.isNotEmpty()) {
            item { SectionTitle("এই মাসের ধারণা") }
            item {
                AppCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (topCategory != null && topCategory.value > 0) {
                            val catName = topCategory.key?.let { state.categoryName(it) }
                                ?: "দোকানের কেনাকাটা / অন্যান্য"
                            Text(
                                "• এই মাসে সবচেয়ে বেশি খরচ: $catName — " +
                                    fmtMoney(topCategory.value, bangla),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (prevMonthExpense > 0 || thisMonthExpense > 0) {
                            val diff = thisMonthExpense - prevMonthExpense
                            Text(
                                "• আগের মাসের তুলনায় খরচ " + when {
                                    diff > 0 -> "বেড়েছে ${fmtMoney(diff, bangla)}"
                                    diff < 0 -> "কমেছে ${fmtMoney(-diff, bangla)}"
                                    else -> "একই আছে"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Text(
                            "• এই মাসে আদায় হয়েছে: ${fmtMoney(collectedMonth, bangla)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "• এই মাসে পরিশোধ হয়েছে: ${fmtMoney(paidMonth, bangla)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "• মোট বাকি (দোকান): ${fmtMoney(shopDue, bangla)} • " +
                                "মোট পাওনা: ${fmtMoney(receivable, bangla)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        item { SectionTitle("সাম্প্রতিক লেনদেন") }
        if (recent.isEmpty()) {
            item {
                EmptyState(
                    title = "এখনো কোনো হিসাব যোগ করা হয়নি।",
                    subtitle = "আপনার প্রথম লেনদেনটি যোগ করুন — খরচ, আয়, দোকানের বাকি বা ধার।",
                    actionLabel = "প্রথম লেনদেন যোগ করুন",
                    onAction = { navigate(Screen.TxForm(TxType.EXPENSE)) }
                )
            }
        } else {
            item {
                AppCard {
                    Column {
                        recent.forEachIndexed { index, tx ->
                            TxRow(tx, state) {
                                val type = runCatching { TxType.valueOf(tx.type) }.getOrNull()
                                if (type != null) {
                                    navigate(
                                        Screen.TxForm(
                                            type = type,
                                            shopId = tx.shopId,
                                            personId = tx.personId,
                                            editingTxId = tx.id
                                        )
                                    )
                                }
                            }
                            if (index < recent.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 72.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { navigate(Screen.Main(Tab.TRANSACTIONS)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                ) { Text("সব লেনদেন দেখুন") }
            }
        }
        item { Spacer(Modifier.height(96.dp)) }
    }
}


@Composable
private fun ProfilePhotoAvatar(uri: String?, name: String, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = uri) {
        value = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use {
                    BitmapFactory.decodeStream(it)
                }
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier.size(52.dp).clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "প্রোফাইল ছবি পরিবর্তন করুন" },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Avatar(name, 52)
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 8.dp)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold, maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
