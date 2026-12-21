package works.mawaru.nihongo.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** 声の高さの線。t=秒、st=その人の真ん中からの半音。声のない所で線が切れる */
class PitchPoint(val t: Float, val st: Float)
class PitchTrack(val runs: List<List<PitchPoint>>) {
    val start get() = runs.firstOrNull()?.firstOrNull()?.t ?: 0f
    val end get() = runs.lastOrNull()?.lastOrNull()?.t ?: 0f
}

object PitchAnalyzer {
    /** 録音（m4a）もお手本（wav）も、ここでモノラルの PCM にして線を出す */
    suspend fun track(file: File): PitchTrack? = withContext(Dispatchers.Default) {
        runCatching { decode(file)?.let { (x, sr) -> analyze(x, sr) } }.getOrNull()
    }

    private fun decode(file: File): Pair<FloatArray, Int>? {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(file.absolutePath)
            val ti = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return null
            ex.selectTrack(ti)
            val fmt = ex.getTrackFormat(ti)
            var sr = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(fmt, null, null, 0)
            codec.start()
            val out = ArrayList<Float>(sr * 4)
            val info = MediaCodec.BufferInfo()
            var inDone = false
            var outDone = false
            try {
                while (!outDone) {
                    if (!inDone) {
                        val i = codec.dequeueInputBuffer(10_000)
                        if (i >= 0) {
                            val buf = codec.getInputBuffer(i)!!
                            val n = ex.readSampleData(buf, 0)
                            if (n < 0) {
                                codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inDone = true
                            } else {
                                codec.queueInputBuffer(i, 0, n, ex.sampleTime, 0)
                                ex.advance()
                            }
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val f = codec.outputFormat
                            sr = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        o >= 0 -> {
                            val buf = codec.getOutputBuffer(o)!!.order(ByteOrder.LITTLE_ENDIAN)
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            val s = buf.asShortBuffer()
                            while (s.remaining() >= ch) {
                                var a = 0f
                                repeat(ch) { a += s.get() / 32768f }
                                out.add(a / ch)
                            }
                            codec.releaseOutputBuffer(o, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                        }
                    }
                    if (out.size > sr * 20) break // 20秒より長い録音は使わない
                }
            } finally {
                codec.stop()
                codec.release()
            }
            return out.toFloatArray() to sr
        } finally {
            ex.release()
        }
    }

    /** YIN のやり方で 10ms ごとの声の高さを取り、その人の真ん中からの半音にする */
    fun analyze(x: FloatArray, sr: Int): PitchTrack {
        val dn = maxOf(1, (sr / 16000f).roundToInt())
        val fs = sr.toFloat() / dn
        val n = x.size / dn
        val y = FloatArray(n) { i -> var a = 0f; for (k in 0 until dn) a += x[i * dn + k]; a / dn }
        val w = (fs * 0.04f).roundToInt()
        val h = (fs * 0.01f).roundToInt()
        val lo = (fs / 500f).toInt()
        val hi = (fs / 70f).toInt() + 1
        val starts = ArrayList<Int>()
        val energy = ArrayList<Float>()
        var mx = 0f
        var s = 0
        while (s + w + hi < n) {
            var e = 0f
            for (i in 0 until w) e += y[s + i] * y[s + i]
            val r = sqrt(e / w)
            starts.add(s); energy.add(r); if (r > mx) mx = r
            s += h
        }
        val d = FloatArray(hi + 1)
        val f0 = FloatArray(starts.size)
        for ((fi, st) in starts.withIndex()) {
            if (energy[fi] <= mx * 0.08f) continue
            for (tau in 1..hi) {
                var a = 0f
                for (i in 0 until w) { val v = y[st + i] - y[st + i + tau]; a += v * v }
                d[tau] = a
            }
            var run = 0f
            for (tau in 1..hi) { run += d[tau]; d[tau] = if (run > 0f) d[tau] * tau / run else 1f }
            var best = -1
            var tau = lo
            while (tau < hi) {
                if (d[tau] < 0.15f) {
                    while (tau + 1 < hi && d[tau + 1] < d[tau]) tau++
                    best = tau; break
                }
                tau++
            }
            if (best > 0) {
                val a = d[best - 1]; val b = d[best]; val c = d[best + 1]
                val den = a - 2 * b + c
                val p = if (den != 0f) 0.5f * (a - c) / den else 0f
                f0[fi] = fs / (best + p)
            }
        }
        val voiced = f0.filter { it > 0f }.sorted()
        if (voiced.size < 5) return PitchTrack(emptyList())
        val med = voiced[voiced.size / 2]
        val semi = f0.map { if (it > 0f) (12f * ln(it / med) / ln(2f)) else null }
        fun window(src: List<Float?>, i: Int, r: Int) = src.subList(maxOf(0, i - r), minOf(src.size, i + r + 1)).filterNotNull().sorted()
        val clean = semi.mapIndexed { i, v -> if (v == null) null else { val nb = window(semi, i, 3); if (abs(v - nb[nb.size / 2]) > 6f) null else v } }
        val smooth = clean.mapIndexed { i, v -> if (v == null) null else window(clean, i, 2).let { it[it.size / 2] } }
        val runs = ArrayList<List<PitchPoint>>()
        var cur = ArrayList<PitchPoint>()
        smooth.forEachIndexed { i, v ->
            if (v == null) { if (cur.isNotEmpty()) runs.add(cur); cur = ArrayList() }
            else cur.add(PitchPoint(starts[i] / fs, v))
        }
        if (cur.isNotEmpty()) runs.add(cur)
        return PitchTrack(runs.filter { it.size >= 4 })
    }
}
