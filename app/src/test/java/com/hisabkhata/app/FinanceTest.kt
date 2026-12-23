package com.hisabkhata.app

import com.hisabkhata.app.domain.Finance
import com.hisabkhata.app.domain.FinanceTx
import com.hisabkhata.app.domain.Period
import com.hisabkhata.app.domain.TxType
import com.hisabkhata.app.domain.banglaMonths
import com.hisabkhata.app.domain.formatBanglaDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinanceTest {

    /** Taka to poisha, to keep the scenarios readable. */
    private fun taka(amount: Long): Long = amount * 100

    private fun tx(
        type: TxType,
        takaAmount: Long,
        day: Long = 100L,
        shopId: Long? = null,
        personId: Long? = null,
        categoryId: Long? = null
    ): FinanceTx = FinanceTx(
        type = type,
        amountPoisha = taka(takaAmount),
        epochDay = day,
        shopId = shopId,
        personId = personId,
        categoryId = categoryId
    )

    // ------------------------------------------------------------------
    // Labels
    // ------------------------------------------------------------------

    @Test
    fun txType_banglaLabels() {
        assertEquals("আয়", TxType.INCOME.label)
        assertEquals("খরচ", TxType.EXPENSE.label)
        assertEquals("দোকানে কেনাকাটা", TxType.SHOP_PURCHASE.label)
        assertEquals("বাকি পরিশোধ", TxType.SHOP_PAYMENT.label)
        assertEquals("ধার দেওয়া", TxType.LENT.label)
        assertEquals("ধার ফেরত পাওয়া", TxType.LENT_RECOVERY.label)
        assertEquals("ধার নেওয়া", TxType.BORROWED.label)
        assertEquals("ধার ফেরত দেওয়া", TxType.BORROWED_REPAYMENT.label)
        assertEquals("পাওনা তৈরি", TxType.RECEIVABLE_CREATE.label)
        assertEquals("পাওনা আদায়", TxType.RECEIVABLE_SETTLEMENT.label)
        assertEquals("দেনা তৈরি", TxType.PAYABLE_CREATE.label)
        assertEquals("দেনা পরিশোধ", TxType.PAYABLE_SETTLEMENT.label)
        assertEquals(12, TxType.values().size)
    }

    @Test
    fun period_banglaLabels() {
        assertEquals("আজ", Period.TODAY.label)
        assertEquals("এই সপ্তাহ", Period.WEEK.label)
        assertEquals("এই মাস", Period.MONTH.label)
        assertEquals("এই বছর", Period.YEAR.label)
        // The nested name refers to the same enum.
        assertEquals(Period.TODAY, Finance.Period.TODAY)
    }

    // ------------------------------------------------------------------
    // Shop dues
    // ------------------------------------------------------------------

    @Test
    fun shopDue_specExample_openingPlusPurchaseMinusPayment() {
        // Opening due 1200 (recorded as a purchase) + purchase 1000
        // - payment 500 = due 1700 taka = 170000 poisha.
        val txs = listOf(
            tx(TxType.SHOP_PURCHASE, 1200, shopId = 1), // opening due
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 1),
            tx(TxType.SHOP_PAYMENT, 500, shopId = 1)
        )
        assertEquals(taka(1700), Finance.shopDue(txs, shopId = 1))
        assertEquals(170_000L, Finance.shopDue(txs, shopId = 1))
    }

    @Test
    fun shopDue_partialPaymentLeavesRemainder() {
        val txs = listOf(
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 1),
            tx(TxType.SHOP_PAYMENT, 300, shopId = 1),
            tx(TxType.SHOP_PAYMENT, 200, shopId = 1)
        )
        assertEquals(taka(500), Finance.shopDue(txs, shopId = 1))
    }

    @Test
    fun shopDue_excessPaymentIsNegativeCredit() {
        val txs = listOf(
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 1),
            tx(TxType.SHOP_PAYMENT, 1500, shopId = 1)
        )
        assertEquals(-taka(500), Finance.shopDue(txs, shopId = 1))
    }

    @Test
    fun shopDue_isPerShopAndIgnoresOtherTypes() {
        val txs = listOf(
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 1),
            tx(TxType.SHOP_PURCHASE, 2000, shopId = 2),
            tx(TxType.SHOP_PAYMENT, 2000, shopId = 2),
            tx(TxType.EXPENSE, 999, shopId = 1),
            tx(TxType.INCOME, 999, shopId = 1)
        )
        assertEquals(taka(1000), Finance.shopDue(txs, shopId = 1))
        assertEquals(0L, Finance.shopDue(txs, shopId = 2))
        assertEquals(0L, Finance.shopDue(txs, shopId = 99))
        assertEquals(0L, Finance.shopDue(emptyList(), shopId = 1))
    }

    @Test
    fun totalShopDue_countsPositiveDuesOnly() {
        val txs = listOf(
            // Shop 1 owes 1700.
            tx(TxType.SHOP_PURCHASE, 2200, shopId = 1),
            tx(TxType.SHOP_PAYMENT, 500, shopId = 1),
            // Shop 2 is 500 in credit; it must not offset shop 1.
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 2),
            tx(TxType.SHOP_PAYMENT, 1500, shopId = 2),
            // Shop 3 owes 300.
            tx(TxType.SHOP_PURCHASE, 300, shopId = 3)
        )
        assertEquals(taka(2000), Finance.totalShopDue(txs))
        assertEquals(0L, Finance.totalShopDue(emptyList()))
    }

    // ------------------------------------------------------------------
    // Person balances: lent / borrowed / receivable / payable are separate
    // ------------------------------------------------------------------

    @Test
    fun personBalances_lentAndBorrowedAreSeparate() {
        val txs = listOf(
            tx(TxType.LENT, 1000, personId = 7),
            tx(TxType.LENT_RECOVERY, 400, personId = 7),
            tx(TxType.BORROWED, 2000, personId = 7),
            tx(TxType.BORROWED_REPAYMENT, 500, personId = 7)
        )
        assertEquals(taka(600), Finance.lentOutstanding(txs, personId = 7))
        assertEquals(taka(1500), Finance.borrowedOutstanding(txs, personId = 7))
        // Lending/borrowing must not leak into receivable/payable.
        assertEquals(0L, Finance.receivableOutstanding(txs, personId = 7))
        assertEquals(0L, Finance.payableOutstanding(txs, personId = 7))
    }

    @Test
    fun personBalances_receivableAndPayableAreSeparate() {
        val txs = listOf(
            tx(TxType.RECEIVABLE_CREATE, 3000, personId = 7),
            tx(TxType.RECEIVABLE_SETTLEMENT, 1000, personId = 7),
            tx(TxType.PAYABLE_CREATE, 800, personId = 7),
            tx(TxType.PAYABLE_SETTLEMENT, 800, personId = 7)
        )
        assertEquals(taka(2000), Finance.receivableOutstanding(txs, personId = 7))
        assertEquals(0L, Finance.payableOutstanding(txs, personId = 7))
        assertEquals(0L, Finance.lentOutstanding(txs, personId = 7))
        assertEquals(0L, Finance.borrowedOutstanding(txs, personId = 7))
    }

    @Test
    fun personBalances_arePerPersonAndCanGoNegative() {
        val txs = listOf(
            tx(TxType.LENT, 1000, personId = 7),
            tx(TxType.LENT, 2000, personId = 8),
            tx(TxType.LENT_RECOVERY, 1200, personId = 7) // over-recovered
        )
        assertEquals(-taka(200), Finance.lentOutstanding(txs, personId = 7))
        assertEquals(taka(2000), Finance.lentOutstanding(txs, personId = 8))
        assertEquals(0L, Finance.lentOutstanding(txs, personId = 99))
    }

    @Test
    fun totalReceivableAll_sumsLentAndReceivableAcrossPersons() {
        val txs = listOf(
            tx(TxType.LENT, 1000, personId = 7),
            tx(TxType.LENT_RECOVERY, 400, personId = 7),
            tx(TxType.RECEIVABLE_CREATE, 500, personId = 8),
            tx(TxType.RECEIVABLE_SETTLEMENT, 100, personId = 8),
            // Borrowed/payable must not affect the receivable total.
            tx(TxType.BORROWED, 9999, personId = 7),
            tx(TxType.PAYABLE_CREATE, 9999, personId = 8)
        )
        assertEquals(taka(1000), Finance.totalReceivableAll(txs)) // 600 + 400
    }

    @Test
    fun totalReceivableAll_rawSumThenClampAtZero() {
        // Person 7 over-repaid by 200, person 8 owes 1000: raw sum is 800
        // (per-person clamping would give 1000).
        val txs = listOf(
            tx(TxType.LENT, 1000, personId = 7),
            tx(TxType.LENT_RECOVERY, 1200, personId = 7),
            tx(TxType.LENT, 1000, personId = 8)
        )
        assertEquals(taka(800), Finance.totalReceivableAll(txs))

        // A negative grand total is clamped to zero.
        val onlyOverpaid = listOf(
            tx(TxType.LENT, 1000, personId = 7),
            tx(TxType.LENT_RECOVERY, 1200, personId = 7)
        )
        assertEquals(0L, Finance.totalReceivableAll(onlyOverpaid))
        assertEquals(0L, Finance.totalReceivableAll(emptyList()))
    }

    @Test
    fun totalPayableAll_sumsBorrowedAndPayableExcludingShopDues() {
        val txs = listOf(
            tx(TxType.BORROWED, 2000, personId = 7),
            tx(TxType.BORROWED_REPAYMENT, 500, personId = 7),
            tx(TxType.PAYABLE_CREATE, 800, personId = 8),
            tx(TxType.PAYABLE_SETTLEMENT, 300, personId = 8),
            // Shop dues and receivables are not part of this total.
            tx(TxType.SHOP_PURCHASE, 9999, shopId = 1),
            tx(TxType.LENT, 9999, personId = 7)
        )
        assertEquals(taka(2000), Finance.totalPayableAll(txs)) // 1500 + 500
        assertEquals(taka(9999), Finance.totalShopDue(txs))

        val overpaid = listOf(
            tx(TxType.BORROWED, 1000, personId = 7),
            tx(TxType.BORROWED_REPAYMENT, 1500, personId = 7)
        )
        assertEquals(0L, Finance.totalPayableAll(overpaid))
        assertEquals(0L, Finance.totalPayableAll(emptyList()))
    }

    // ------------------------------------------------------------------
    // Income / expense: no double counting
    // ------------------------------------------------------------------

    @Test
    fun totalIncome_countsIncomeOnly() {
        val txs = listOf(
            tx(TxType.INCOME, 5000),
            tx(TxType.INCOME, 1000),
            // None of these are income:
            tx(TxType.LENT_RECOVERY, 400, personId = 7),
            tx(TxType.BORROWED, 2000, personId = 7),
            tx(TxType.RECEIVABLE_SETTLEMENT, 700, personId = 7),
            tx(TxType.RECEIVABLE_CREATE, 700, personId = 7)
        )
        assertEquals(taka(6000), Finance.totalIncome(txs, fromDay = 0, toDay = 200))
    }

    @Test
    fun totalExpense_countsExpenseAndShopPurchaseOnly() {
        val txs = listOf(
            tx(TxType.EXPENSE, 300),
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 1), // purchase is expense
            // Paying the due later must not count as expense again:
            tx(TxType.SHOP_PAYMENT, 1000, shopId = 1),
            tx(TxType.LENT, 500, personId = 7),
            tx(TxType.BORROWED_REPAYMENT, 500, personId = 7),
            tx(TxType.PAYABLE_CREATE, 500, personId = 7),
            tx(TxType.PAYABLE_SETTLEMENT, 500, personId = 7)
        )
        assertEquals(taka(1300), Finance.totalExpense(txs, fromDay = 0, toDay = 200))
    }

    @Test
    fun incomeExpense_respectInclusiveDateRange() {
        val txs = listOf(
            tx(TxType.INCOME, 100, day = 10),
            tx(TxType.INCOME, 200, day = 20),
            tx(TxType.INCOME, 400, day = 30),
            tx(TxType.EXPENSE, 50, day = 10),
            tx(TxType.EXPENSE, 60, day = 30)
        )
        assertEquals(taka(700), Finance.totalIncome(txs, fromDay = 10, toDay = 30))
        assertEquals(taka(200), Finance.totalIncome(txs, fromDay = 20, toDay = 20))
        assertEquals(taka(110), Finance.totalExpense(txs, fromDay = 10, toDay = 30))
        assertEquals(0L, Finance.totalIncome(txs, fromDay = 31, toDay = 40))
        assertEquals(0L, Finance.totalIncome(emptyList(), fromDay = 0, toDay = 40))
    }

    // ------------------------------------------------------------------
    // Cash flow, collected, paid out
    // ------------------------------------------------------------------

    @Test
    fun netCashFlow_countsCashMovementsOnly() {
        val txs = listOf(
            tx(TxType.INCOME, 5000),                       // +5000
            tx(TxType.EXPENSE, 300),                       // -300
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 1),    // no cash moves
            tx(TxType.SHOP_PAYMENT, 600, shopId = 1),      // -600
            tx(TxType.LENT, 1000, personId = 7),           // -1000
            tx(TxType.LENT_RECOVERY, 400, personId = 7),   // +400
            tx(TxType.BORROWED, 2000, personId = 8),       // +2000
            tx(TxType.BORROWED_REPAYMENT, 500, personId = 8), // -500
            tx(TxType.RECEIVABLE_CREATE, 700, personId = 7),  // no cash moves
            tx(TxType.RECEIVABLE_SETTLEMENT, 700, personId = 7), // +700
            tx(TxType.PAYABLE_CREATE, 900, personId = 8),     // no cash moves
            tx(TxType.PAYABLE_SETTLEMENT, 900, personId = 8)  // -900
        )
        // 5000 - 300 - 600 - 1000 + 400 + 2000 - 500 + 700 - 900 = 4800
        assertEquals(taka(4800), Finance.netCashFlow(txs, fromDay = 0, toDay = 200))
    }

    @Test
    fun netCashFlow_canBeNegativeAndRespectsRange() {
        val txs = listOf(
            tx(TxType.EXPENSE, 1000, day = 10),
            tx(TxType.INCOME, 5000, day = 20)
        )
        assertEquals(-taka(1000), Finance.netCashFlow(txs, fromDay = 10, toDay = 10))
        assertEquals(taka(4000), Finance.netCashFlow(txs, fromDay = 10, toDay = 20))
        assertEquals(0L, Finance.netCashFlow(emptyList(), fromDay = 0, toDay = 20))
    }

    @Test
    fun collectedAndPaidOut() {
        val txs = listOf(
            tx(TxType.LENT_RECOVERY, 400, personId = 7),
            tx(TxType.RECEIVABLE_SETTLEMENT, 700, personId = 7),
            tx(TxType.INCOME, 5000), // income is not "collected"
            tx(TxType.SHOP_PAYMENT, 600, shopId = 1),
            tx(TxType.BORROWED_REPAYMENT, 500, personId = 8),
            tx(TxType.PAYABLE_SETTLEMENT, 900, personId = 8),
            tx(TxType.EXPENSE, 300) // expense is not "paid out" here
        )
        assertEquals(taka(1100), Finance.collected(txs, fromDay = 0, toDay = 200))
        assertEquals(taka(2000), Finance.paidOut(txs, fromDay = 0, toDay = 200))
        assertEquals(0L, Finance.collected(txs, fromDay = 101, toDay = 200))
        assertEquals(0L, Finance.paidOut(emptyList(), fromDay = 0, toDay = 200))
    }

    // ------------------------------------------------------------------
    // Expense by category
    // ------------------------------------------------------------------

    @Test
    fun expenseByCategory_groupsExpenseAndShopPurchase() {
        val txs = listOf(
            tx(TxType.EXPENSE, 300, categoryId = 1),
            tx(TxType.EXPENSE, 200, categoryId = 1),
            tx(TxType.SHOP_PURCHASE, 1000, shopId = 1, categoryId = 2),
            tx(TxType.EXPENSE, 150), // no category -> null key
            // Not expenses, must be ignored:
            tx(TxType.SHOP_PAYMENT, 1000, shopId = 1, categoryId = 2),
            tx(TxType.INCOME, 5000, categoryId = 1),
            tx(TxType.LENT, 500, personId = 7, categoryId = 3)
        )
        val result = Finance.expenseByCategory(txs, fromDay = 0, toDay = 200)
        assertEquals(
            mapOf<Long?, Long>(1L to taka(500), 2L to taka(1000), null to taka(150)),
            result
        )
        // Category totals add up to totalExpense for the same range.
        assertEquals(
            Finance.totalExpense(txs, fromDay = 0, toDay = 200),
            result.values.sum()
        )
    }

    @Test
    fun expenseByCategory_respectsRangeAndEmpty() {
        val txs = listOf(
            tx(TxType.EXPENSE, 300, day = 10, categoryId = 1),
            tx(TxType.EXPENSE, 200, day = 20, categoryId = 1)
        )
        assertEquals(
            mapOf<Long?, Long>(1L to taka(200)),
            Finance.expenseByCategory(txs, fromDay = 20, toDay = 20)
        )
        assertTrue(Finance.expenseByCategory(emptyList(), fromDay = 0, toDay = 20).isEmpty())
    }

    // ------------------------------------------------------------------
    // Item totals / rounding
    // ------------------------------------------------------------------

    @Test
    fun itemTotalPoisha_exactAndFractionalQuantities() {
        assertEquals(300_000L, Finance.itemTotalPoisha(3.0, taka(1000)))
        assertEquals(0L, Finance.itemTotalPoisha(0.0, taka(1000)))
        // 2.5 kg at ৳60/kg = ৳150.
        assertEquals(taka(150), Finance.itemTotalPoisha(2.5, taka(60)))
        // 0.333 kg at ৳90/kg = ৳29.97.
        assertEquals(2997L, Finance.itemTotalPoisha(0.333, taka(90)))
    }

    @Test
    fun itemTotalPoisha_roundsHalfUp() {
        // 0.5 x 101 poisha = 50.5 -> 51 (half up, not banker's rounding).
        assertEquals(51L, Finance.itemTotalPoisha(0.5, 101))
        // 1.5 x 101 = 151.5 -> 152.
        assertEquals(152L, Finance.itemTotalPoisha(1.5, 101))
        // 0.5 x 99 = 49.5 -> 50.
        assertEquals(50L, Finance.itemTotalPoisha(0.5, 99))
        // Just below half rounds down: 0.49 x 100 = 49.
        assertEquals(49L, Finance.itemTotalPoisha(0.49, 100))
        // 2.675 x 100 poisha: BigDecimal.valueOf uses the decimal string,
        // so this is exactly 267.5 -> 268, with no binary float surprise.
        assertEquals(268L, Finance.itemTotalPoisha(2.675, 100))
    }

    // ------------------------------------------------------------------
    // Period ranges
    // ------------------------------------------------------------------

    private fun rangeOf(period: Period, today: LocalDate, saturdayStart: Boolean = true) =
        Finance.periodRange(period, today, saturdayStart)

    private fun assertRange(
        expectedFrom: LocalDate,
        expectedTo: LocalDate,
        actual: Pair<Long, Long>
    ) {
        assertEquals(expectedFrom.toEpochDay(), actual.first)
        assertEquals(expectedTo.toEpochDay(), actual.second)
    }

    @Test
    fun periodRange_today() {
        val today = LocalDate.of(2026, 12, 23)
        assertRange(today, today, rangeOf(Period.TODAY, today))
    }

    @Test
    fun periodRange_weekStartingSaturday() {
        // Wednesday 23 Dec 2026: week runs Saturday 19 Dec to Friday 25 Dec.
        assertRange(
            LocalDate.of(2026, 12, 19),
            LocalDate.of(2026, 12, 25),
            rangeOf(Period.WEEK, LocalDate.of(2026, 12, 23))
        )
        // Saturday itself starts a new week.
        assertRange(
            LocalDate.of(2026, 12, 19),
            LocalDate.of(2026, 12, 25),
            rangeOf(Period.WEEK, LocalDate.of(2026, 12, 19))
        )
        // Friday is the last day of the Saturday-start week.
        assertRange(
            LocalDate.of(2026, 12, 19),
            LocalDate.of(2026, 12, 25),
            rangeOf(Period.WEEK, LocalDate.of(2026, 12, 25))
        )
        // Sunday belongs to the week that started the day before.
        assertRange(
            LocalDate.of(2026, 12, 19),
            LocalDate.of(2026, 12, 25),
            rangeOf(Period.WEEK, LocalDate.of(2026, 12, 20))
        )
    }

    @Test
    fun periodRange_weekStartingMondayWhenSaturdayStartOff() {
        // Wednesday 23 Dec 2026: Monday-start week is 21 Dec to 27 Dec.
        assertRange(
            LocalDate.of(2026, 12, 21),
            LocalDate.of(2026, 12, 27),
            rangeOf(Period.WEEK, LocalDate.of(2026, 12, 23), saturdayStart = false)
        )
    }

    @Test
    fun periodRange_weekCrossingMonthAndYear() {
        // Thursday 1 Jan 2026: Saturday-start week began 27 Dec 2025.
        assertRange(
            LocalDate.of(2025, 12, 27),
            LocalDate.of(2026, 1, 2),
            rangeOf(Period.WEEK, LocalDate.of(2026, 1, 1))
        )
    }

    @Test
    fun periodRange_month() {
        assertRange(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 31),
            rangeOf(Period.MONTH, LocalDate.of(2026, 12, 23))
        )
        // Month-end day itself still maps to the whole month.
        assertRange(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 31),
            rangeOf(Period.MONTH, LocalDate.of(2026, 1, 31))
        )
        // 30-day month.
        assertRange(
            LocalDate.of(2026, 4, 1),
            LocalDate.of(2026, 4, 30),
            rangeOf(Period.MONTH, LocalDate.of(2026, 4, 15))
        )
    }

    @Test
    fun periodRange_monthLeapYearFebruary() {
        // February 2024 is a leap month with 29 days.
        assertRange(
            LocalDate.of(2024, 2, 1),
            LocalDate.of(2024, 2, 29),
            rangeOf(Period.MONTH, LocalDate.of(2024, 2, 15))
        )
        assertRange(
            LocalDate.of(2024, 2, 1),
            LocalDate.of(2024, 2, 29),
            rangeOf(Period.MONTH, LocalDate.of(2024, 2, 29))
        )
        // February 2026 is not a leap month.
        assertRange(
            LocalDate.of(2026, 2, 1),
            LocalDate.of(2026, 2, 28),
            rangeOf(Period.MONTH, LocalDate.of(2026, 2, 10))
        )
    }

    @Test
    fun periodRange_year() {
        assertRange(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 31),
            rangeOf(Period.YEAR, LocalDate.of(2026, 12, 23))
        )
        assertRange(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 12, 31),
            rangeOf(Period.YEAR, LocalDate.of(2024, 2, 29))
        )
    }

    @Test
    fun periodRange_isUsableWithTotals() {
        val today = LocalDate.of(2026, 12, 23)
        val (fromDay, toDay) = Finance.periodRange(Period.MONTH, today)
        val txs = listOf(
            tx(TxType.INCOME, 1000, day = LocalDate.of(2026, 12, 1).toEpochDay()),
            tx(TxType.INCOME, 2000, day = LocalDate.of(2026, 12, 31).toEpochDay()),
            tx(TxType.INCOME, 4000, day = LocalDate.of(2026, 11, 30).toEpochDay()),
            tx(TxType.INCOME, 8000, day = LocalDate.of(2027, 1, 1).toEpochDay())
        )
        assertEquals(taka(3000), Finance.totalIncome(txs, fromDay, toDay))
    }

    // ------------------------------------------------------------------
    // Bangla dates
    // ------------------------------------------------------------------

    @Test
    fun banglaMonths_hasTwelveMonths() {
        assertEquals(12, banglaMonths.size)
        assertEquals("জানুয়ারি", banglaMonths[0])
        assertEquals("ডিসেম্বর", banglaMonths[11])
        assertEquals(banglaMonths, Finance.banglaMonths)
    }

    @Test
    fun formatBanglaDate_banglaAndEnglishDigits() {
        assertEquals("২৩ ডিসেম্বর ২০২৬", formatBanglaDate(LocalDate.of(2026, 12, 23)))
        assertEquals(
            "23 ডিসেম্বর 2026",
            formatBanglaDate(LocalDate.of(2026, 12, 23), banglaDigits = false)
        )
        assertEquals("১ জানুয়ারি ২০২৬", formatBanglaDate(LocalDate.of(2026, 1, 1)))
        assertEquals("২৯ ফেব্রুয়ারি ২০২৪", formatBanglaDate(LocalDate.of(2024, 2, 29)))
        // The Finance-object delegate agrees with the top-level function.
        assertEquals(
            formatBanglaDate(LocalDate.of(2026, 12, 23)),
            Finance.formatBanglaDate(LocalDate.of(2026, 12, 23))
        )
    }
}
