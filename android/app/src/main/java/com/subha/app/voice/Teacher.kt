package com.subha.app.voice

import kotlin.math.max
import kotlin.math.min

/** What the person should do next while the app learns a phrase. */
data class TeachStep(
    /** Single examples heard so far, out of [SOLO_EXAMPLES]. */
    val heard: Int = 0,
    /** False: say it once. True: say it [RUN_REPEATS] times in a row. */
    val inARow: Boolean = false,
    val note: TeachNote = TeachNote.None,
    /** Repeats made out in the last run, for [TeachNote.WrongCount]. */
    val repeatsHeard: Int = 0
)

enum class TeachNote { None, TooLong, AllDifferent, OneDifferent, WrongCount, NotClear, TooNoisy }

const val SOLO_EXAMPLES = 3
const val RUN_REPEATS = 5

/**
 * The learning step: [SOLO_EXAMPLES] examples said apart, then [RUN_REPEATS] in a row.
 * [onLearnt] gets the pattern, and whether the run was understood (false: only the single examples are used).
 */
class Teacher(private val onStep: (TeachStep) -> Unit, private val onLearnt: (VoicePattern, Boolean) -> Unit) {
    private val solo = ArrayList<Array<FloatArray>>()
    private var run = ArrayList<Frame>()
    private var tries = 0
    private var skip = 70
    private var done = false
    private var finder = SpeechFinder(1) {}

    /** Quiet frames left before a run that didn't add up is asked for again; 0 when none is pending. */
    private var patience = 0
    private var unclear = Learning(null, 0)

    init {
        askSolo()
    }

    fun push(f: Frame) {
        if (done) return
        if (skip > 0) {
            skip--
            return
        }
        run.add(f)
        if (run.size > 3000) run = ArrayList(run.subList(1000, run.size))
        finder.push(f)
        if (finder.length > MAX_STRETCH_FRAMES) {
            return if (solo.size < SOLO_EXAMPLES) askSolo(TeachNote.TooNoisy) else askRun(TeachNote.TooNoisy)
        }
        // Someone who only stopped for breath goes on, and the run goes on with them.
        if (patience > 0 && finder.length == 0 && --patience == 0) runFailed()
    }

    private fun askSolo(note: TeachNote = TeachNote.None) {
        run = ArrayList()
        patience = 0
        finder = SpeechFinder(SOLO_GAP) { gotSolo(it) }
        onStep(TeachStep(solo.size, false, note))
    }

    private fun askRun(note: TeachNote = TeachNote.None, heard: Int = 0) {
        run = ArrayList()
        patience = 0
        finder = SpeechFinder(RUN_GAP, 60) { gotRun() }
        onStep(TeachStep(solo.size, true, note, heard))
    }

    private fun gotSolo(stretch: List<Frame>) {
        if (stretch.size > MAX_SOLO_FRAMES) return askSolo(TeachNote.TooLong)
        solo += stretch.shape()
        if (solo.size == SOLO_EXAMPLES) {
            // Each pair's distance, with the example that isn't in it.
            val pairs = listOf(Triple(0, 1, 2), Triple(0, 2, 1), Triple(1, 2, 0))
                .map { (a, b, odd) -> distance(a, b) to odd }
                .sortedBy { it.first }
            if (pairs[0].first > MAX_SOLO_DISTANCE) {
                solo.clear()
                return askSolo(TeachNote.AllDifferent)
            }
            if (pairs[1].first > MAX_SOLO_DISTANCE) {
                solo.removeAt(pairs[0].second)
                return askSolo(TeachNote.OneDifferent)
            }
        }
        skip = PAUSE_FRAMES
        when {
            solo.size < SOLO_EXAMPLES -> askSolo()
            // Nobody rattles off a long dhikr, so the single examples are enough.
            solo.map { it.size }.sorted()[SOLO_EXAMPLES / 2] > LONG_PHRASE_FRAMES -> finish(learnPattern(solo.toList()), true)
            else -> askRun()
        }
    }

    /** 0 = said the same way; 1 = nothing alike, or one is much longer than the other. */
    private fun distance(a: Int, b: Int): Double {
        val sizes = solo[a].size to solo[b].size
        if (max(sizes.first, sizes.second) > min(sizes.first, sizes.second) * 1.8) return 1.0
        fun oneWay(from: Int, to: Int) =
            scan(listOf(solo[from]), solo[to].asFrames(), 0.9).minOfOrNull { it.score } ?: 1.0
        return min(oneWay(a, b), oneWay(b, a))
    }

    private fun gotRun() {
        val learning = learnPattern(solo, run, RUN_REPEATS)
        if (learning.pattern != null) return finish(learning.pattern, true)
        unclear = learning
        patience = BREATH_FRAMES
    }

    private fun runFailed() {
        if (++tries == MAX_TRIES) return finish(VoicePattern(solo.toList(), UNSURE_LIMIT), false)
        skip = PAUSE_FRAMES
        if (unclear.heard > 0) askRun(TeachNote.WrongCount, unclear.heard) else askRun(TeachNote.NotClear)
    }

    private fun finish(pattern: VoicePattern, sure: Boolean) {
        done = true
        onLearnt(pattern, sure)
    }

    private companion object {
        const val SOLO_GAP = 75
        const val RUN_GAP = 100
        const val BREATH_FRAMES = 150
        const val MAX_SOLO_FRAMES = 13 * FRAMES_PER_SECOND
        const val MAX_STRETCH_FRAMES = 25 * FRAMES_PER_SECOND
        const val LONG_PHRASE_FRAMES = 4 * FRAMES_PER_SECOND

        /** Forgiving, because only the single examples are known. */
        const val UNSURE_LIMIT = 0.36
        const val MAX_SOLO_DISTANCE = 0.5
        const val PAUSE_FRAMES = 25
        const val MAX_TRIES = 3
    }
}
