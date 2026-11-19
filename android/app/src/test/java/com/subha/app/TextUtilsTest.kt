package com.subha.app

import com.subha.app.data.NumberFmt
import com.subha.app.data.daysBetween
import com.subha.app.data.normalizeArabic
import com.subha.app.data.parseIntLenient
import com.subha.app.data.sanitizeTarget
import com.subha.app.data.truncate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextUtilsTest {
    @Test
    fun normalizeIgnoresDiacriticsAndLetterVariants() {
        assertEquals(normalizeArabic("استغفر الله"), normalizeArabic("أَسْتَغْفِرُ اللَّهَ"))
        assertEquals("الصلاه علي", normalizeArabic("الصلاة على"))
        assertEquals("a b", normalizeArabic("  A   b "))
    }

    @Test
    fun lenientIntParsingMatchesJsParseInt() {
        assertEquals(12, parseIntLenient("12abc"))
        assertEquals(-3, parseIntLenient(" -3"))
        assertNull(parseIntLenient("abc"))
        assertEquals(Int.MAX_VALUE, parseIntLenient("99999999999999"))
    }

    @Test
    fun targetsAreClamped() {
        assertEquals(33, sanitizeTarget("0"))
        assertEquals(33, sanitizeTarget(null))
        assertEquals(99999, sanitizeTarget(1_000_000))
        assertEquals(7, sanitizeTarget("7"))
    }

    @Test
    fun numbersFormatInBothNumeralSystems() {
        assertEquals("1,234", NumberFmt(false).grouped(1234))
        assertEquals("١٬٢٣٤", NumberFmt(true).grouped(1234))
        assertEquals("٣٣", NumberFmt(true).plain(33))
    }

    @Test
    fun dateMath() {
        assertEquals(1L, daysBetween("2026-02-28", "2026-03-01"))
        assertEquals(-2L, daysBetween("2026-03-03", "2026-03-01"))
        assertEquals(Long.MAX_VALUE, daysBetween("bad", "2026-03-01"))
    }

    @Test
    fun truncateCountsCodePoints() {
        assertEquals("ab…", truncate("abcdef", 2))
        assertEquals("abc", truncate("abc", 5))
    }
}
