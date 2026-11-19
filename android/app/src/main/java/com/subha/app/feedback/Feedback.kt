package com.subha.app.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private enum class Wave { SINE, TRIANGLE, SAW }

/** One synthesized "note" with an exponential decay envelope, like the PWA's Web Audio tones. */
private data class Note(
    val wave: Wave,
    val freq: Double,
    val gain: Double,
    val duration: Double,
    val freqEnd: Double? = null,
    val start: Double = 0.0
)

private fun arpeggio(wave: Wave, notes: List<Double>, step: Double, gain: Double, duration: Double) =
    notes.mapIndexed { i, f -> Note(wave, f, gain, duration, start = i * step) }

private val CLICK_SOUNDS = mapOf(
    "wood" to listOf(Note(Wave.SINE, 450.0, 0.18, 0.04, freqEnd = 120.0)),
    "crystal" to listOf(Note(Wave.TRIANGLE, 1200.0, 0.2, 0.05, freqEnd = 600.0)),
    "metal" to listOf(Note(Wave.SAW, 800.0, 0.12, 0.04, freqEnd = 250.0)),
    "beep" to listOf(Note(Wave.SINE, 880.0, 0.1, 0.03))
)

private val COMPLETION_SOUNDS = mapOf(
    "bell" to arpeggio(Wave.TRIANGLE, listOf(523.25, 659.25, 783.99, 1046.5), 0.1, 0.25, 0.6),
    "fanfare" to arpeggio(Wave.TRIANGLE, listOf(523.25, 698.46, 783.99, 1046.5, 1318.51), 0.09, 0.28, 0.7),
    "harp" to arpeggio(Wave.SINE, listOf(440.0, 554.37, 659.25, 880.0, 1108.73), 0.07, 0.22, 0.8),
    "bowl" to listOf(
        Note(Wave.SINE, 216.0, 0.3, 1.6),
        Note(Wave.TRIANGLE, 432.0, 0.12, 1.6)
    ),
    "knock" to listOf(0.0, 0.12).map { Note(Wave.SINE, 320.0, 0.3, 0.08, freqEnd = 80.0, start = it) }
)

private val VIBRATION_PATTERNS = mapOf(
    "light" to longArrayOf(20),
    "medium" to longArrayOf(40),
    "strong" to longArrayOf(70),
    "double" to longArrayOf(25, 40, 25)
)

class Feedback(context: Context) {
    private val sampleRate = 44100
    private val tracks = HashMap<String, AudioTrack>()
    private val worker = Executors.newSingleThreadExecutor()
    private val audioManager = context.getSystemService(AudioManager::class.java)

    /** True when the phone is on silent or vibrate: taps and chimes must not make a sound. */
    val isSilenced: Boolean
        get() = audioManager?.ringerMode?.let { it != AudioManager.RINGER_MODE_NORMAL } ?: false

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val canVibrate: Boolean get() = vibrator?.hasVibrator() == true

    // ---------- Haptics ----------

    fun vibrateIntensity(intensity: String) = vibrate(VIBRATION_PATTERNS[intensity] ?: longArrayOf(40))

    /** [pattern] alternates on/off durations starting with "on", like navigator.vibrate. */
    fun vibrate(pattern: LongArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator() || pattern.isEmpty()) return
        try {
            val effect = if (pattern.size == 1) {
                VibrationEffect.createOneShot(pattern[0], VibrationEffect.DEFAULT_AMPLITUDE)
            } else {
                VibrationEffect.createWaveform(longArrayOf(0L) + pattern, -1)
            }
            v.vibrate(effect)
        } catch (_: Exception) {
        }
    }

    // ---------- Sound ----------

    fun playClick(preset: String) = play("click:$preset", CLICK_SOUNDS[preset] ?: CLICK_SOUNDS.getValue("wood"))

    fun playCompletion(preset: String) {
        if (preset == "silent") return
        play("done:$preset", COMPLETION_SOUNDS[preset] ?: COMPLETION_SOUNDS.getValue("bell"))
    }

    /** Synthesizes the given presets on a background thread so the first tap/completion never stutters. */
    fun prewarm(clickPreset: String, completionPreset: String) {
        runCatching {
            worker.execute {
                runCatching { track("click:$clickPreset", CLICK_SOUNDS[clickPreset] ?: CLICK_SOUNDS.getValue("wood")) }
                if (completionPreset != "silent") runCatching {
                    track("done:$completionPreset", COMPLETION_SOUNDS[completionPreset] ?: COMPLETION_SOUNDS.getValue("bell"))
                }
            }
        }
    }

    @Synchronized
    private fun track(key: String, notes: List<Note>): AudioTrack = tracks.getOrPut(key) { buildTrack(render(notes)) }

    private fun play(key: String, notes: List<Note>) {
        if (isSilenced) return
        try {
            val track = track(key, notes)
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
            track.playbackHeadPosition = 0
            track.play()
        } catch (_: Exception) {
            synchronized(this) { tracks.remove(key) }?.let { runCatching { it.release() } }
        }
    }

    private fun buildTrack(pcm: ShortArray): AudioTrack {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }

    private fun render(notes: List<Note>): ShortArray {
        val totalSec = notes.maxOf { it.start + it.duration } + 0.02
        val buf = DoubleArray((totalSec * sampleRate).toInt())
        val attack = (0.002 * sampleRate).toInt()
        for (note in notes) {
            val offset = (note.start * sampleRate).toInt()
            val len = min((note.duration * sampleRate).toInt(), buf.size - offset)
            var phase = 0.0
            for (i in 0 until len) {
                val p = i.toDouble() / len
                val freq = note.freqEnd?.let { note.freq * (it / note.freq).pow(p) } ?: note.freq
                phase += freq / sampleRate
                phase -= floor(phase)
                val w = when (note.wave) {
                    Wave.SINE -> sin(2 * PI * phase)
                    Wave.TRIANGLE -> 4 * abs(phase - 0.5) - 1
                    Wave.SAW -> 2 * phase - 1
                }
                var env = note.gain * (0.001 / note.gain).pow(p)
                if (i < attack) env *= i.toDouble() / attack
                buf[offset + i] += w * env
            }
        }
        return ShortArray(buf.size) { (buf[it].coerceIn(-1.0, 1.0) * 32767).toInt().toShort() }
    }

    @Synchronized
    fun release() {
        worker.shutdownNow()
        tracks.values.forEach { runCatching { it.release() } }
        tracks.clear()
    }
}
