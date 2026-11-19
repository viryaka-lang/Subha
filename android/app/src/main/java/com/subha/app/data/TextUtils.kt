package com.subha.app.data

import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.random.Random

private val HARAKAT = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
private val SPACES = Regex("\\s+")

/** Strip harakat/tatweel and unify letter variants so search ignores diacritics. */
fun normalizeArabic(str: String?): String = (str ?: "")
    .replace(HARAKAT, "")
    .replace(Regex("[أإآٱ]"), "ا")
    .replace('ى', 'ي')
    .replace('ة', 'ه')
    .replace('ؤ', 'و')
    .replace('ئ', 'ي')
    .replace(SPACES, " ")
    .lowercase()
    .trim()

fun firstGrapheme(str: String?): String {
    val s = str?.trim().orEmpty()
    if (s.isEmpty()) return ""
    val it = android.icu.text.BreakIterator.getCharacterInstance()
    it.setText(s)
    val end = it.next()
    return if (end == android.icu.text.BreakIterator.DONE) s else s.substring(0, end)
}

fun truncate(str: String, max: Int): String {
    val cps = str.codePoints().toArray()
    return if (cps.size > max) String(cps, 0, max) + "…" else str
}

fun uid(prefix: String): String =
    "${prefix}_${System.currentTimeMillis().toString(36)}${Random.nextInt(36 * 36 * 36 * 36).toString(36)}"

// ---------- Dates (local calendar day, YYYY-MM-DD) ----------
fun dateKey(date: LocalDate = LocalDate.now()): String = date.toString()

fun parseDateKey(key: String?): LocalDate? =
    if (key != null && Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(key)) runCatching { LocalDate.parse(key) }.getOrNull() else null

fun daysBetween(a: String, b: String): Long {
    val da = parseDateKey(a) ?: return Long.MAX_VALUE
    val db = parseDateKey(b) ?: return Long.MAX_VALUE
    return ChronoUnit.DAYS.between(da, db)
}

fun shiftDateKey(key: String, days: Long): String = (parseDateKey(key) ?: LocalDate.now()).plusDays(days).toString()

// ---------- Numbers ----------
private const val EASTERN_DIGITS = "٠١٢٣٤٥٦٧٨٩"

class NumberFmt(private val arabic: Boolean) {
    private val grouped = NumberFormat.getIntegerInstance(Locale.US)

    private fun digits(s: String) = if (!arabic) s else buildString {
        s.forEach { c ->
            when (c) {
                in '0'..'9' -> append(EASTERN_DIGITS[c - '0'])
                ',' -> append('٬')
                else -> append(c)
            }
        }
    }

    fun plain(n: Int) = digits(n.toString())
    fun grouped(n: Int) = digits(grouped.format(n))
}
