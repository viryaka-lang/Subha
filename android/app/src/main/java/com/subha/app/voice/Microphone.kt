package com.subha.app.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.concurrent.thread

/**
 * Reads the microphone on its own thread and feeds [VoiceSession]. Samples live in memory only, for as long as
 * the session needs them: nothing is written to disk, and the app has no network permission.
 */
class Microphone(private val events: VoiceEvents, private val onError: () -> Unit) {
    @Volatile
    private var running = true
    private val commands = ConcurrentLinkedQueue<(VoiceSession) -> Unit>()

    /** Runs [command] on the microphone's thread. */
    fun post(command: (VoiceSession) -> Unit) {
        commands.add(command)
    }

    fun start() {
        thread(name = "subha-mic") {
            try {
                listen()
            } catch (_: Exception) {
                if (running) onError()
            }
        }
    }

    fun stop() {
        running = false
    }

    private fun listen() {
        val record = open() ?: error("microphone unavailable")
        try {
            val rate = record.sampleRate
            val session = VoiceSession(rate, events)
            val raw = ShortArray(rate / 50)
            val samples = FloatArray(raw.size)
            record.startRecording()
            check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            while (running) {
                while (true) (commands.poll() ?: break)(session)
                val n = record.read(raw, 0, raw.size)
                check(n >= 0) { "read failed: $n" }
                for (i in 0 until n) samples[i] = raw[i] / 32768f
                session.push(samples, n)
            }
        } finally {
            runCatching { record.stop() }
            record.release()
        }
    }

    /** The caller has checked the permission. */
    @SuppressLint("MissingPermission")
    private fun open(): AudioRecord? {
        for (rate in intArrayOf(48000, 44100, 16000)) {
            val smallest = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (smallest <= 0) continue
            // Four seconds of room, because learning a phrase keeps the thread busy for a moment.
            val size = maxOf(smallest, rate * 2 * 4)
            val record = runCatching {
                // This source leaves the sound as it is: no automatic gain, no noise suppression.
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION, rate,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size
                )
            }.getOrNull() ?: continue
            if (record.state == AudioRecord.STATE_INITIALIZED) {
                runCatching { if (AutomaticGainControl.isAvailable()) AutomaticGainControl.create(record.audioSessionId)?.enabled = false }
                runCatching { if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(record.audioSessionId)?.enabled = false }
                return record
            }
            record.release()
        }
        return null
    }
}
