package com.subha.app.domain

import com.subha.app.data.Keys
import com.subha.app.data.LIB_PREFIX
import com.subha.app.data.SCHEMA_VERSION
import com.subha.app.data.normalizeArabic
import com.subha.app.data.parseIntLenient
import com.subha.app.data.shiftDateKey
import org.json.JSONArray
import org.json.JSONObject

/** v1 → v2 storage migration (same rules as the PWA), so old PWA backups import correctly. */
object Migration {
    private val DATE_KEY = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    /** Returns the migrated key/value map, or null when [data] is already current. */
    fun migrate(data: Map<String, String>): Map<String, String>? {
        if ((parseIntLenient(data[Keys.schema]) ?: 1) >= SCHEMA_VERSION) return null
        val out = data.toMutableMap()
        fun int(key: String, fallback: Int) = parseIntLenient(out[key]) ?: fallback

        // v1 tracked the last *app open* date and bumped the streak on open.
        // v2 tracks per-day history and the last day the user actually counted.
        val oldDate = out["subha_last_date"]
        val oldToday = int("subha_today_count", 0)
        val oldStreak = int(Keys.streak, 0)
        val history = out[Keys.history]?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()
        if (oldDate != null && DATE_KEY.matches(oldDate)) {
            when {
                oldToday > 0 -> {
                    history.put(oldDate, history.optInt(oldDate, 0) + oldToday)
                    out[Keys.lastCountDate] = oldDate
                    out[Keys.streak] = maxOf(1, oldStreak).toString()
                }
                oldStreak > 1 -> {
                    out[Keys.lastCountDate] = shiftDateKey(oldDate, -1)
                    out[Keys.streak] = (oldStreak - 1).toString()
                }
                else -> out[Keys.streak] = "0"
            }
            out[Keys.bestStreak] = maxOf(oldStreak, int(Keys.bestStreak, 0)).toString()
        }
        out[Keys.history] = history.toString()
        out.remove("subha_last_date")
        out.remove("subha_today_count")

        // v1's library "start now" button silently added a `temp_…` group every time.
        val groups = out[Keys.customGroups]?.let { runCatching { JSONArray(it) }.getOrNull() } ?: JSONArray()
        var activeId = out[Keys.activeGroup]
        val kept = JSONArray()
        val singlePhrase = normalizeArabic("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ")
        for (i in 0 until groups.length()) {
            val g = groups.optJSONObject(i) ?: continue
            val id = g.optString("id")
            val items = g.optJSONArray("items")
            if (id.startsWith("temp_")) {
                val first = items?.optJSONObject(0)?.optString("id")
                if (id == activeId && !first.isNullOrEmpty()) activeId = LIB_PREFIX + first
                continue
            }
            // Old morning/evening copies pointed the single phrase at the two-phrase dhikr.
            if (items != null) for (j in 0 until items.length()) {
                val item = items.optJSONObject(j) ?: continue
                if (item.optString("id") == "subhanallah_wabihamdihi" &&
                    normalizeArabic(item.optString("text")) == singlePhrase
                ) item.put("id", "subhanallah_wabihamdih")
            }
            kept.put(g)
        }
        out[Keys.customGroups] = kept.toString()
        if (activeId != null) out[Keys.activeGroup] = activeId
        out[Keys.schema] = SCHEMA_VERSION.toString()
        return out
    }
}
