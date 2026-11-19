package com.subha.app.data

import android.content.Context
import android.content.SharedPreferences

/** Storage keys. The PWA's keys are identical so backup files are interchangeable. */
object Keys {
    const val schema = "subha_schema"
    const val vibration = "subha_vibration"
    const val vibIntensity = "subha_vib_intensity"
    const val sound = "subha_sound"
    const val soundPreset = "subha_sound_preset"
    const val completionPreset = "subha_completion_preset"
    const val autoAdvance = "subha_auto_advance"
    const val keepAwake = "subha_keep_awake"
    const val theme = "subha_theme"
    const val numerals = "subha_numerals"
    const val freeTarget = "subha_free_target"
    const val customLibrary = "subha_custom_library"
    const val customGroups = "subha_custom_groups"
    const val activeGroup = "subha_active_group"
    const val activeIndex = "subha_active_dhikr_idx"
    const val currentCount = "subha_current_count"
    const val history = "subha_history"
    const val totalCount = "subha_total_count"
    const val streak = "subha_streak"
    const val bestStreak = "subha_best_streak"
    const val lastCountDate = "subha_last_count_date"

    // Android-only (the PWA ignores these on import)
    const val volumeKeys = "subha_volume_keys"
    const val readingMode = "subha_reading_mode"
    const val textScale = "subha_text_scale"
    const val groupProgress = "subha_group_progress"
    const val groupDone = "subha_group_done"
    const val dayStart = "subha_day_start"

    /** v1 keys, read only by the migration. */
    val LEGACY = listOf("subha_last_date", "subha_today_count")

    val BACKUP = listOf(
        schema, vibration, vibIntensity, sound, soundPreset, completionPreset, autoAdvance, keepAwake,
        theme, numerals, freeTarget, customLibrary, customGroups, activeGroup, activeIndex, currentCount,
        history, totalCount, streak, bestStreak, lastCountDate,
        volumeKeys, readingMode, textScale, groupProgress, groupDone, dayStart
    )
}

/** Everything is stored as strings, mirroring localStorage semantics. */
class Store(context: Context) {
    private val sp = context.getSharedPreferences("subha_store", Context.MODE_PRIVATE)

    fun get(key: String): String? = sp.getString(key, null)
    fun getInt(key: String, fallback: Int): Int = parseIntLenient(get(key)) ?: fallback
    fun getBool(key: String, fallback: Boolean): Boolean = when (get(key)?.trim()) {
        "true" -> true
        "false" -> false
        else -> fallback
    }

    /** Applies all writes in [block] as one asynchronous disk write. */
    fun edit(block: Batch.() -> Unit) {
        val editor = sp.edit()
        Batch(editor).block()
        editor.apply()
    }

    class Batch(private val editor: SharedPreferences.Editor) {
        fun put(key: String, value: Any?) {
            if (value == null) editor.remove(key) else editor.putString(key, value.toString())
        }
    }

    fun snapshot(keys: Collection<String>): Map<String, String> =
        keys.mapNotNull { key -> get(key)?.let { key to it } }.toMap()

    /** Removes [keys] and writes [data] synchronously (import / migration). */
    fun replaceAll(keys: Collection<String>, data: Map<String, String>) {
        val editor = sp.edit()
        keys.forEach { editor.remove(it) }
        data.forEach { (k, v) -> editor.putString(k, v) }
        editor.commit()
    }
}

/** Like JS parseInt: leading integer, ignoring trailing junk. */
fun parseIntLenient(s: String?): Int? {
    if (s == null) return null
    val m = Regex("^\\s*([-+]?\\d+)").find(s) ?: return null
    return m.groupValues[1].toBigIntegerOrNull()?.let {
        it.coerceIn(Int.MIN_VALUE.toBigInteger(), Int.MAX_VALUE.toBigInteger()).toInt()
    }
}

fun sanitizeTarget(value: Any?, fallback: Int = 33): Int {
    val n = when (value) {
        is Int -> value
        is Number -> value.toInt()
        else -> parseIntLenient(value?.toString())
    } ?: return fallback
    if (n < 1) return fallback
    return minOf(n, MAX_TARGET)
}
