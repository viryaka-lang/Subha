package com.subha.app.voice

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.MessageDigest
import kotlin.math.roundToInt

/**
 * The learnt patterns, one small file per dhikr in [dir]. They describe the shape of a phrase and can't be
 * played back. They stay on this phone: [dir] is a no-backup folder and backup files don't include them.
 */
class VoiceStore(private val dir: File) {
    private val cache = HashMap<String, VoicePattern?>()

    fun load(id: String): VoicePattern? = cache.getOrPut(id) {
        val f = file(id)
        if (f.exists()) runCatching { read(f) }.getOrNull() else null
    }

    /** False when it couldn't be written; the pattern still works until the app closes. */
    fun save(id: String, pattern: VoicePattern): Boolean {
        cache[id] = pattern
        return runCatching {
            dir.mkdirs()
            val tmp = File(dir, "new.tmp")
            write(tmp, pattern)
            check(tmp.renameTo(file(id)))
        }.isSuccess
    }

    val isEmpty: Boolean get() = cache.values.all { it == null } && dir.list().isNullOrEmpty()

    fun clear() {
        cache.clear()
        dir.listFiles()?.forEach { it.delete() }
    }

    private fun file(id: String): File {
        val hash = MessageDigest.getInstance("SHA-256").digest(id.toByteArray())
        return File(dir, hash.take(16).joinToString("") { "%02x".format(it) } + ".voice")
    }

    private fun write(f: File, p: VoicePattern) = DataOutputStream(f.outputStream().buffered()).use { out ->
        out.writeInt(FORMAT)
        out.writeInt(FRAME_DIM)
        out.writeDouble(p.limit)
        out.writeDouble(p.adjust)
        out.writeInt(p.examples.size)
        for (example in p.examples) {
            out.writeInt(example.size)
            for (x in example) for (v in x) out.writeByte((v.coerceIn(-1f, 1f) * 127).roundToInt())
        }
    }

    private fun read(f: File): VoicePattern = DataInputStream(f.inputStream().buffered()).use { input ->
        require(input.readInt() == FORMAT && input.readInt() == FRAME_DIM)
        val limit = input.readDouble()
        val adjust = input.readDouble()
        val count = input.readInt()
        require(count in 1..32)
        val examples = List(count) {
            val frames = input.readInt()
            require(frames in 1..5000)
            Array(frames) { FloatArray(FRAME_DIM) { input.readByte() / 127f } }
        }
        VoicePattern(examples, limit, adjust)
    }

    private companion object {
        const val FORMAT = 1
    }
}
