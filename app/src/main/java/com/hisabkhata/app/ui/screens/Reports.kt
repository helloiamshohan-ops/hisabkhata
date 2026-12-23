package com.hisabkhata.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkhata.app.domain.Finance
import com.hisabkhata.app.domain.Money
import com.hisabkhata.app.domain.banglaMonths
import com.hisabkhata.app.ui.AppState
import com.hisabkhata.app.ui.components.AppCard
import com.hisabkhata.app.ui.components.EmptyState
import com.hisabkhata.app.ui.components.SectionTitle
import com.hisabkhata.app.ui.components.StatItem
import com.hisabkhata.app.ui.components.fmtMoney
import com.hisabkhata.app.ui.theme.ExpenseColor
import com.hisabkhata.app.ui.theme.IncomeColor
import com.hisabkhata.app.ui.theme.PayableColor
import com.hisabkhata.app.ui.theme.ReceivableColor
import java.time.LocalDate
import java.time.ZoneId

private enum class ReportPeriod(val label: String, val finance: Finance.Period) {
    DAILY("দৈনিক", Finance.Period.TODAY),
    WEEKLY("সাপ্তাহিক", Finance.Period.WEEK),
    MONTHLY("মাসিক", Finance.Period.MONTH),
    YEARLY("বার্ষিক", Finance.Period.YEAR)
}

private val CHART_COLORS = listOf(
    Color(0xFF146C50), Color(0xFFD95757), Color(0xFF2877C7), Color(0xFFD68A28),
    Color(0xFF7A5EA8), Color(0xFF16865D), Color(0xFFC2547A), Color(0xFF5B8C5A),
    Color(0xFF8A6D3B), Color(0xFF4A7A96)
)

@Composable
fun ReportsScreen(state: AppState) {
    val bangla = state.settings.banglaDigits
    val today = LocalDate.now(ZoneId.of("Asia/Dhaka"))
    var period by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    val (fromDay, toDay) = Finance.periodRange(
        period.finance, today, state.settings.weekStartSaturday
    )
    val txs = state.financeTxs
    val income = Finance.totalIncome(txs, fromDay, toDay)
    val expense = Finance.totalExpense(txs, fromDay, toDay)
    val netCash = Finance.netCashFlow(txs, fromDay, toDay)
    val collected = Finance.collected(txs, fromDay, toDay)
    val paid = Finance.paidOut(txs, fromDay, toDay)
    val lentInPeriod = txs.filter {
        it.type == com.hisabkhata.app.domain.TxType.LENT &&
            it.epochDay in fromDay..toDay
    }.sumOf { it.amountPoisha }
    val borrowedInPeriod = txs.filter {
        it.type == com.hisabkhata.app.domain.TxType.BORROWED &&
            it.epochDay in fromDay..toDay
    }.sumOf { it.amountPoisha }
    val txCount = state.transactions.count { it.epochDay in fromDay..toDay }

    // Last 6 months income vs expense
    val months = (5 downTo 0).map { back ->
        val date = today.minusMonths(back.toLong())
        val range = Finance.periodRange(Finance.Period.MONTH, date)
        Triple(
            banglaMonths[date.monthValue - 1],
            Finance.totalIncome(txs, range.first, range.second),
            Finance.totalExpense(txs, range.first, range.second)
        )
    }
    // Expense by category in selected period
    val byCategory = Finance.expenseByCategory(txs, fromDay, toDay)
        .entries.sortedByDescending { it.value }
        .take(8)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Text(
                "হিসাবের প্রতিবেদন",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportPeriod.values().forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.label) }
                    )
                }
            }
        }

        if (state.transactions.isEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                EmptyState(
                    "এখনো প্রতিবেদন তৈরির মতো হিসাব নেই।",
                    "লেনদেন যোগ করলে এখানে আয়-খরচের প্রতিবেদন ও চার্ট দেখা যাবে।"
                )
            }
        } else {
            item { SectionTitle("${period.label} হিসাব") }
            item {
                AppCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatItem("মোট আয়", income, bangla, IncomeColor,
                                Modifier.weight(1f))
                            StatItem("মোট খরচ", expense, bangla, ExpenseColor,
                                Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatItem(
                                "নেট আয় (আয় − খরচ)", income - expense, bangla,
                                if (income >= expense) IncomeColor else ExpenseColor,
                                Modifier.weight(1f)
                            )
                            StatItem(
                                "নেট নগদ প্রবাহ", netCash, bangla,
                                if (netCash >= 0) IncomeColor else ExpenseColor,
                                Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatItem("ধার দেওয়া", lentInPeriod, bangla,
                                ReceivableColor, Modifier.weight(1f))
                            StatItem("ধার নেওয়া", borrowedInPeriod, bangla,
                                PayableColor, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatItem("মোট আদায়", collected, bangla,
                                IncomeColor, Modifier.weight(1f))
                            StatItem("মোট পরিশোধ", paid, bangla,
                                PayableColor, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatItem(
                                "দোকানে মোট বাকি (এখন)",
                                Finance.totalShopDue(txs), bangla,
                                PayableColor, Modifier.weight(1f)
                            )
                            StatItem(
                                "মোট পাওনা (এখন)",
                                Finance.totalReceivableAll(txs), bangla,
                                ReceivableColor, Modifier.weight(1f)
                            )
                        }
                        Text(
                            "এই সময়ে লেনদেন: " +
                                (if (bangla) Money.toBanglaDigits(txCount.toString())
                                else txCount.toString()) + "টি। " +
                                "খরচে দোকানের বাকি কেনাকাটা ধরা হয়; বাকি পরিশোধ, " +
                                "ধার ফেরত ও ধার নেওয়া আয়-খরচে দ্বিগুণ ধরা হয় না।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { SectionTitle("গত ৬ মাস: আয় বনাম খরচ") }
            item {
                AppCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                "■ আয়", color = IncomeColor,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "■ খরচ", color = ExpenseColor,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        val chartDescription = months.joinToString("; ") { (m, i, e) ->
                            "$m: আয় ${fmtMoney(i, bangla)}, খরচ ${fmtMoney(e, bangla)}"
                        }
                        IncomeExpenseBarChart(
                            months = months,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .semantics { contentDescription = chartDescription }
                        )
                        Spacer(Modifier.height(8.dp))
                        months.forEach { (month, inc, exp) ->
                            Text(
                                "$month — আয় ${fmtMoney(inc, bangla)}, " +
                                    "খরচ ${fmtMoney(exp, bangla)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (byCategory.isNotEmpty()) {
                item { SectionTitle("খরচ কোথায় হয়েছে (${period.label})") }
                item {
                    AppCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            val totalCat = byCategory.sumOf { it.value }
                            val donutDescription = byCategory.joinToString("; ") { entry ->
                                val name = entry.key?.let { state.categoryName(it) }
                                    ?: "দোকানের কেনাকাটা / অন্যান্য"
                                "$name ${fmtMoney(entry.value, bangla)}"
                            }
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                CategoryDonutChart(
                                    values = byCategory.map { it.value },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .semantics {
                                            contentDescription = donutDescription
                                        }
                                )
                                Column(
                                    horizontalAlignment =
                                        androidx.compose.ui.Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "মোট খরচ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                    )
                                    Text(
                                        fmtMoney(totalCat, bangla),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            byCategory.forEachIndexed { index, entry ->
                                val name = entry.key?.let { state.categoryName(it) }
                                    ?: "দোকানের কেনাকাটা / অন্যান্য"
                                val pct = if (totalCat > 0)
                                    (entry.value * 100 / totalCat) else 0
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        "■ ",
                                        color = CHART_COLORS[index % CHART_COLORS.size],
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${fmtMoney(entry.value, bangla)} (" +
                                            (if (bangla)
                                                Money.toBanglaDigits(pct.toString())
                                            else pct.toString()) + "%)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(96.dp)) }
    }
}

@Composable
private fun IncomeExpenseBarChart(
    months: List<Triple<String, Long, Long>>,
    modifier: Modifier = Modifier
) {
    val incomeColor = IncomeColor
    val expenseColor = ExpenseColor
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val maxValue = months.maxOfOrNull { maxOf(it.second, it.third) } ?: 0L
        val chartHeight = size.height - 8f
        // baseline + gridlines
        for (i in 0..3) {
            val y = chartHeight - chartHeight * i / 3f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
        }
        if (maxValue <= 0L) return@Canvas
        val groupWidth = size.width / months.size
        val barWidth = groupWidth * 0.30f
        months.forEachIndexed { index, (_, inc, exp) ->
            val centerX = groupWidth * index + groupWidth / 2f
            val incHeight = chartHeight * (inc.toFloat() / maxValue.toFloat())
            val expHeight = chartHeight * (exp.toFloat() / maxValue.toFloat())
            drawRoundRect(
                color = incomeColor,
                topLeft = Offset(centerX - barWidth - 3f, chartHeight - incHeight),
                size = Size(barWidth, incHeight),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = expenseColor,
                topLeft = Offset(centerX + 3f, chartHeight - expHeight),
                size = Size(barWidth, expHeight),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}

@Composable
private fun CategoryDonutChart(values: List<Long>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val total = values.sum().toFloat()
        if (total <= 0f) return@Canvas
        val diameter = minOf(size.width, size.height) - 24f
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        var startAngle = -90f
        values.forEachIndexed { index, value ->
            val sweep = 360f * (value.toFloat() / total)
            drawArc(
                color = CHART_COLORS[index % CHART_COLORS.size],
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = diameter * 0.22f)
            )
            startAngle += sweep
        }
    }
}
