package com.subha.app

import com.subha.app.voice.Ear
import com.subha.app.voice.FRAME_DIM
import com.subha.app.voice.Frame
import com.subha.app.voice.RUN_REPEATS
import com.subha.app.voice.TeachNote
import com.subha.app.voice.TeachStep
import com.subha.app.voice.VoiceEvents
import com.subha.app.voice.VoicePattern
import com.subha.app.voice.VoiceSession
import com.subha.app.voice.VoiceStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Counting by voice, with a made-up voice: a buzz shaped by moving resonances, like vowels. */
class VoiceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val rate = 16000
    private val random = Random(7)

    /** Two resonances (Hz) per syllable. */
    private val phraseA = listOf(400 to 2000, 750 to 1200, 300 to 2300, 650 to 1000)
    private val phraseB = listOf(700 to 1700, 350 to 800, 500 to 2500, 300 to 900, 750 to 1300)

    private fun say(phrase: List<Pair<Int, Int>>, speed: Double = 1.0, pitch: Double = 120.0, loud: Double = 0.3): FloatArray {
        val syllable = (0.22 / speed * rate).toInt()
        var phase = 0.0
        return FloatArray(phrase.size * syllable) { i ->
            val at = i.toDouble() / syllable
            val k = at.toInt()
            val within = at - k
            val next = phrase[min(k + 1, phrase.size - 1)]
            val glide = ((within - 0.6) / 0.4).coerceIn(0.0, 1.0)
            val f1 = phrase[k].first + (next.first - phrase[k].first) * glide
            val f2 = phrase[k].second + (next.second - phrase[k].second) * glide
            phase += pitch / rate
            var v = 0.0
            var h = 1
            while (h * pitch < 3500) {
                val f = h * pitch
                v += (exp(-((f - f1) / 130).pow(2)) + 0.6 * exp(-((f - f2) / 180).pow(2))) * sin(2 * PI * h * phase)
                h++
            }
            (v * loud * (0.25 + 0.75 * sin(PI * within))).toFloat()
        }
    }

    private fun quiet(seconds: Double) = FloatArray((seconds * rate).toInt())

    private fun repeat(phrase: List<Pair<Int, Int>>, times: Int, speed: Double, pause: Double = 0.05) =
        (1..times).flatMap { listOf(say(phrase, speed * (0.95 + 0.1 * random.nextDouble()), 115.0 + random.nextInt(12)), quiet(pause)) }

    private inner class Listener : VoiceEvents {
        val counts = ArrayList<String>()
        val steps = ArrayList<TeachStep>()
        var learnt: VoicePattern? = null
        var sure = false
        var muted = 0
        override fun onCount(id: String) { counts += id }
        override fun onLevel(snr: Double) = Unit
        override fun onTeachStep(step: TeachStep) { steps += step }
        override fun onLearnt(id: String, pattern: VoicePattern, sure: Boolean) { learnt = pattern; this.sure = sure }
        override fun onIdle() = Unit
        override fun onMuted() { muted++ }
        val session = VoiceSession(rate, this)

        /** Plays [sounds] over the faint hiss of a real room. */
        fun hear(sounds: List<FloatArray>) = sounds.forEach { x ->
            session.push(FloatArray(x.size) { x[it] + (random.nextGaussian() * 0.0008).toFloat() })
        }
    }

    private fun lesson(phrase: List<Pair<Int, Int>>, repeats: Int = RUN_REPEATS) =
        listOf(quiet(1.2)) + listOf(1.0, 0.9, 1.1).flatMap { listOf(say(phrase, it), quiet(1.4)) } +
            repeat(phrase, repeats, 1.4) + listOf(quiet(3.0))

    private fun taught(phrase: List<Pair<Int, Int>>): Listener = Listener().apply {
        session.teach("a")
        hear(lesson(phrase))
        assertNotNull(learnt)
        assertTrue(sure)
        assertTrue(counts.isEmpty())
    }

    @Test
    fun countsEachRepeatOnceAtAnySpeed() {
        val l = taught(phraseA)
        for (speed in listOf(0.7, 1.0, 1.5)) {
            l.counts.clear()
            l.hear(repeat(phraseA, 11, speed) + listOf(quiet(1.0)))
            assertEquals("speed $speed", 11, l.counts.size)
        }
    }

    @Test
    fun softVoiceCountsTheSame() {
        val l = taught(phraseA)
        l.hear(List(8) { listOf(say(phraseA, 1.2, loud = 0.03), quiet(0.2)) }.flatten() + listOf(quiet(1.0)))
        assertEquals(8, l.counts.size)
    }

    @Test
    fun ignoresSilenceAndAnotherPhrase() {
        val l = taught(phraseA)
        l.hear(listOf(quiet(5.0)) + repeat(phraseB, 6, 1.0) + listOf(quiet(1.0)))
        assertEquals(0, l.counts.size)
    }

    @Test
    fun breathInTheMiddleOfTheFiveIsFine() {
        val l = Listener()
        l.session.teach("a")
        l.hear(lesson(phraseA, 2).dropLast(1) + listOf(quiet(1.3)) + repeat(phraseA, 3, 1.4) + listOf(quiet(3.0)))
        assertTrue(l.sure)
        assertTrue(l.steps.none { it.note != TeachNote.None })
    }

    @Test
    fun asksAgainWhenTheRunIsTooShort() {
        val l = Listener()
        l.session.teach("a")
        l.hear(lesson(phraseA, 3))
        assertNull(l.learnt)
        assertEquals(TeachNote.WrongCount, l.steps.last().note)
        assertEquals(3, l.steps.last().repeatsHeard)
        l.hear(repeat(phraseA, 5, 1.4) + listOf(quiet(3.0)))
        assertTrue(l.sure)
    }

    @Test
    fun oddOneOutIsAskedForAgain() {
        val l = Listener()
        l.session.teach("a")
        l.hear(listOf(quiet(1.2), say(phraseA), quiet(1.4), say(phraseB + phraseB), quiet(1.4), say(phraseA, 0.9), quiet(1.4)))
        assertEquals(TeachNote.OneDifferent, l.steps.last().note)
        assertEquals(2, l.steps.last().heard)
    }

    /** The app needs a moment to move on to the next dhikr; what is said meanwhile still counts. */
    @Test
    fun nextDhikrKeepsWhatWasSaidDuringTheChange() {
        val b = taught(phraseB).learnt!!
        val l = taught(phraseA)
        l.hear(repeat(phraseA, 3, 1.2))
        l.hear(listOf(say(phraseB, 1.2).copyOf((0.9 * rate).toInt())))
        assertEquals(3, l.counts.size)
        l.session.listen("b", b)
        l.hear(listOf(quiet(0.2)) + repeat(phraseB, 2, 1.2) + listOf(quiet(1.0)))
        assertEquals(listOf("a", "a", "a", "b", "b", "b"), l.counts)
    }

    @Test
    fun noticesThatAnotherAppHoldsTheMicrophone() {
        val l = taught(phraseA)
        l.session.push(FloatArray(rate * 4))
        assertEquals(1, l.muted)
        assertEquals(0, l.counts.size)
    }

    @Test
    fun framesComeEveryTenMilliseconds() {
        for (r in listOf(16000, 44100, 48000)) {
            val frames = ArrayList<Frame>()
            Ear(r) { frames += it }.push(FloatArray(r * 2) { (random.nextGaussian() * 0.1).toFloat() })
            assertTrue("$r: ${frames.size}", frames.size in 196..200)
            assertTrue(frames.all { f -> f.x.size == FRAME_DIM && f.x.all { it.isFinite() } })
        }
    }

    @Test
    fun learntPatternsSurviveARestart() {
        val dir = folder.newFolder()
        val pattern = taught(phraseA).learnt!!.withAdjust(0.02)
        assertTrue(VoiceStore(dir).save("subhanallah", pattern))

        val store = VoiceStore(dir)
        val back = store.load("subhanallah")!!
        assertEquals(pattern.limit, back.limit, 0.0)
        assertEquals(0.02, back.adjust, 0.0)
        assertEquals(pattern.examples.map { it.size }, back.examples.map { it.size })
        assertNull(store.load("alhamdulillah"))

        val l = Listener()
        l.session.listen("a", back)
        l.hear(listOf(quiet(1.0)) + repeat(phraseA, 5, 1.2) + listOf(quiet(1.0)))
        assertEquals(5, l.counts.size)

        assertFalse(store.isEmpty)
        store.clear()
        assertTrue(store.isEmpty)
        assertNull(VoiceStore(dir).load("subhanallah"))
    }

    @Test
    fun damagedFileCountsAsNotLearnt() {
        val dir = folder.newFolder()
        VoiceStore(dir).save("x", taught(phraseA).learnt!!)
        dir.listFiles()!!.single().writeBytes(byteArrayOf(0, 0, 0, 1, 9))
        assertNull(VoiceStore(dir).load("x"))
    }
}
