package com.subha.app.voice

/** Events of a [VoiceSession]. They arrive on the thread that feeds it. */
interface VoiceEvents {
    /** The phrase [id] was heard once. */
    fun onCount(id: String)
    /** How far the sound rises above the background, in dB, about 20 times a second. */
    fun onLevel(snr: Double)
    fun onTeachStep(step: TeachStep)
    fun onLearnt(id: String, pattern: VoicePattern, sure: Boolean)
    /** No count for [VoiceSession.IDLE_FRAMES]. */
    fun onIdle()
    /** The microphone has been delivering nothing for a while: another app probably holds it. */
    fun onMuted()
}

/** One microphone session: feeds the sound to the phrase being counted or learnt. */
class VoiceSession(rate: Int, private val events: VoiceEvents) {
    private val ear = Ear(rate, ::onFrame)
    private var id = ""
    private var matcher: Matcher? = null
    private var teacher: Teacher? = null
    private val recent = ArrayDeque<Frame>()
    private var now = 0
    private var lastHitEnd = Int.MIN_VALUE / 2
    private var sinceHit = 0
    private var muted = 0

    fun push(samples: FloatArray, count: Int = samples.size) = ear.push(samples, count)

    /**
     * Counts [pattern] from now on. When it takes over right after a match (the group moved on to its next
     * dhikr), what was said since that match is heard again, so the first repeat isn't lost in the change.
     */
    fun listen(id: String, pattern: VoicePattern) {
        this.id = id
        teacher = null
        sinceHit = 0
        val m = Matcher(pattern.examples, pattern.limit + pattern.adjust) { hit ->
            lastHitEnd = hit.end
            sinceHit = 0
            events.onCount(id)
        }
        matcher = m
        if (now - lastHitEnd <= CARRY_OVER_FRAMES) {
            val start = lastHitEnd
            recent.filter { it.t > start }.forEach { m.push(it.x, it.t, it.ease) }
        }
    }

    fun setLimit(limit: Double) {
        matcher?.limit = limit
    }

    fun teach(id: String) {
        this.id = id
        matcher = null
        teacher = Teacher(events::onTeachStep) { pattern, sure ->
            teacher = null
            events.onLearnt(id, pattern, sure)
            listen(id, pattern)
        }
    }

    private fun onFrame(f: Frame) {
        now = f.t
        if (f.t % 5 == 0) events.onLevel(f.snr)
        muted = if (f.muted) muted + 1 else 0
        if (muted == MUTED_FRAMES) events.onMuted()

        teacher?.let {
            it.push(f)
            return
        }
        recent.addLast(f)
        if (recent.size > CARRY_OVER_FRAMES) recent.removeFirst()
        val m = matcher ?: return
        m.push(f.x, f.t, f.ease)
        if (++sinceHit == IDLE_FRAMES) events.onIdle()
    }

    companion object {
        const val IDLE_FRAMES = 10 * 60 * FRAMES_PER_SECOND
        const val CARRY_OVER_FRAMES = 2 * FRAMES_PER_SECOND
        const val MUTED_FRAMES = 3 * FRAMES_PER_SECOND
    }
}
