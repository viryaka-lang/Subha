package com.subha.app.data

import androidx.annotation.StringRes
import com.subha.app.R

data class Dhikr(
    val id: String,
    val text: String,
    val title: String = "",
    val transliteration: String = "",
    val virtue: String = "",
    val category: String = "أذكار",
    val defaultTarget: Int = 33,
    val isCustom: Boolean = false
)

/** One step of a group. [text] is kept for custom groups so they survive library deletions. */
data class GroupItem(val id: String, val target: Int, val text: String = "")

data class DhikrGroup(
    val id: String,
    val title: String,
    val icon: String,
    val items: List<GroupItem>,
    val description: String = "",
    val isPreset: Boolean = false,
    val isFreeMode: Boolean = false,
    val isLibrarySingle: Boolean = false
)

/** A group item merged with its library entry, ready for display. */
data class ResolvedItem(
    val id: String,
    val text: String,
    val title: String,
    val category: String,
    val virtue: String,
    val target: Int
)

/** Where the counter currently is. */
data class ActiveState(val groupId: String = DEFAULT_GROUP_ID, val index: Int = 0, val count: Int = 0)

/** Saved position in a group the user switched away from (only resumed on the same day). */
data class GroupProgress(val index: Int, val count: Int, val date: String)

data class Settings(
    val vibrationEnabled: Boolean = true,
    val vibrationIntensity: String = "medium",
    val soundEnabled: Boolean = true,
    val soundPreset: String = "wood",
    val completionPreset: String = "bell",
    val autoAdvance: Boolean = true,
    val keepAwake: Boolean = false,
    val volumeKeys: Boolean = false,
    val readingMode: Boolean = true,
    val theme: AppTheme = AppTheme.Emerald,
    val numerals: String = "latn",
    val textScale: String = "m",
    val freeModeTarget: Int = 33
)

const val FREE_MODE_ID = "preset_free_mode"
const val LIB_PREFIX = "lib:"
const val DEFAULT_GROUP_ID = "preset_post_prayer"
const val MAX_TARGET = 99999
const val HISTORY_DAYS_KEPT = 400
const val SCHEMA_VERSION = 2
const val DEFAULT_VIRTUE = "لا يزال لسانك رطباً من ذكر الله."

/** Items this long with a target of 1–3 are shown as text to read with a "done" button. */
const val READING_MODE_MIN_CHARS = 80
const val READING_MODE_MAX_TARGET = 3

val FREE_MODE_ITEM = Dhikr(
    id = "free_dhikr",
    text = "اذكر الله بما شئت",
    category = "سبحة حرة",
    virtue = "اذكر الله بما يفتح به عليك من التسابيح والأدعية."
)

enum class AppTheme(val key: String, @StringRes val label: Int) {
    System("system", R.string.theme_system),
    Emerald("emerald", R.string.theme_emerald),
    Midnight("midnight", R.string.theme_midnight),
    Sapphire("sapphire", R.string.theme_sapphire),
    Amber("amber", R.string.theme_amber),
    Light("light", R.string.theme_light);

    /** "System" follows the phone: light → Light, dark → Emerald. */
    fun resolve(systemDark: Boolean): AppTheme = if (this == System) (if (systemDark) Emerald else Light) else this

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: Emerald
    }
}

data class Choice(val key: String, @StringRes val label: Int)

val VIB_INTENSITIES = listOf(
    Choice("light", R.string.vib_light), Choice("medium", R.string.vib_medium),
    Choice("strong", R.string.vib_strong), Choice("double", R.string.vib_double)
)
val CLICK_SOUNDS = listOf(
    Choice("wood", R.string.click_wood), Choice("crystal", R.string.click_crystal),
    Choice("metal", R.string.click_metal), Choice("beep", R.string.click_beep)
)
val COMPLETION_SOUNDS = listOf(
    Choice("bell", R.string.done_bell), Choice("fanfare", R.string.done_fanfare),
    Choice("harp", R.string.done_harp), Choice("bowl", R.string.done_bowl),
    Choice("knock", R.string.done_knock), Choice("silent", R.string.done_silent)
)
val NUMERALS = listOf(Choice("latn", R.string.numerals_latn), Choice("arab", R.string.numerals_arab))
val TEXT_SCALES = listOf(
    Choice("s", R.string.text_small), Choice("m", R.string.text_medium),
    Choice("l", R.string.text_large), Choice("xl", R.string.text_xlarge)
)
val FREE_TARGETS = listOf(33, 100, 500, 1000, 0)

fun textScaleFactor(key: String): Float = when (key) {
    "s" -> 0.85f
    "l" -> 1.2f
    "xl" -> 1.4f
    else -> 1f
}

fun List<Choice>.keyOr(value: String?, fallback: String): String =
    if (value != null && any { it.key == value }) value else fallback
