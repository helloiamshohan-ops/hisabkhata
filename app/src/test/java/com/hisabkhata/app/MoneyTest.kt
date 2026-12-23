package com.hisabkhata.app

import com.hisabkhata.app.domain.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    // ------------------------------------------------------------------
    // parseToPoisha: valid input
    // ------------------------------------------------------------------

    @Test
    fun parse_englishDigits() {
        assertEquals(170_000L, Money.parseToPoisha("1700"))
        assertEquals(100L, Money.parseToPoisha("1"))
        assertEquals(0L, Money.parseToPoisha("0"))
    }

    @Test
    fun parse_banglaDigits() {
        assertEquals(170_000L, Money.parseToPoisha("১৭০০"))
        assertEquals(123_456_700L, Money.parseToPoisha("১২৩৪৫৬৭"))
        assertEquals(0L, Money.parseToPoisha("০"))
    }

    @Test
    fun parse_mixedBanglaAndEnglishDigits() {
        assertEquals(123_400L, Money.parseToPoisha("১2৩4"))
    }

    @Test
    fun parse_decimalsArePoisha() {
        assertEquals(10_050L, Money.parseToPoisha("100.50"))
        assertEquals(10_050L, Money.parseToPoisha("১০০.৫০"))
        // One decimal digit means tens of poisha: 100.5 taka = 10050 poisha.
        assertEquals(10_050L, Money.parseToPoisha("100.5"))
        assertEquals(10_005L, Money.parseToPoisha("100.05"))
        assertEquals(50L, Money.parseToPoisha("0.50"))
        assertEquals(50L, Money.parseToPoisha(".50"))
        assertEquals(10_000L, Money.parseToPoisha("100."))
        assertEquals(10_000L, Money.parseToPoisha("100.00"))
    }

    @Test
    fun parse_takaSignCommasAndSpacesAreIgnored() {
        assertEquals(170_000L, Money.parseToPoisha("৳১,৭০০"))
        assertEquals(170_000L, Money.parseToPoisha("৳ 1,700"))
        assertEquals(10_000_000L, Money.parseToPoisha("1,00,000"))
        assertEquals(10_000_000L, Money.parseToPoisha("১,০০,০০০"))
        assertEquals(50_000L, Money.parseToPoisha("  500  "))
    }

    @Test
    fun parse_leadingZeros() {
        assertEquals(50_000L, Money.parseToPoisha("000500"))
        assertEquals(0L, Money.parseToPoisha("000.00"))
    }

    @Test
    fun parse_maximumAmountIsAccepted() {
        // 999,999,999,999 poisha = 9,999,999,999.99 taka.
        assertEquals(999_999_999_999L, Money.parseToPoisha("9999999999.99"))
        assertEquals(Money.MAX_POISHA, Money.parseToPoisha("৯৯৯৯৯৯৯৯৯৯.৯৯"))
    }

    // ------------------------------------------------------------------
    // parseToPoisha: invalid input
    // ------------------------------------------------------------------

    @Test
    fun parse_rejectsEmptyAndBlank() {
        assertNull(Money.parseToPoisha(""))
        assertNull(Money.parseToPoisha("   "))
        assertNull(Money.parseToPoisha("৳"))
        assertNull(Money.parseToPoisha(","))
        assertNull(Money.parseToPoisha("."))
    }

    @Test
    fun parse_rejectsNegative() {
        assertNull(Money.parseToPoisha("-500"))
        assertNull(Money.parseToPoisha("-৫০০"))
        assertNull(Money.parseToPoisha("৳-500"))
    }

    @Test
    fun parse_rejectsMoreThanTwoDecimalDigits() {
        assertNull(Money.parseToPoisha("100.505"))
        assertNull(Money.parseToPoisha("0.001"))
        assertNull(Money.parseToPoisha("১০০.৫০৫"))
    }

    @Test
    fun parse_rejectsNonNumeric() {
        assertNull(Money.parseToPoisha("abc"))
        assertNull(Money.parseToPoisha("500 taka"))
        assertNull(Money.parseToPoisha("৫০০টাকা"))
        assertNull(Money.parseToPoisha("1.2.3"))
        assertNull(Money.parseToPoisha("+500"))
        assertNull(Money.parseToPoisha("1e3"))
        assertNull(Money.parseToPoisha("৫০০/-"))
    }

    @Test
    fun parse_rejectsOverflow() {
        // One poisha above the maximum.
        assertNull(Money.parseToPoisha("10000000000.00"))
        assertNull(Money.parseToPoisha("99999999999"))
        assertNull(Money.parseToPoisha("999999999999999999999"))
    }

    // ------------------------------------------------------------------
    // formatPoisha
    // ------------------------------------------------------------------

    @Test
    fun format_basicAmounts() {
        assertEquals("৳০", Money.formatPoisha(0))
        assertEquals("৳১", Money.formatPoisha(100))
        assertEquals("৳৫০০", Money.formatPoisha(50_000))
        assertEquals("৳১,৭০০", Money.formatPoisha(170_000))
        assertEquals("৳১০,০০০", Money.formatPoisha(1_000_000))
    }

    @Test
    fun format_lakhGrouping() {
        // Bangladeshi/Indian grouping: last 3 digits, then groups of 2.
        assertEquals("৳১,০০,০০০", Money.formatPoisha(10_000_000)) // 1,00,000 taka
        assertEquals("৳১২,৩৪,৫৬৭", Money.formatPoisha(123_456_700))
        assertEquals("৳১,০০,০০,০০০", Money.formatPoisha(1_000_000_000)) // 1 crore taka
        assertEquals("৳৯৯,৯৯৯", Money.formatPoisha(9_999_900))
        assertEquals("৳১,০০০", Money.formatPoisha(100_000))
        assertEquals("৳৯৯৯", Money.formatPoisha(99_900))
    }

    @Test
    fun format_poishaDecimalsShownOnlyWhenNonZero() {
        assertEquals("৳১০০.৫০", Money.formatPoisha(10_050))
        assertEquals("৳১০০.০৫", Money.formatPoisha(10_005))
        assertEquals("৳০.৫০", Money.formatPoisha(50))
        assertEquals("৳০.০১", Money.formatPoisha(1))
        assertEquals("৳১০০", Money.formatPoisha(10_000))
    }

    @Test
    fun format_negative() {
        assertEquals("-৳৫০০", Money.formatPoisha(-50_000))
        assertEquals("-৳১,৭০০.৫০", Money.formatPoisha(-170_050))
        assertEquals("-৳০.৫০", Money.formatPoisha(-50))
    }

    @Test
    fun format_englishDigits() {
        assertEquals("৳1,700", Money.formatPoisha(170_000, banglaDigits = false))
        assertEquals("৳1,00,000", Money.formatPoisha(10_000_000, banglaDigits = false))
        assertEquals("৳100.50", Money.formatPoisha(10_050, banglaDigits = false))
        assertEquals("-৳500", Money.formatPoisha(-50_000, banglaDigits = false))
        assertEquals("৳0", Money.formatPoisha(0, banglaDigits = false))
    }

    @Test
    fun format_withoutSymbol() {
        assertEquals("১,৭০০", Money.formatPoisha(170_000, withSymbol = false))
        assertEquals("-৫০০", Money.formatPoisha(-50_000, withSymbol = false))
        assertEquals(
            "1,00,000",
            Money.formatPoisha(10_000_000, banglaDigits = false, withSymbol = false)
        )
    }

    @Test
    fun format_thenParseRoundTrips() {
        val values = listOf(0L, 1L, 50L, 10_050L, 170_000L, 10_000_000L, 999_999_999_999L)
        for (value in values) {
            assertEquals(value, Money.parseToPoisha(Money.formatPoisha(value)))
            assertEquals(
                value,
                Money.parseToPoisha(Money.formatPoisha(value, banglaDigits = false))
            )
        }
    }

    // ------------------------------------------------------------------
    // Digit conversion helpers
    // ------------------------------------------------------------------

    @Test
    fun digitConversion() {
        assertEquals("০১২৩৪৫৬৭৮৯", Money.toBanglaDigits("0123456789"))
        assertEquals("0123456789", Money.toEnglishDigits("০১২৩৪৫৬৭৮৯"))
        // Non-digit characters pass through unchanged.
        assertEquals("৳১,৭০০.৫০", Money.toBanglaDigits("৳1,700.50"))
        assertEquals("৳1,700.50", Money.toEnglishDigits("৳১,৭০০.৫০"))
        assertEquals("", Money.toBanglaDigits(""))
        assertEquals("abc", Money.toEnglishDigits("abc"))
    }
}
