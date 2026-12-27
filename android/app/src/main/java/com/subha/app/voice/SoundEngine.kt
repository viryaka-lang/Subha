package com.subha.app.voice

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Counts one learnt phrase in a live sound stream, on the phone itself: no network, no storage, no speech-to-text.
 *
 * 1. [Ear]           sound -> one small "shape of the sound" vector every 10 ms, levelled per band so soft and loud look alike
 * 2. [SpeechFinder]  finds where speech starts and stops, for the learning step
 * 3. [Matcher]       slides every learnt example over the stream, stretching it to fit the speed, and fires at each full match
 * 4. [learnPattern]  turns a few examples in the person's own voice into a [VoicePattern]
 *
 * Pure Kotlin (no Android types), so all of it is unit-tested on the JVM.
 */

private const val HOP_SEC = 0.01
private const val WIN_SEC = 0.025
private const val BANDS = 24

/** Size of one frame's vector: the shape of the sound, then how it changed over the last 60 ms. */
const val FRAME_DIM = BANDS * 2
const val FRAMES_PER_SECOND = 100

/** Below this power the microphone delivers pure zeros: it is still opening, or another app holds it. */
private const val SILENT_POWER = 1e-7

/**
 * 10 ms of sound. [snr] is how far it rises above the background in dB;
 * [ease] is how much a match may be forgiven when the voice barely does.
 */
class Frame(val t: Int, val x: FloatArray, val snr: Double, val ease: Double, val muted: Boolean = false)

/** What was learnt for one phrase. [adjust] is the person's own correction to the strictness. */
class VoicePattern(val examples: List<Array<FloatArray>>, val limit: Double, val adjust: Double = 0.0) {
    fun withAdjust(value: Double) = VoicePattern(examples, limit, value)
}

class Ear(rate: Int, private val onFrame: (Frame) -> Unit) {
    private val win = (rate * WIN_SEC).roundToInt()
    private val hop = rate * HOP_SEC
    private val size = generateSequence(256) { it * 2 }.first { it >= win }
    private val buf = FloatArray(win * 4)
    private var len = 0
    private var next = 0.0
    private var t = 0

    private val window = FloatArray(win) { (0.5 - 0.5 * cos(2 * PI * it / win)).toFloat() }
    private val cosT = DoubleArray(size / 2) { cos(-2 * PI * it / size) }
    private val sinT = DoubleArray(size / 2) { sin(-2 * PI * it / size) }
    private val re = FloatArray(size)
    private val im = FloatArray(size)
    private val filterBins: Array<IntArray>
    private val filterWeights: Array<DoubleArray>

    private var live = -1
    private var slow = FloatArray(BANDS)
    private var floor = FloatArray(BANDS)
    private var smooth = FloatArray(BANDS)
    private var lowest = FloatArray(BANDS)
    private val lows = ArrayDeque<FloatArray>()
    private val history = ArrayDeque<FloatArray>()
    private var top = 20.0

    init {
        fun mel(f: Double) = 1127 * ln(1 + f / 700)
        fun hz(m: Double) = 700 * (exp(m / 1127) - 1)
        val lo = mel(130.0)
        val hi = mel(min(6000.0, rate * 0.47))
        val edge = DoubleArray(BANDS + 2) { hz(lo + (hi - lo) * it / (BANDS + 1)) * size / rate }
        val filters = Array(BANDS) { b ->
            (max(1, floor(edge[b]).toInt())..ceil(edge[b + 2]).toInt())
                .map { k -> k to min((k - edge[b]) / (edge[b + 1] - edge[b]), (edge[b + 2] - k) / (edge[b + 2] - edge[b + 1])) }
                .filter { it.second > 0 }
                .ifEmpty { listOf(max(1, edge[b + 1].roundToInt()) to 1.0) }
        }
        filterBins = Array(BANDS) { b -> IntArray(filters[b].size) { filters[b][it].first } }
        filterWeights = Array(BANDS) { b -> DoubleArray(filters[b].size) { filters[b][it].second } }
    }

    /** Takes the first [count] samples (-1..1) of [samples]. */
    fun push(samples: FloatArray, count: Int = samples.size) {
        for (i in 0 until count) {
            buf[len++] = samples[i]
            if (len >= win + next.toInt()) frame()
            if (len == buf.size) {
                val s = min(next.toInt(), len)
                buf.copyInto(buf, 0, s, len)
                len -= s
                next -= s
            }
        }
    }

    private fun frame() {
        val s = next.toInt()
        re.fill(0f)
        im.fill(0f)
        for (i in 0 until win) {
            val v = buf[s + i] - 0.95 * (if (i > 0) buf[s + i - 1] else buf[s])
            re[i] = (v * window[i]).toFloat()
        }
        next += hop
        fft()

        val e = FloatArray(BANDS)
        var power = 0.0
        for (b in 0 until BANDS) {
            var v = 0.0
            val bins = filterBins[b]
            val weights = filterWeights[b]
            for (k in bins.indices) {
                val r = re[bins[k]].toDouble()
                val i = im[bins[k]].toDouble()
                v += weights[k] * (r * r + i * i)
            }
            e[b] = (v + 1e-9).toFloat()
            power += v
        }
        // Pure zeros say nothing about the room, so they are skipped.
        if (power < SILENT_POWER) {
            history.clear()
            onFrame(Frame(t++, FloatArray(FRAME_DIM), 0.0, 0.0, muted = true))
            return
        }
        // Measure the room at the start, and again once the first third of a second is over.
        if (++live == 0 || live == 30) {
            slow = e.copyOf()
            floor = e.copyOf()
            smooth = e.copyOf()
            lowest = e.copyOf()
            lows.clear()
        }
        if (live % 40 == 39) {
            lows.addLast(lowest)
            if (lows.size > QUIET_BLOCKS) lows.removeFirst()
            lowest = smooth.copyOf()
        }
        for (b in 0 until BANDS) {
            // The quietest level of the last four seconds in this band is steady background; it is taken off.
            smooth[b] = (smooth[b] + 0.3 * (e[b] - smooth[b])).toFloat()
            if (smooth[b] < lowest[b]) lowest[b] = smooth[b]
            var low = lowest[b]
            for (q in lows) if (q[b] < low) low = q[b]
            floor[b] = (floor[b] + 0.1 * (1.3 * low - floor[b])).toFloat()
            slow[b] = (slow[b] + 0.02 * (e[b] - slow[b])).toFloat()
        }
        var total = 0.0
        var background = 0.0
        for (b in 0 until BANDS) {
            total += slow[b]
            background += floor[b]
        }
        val v = FloatArray(BANDS)
        for (b in 0 until BANDS) {
            val clean = max(0.0, e[b] - 1.5 * floor[b])
            val ref = 0.5 * slow[b] + 0.5 * total / BANDS + 3.0 * floor[b] + 1e-9
            v[b] = ((clean / ref + 0.05).pow(0.25) - FLOOR_ROOT).toFloat()
        }
        val snr = 10 * log10(power + 1e-9) - 10 * log10(background + 1e-9)

        history.addLast(v)
        if (history.size > 7) history.removeFirst()
        val mid = history[max(0, history.size - 4)]
        val first = history.first()
        var mean = 0.0
        for (b in 0 until BANDS) mean += mid[b]
        mean /= BANDS
        val x = FloatArray(FRAME_DIM)
        var n = 0.0
        for (b in 0 until BANDS) {
            x[b] = (mid[b] - mean * 0.7).toFloat()
            x[BANDS + b] = (0.6 * (v[b].toDouble() - first[b])).toFloat()
            n += x[b].toDouble() * x[b] + x[BANDS + b].toDouble() * x[BANDS + b]
        }
        // Softly normalised, so silence stays near zero.
        n = 1 / sqrt(n + 0.15)
        for (i in 0 until FRAME_DIM) x[i] = (x[i] * n).toFloat()

        top = max(snr, top - 0.03)
        onFrame(Frame(t++, x, snr, min(0.07, max(0.0, 20 - top) * 0.012)))
    }

    private fun fft() {
        val n = size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val r = re[i]; re[i] = re[j]; re[j] = r
                val m = im[i]; im[i] = im[j]; im[j] = m
            }
        }
        var s = 2
        while (s <= n) {
            val half = s shr 1
            val step = n / s
            for (k in 0 until half) {
                val c = cosT[k * step]
                val d = sinT[k * step]
                var i = k
                while (i < n) {
                    val h = i + half
                    val x = re[h] * c - im[h] * d
                    val y = re[h] * d + im[h] * c
                    re[h] = (re[i] - x).toFloat()
                    im[h] = (im[i] - y).toFloat()
                    re[i] = (re[i] + x).toFloat()
                    im[i] = (im[i] + y).toFloat()
                    i += s
                }
            }
            s = s shl 1
        }
    }

    private companion object {
        val FLOOR_ROOT = 0.05.pow(0.25)

        /** Blocks of 0.4 s. Shorter, and a long dhikr said in one breath is taken for background. */
        const val QUIET_BLOCKS = 10
    }
}

/** Start and end of each spoken stretch; a stretch ends after [gap] frames of quiet. */
class SpeechFinder(private val gap: Int, private val min: Int = 22, private val onEnd: (List<Frame>) -> Unit) {
    private var frames = ArrayList<Frame>()
    private var quiet = 0
    private var on = false
    private var peak = 0.0

    /** Frames in the stretch being heard now. */
    val length: Int get() = frames.size

    fun push(f: Frame) {
        if (f.snr > max(9.0, if (on) peak - 26 else 0.0)) {
            on = true
            quiet = 0
            peak = max(peak, f.snr)
        } else {
            quiet++
        }
        if (!on) return
        frames.add(f)
        if (quiet < gap) return
        val stretch = frames.subList(0, frames.size - quiet + 3)
        on = false
        frames = ArrayList()
        peak = 0.0
        if (stretch.size >= min) onEnd(stretch)
    }
}

/** One match: how far it was from the example (0 = identical) and the frames it covered. */
class Hit(val score: Double, val from: Int, val end: Int)

/** One learnt example laid along the stream: for each of its frames, the best way to have got there by now. */
private class Track(val example: Array<FloatArray>) {
    val size = example.size
    private val energy = DoubleArray(size) { energyOf(example[it]) }
    private val cost = DoubleArray(size) { Double.POSITIVE_INFINITY }
    private val weight = DoubleArray(size)
    private val start = IntArray(size)

    /** Mean distance of the best full match ending at the last frame pushed, and where it began. */
    var score = Double.POSITIVE_INFINITY
        private set
    var from = 0
        private set

    /** Takes one frame. Matches may not begin before [earliest]. */
    fun push(x: FloatArray, energyOfX: Double, now: Int, earliest: Int) {
        // Right to left, so the entries before j still hold the previous frame.
        for (j in size - 1 downTo 0) {
            val d = distance(x, example[j])
            // Quiet frames weigh almost nothing, so a pause can't make a match look better.
            val w = max(energyOfX, energy[j]) + 0.02
            var bestCost = Double.POSITIVE_INFINITY
            var bestWeight = w
            var bestStart = now
            var bestMean = Double.POSITIVE_INFINITY
            for (step in 0..3) {
                val k = j - step
                if (k < 0) break
                if (cost[k] == Double.POSITIVE_INFINITY || start[k] < earliest) continue
                val c = cost[k] + d + STEP_COST[step]
                val l = weight[k] + w
                if (c / l < bestMean) {
                    bestMean = c / l
                    bestCost = c
                    bestWeight = l
                    bestStart = start[k]
                }
            }
            if (j < 3 && now >= earliest) {
                val c = d + j * STEP_COST[2]
                if (c / w < bestMean) {
                    bestCost = c
                    bestWeight = w
                    bestStart = now
                }
            }
            cost[j] = bestCost
            weight[j] = bestWeight
            start[j] = bestStart
        }
        score = Double.POSITIVE_INFINITY
        for (j in size - 1 downTo max(0, size - 3)) {
            val length = now - start[j] + 1
            if (cost[j] == Double.POSITIVE_INFINITY || length < max(18.0, size * 0.33) || length > size * 2.6) continue
            val mean = cost[j] / weight[j] + (size - 1 - j) * 0.004
            if (mean < score) {
                score = mean
                from = start[j]
            }
        }
    }

    /** True when the sound since [hitFrom] fits the beginning of this example better than [limit]. */
    fun isInside(hitFrom: Int, limit: Double): Boolean =
        ((size * 0.15).toInt() until (size * 0.85).toInt()).any { j ->
            cost[j] != Double.POSITIVE_INFINITY && start[j] <= hitFrom + 15 && cost[j] / weight[j] < limit
        }

    companion object {
        /** Price of staying on the same example frame, moving on by one, and skipping one or two. */
        private val STEP_COST = doubleArrayOf(0.06, 0.0, 0.04, 0.1)

        fun energyOf(a: FloatArray): Double {
            var s = 0.0
            for (v in a) s += v.toDouble() * v
            return s
        }

        private fun distance(a: FloatArray, b: FloatArray): Double {
            var s = 0f
            for (i in 0 until FRAME_DIM) {
                val d = a[i] - b[i]
                s += d * d
            }
            return s * 0.5
        }
    }
}

/** Fires [onHit] at each match in a live stream, about a tenth of a second after it ends. */
class Matcher(examples: List<Array<FloatArray>>, var limit: Double, private val onHit: (Hit) -> Unit) {
    private val tracks = examples.map { Track(it) }
    private var best: Hit? = null

    /** A match may not begin before this frame: the end of the previous one. */
    private var earliest = Int.MIN_VALUE

    fun push(x: FloatArray, now: Int, ease: Double = 0.0) {
        val energy = Track.energyOf(x)
        for (track in tracks) track.push(x, energy, now, earliest)
        val closest = tracks.minBy { it.score }
        val b = best
        if (closest.score < limit + ease && (b == null || closest.score < b.score - 0.004) && !stillInside(closest)) {
            best = Hit(closest.score, closest.from, now)
        }
        // Wait a moment for a better ending before the match counts.
        best?.let {
            if (now - it.end >= SETTLE_FRAMES) {
                best = null
                earliest = it.end - 4
                onHit(it)
            }
        }
    }

    /**
     * Part of a long phrase, said slowly, can pass for a whole one said fast. It gives itself away: the same
     * sound also fits the beginning of an example, and clearly better.
     */
    private fun stillInside(match: Track) = tracks.any { it.isInside(match.from, match.score - 0.05) }

    private companion object {
        const val SETTLE_FRAMES = 12
    }
}

/** Every match of [examples] in [frames], as if they had just been heard. */
fun scan(examples: List<Array<FloatArray>>, frames: List<Frame>, limit: Double): List<Hit> {
    val hits = ArrayList<Hit>()
    val m = Matcher(examples, limit) { hits += it }
    frames.forEachIndexed { i, f -> m.push(f.x, i, f.ease) }
    val silence = FloatArray(FRAME_DIM)
    for (i in 0 until 14) m.push(silence, frames.size + i)
    return hits
}

fun List<Frame>.shape(): Array<FloatArray> = Array(size) { this[it].x }

class Learning(val pattern: VoicePattern?, val heard: Int)

/** How far the examples of one phrase sit from each other sets how strict the counting is. */
private fun limitFor(examples: List<Array<FloatArray>>, from: Int, range: ClosedFloatingPointRange<Double>): Double {
    val spread = (from until examples.size).maxOfOrNull { i ->
        val others = examples.filterIndexed { k, _ -> k != i }
        scan(others, examples[i].asFrames(), 9.0).minOfOrNull { it.score } ?: 0.0
    } ?: 0.0
    return (spread * 1.35).coerceIn(range)
}

fun Array<FloatArray>.asFrames(): List<Frame> = mapIndexed { t, x -> Frame(t, x, 0.0, 0.0) }

/** A pattern from single examples alone. */
fun learnPattern(solo: List<Array<FloatArray>>) = VoicePattern(solo, limitFor(solo, 0, 0.3..0.36))

/**
 * [solo]: examples said one at a time. [run]: [n] repeats said in the person's own rhythm.
 * Splits the run into the repeats that explain it best and, if that gives [n], keeps them as further
 * examples: that is how this person sounds at speed.
 */
fun learnPattern(solo: List<Array<FloatArray>>, run: List<Frame>, n: Int): Learning {
    val candidates = candidates(solo, run)
    val readings = LOOSENESS.map { split(candidates, run.size, n, it) }
    val repeats = readings.filter { it.repeats.size == n }.minByOrNull { r -> r.repeats.sumOf { it.score } }?.repeats
        ?: return Learning(null, readings.first().heard)
    // In an unbroken run each repeat starts where the last one ended.
    val all = repeats.mapIndexed { i, h ->
        val previous = if (i > 0) repeats[i - 1].end + 1 else -99
        val start = if (h.from - previous < 15) max(previous, h.from - 15) else h.from
        run.subList(max(0, start), h.end + 1).shape()
    }
    val middle = all.map { it.size }.sorted()[n / 2]
    val cut = all.filter { it.size > middle * 0.7 && it.size < middle * 1.5 }
    val examples = solo + cut
    return Learning(VoicePattern(examples, limitFor(examples, solo.size, 0.3..0.34)), n)
}

/** Everything in [run] that could be a repeat, whole or not, in order of where it ends. */
private fun candidates(solo: List<Array<FloatArray>>, run: List<Frame>): List<Hit> {
    val tracks = solo.map { Track(it) }
    val out = ArrayList<Hit>()
    run.forEachIndexed { t, f ->
        val energy = Track.energyOf(f.x)
        for (track in tracks) {
            track.push(f.x, energy, t, 0)
            if (track.score < LOOSENESS.max()) out += Hit(track.score, track.from, t)
        }
    }
    return out
}

private class Reading(val repeats: List<Hit>, val heard: Int)

/**
 * The best way to read a run of [frames] as repeats. Unlike the live count it can look ahead: a stretch is
 * worth more the longer it is and the closer it fits, so whole phrases win over parts. The person was asked
 * for [n], so [n] is taken when it explains the run nearly as well as the best number does.
 */
private fun split(candidates: List<Hit>, frames: Int, n: Int, loosest: Double): Reading {
    val most = n + 3
    // value[k][t]: what the best k repeats ending before frame t are worth; last[k][t]: the final one of them.
    val value = Array(most + 1) { k -> DoubleArray(frames + 1) { if (k == 0) 0.0 else Double.NEGATIVE_INFINITY } }
    val last = Array(most + 1) { arrayOfNulls<Hit>(frames + 1) }
    var next = 0
    for (t in 1..frames) {
        for (k in 1..most) {
            value[k][t] = value[k][t - 1]
            last[k][t] = last[k][t - 1]
        }
        while (next < candidates.size && candidates[next].end < t) {
            val c = candidates[next++]
            val worth = (c.end - c.from + 1) * (loosest - c.score)
            if (worth <= 0) continue
            for (k in 1..most) {
                val total = value[k - 1][c.from] + worth
                if (total > value[k][t]) {
                    value[k][t] = total
                    last[k][t] = c
                }
            }
        }
    }
    val heard = (0..most).maxBy { value[it][frames] }
    val count = if (value[n][frames] > 0 && value[n][frames] >= value[heard][frames] * 0.97) n else heard
    val repeats = ArrayList<Hit>()
    var t = frames
    for (k in count downTo 1) {
        val h = last[k][t] ?: break
        repeats += h
        t = h.from
    }
    return Reading(repeats.reversed(), heard)
}

/** How far a repeat in a run may be from the single examples; tried in this order. */
private val LOOSENESS = doubleArrayOf(0.42, 0.38, 0.48, 0.55)
