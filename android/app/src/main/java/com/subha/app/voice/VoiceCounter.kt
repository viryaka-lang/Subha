package com.subha.app.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

enum class VoiceMode { Off, Teaching, Listening }

/** Why listening ended without the user asking for it. */
enum class VoiceStop { Idle, MicBusy, MicError }

/**
 * Counting by voice, as the screens see it. Lives on the main thread; the listening itself runs in [Microphone].
 * [onCount] gets the id of the dhikr that was heard.
 */
class VoiceCounter(
    private val context: Context,
    private val onCount: (String) -> Unit,
    private val onLearnt: (Boolean) -> Unit,
    private val onStopped: (VoiceStop) -> Unit
) {
    private val store = VoiceStore(File(context.noBackupFilesDir, "voice"))
    private val main = Handler(Looper.getMainLooper())
    private var mic: Microphone? = null

    /** The dhikr being counted or learnt. */
    private var id = ""

    var mode by mutableStateOf(VoiceMode.Off); private set
    var step by mutableStateOf(TeachStep()); private set

    /** How loud the voice is now, 0..1. */
    var level by mutableFloatStateOf(0f); private set

    /** Bumped at every count by voice, for the ripple. */
    var hits by mutableIntStateOf(0); private set

    /** Bumped when a pattern is saved or removed, so screens look again. */
    private var patterns by mutableIntStateOf(0)

    val isOn: Boolean get() = mode != VoiceMode.Off

    val hasPermission: Boolean
        get() = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun knows(id: String): Boolean {
        patterns // read so composables look again after a change
        return store.load(id) != null
    }

    val knowsAny: Boolean
        get() {
            patterns
            return !store.isEmpty
        }

    /** Counts [id] by voice. False when it hasn't been learnt yet. */
    fun listen(id: String): Boolean {
        val pattern = store.load(id) ?: return false
        this.id = id
        withMic { it.listen(id, pattern) }
        mode = VoiceMode.Listening
        return true
    }

    fun teach(id: String) {
        this.id = id
        step = TeachStep()
        withMic { it.teach(id) }
        mode = VoiceMode.Teaching
    }

    fun stop() {
        mic?.stop()
        mic = null
        mode = VoiceMode.Off
        level = 0f
    }

    /** [by] > 0 accepts looser matches, < 0 only closer ones. False at the end of the range. */
    fun adjust(by: Double): Boolean {
        val old = store.load(id) ?: return false
        val new = old.withAdjust((old.adjust + by).coerceIn(-MAX_ADJUST, MAX_ADJUST))
        store.save(id, new)
        mic?.post { it.setLimit(new.limit + new.adjust) }
        return new.adjust > -MAX_ADJUST + 0.001 && new.adjust < MAX_ADJUST - 0.001
    }

    fun forgetAll() {
        stop()
        store.clear()
        patterns++
    }

    private fun withMic(command: (VoiceSession) -> Unit) {
        val m = mic ?: Session().start()
        m.post(command)
    }

    /** Brings one microphone session's events to the main thread, and drops them once it is over. */
    private inner class Session : VoiceEvents {
        private lateinit var own: Microphone

        fun start(): Microphone {
            own = Microphone(this) { onMain { end(VoiceStop.MicError) } }
            mic = own
            own.start()
            return own
        }

        private fun onMain(block: () -> Unit) {
            main.post { if (mic === own) block() }
        }

        private fun end(why: VoiceStop) {
            stop()
            onStopped(why)
        }

        override fun onCount(id: String) = onMain {
            hits++
            this@VoiceCounter.onCount(id)
        }

        override fun onLevel(snr: Double) = onMain { level = ((snr - 4) / 24).toFloat().coerceIn(0f, 1f) }
        override fun onTeachStep(step: TeachStep) = onMain { this@VoiceCounter.step = step }

        override fun onLearnt(id: String, pattern: VoicePattern, sure: Boolean) = onMain {
            store.save(id, pattern)
            patterns++
            mode = VoiceMode.Listening
            this@VoiceCounter.onLearnt(sure)
        }

        override fun onIdle() = onMain { end(VoiceStop.Idle) }
        override fun onMuted() = onMain { end(VoiceStop.MicBusy) }
    }

    companion object {
        /** One press of "it missed some" or "it counted too many". */
        const val ADJUST_STEP = 0.02
        private const val MAX_ADJUST = 0.08
    }
}
