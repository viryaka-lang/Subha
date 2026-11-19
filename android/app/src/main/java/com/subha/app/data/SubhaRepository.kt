package com.subha.app.data

import android.content.Context
import com.subha.app.domain.Backup
import com.subha.app.domain.Migration
import com.subha.app.domain.Stats

/** All persistence. Each public save is a single batched write. */
class SubhaRepository(context: Context) {
    private val store = Store(context)

    fun migrateIfNeeded() {
        val keys = Keys.BACKUP + Keys.LEGACY
        Migration.migrate(store.snapshot(keys))?.let { store.replaceAll(keys, it) }
    }

    // ---------- Settings ----------
    fun loadSettings() = Settings(
        vibrationEnabled = store.getBool(Keys.vibration, true),
        vibrationIntensity = VIB_INTENSITIES.keyOr(store.get(Keys.vibIntensity), "medium"),
        soundEnabled = store.getBool(Keys.sound, true),
        soundPreset = CLICK_SOUNDS.keyOr(store.get(Keys.soundPreset), "wood"),
        completionPreset = COMPLETION_SOUNDS.keyOr(store.get(Keys.completionPreset), "bell"),
        autoAdvance = store.getBool(Keys.autoAdvance, true),
        keepAwake = store.getBool(Keys.keepAwake, false),
        volumeKeys = store.getBool(Keys.volumeKeys, false),
        readingMode = store.getBool(Keys.readingMode, true),
        theme = AppTheme.of(store.get(Keys.theme)),
        numerals = NUMERALS.keyOr(store.get(Keys.numerals), "latn"),
        textScale = TEXT_SCALES.keyOr(store.get(Keys.textScale), "m"),
        freeModeTarget = store.getInt(Keys.freeTarget, 33).coerceIn(0, MAX_TARGET)
    )

    fun saveSettings(s: Settings) = store.edit {
        put(Keys.vibration, s.vibrationEnabled)
        put(Keys.vibIntensity, s.vibrationIntensity)
        put(Keys.sound, s.soundEnabled)
        put(Keys.soundPreset, s.soundPreset)
        put(Keys.completionPreset, s.completionPreset)
        put(Keys.autoAdvance, s.autoAdvance)
        put(Keys.keepAwake, s.keepAwake)
        put(Keys.volumeKeys, s.volumeKeys)
        put(Keys.readingMode, s.readingMode)
        put(Keys.theme, s.theme.key)
        put(Keys.numerals, s.numerals)
        put(Keys.textScale, s.textScale)
        put(Keys.freeTarget, s.freeModeTarget)
    }

    // ---------- Content ----------
    fun loadCustomLibrary() = Codec.parseCustomLibrary(store.get(Keys.customLibrary))
    fun saveCustomLibrary(items: List<Dhikr>) = store.edit { put(Keys.customLibrary, Codec.encodeCustomLibrary(items)) }

    fun loadCustomGroups() = Codec.parseCustomGroups(store.get(Keys.customGroups))
    fun saveCustomGroups(groups: List<DhikrGroup>) = store.edit { put(Keys.customGroups, Codec.encodeCustomGroups(groups)) }

    // ---------- Counter state ----------
    fun loadActive() = ActiveState(
        groupId = store.get(Keys.activeGroup) ?: DEFAULT_GROUP_ID,
        index = maxOf(0, store.getInt(Keys.activeIndex, 0)),
        count = maxOf(0, store.getInt(Keys.currentCount, 0))
    )

    fun loadStats() = Stats(
        history = Codec.parseHistory(store.get(Keys.history)),
        total = maxOf(0, store.getInt(Keys.totalCount, 0)),
        streak = maxOf(0, store.getInt(Keys.streak, 0)),
        best = maxOf(0, store.getInt(Keys.bestStreak, 0)),
        lastCountDate = store.get(Keys.lastCountDate),
        dayStart = Codec.parseDayStart(store.get(Keys.dayStart))
    )

    fun loadProgress() = Codec.parseProgress(store.get(Keys.groupProgress))
    fun loadDone() = Codec.parseDone(store.get(Keys.groupDone))

    /** Saves any combination of counter state in one write (one write per tap). */
    fun save(
        active: ActiveState? = null,
        stats: Stats? = null,
        progress: Map<String, GroupProgress>? = null,
        done: Map<String, String>? = null
    ) = store.edit {
        if (active != null) {
            put(Keys.activeGroup, active.groupId)
            put(Keys.activeIndex, active.index)
            put(Keys.currentCount, active.count)
        }
        if (stats != null) {
            put(Keys.history, Codec.encodeHistory(stats.history))
            put(Keys.totalCount, stats.total)
            put(Keys.streak, stats.streak)
            put(Keys.bestStreak, stats.best)
            put(Keys.lastCountDate, stats.lastCountDate)
            put(Keys.dayStart, Codec.encodeDayStart(stats.dayStart))
        }
        if (progress != null) put(Keys.groupProgress, Codec.encodeProgress(progress))
        if (done != null) put(Keys.groupDone, Codec.encodeDone(done))
    }

    // ---------- Backup ----------
    fun exportJson(exportedAt: String): String = Backup.build(store.snapshot(Keys.BACKUP), exportedAt)

    fun replaceWith(data: Map<String, String>) = store.replaceAll(Keys.BACKUP + Keys.LEGACY, data)
}
