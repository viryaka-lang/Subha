package com.subha.app

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import androidx.annotation.StringRes
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.subha.app.data.ActiveState
import com.subha.app.data.AppTheme
import com.subha.app.data.AthkarData
import com.subha.app.data.DEFAULT_GROUP_ID
import com.subha.app.data.DEFAULT_VIRTUE
import com.subha.app.data.Dhikr
import com.subha.app.data.DhikrGroup
import com.subha.app.data.FREE_MODE_ID
import com.subha.app.data.FREE_MODE_ITEM
import com.subha.app.data.GroupItem
import com.subha.app.data.GroupProgress
import com.subha.app.data.LIB_PREFIX
import com.subha.app.data.NumberFmt
import com.subha.app.data.READING_MODE_MAX_TARGET
import com.subha.app.data.READING_MODE_MIN_CHARS
import com.subha.app.data.ResolvedItem
import com.subha.app.data.Settings
import com.subha.app.data.SubhaRepository
import com.subha.app.data.dateKey
import com.subha.app.data.firstGrapheme
import com.subha.app.data.normalizeArabic
import com.subha.app.data.sanitizeTarget
import com.subha.app.data.truncate
import com.subha.app.data.uid
import com.subha.app.domain.Backup
import com.subha.app.domain.Stats
import com.subha.app.domain.StatsLogic
import com.subha.app.feedback.Feedback
import com.subha.app.voice.VoiceCounter
import com.subha.app.voice.VoiceStop
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant

enum class Tab { Counter, Groups, Library, Stats }

data class Celebration(
    val title: String,
    val sub: String,
    val primaryLabel: String,
    val action: () -> Unit,
    /** The next repeat heard by voice carries on by itself, so nobody has to reach for the phone. */
    val voiceGoesOn: Boolean = false,
    val openedAt: Long = SystemClock.uptimeMillis()
)

data class ConfirmRequest(
    val message: String,
    val confirmLabel: String,
    val danger: Boolean = false,
    val onConfirm: () -> Unit
)

data class ToastMsg(val text: String, val durationMs: Long, val id: Long = SystemClock.uptimeMillis())

private const val AUTO_ADVANCE_DELAY_MS = 600L
const val MODAL_CLICK_GUARD_MS = 450L

/**
 * Screen state and user actions. Persistence lives in [SubhaRepository];
 * stats/streak rules live in [StatsLogic] (pure, unit-tested).
 */
class SubhaViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SubhaRepository(app)
    val feedback = Feedback(app)
    val voice = VoiceCounter(app, ::onVoiceCount, ::onVoiceLearnt, ::onVoiceStopped)

    // ---------- Persistent state ----------
    var settings by mutableStateOf(Settings()); private set
    var userCustomAthkar by mutableStateOf<List<Dhikr>>(emptyList()); private set
    var customGroups by mutableStateOf<List<DhikrGroup>>(emptyList()); private set
    var active by mutableStateOf(ActiveState()); private set
    var stats by mutableStateOf(Stats()); private set
    private var progress by mutableStateOf<Map<String, GroupProgress>>(emptyMap())
    private var groupDone by mutableStateOf<Map<String, String>>(emptyMap())

    // ---------- Transient UI state ----------
    var tab by mutableStateOf(Tab.Counter); private set
    var celebration by mutableStateOf<Celebration?>(null); private set
    var confirm by mutableStateOf<ConfirmRequest?>(null); private set
    var toast by mutableStateOf<ToastMsg?>(null); private set
    var isAdvancing by mutableStateOf(false); private set
    var focusMode by mutableStateOf(false); private set
    var voiceIntro by mutableStateOf(false); private set

    /** Bumped when the ring should pulse (target reached). */
    var completionPulse by mutableIntStateOf(0); private set

    /** Bumped on resume so "today" rolls over after midnight. */
    private var dayTick by mutableIntStateOf(0)

    private var advanceJob: Job? = null

    // ---------- Derived (cached until their inputs change) ----------
    val fmt: NumberFmt by derivedStateOf { NumberFmt(settings.numerals == "arab") }

    val activeGroup: DhikrGroup by derivedStateOf {
        getGroup(active.groupId)?.takeIf { it.items.isNotEmpty() } ?: getGroup(DEFAULT_GROUP_ID)!!
    }

    val safeIndex: Int by derivedStateOf { active.index.coerceIn(0, activeGroup.items.size - 1) }

    val activeItem: ResolvedItem by derivedStateOf {
        if (activeGroup.isFreeMode) {
            ResolvedItem(
                FREE_MODE_ITEM.id, FREE_MODE_ITEM.text, "", FREE_MODE_ITEM.category,
                FREE_MODE_ITEM.virtue, settings.freeModeTarget
            )
        } else {
            resolveItem(activeGroup.items[safeIndex])
        }
    }

    val currentTarget: Int by derivedStateOf {
        if (activeGroup.isFreeMode) settings.freeModeTarget else activeItem.target
    }

    /** Long items read 1–3 times are shown as text with a "done" button instead of the ring. */
    val isReadingItem: Boolean by derivedStateOf {
        settings.readingMode && !activeGroup.isFreeMode &&
            activeItem.target in 1..READING_MODE_MAX_TARGET && activeItem.text.length >= READING_MODE_MIN_CHARS
    }

    val fullLibrary: List<Dhikr> by derivedStateOf { AthkarData.LIBRARY + userCustomAthkar }

    val categories: List<String> by derivedStateOf { fullLibrary.map { it.category }.distinct() }

    val today: String
        get() {
            dayTick // read so composables re-read the date on resume
            return dateKey()
        }

    val todayCount: Int get() = stats.history[today] ?: 0
    val displayStreak: Int get() = StatsLogic.displayStreak(stats, today)

    fun isDoneToday(groupId: String) = groupDone[groupId] == today

    /** Saved progress for a group that isn't the active one, if it's from today. */
    fun pausedProgress(groupId: String): GroupProgress? =
        progress[groupId]?.takeIf { it.date == today && groupId != active.groupId }

    private fun str(@StringRes id: Int, vararg args: Any): String = getApplication<Application>().getString(id, *args)

    init {
        load()
    }

    // =====================================================================
    // LOAD
    // =====================================================================
    private fun load() {
        repo.migrateIfNeeded()
        settings = repo.loadSettings()
        userCustomAthkar = repo.loadCustomLibrary()
        customGroups = repo.loadCustomGroups()
        active = repo.loadActive()
        stats = repo.loadStats()
        progress = repo.loadProgress()
        groupDone = repo.loadDone()
        ensureActiveValid()
        feedback.prewarm(settings.soundPreset, settings.completionPreset)
    }

    private fun ensureActiveValid() {
        val group = getGroup(active.groupId)
        if (group == null || group.items.isEmpty()) {
            active = ActiveState()
            repo.save(active = active)
        } else if (active.index > group.items.size - 1) {
            active = active.copy(index = group.items.size - 1)
            repo.save(active = active)
        }
    }

    // =====================================================================
    // LIBRARY & GROUP RESOLUTION
    // =====================================================================
    fun findLibraryItem(id: String): Dhikr? =
        AthkarData.LIBRARY.firstOrNull { it.id == id } ?: userCustomAthkar.firstOrNull { it.id == id }

    fun resolveItem(item: GroupItem): ResolvedItem {
        val lib = findLibraryItem(item.id)
        return ResolvedItem(
            id = item.id,
            text = lib?.text?.ifEmpty { null } ?: item.text,
            title = lib?.title.orEmpty(),
            category = lib?.category?.ifEmpty { null } ?: "أذكار",
            virtue = lib?.virtue?.ifEmpty { null } ?: DEFAULT_VIRTUE,
            target = sanitizeTarget(item.target, lib?.defaultTarget ?: 33)
        )
    }

    fun getGroup(id: String?): DhikrGroup? {
        if (id == null) return null
        if (id == FREE_MODE_ID) {
            return DhikrGroup(
                id = FREE_MODE_ID, title = str(R.string.free_mode), icon = "⚡️", isFreeMode = true,
                items = listOf(GroupItem(FREE_MODE_ITEM.id, settings.freeModeTarget, FREE_MODE_ITEM.text))
            )
        }
        if (id.startsWith(LIB_PREFIX)) {
            val lib = findLibraryItem(id.removePrefix(LIB_PREFIX)) ?: return null
            return DhikrGroup(
                id = id,
                title = lib.title.ifEmpty { lib.category.ifEmpty { str(R.string.library_single_title) } },
                icon = "📿",
                isLibrarySingle = true,
                items = listOf(GroupItem(lib.id, lib.defaultTarget, lib.text))
            )
        }
        return AthkarData.PRESET_GROUPS.firstOrNull { it.id == id } ?: customGroups.firstOrNull { it.id == id }
    }

    // =====================================================================
    // FEEDBACK & MESSAGES
    // =====================================================================
    private fun haptic(pattern: LongArray? = null) {
        if (!settings.vibrationEnabled) return
        if (pattern != null) feedback.vibrate(pattern) else feedback.vibrateIntensity(settings.vibrationIntensity)
    }

    private fun clickSound() {
        if (settings.soundEnabled) feedback.playClick(settings.soundPreset)
    }

    private fun completionSound() {
        if (settings.soundEnabled) feedback.playCompletion(settings.completionPreset)
    }

    fun showToast(text: String, durationMs: Long = 2600) {
        toast = ToastMsg(text, durationMs)
    }

    private fun toast(@StringRes id: Int, vararg args: Any, durationMs: Long = 2600) = showToast(str(id, *args), durationMs)

    fun clearToast(id: Long) {
        if (toast?.id == id) toast = null
    }

    fun dismissConfirm() {
        confirm = null
    }

    // =====================================================================
    // COUNTER
    // =====================================================================
    private fun cancelPendingAdvance() {
        advanceJob?.cancel()
        advanceJob = null
        isAdvancing = false
    }

    /**
     * Returns true if the tap counted (for the ripple). Counts by voice make no click and no vibration,
     * because the microphone would hear them.
     */
    fun increment(byVoice: Boolean = false): Boolean {
        // Ignore taps while a dialog is up or while auto-advancing, so fast tapping can't overshoot.
        if (celebration != null || confirm != null || isAdvancing) return false
        if (isReadingItem && active.count >= currentTarget) return false

        active = active.copy(count = active.count + 1)
        stats = StatsLogic.record(stats, 1, dateKey())
        repo.save(active = active, stats = stats)
        if (!byVoice) {
            haptic()
            clickSound()
        }

        val target = currentTarget
        if (target > 0 && active.count == target) handleTargetReached()
        return true
    }

    fun undo() {
        if (active.count <= 0 || isAdvancing) return
        active = active.copy(count = active.count - 1)
        stats = StatsLogic.record(stats, -1, dateKey())
        repo.save(active = active, stats = stats)
        haptic(longArrayOf(15))
    }

    fun goToDhikr(index: Int) {
        cancelPendingAdvance()
        active = active.copy(index = index.coerceIn(0, activeGroup.items.size - 1), count = 0)
        repo.save(active = active)
    }

    /**
     * Switches groups, keeping the place in the group being left so it can be resumed
     * later the same day.
     */
    fun selectGroup(groupId: String) {
        cancelPendingAdvance()
        if (groupId != active.groupId) {
            val day = dateKey()
            val next = progress.filterValues { it.date == day }.toMutableMap()
            val leaving = active
            if (leaving.count > 0 || leaving.index > 0) {
                next[leaving.groupId] = GroupProgress(leaving.index, leaving.count, day)
            } else {
                next.remove(leaving.groupId)
            }
            val resume = next.remove(groupId)
            active = ActiveState(groupId, resume?.index ?: 0, resume?.count ?: 0)
            progress = next
            ensureActiveValid()
            repo.save(active = active, progress = progress)
        }
        focusMode = false
        switchTab(Tab.Counter)
    }

    fun handleLaunchUri(uri: Uri?) {
        if (uri == null || uri.scheme != "subha") return
        val groupId = when (uri.host) {
            "free" -> FREE_MODE_ID
            "group" -> uri.lastPathSegment
            else -> null
        }
        if (groupId != null && getGroup(groupId) != null) selectGroup(groupId)
    }

    private fun handleTargetReached() {
        val group = activeGroup
        haptic(longArrayOf(100, 80, 200))
        completionPulse++

        val isLast = !group.isFreeMode && safeIndex >= group.items.size - 1
        // The vibration is enough while listening goes on: a chime would drown out the next repeat.
        if (!voice.isOn || isLast || !settings.vibrationEnabled) completionSound()
        if (isLast) voice.stop()

        if (group.isFreeMode) {
            showCelebration(CelebrationKind.Free, group)
            return
        }
        if (isLast) {
            groupDone = groupDone + (group.id to dateKey())
            progress = progress - group.id
            repo.save(progress = progress, done = groupDone)
        }
        if (settings.autoAdvance && !isLast) {
            isAdvancing = true
            advanceJob = viewModelScope.launch {
                delay(AUTO_ADVANCE_DELAY_MS)
                advanceJob = null
                isAdvancing = false
                goToDhikr(safeIndex + 1)
            }
        } else {
            showCelebration(if (isLast) CelebrationKind.GroupDone else CelebrationKind.ItemDone, group)
        }
    }

    private enum class CelebrationKind { Free, GroupDone, ItemDone }

    private fun showCelebration(kind: CelebrationKind, group: DhikrGroup) {
        val item = activeItem
        val f = fmt
        val itemName = truncate(item.title.ifEmpty { item.text }, 40)
        celebration = when (kind) {
            CelebrationKind.Free -> Celebration(
                title = str(R.string.celebrate_free_title, f.plain(settings.freeModeTarget)),
                sub = str(R.string.celebrate_free_sub),
                primaryLabel = str(R.string.celebrate_new_round),
                action = { goToDhikr(0) },
                voiceGoesOn = true
            )
            CelebrationKind.GroupDone -> Celebration(
                title = if (group.items.size > 1) str(R.string.celebrate_group_title, group.title)
                else str(R.string.celebrate_item_title, itemName),
                sub = str(R.string.celebrate_group_sub),
                primaryLabel = str(R.string.celebrate_restart),
                action = { goToDhikr(0) }
            )
            CelebrationKind.ItemDone -> Celebration(
                title = str(R.string.celebrate_item_title, itemName),
                sub = str(R.string.celebrate_item_sub),
                primaryLabel = str(R.string.celebrate_next),
                action = { goToDhikr(safeIndex + 1) }
            )
        }
    }

    fun celebrationPrimary() {
        val c = celebration ?: return
        if (SystemClock.uptimeMillis() - c.openedAt < MODAL_CLICK_GUARD_MS) return
        celebration = null
        c.action()
    }

    fun dismissCelebration() {
        val c = celebration ?: return
        if (SystemClock.uptimeMillis() - c.openedAt < MODAL_CLICK_GUARD_MS) return
        celebration = null
    }

    fun setFreeTarget(value: Int) {
        if (value == settings.freeModeTarget) return
        updateSettings { copy(freeModeTarget = value) }
        // Keep the running count unless it's already past the new target.
        if (value > 0 && active.count >= value) {
            active = active.copy(count = 0)
            repo.save(active = active)
        }
    }

    fun requestResetCounter() {
        if (active.count == 0) return
        confirm = ConfirmRequest(str(R.string.confirm_reset_counter), str(R.string.reset), danger = true) {
            cancelPendingAdvance()
            active = active.copy(count = 0)
            repo.save(active = active)
        }
    }

    fun setFocus(on: Boolean) {
        focusMode = on
    }

    // =====================================================================
    // COUNTING BY VOICE
    // =====================================================================
    /** Long passages have their own "done" button, so there is nothing to count by voice. */
    val canUseVoice: Boolean get() = !isReadingItem

    /** The voice button: stops listening, starts it, or explains the learning step first. */
    fun toggleVoice(askPermission: () -> Unit) {
        when {
            voice.isOn -> voice.stop()
            !canUseVoice -> Unit
            !voice.knows(activeItem.id) -> voiceIntro = true
            !voice.hasPermission -> askPermission()
            else -> voice.listen(activeItem.id)
        }
    }

    /** Starts listening, or learning if this dhikr is new. The permission is there. */
    fun startVoice() {
        voiceIntro = false
        if (canUseVoice && !voice.listen(activeItem.id)) voice.teach(activeItem.id)
    }

    fun teachVoiceAgain() {
        if (canUseVoice) voice.teach(activeItem.id)
    }

    fun closeVoiceIntro() {
        voiceIntro = false
    }

    /** [canAskAgain]: false once Android no longer shows its own question. */
    fun onVoicePermissionDenied(canAskAgain: Boolean) {
        voiceIntro = false
        if (canAskAgain) {
            toast(R.string.toast_voice_needs_mic, durationMs = 3200)
            return
        }
        confirm = ConfirmRequest(str(R.string.confirm_voice_permission), str(R.string.open_phone_settings)) {
            val app = getApplication<Application>()
            val intent = Intent(ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null))
            runCatching { app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    private fun onVoiceCount(itemId: String) {
        // Heard for a dhikr the user has just left.
        if (itemId != activeItem.id) return
        celebration?.takeIf { it.voiceGoesOn }?.let {
            celebration = null
            it.action()
        }
        increment(byVoice = true)
    }

    private fun onVoiceLearnt(sure: Boolean) =
        toast(if (sure) R.string.toast_voice_learnt else R.string.toast_voice_learnt_unsure, durationMs = 4000)

    private fun onVoiceStopped(why: VoiceStop) = toast(
        when (why) {
            VoiceStop.Idle -> R.string.toast_voice_idle
            VoiceStop.MicBusy -> R.string.toast_voice_mic_busy
            VoiceStop.MicError -> R.string.toast_voice_mic_error
        },
        durationMs = 4000
    )

    /** The dhikr on screen changed: go on listening for the new one if its sound is known. */
    fun onItemShown() {
        if (!voice.isOn) return
        if (canUseVoice && voice.listen(activeItem.id)) return
        voice.stop()
        if (canUseVoice) toast(R.string.toast_voice_next_unknown, durationMs = 4000)
    }

    fun adjustVoice(looser: Boolean) {
        val more = voice.adjust(if (looser) VoiceCounter.ADJUST_STEP else -VoiceCounter.ADJUST_STEP)
        toast(
            when {
                !more -> R.string.toast_voice_adjust_limit
                looser -> R.string.toast_voice_looser
                else -> R.string.toast_voice_stricter
            }
        )
    }

    fun requestForgetVoice() {
        confirm = ConfirmRequest(str(R.string.confirm_forget_voice), str(R.string.clear), danger = true) {
            voice.forgetAll()
            toast(R.string.toast_voice_forgotten)
        }
    }

    // =====================================================================
    // TABS & LIFECYCLE
    // =====================================================================
    fun switchTab(t: Tab) {
        tab = t
    }

    fun onResume() {
        dayTick++
    }

    fun onLeave() {
        voice.stop()
    }

    // =====================================================================
    // GROUPS
    // =====================================================================
    fun requestDeleteGroup(group: DhikrGroup) {
        confirm = ConfirmRequest(str(R.string.confirm_delete_group, group.title), str(R.string.delete), danger = true) {
            customGroups = customGroups.filter { it.id != group.id }
            repo.saveCustomGroups(customGroups)
            progress = progress - group.id
            groupDone = groupDone - group.id
            if (active.groupId == group.id) {
                cancelPendingAdvance()
                active = ActiveState()
            }
            repo.save(active = active, progress = progress, done = groupDone)
            toast(R.string.toast_group_deleted)
        }
    }

    /** Validates and saves the editor. Returns true when the editor can close. */
    fun saveGroup(editingId: String?, titleRaw: String, iconRaw: String, items: List<GroupItem>): Boolean {
        val title = titleRaw.trim()
        if (title.isEmpty()) {
            toast(R.string.toast_group_name_required)
            return false
        }
        if (items.isEmpty()) {
            toast(R.string.toast_group_items_required)
            return false
        }
        val icon = firstGrapheme(iconRaw).ifEmpty { "📿" }
        val clean = items.map { GroupItem(it.id, sanitizeTarget(it.target), it.text) }
        val existing = editingId?.let { id -> customGroups.firstOrNull { it.id == id } }

        if (existing != null) {
            customGroups = customGroups.map { if (it.id == existing.id) it.copy(title = title, icon = icon, items = clean) else it }
            progress = progress - existing.id
            if (existing.id == active.groupId) {
                cancelPendingAdvance()
                active = active.copy(index = minOf(active.index, clean.size - 1), count = 0)
            }
            repo.save(active = active, progress = progress)
        } else {
            customGroups = customGroups + DhikrGroup(id = uid("custom"), title = title, icon = icon, items = clean)
        }
        repo.saveCustomGroups(customGroups)
        toast(if (existing != null) R.string.toast_group_saved else R.string.toast_group_created)
        return true
    }

    // =====================================================================
    // LIBRARY
    // =====================================================================
    private val searchCache = HashMap<String, String>()

    fun searchableText(item: Dhikr): String = searchCache.getOrPut(item.id + "\u0000" + item.text) {
        normalizeArabic(listOf(item.title, item.text, item.category, item.virtue, item.transliteration).joinToString(" "))
    }

    fun filterLibrary(query: String): List<Dhikr> {
        val q = normalizeArabic(query)
        val terms = if (q.isEmpty()) emptyList() else q.split(" ")
        return fullLibrary.filter { item ->
            terms.isEmpty() || searchableText(item).let { hay -> terms.all { hay.contains(it) } }
        }
    }

    /** Returns true when the dialog can close. */
    fun addLibraryDhikr(textRaw: String, category: String, virtue: String, target: String): Boolean {
        val text = textRaw.trim()
        if (text.isEmpty()) {
            toast(R.string.toast_dhikr_text_required)
            return false
        }
        userCustomAthkar = listOf(
            Dhikr(
                id = uid("custom_lib"),
                text = text,
                category = category.trim().ifEmpty { "أذكار" },
                virtue = virtue.trim(),
                defaultTarget = sanitizeTarget(target),
                isCustom = true
            )
        ) + userCustomAthkar
        repo.saveCustomLibrary(userCustomAthkar)
        toast(R.string.toast_dhikr_added)
        return true
    }

    fun requestDeleteLibraryItem(item: Dhikr) {
        confirm = ConfirmRequest(str(R.string.confirm_delete_dhikr), str(R.string.delete), danger = true) {
            userCustomAthkar = userCustomAthkar.filter { it.id != item.id }
            repo.saveCustomLibrary(userCustomAthkar)
            if (active.groupId == LIB_PREFIX + item.id) {
                active = ActiveState()
                repo.save(active = active)
            }
            toast(R.string.toast_dhikr_deleted)
        }
    }

    // =====================================================================
    // SETTINGS
    // =====================================================================
    private fun updateSettings(transform: Settings.() -> Settings) {
        settings = settings.transform()
        repo.saveSettings(settings)
    }

    fun setTheme(t: AppTheme) = updateSettings { copy(theme = t) }
    fun setNumerals(n: String) = updateSettings { copy(numerals = n) }
    fun setTextScale(v: String) = updateSettings { copy(textScale = v) }
    fun setAutoAdvance(on: Boolean) = updateSettings { copy(autoAdvance = on) }
    fun setKeepAwake(on: Boolean) = updateSettings { copy(keepAwake = on) }
    fun setVolumeKeys(on: Boolean) = updateSettings { copy(volumeKeys = on) }
    fun setReadingMode(on: Boolean) = updateSettings { copy(readingMode = on) }

    fun setVibration(on: Boolean) {
        updateSettings { copy(vibrationEnabled = on) }
        haptic()
    }

    fun setVibrationIntensity(v: String) {
        updateSettings { copy(vibrationIntensity = v) }
        haptic()
    }

    fun setSound(on: Boolean) {
        updateSettings { copy(soundEnabled = on) }
        if (on && feedback.isSilenced) toast(R.string.toast_phone_silent, durationMs = 3200) else clickSound()
    }

    fun setSoundPreset(v: String) {
        updateSettings { copy(soundPreset = v) }
        feedback.prewarm(settings.soundPreset, settings.completionPreset)
        if (feedback.isSilenced) toast(R.string.toast_phone_silent, durationMs = 3200) else clickSound()
    }

    fun setCompletionPreset(v: String) {
        updateSettings { copy(completionPreset = v) }
        feedback.prewarm(settings.soundPreset, settings.completionPreset)
        if (feedback.isSilenced && v != "silent") toast(R.string.toast_phone_silent, durationMs = 3200) else completionSound()
    }

    // =====================================================================
    // BACKUP
    // =====================================================================
    fun exportJson(): String = repo.exportJson(Instant.now().toString())

    fun backupFileName() = "subha-backup-${dateKey()}.json"

    fun importJson(text: String) {
        val data = Backup.parse(text)
        if (data == null) {
            toast(R.string.toast_backup_invalid)
            return
        }
        confirm = ConfirmRequest(str(R.string.confirm_import), str(R.string.import_action)) {
            cancelPendingAdvance()
            repo.replaceWith(data)
            load()
            focusMode = false
            tab = Tab.Counter
            toast(R.string.toast_backup_imported)
        }
    }

    fun requestResetStats() {
        confirm = ConfirmRequest(str(R.string.confirm_reset_stats), str(R.string.clear), danger = true) {
            stats = Stats()
            repo.save(stats = stats)
            toast(R.string.toast_stats_cleared)
        }
    }

    fun toastExportResult(ok: Boolean) = toast(if (ok) R.string.toast_exported else R.string.toast_export_failed)

    override fun onCleared() {
        voice.stop()
        feedback.release()
    }
}
