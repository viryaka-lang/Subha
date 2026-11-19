package com.subha.app.domain

import com.subha.app.data.daysBetween
import com.subha.app.data.shiftDateKey

/** State before the first count of [date], so undoing all of that day's counts restores the streak. */
data class DayStart(val date: String, val streak: Int, val best: Int, val lastCountDate: String?)

data class Stats(
    val history: Map<String, Int> = emptyMap(),
    val total: Int = 0,
    val streak: Int = 0,
    val best: Int = 0,
    val lastCountDate: String? = null,
    val dayStart: DayStart? = null
)

object StatsLogic {
    /** Adds [delta] (+1 for a count, -1 for an undo) on [today] (YYYY-MM-DD). Pure. */
    fun record(s: Stats, delta: Int, today: String): Stats {
        var st = s
        if (delta > 0 && s.lastCountDate != today) {
            // Only "yesterday" continues the streak. A last date in the future (clock moved back)
            // or a gap of 2+ days starts a new one.
            val gap = s.lastCountDate?.let { daysBetween(it, today) }
            val streak = if (gap == 1L) s.streak + 1 else 1
            st = st.copy(
                streak = streak,
                best = maxOf(s.best, streak),
                lastCountDate = today,
                dayStart = DayStart(today, s.streak, s.best, s.lastCountDate)
            )
        }

        val next = maxOf(0, (st.history[today] ?: 0) + delta)
        st = st.copy(
            history = if (next > 0) st.history + (today to next) else st.history - today,
            total = maxOf(0, st.total + delta)
        )

        // Undid every count of today: today no longer counts towards the streak.
        val start = st.dayStart
        if (delta < 0 && next == 0 && st.lastCountDate == today && start?.date == today) {
            st = st.copy(streak = start.streak, best = start.best, lastCountDate = start.lastCountDate, dayStart = null)
        }
        return st
    }

    /** The streak is only "alive" if the last count was today or yesterday (never in the future). */
    fun displayStreak(s: Stats, today: String): Int {
        val last = s.lastCountDate ?: return 0
        return if (daysBetween(last, today) in 0..1) s.streak else 0
    }

    fun lastDays(s: Stats, today: String, n: Int = 7): List<Pair<String, Int>> =
        ((n - 1) downTo 0).map { i -> shiftDateKey(today, -i.toLong()).let { it to (s.history[it] ?: 0) } }
}
