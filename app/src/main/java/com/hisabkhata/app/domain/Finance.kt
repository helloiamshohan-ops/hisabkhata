package com.hisabkhata.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * HISABKHATA finance domain logic.
 *
 * Pure Kotlin + java.time only (no Android imports) so it can be unit-tested
 * on the JVM.
 *
 * Money convention: every amount is stored as [Long] poisha
 * (100 poisha = 1 taka). Transaction amounts are expected to be positive;
 * the direction of money movement is carried by [TxType], not by the sign
 * of the amount. Dates are stored as epoch days (see [LocalDate.toEpochDay]).
 */

/** Kinds of financial transactions, each with its Bangla display label. */
enum class TxType(val label: String) {
    INCOME("আয়"),
    EXPENSE("খরচ"),
    SHOP_PURCHASE("দোকানে কেনাকাটা"),
    SHOP_PAYMENT("বাকি পরিশোধ"),
    LENT("ধার দেওয়া"),
    LENT_RECOVERY("ধার ফেরত পাওয়া"),
    BORROWED("ধার নেওয়া"),
    BORROWED_REPAYMENT("ধার ফেরত দেওয়া"),
    RECEIVABLE_CREATE("পাওনা তৈরি"),
    RECEIVABLE_SETTLEMENT("পাওনা আদায়"),
    PAYABLE_CREATE("দেনা তৈরি"),
    PAYABLE_SETTLEMENT("দেনা পরিশোধ");

    /** Alias for [label], for call sites that prefer the explicit name. */
    val banglaLabel: String get() = label
}

/**
 * A single financial transaction as seen by the domain layer.
 *
 * [amountPoisha] is in poisha (100 poisha = 1 taka) and is expected to be
 * positive. [epochDay] is [LocalDate.toEpochDay] of the transaction date.
 * [shopId] is set for shop transactions, [personId] for person transactions
 * (lent / borrowed / receivable / payable) and [categoryId] for categorised
 * income/expense; all three are nullable because not every type uses them.
 */
data class FinanceTx(
    val type: TxType,
    val amountPoisha: Long,
    val epochDay: Long,
    val shopId: Long? = null,
    val personId: Long? = null,
    val categoryId: Long? = null
)

/** Parsing and formatting of taka amounts held as poisha. */
object Money {

    /** Largest accepted amount: 999,999,999,999 poisha (= ৳৯,৯৯,৯৯,৯৯,৯৯৯.৯৯). */
    const val MAX_POISHA: Long = 999_999_999_999L

    private const val BANGLA_DIGITS = "০১২৩৪৫৬৭৮৯"
    private const val ENGLISH_DIGITS = "0123456789"

    /** Converts English digits (0-9) in [input] to Bangla digits (০-৯); other characters are unchanged. */
    fun toBanglaDigits(input: String): String =
        input.map { ch ->
            val index = ENGLISH_DIGITS.indexOf(ch)
            if (index >= 0) BANGLA_DIGITS[index] else ch
        }.joinToString("")

    /** Converts Bangla digits (০-৯) in [input] to English digits (0-9); other characters are unchanged. */
    fun toEnglishDigits(input: String): String =
        input.map { ch ->
            val index = BANGLA_DIGITS.indexOf(ch)
            if (index >= 0) ENGLISH_DIGITS[index] else ch
        }.joinToString("")

    /**
     * Parses a user-typed taka amount into poisha, or returns null if invalid.
     *
     * Accepted: Bangla digits (০-৯) and/or English digits (they may be mixed),
     * an optional decimal part of 1 or 2 digits (poisha), and optional ৳ sign,
     * commas and spaces anywhere (e.g. "৳১,৭০০", "1,00,000.50", " 500 ").
     * A leading decimal point (".50") and a trailing one ("100.") are accepted.
     *
     * Rejected (null): empty/blank input, negative amounts, more than
     * 2 decimal digits, any non-numeric characters, multiple decimal points,
     * and amounts above [MAX_POISHA] poisha.
     *
     * Zero is parsed and returned as 0; rejecting zero (where a positive
     * amount is required) is the caller's responsibility.
     */
    fun parseToPoisha(input: String): Long? {
        // Normalise digits, then drop the taka sign, grouping commas and spaces.
        val cleaned = toEnglishDigits(input)
            .filterNot { it == '৳' || it == ',' || it.isWhitespace() }

        if (cleaned.isEmpty()) return null
        if (cleaned.count { it == '.' } > 1) return null
        if (!cleaned.all { it in '0'..'9' || it == '.' }) return null

        val dotIndex = cleaned.indexOf('.')
        val takaPart: String
        val poishaPart: String
        if (dotIndex < 0) {
            takaPart = cleaned
            poishaPart = ""
        } else {
            takaPart = cleaned.substring(0, dotIndex)
            poishaPart = cleaned.substring(dotIndex + 1)
        }
        if (takaPart.isEmpty() && poishaPart.isEmpty()) return null // input was just "."
        if (poishaPart.length > 2) return null

        // Guard against overflow before converting: MAX_POISHA has 10 taka digits.
        val takaDigits = takaPart.trimStart('0')
        if (takaDigits.length > 10) return null

        val taka = if (takaDigits.isEmpty()) 0L else takaDigits.toLong()
        val poisha = when (poishaPart.length) {
            0 -> 0L
            1 -> (poishaPart[0] - '0') * 10L
            else -> poishaPart.toLong()
        }
        val total = taka * 100L + poisha
        if (total > MAX_POISHA) return null
        return total
    }

    /**
     * Formats [poisha] as a taka amount.
     *
     * Uses Bangladeshi/Indian (lakh) digit grouping: the last three digits
     * form the first group and every group to the left has two digits, so
     * 170000 poisha -> "৳১,৭০০" and 10000000 poisha -> "৳১,০০,০০০".
     * The decimal (poisha) part is shown only when it is non-zero, always
     * with two digits: 10050 poisha -> "৳১০০.৫০". Negative amounts put the
     * minus sign before the symbol: -50000 poisha -> "-৳৫০০".
     *
     * @param banglaDigits when false, English digits are used ("৳1,700").
     * @param withSymbol when false, the ৳ symbol is omitted ("১,৭০০", "-৫০০").
     */
    fun formatPoisha(
        poisha: Long,
        banglaDigits: Boolean = true,
        withSymbol: Boolean = true
    ): String {
        val negative = poisha < 0
        // Work on the digit string so Long.MIN_VALUE cannot overflow on negation.
        val digits = poisha.toString().removePrefix("-").padStart(3, '0')
        val takaDigits = digits.dropLast(2).trimStart('0').ifEmpty { "0" }
        val poishaDigits = digits.takeLast(2)

        val grouped = groupLakhStyle(takaDigits)
        val number = if (poishaDigits == "00") grouped else "$grouped.$poishaDigits"
        val localised = if (banglaDigits) toBanglaDigits(number) else number

        val sign = if (negative) "-" else ""
        val symbol = if (withSymbol) "৳" else ""
        return "$sign$symbol$localised"
    }

    /** Groups a string of English digits lakh-style: last 3 digits, then groups of 2. */
    private fun groupLakhStyle(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        var rest = digits.dropLast(3)
        val groups = mutableListOf<String>()
        while (rest.length > 2) {
            groups.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) groups.add(0, rest)
        return (groups + lastThree).joinToString(",")
    }
}

/** Bangla month names, January first. */
private val BANGLA_MONTH_NAMES: List<String> = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

/** Bangla month names, January first (e.g. `banglaMonths[11]` is "ডিসেম্বর"). */
val banglaMonths: List<String> = BANGLA_MONTH_NAMES

/**
 * Formats [date] in Bangla, e.g. "২৩ ডিসেম্বর ২০২৬".
 * With [banglaDigits] false the day and year use English digits
 * ("23 ডিসেম্বর 2026"); the month name stays Bangla.
 */
fun formatBanglaDate(date: LocalDate, banglaDigits: Boolean = true): String {
    val day = date.dayOfMonth.toString()
    val month = BANGLA_MONTH_NAMES[date.monthValue - 1]
    val year = date.year.toString()
    val text = "$day $month $year"
    return if (banglaDigits) Money.toBanglaDigits(text) else text
}

/**
 * Top-level alias for [Finance.Period] so callers may write either
 * `Period.TODAY` or `Finance.Period.TODAY`; they are the same type.
 */
typealias Period = Finance.Period

/**
 * Top-level convenience delegate for [Finance.periodRange].
 * Returns inclusive epoch-day bounds (fromDay to toDay) for [period].
 */
fun periodRange(
    period: Period,
    today: LocalDate,
    weekStartSaturday: Boolean = true
): Pair<Long, Long> = Finance.periodRange(period, today, weekStartSaturday)

/** Balance, totals and period calculations over lists of [FinanceTx]. */
object Finance {

    /** Reporting periods, each with its Bangla display label. */
    enum class Period(val label: String) {
        TODAY("আজ"),
        WEEK("এই সপ্তাহ"),
        MONTH("এই মাস"),
        YEAR("এই বছর");

        /** Alias for [label], for call sites that prefer the explicit name. */
        val banglaLabel: String get() = label
    }

    /** Bangla month names, January first. Same list as the top-level [banglaMonths]. */
    val banglaMonths: List<String> get() = BANGLA_MONTH_NAMES

    /** Formats [date] in Bangla, e.g. "২৩ ডিসেম্বর ২০২৬". See the top-level [formatBanglaDate]. */
    fun formatBanglaDate(date: LocalDate, banglaDigits: Boolean = true): String =
        com.hisabkhata.app.domain.formatBanglaDate(date, banglaDigits)

    // ------------------------------------------------------------------
    // Outstanding balances (all amounts in poisha; may be negative, which
    // means overpaid / in credit).
    // ------------------------------------------------------------------

    /**
     * Amount still due to a shop: SHOP_PURCHASE minus SHOP_PAYMENT for
     * [shopId]. Negative means the shop holds credit for the user
     * (payments exceeded purchases). An opening due is represented as a
     * SHOP_PURCHASE transaction, so it is included here.
     */
    fun shopDue(txs: List<FinanceTx>, shopId: Long): Long =
        txs.filter { it.shopId == shopId }.sumOf { tx ->
            when (tx.type) {
                TxType.SHOP_PURCHASE -> tx.amountPoisha
                TxType.SHOP_PAYMENT -> -tx.amountPoisha
                else -> 0L
            }
        }

    /** Money lent to [personId] and not yet recovered: LENT - LENT_RECOVERY. */
    fun lentOutstanding(txs: List<FinanceTx>, personId: Long): Long =
        personBalance(txs, personId, TxType.LENT, TxType.LENT_RECOVERY)

    /** Money borrowed from [personId] and not yet repaid: BORROWED - BORROWED_REPAYMENT. */
    fun borrowedOutstanding(txs: List<FinanceTx>, personId: Long): Long =
        personBalance(txs, personId, TxType.BORROWED, TxType.BORROWED_REPAYMENT)

    /** Receivable from [personId] not yet settled: RECEIVABLE_CREATE - RECEIVABLE_SETTLEMENT. */
    fun receivableOutstanding(txs: List<FinanceTx>, personId: Long): Long =
        personBalance(txs, personId, TxType.RECEIVABLE_CREATE, TxType.RECEIVABLE_SETTLEMENT)

    /** Payable to [personId] not yet settled: PAYABLE_CREATE - PAYABLE_SETTLEMENT. */
    fun payableOutstanding(txs: List<FinanceTx>, personId: Long): Long =
        personBalance(txs, personId, TxType.PAYABLE_CREATE, TxType.PAYABLE_SETTLEMENT)

    private fun personBalance(
        txs: List<FinanceTx>,
        personId: Long,
        increaseType: TxType,
        decreaseType: TxType
    ): Long =
        txs.filter { it.personId == personId }.sumOf { tx ->
            when (tx.type) {
                increaseType -> tx.amountPoisha
                decreaseType -> -tx.amountPoisha
                else -> 0L
            }
        }

    // ------------------------------------------------------------------
    // Period totals. Ranges are inclusive epoch days: fromDay..toDay.
    // ------------------------------------------------------------------

    /**
     * Total income in [fromDay]..[toDay]: INCOME only. Loan recoveries,
     * borrowing and settlements are cash movements, not income, and are
     * excluded so income is never double-counted.
     */
    fun totalIncome(txs: List<FinanceTx>, fromDay: Long, toDay: Long): Long =
        txs.inRange(fromDay, toDay)
            .filter { it.type == TxType.INCOME }
            .sumOf { it.amountPoisha }

    /**
     * Total expense in [fromDay]..[toDay]: EXPENSE + SHOP_PURCHASE only.
     * Paying a shop due (SHOP_PAYMENT) settles an earlier purchase and is
     * not counted again as expense.
     */
    fun totalExpense(txs: List<FinanceTx>, fromDay: Long, toDay: Long): Long =
        txs.inRange(fromDay, toDay)
            .filter { it.type == TxType.EXPENSE || it.type == TxType.SHOP_PURCHASE }
            .sumOf { it.amountPoisha }

    /**
     * Net cash flow in [fromDay]..[toDay], counting only transactions that
     * actually move cash:
     * +INCOME -EXPENSE -SHOP_PAYMENT -LENT +LENT_RECOVERY +BORROWED
     * -BORROWED_REPAYMENT +RECEIVABLE_SETTLEMENT -PAYABLE_SETTLEMENT.
     * SHOP_PURCHASE, RECEIVABLE_CREATE and PAYABLE_CREATE create dues
     * without moving cash and are excluded.
     */
    fun netCashFlow(txs: List<FinanceTx>, fromDay: Long, toDay: Long): Long =
        txs.inRange(fromDay, toDay).sumOf { tx ->
            when (tx.type) {
                TxType.INCOME,
                TxType.LENT_RECOVERY,
                TxType.BORROWED,
                TxType.RECEIVABLE_SETTLEMENT -> tx.amountPoisha

                TxType.EXPENSE,
                TxType.SHOP_PAYMENT,
                TxType.LENT,
                TxType.BORROWED_REPAYMENT,
                TxType.PAYABLE_SETTLEMENT -> -tx.amountPoisha

                TxType.SHOP_PURCHASE,
                TxType.RECEIVABLE_CREATE,
                TxType.PAYABLE_CREATE -> 0L
            }
        }

    /** Cash collected from people in [fromDay]..[toDay]: LENT_RECOVERY + RECEIVABLE_SETTLEMENT. */
    fun collected(txs: List<FinanceTx>, fromDay: Long, toDay: Long): Long =
        txs.inRange(fromDay, toDay)
            .filter {
                it.type == TxType.LENT_RECOVERY || it.type == TxType.RECEIVABLE_SETTLEMENT
            }
            .sumOf { it.amountPoisha }

    /**
     * Cash paid out to settle dues in [fromDay]..[toDay]:
     * SHOP_PAYMENT + BORROWED_REPAYMENT + PAYABLE_SETTLEMENT.
     */
    fun paidOut(txs: List<FinanceTx>, fromDay: Long, toDay: Long): Long =
        txs.inRange(fromDay, toDay)
            .filter {
                it.type == TxType.SHOP_PAYMENT ||
                    it.type == TxType.BORROWED_REPAYMENT ||
                    it.type == TxType.PAYABLE_SETTLEMENT
            }
            .sumOf { it.amountPoisha }

    private fun List<FinanceTx>.inRange(fromDay: Long, toDay: Long): List<FinanceTx> =
        filter { it.epochDay in fromDay..toDay }

    // ------------------------------------------------------------------
    // Grand totals across everyone / every shop.
    // ------------------------------------------------------------------

    /**
     * Total receivable across all persons: lent + receivable outstanding.
     *
     * Choice (per spec): per-person balances are summed raw — a person who
     * over-repaid (negative balance) offsets what others owe — and only the
     * grand total is clamped at zero. Transactions with no personId are
     * grouped together as one bucket so no amount silently disappears.
     */
    fun totalReceivableAll(txs: List<FinanceTx>): Long {
        val perPerson = mutableMapOf<Long?, Long>()
        for (tx in txs) {
            val delta = when (tx.type) {
                TxType.LENT, TxType.RECEIVABLE_CREATE -> tx.amountPoisha
                TxType.LENT_RECOVERY, TxType.RECEIVABLE_SETTLEMENT -> -tx.amountPoisha
                else -> 0L
            }
            if (delta != 0L) {
                perPerson[tx.personId] = (perPerson[tx.personId] ?: 0L) + delta
            }
        }
        return maxOf(0L, perPerson.values.sum())
    }

    /**
     * Total payable across all persons: borrowed + payable outstanding.
     * Shop dues are not included here; see [totalShopDue].
     *
     * Same clamping choice as [totalReceivableAll]: raw per-person balances
     * are summed first, then the grand total is clamped at zero.
     * Transactions with no personId form one bucket.
     */
    fun totalPayableAll(txs: List<FinanceTx>): Long {
        val perPerson = mutableMapOf<Long?, Long>()
        for (tx in txs) {
            val delta = when (tx.type) {
                TxType.BORROWED, TxType.PAYABLE_CREATE -> tx.amountPoisha
                TxType.BORROWED_REPAYMENT, TxType.PAYABLE_SETTLEMENT -> -tx.amountPoisha
                else -> 0L
            }
            if (delta != 0L) {
                perPerson[tx.personId] = (perPerson[tx.personId] ?: 0L) + delta
            }
        }
        return maxOf(0L, perPerson.values.sum())
    }

    /**
     * Total due across all shops, counting positive dues only: a shop where
     * the user is in credit (negative due) does not offset dues owed to
     * other shops. Transactions with no shopId form one bucket.
     */
    fun totalShopDue(txs: List<FinanceTx>): Long {
        val perShop = mutableMapOf<Long?, Long>()
        for (tx in txs) {
            val delta = when (tx.type) {
                TxType.SHOP_PURCHASE -> tx.amountPoisha
                TxType.SHOP_PAYMENT -> -tx.amountPoisha
                else -> 0L
            }
            if (delta != 0L) {
                perShop[tx.shopId] = (perShop[tx.shopId] ?: 0L) + delta
            }
        }
        return perShop.values.filter { it > 0L }.sum()
    }

    // ------------------------------------------------------------------
    // Breakdowns and line-item maths.
    // ------------------------------------------------------------------

    /**
     * Expense totals grouped by category in [fromDay]..[toDay], counting
     * EXPENSE + SHOP_PURCHASE (same definition as [totalExpense]).
     * Transactions without a category are grouped under the null key.
     * Categories with no expense in the range are absent from the map.
     */
    fun expenseByCategory(
        txs: List<FinanceTx>,
        fromDay: Long,
        toDay: Long
    ): Map<Long?, Long> =
        txs.inRange(fromDay, toDay)
            .filter { it.type == TxType.EXPENSE || it.type == TxType.SHOP_PURCHASE }
            .groupBy { it.categoryId }
            .mapValues { (_, categoryTxs) -> categoryTxs.sumOf { it.amountPoisha } }

    /**
     * Total for a line item: [quantity] x [unitPricePoisha], rounded to the
     * nearest poisha with half-up rounding (0.5 poisha rounds up), computed
     * with [BigDecimal] so the result is deterministic for a given quantity.
     *
     * @throws IllegalArgumentException if [quantity] is NaN or infinite.
     */
    fun itemTotalPoisha(quantity: Double, unitPricePoisha: Long): Long {
        require(quantity.isFinite()) { "quantity must be finite, was $quantity" }
        return BigDecimal.valueOf(quantity)
            .multiply(BigDecimal.valueOf(unitPricePoisha))
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    // ------------------------------------------------------------------
    // Periods.
    // ------------------------------------------------------------------

    /**
     * Inclusive epoch-day range (fromDay to toDay) for [period] containing
     * [today]:
     * - TODAY: [today] only.
     * - WEEK: the 7-day week containing [today]. With [weekStartSaturday]
     *   true (default, Bangladeshi convention) the week runs Saturday to
     *   Friday; with false it runs Monday to Sunday.
     * - MONTH: first to last day of [today]'s month.
     * - YEAR: 1 January to 31 December of [today]'s year.
     */
    fun periodRange(
        period: Period,
        today: LocalDate,
        weekStartSaturday: Boolean = true
    ): Pair<Long, Long> {
        val range: Pair<LocalDate, LocalDate> = when (period) {
            Period.TODAY -> today to today
            Period.WEEK -> {
                val firstDay = if (weekStartSaturday) DayOfWeek.SATURDAY else DayOfWeek.MONDAY
                // DayOfWeek.value is Monday=1 .. Sunday=7.
                val daysSinceWeekStart =
                    (today.dayOfWeek.value - firstDay.value + 7) % 7
                val start = today.minusDays(daysSinceWeekStart.toLong())
                start to start.plusDays(6)
            }
            Period.MONTH -> {
                val start = today.withDayOfMonth(1)
                start to start.withDayOfMonth(today.lengthOfMonth())
            }
            Period.YEAR -> {
                val start = LocalDate.of(today.year, 1, 1)
                start to LocalDate.of(today.year, 12, 31)
            }
        }
        return range.first.toEpochDay() to range.second.toEpochDay()
    }
}
