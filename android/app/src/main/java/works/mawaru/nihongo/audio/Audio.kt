package works.mawaru.nihongo.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.File

/** 声を録る。m4a（AAC）で files/audio/ に書く */
class Recorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var startedAt = 0L
    var file: File? = null
        private set
    var recording by mutableStateOf(false)
        private set

    fun start(to: File): Boolean {
        stop()
        return try {
            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setAudioEncodingBitRate(96_000)
            r.setAudioChannels(1)
            r.setOutputFile(to.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file = to
            startedAt = System.currentTimeMillis()
            recording = true
            true
        } catch (e: Exception) {
            recorder?.release()
            recorder = null
            recording = false
            false
        }
    }

    /** 止めて、録れた長さ（ミリ秒）を返す。短すぎて録れなかったときは 0 */
    fun stop(): Long {
        val r = recorder ?: return 0
        val ms = System.currentTimeMillis() - startedAt
        recorder = null
        recording = false
        return try {
            r.stop()
            ms
        } catch (e: Exception) {
            // 押してすぐ離すと stop が失敗する（中身が空）
            file?.delete()
            0
        } finally {
            r.release()
        }
    }
}

/** 声を鳴らす。続けて鳴らす（お手本 → 自分の声）にも使う */
class Player {
    private var player: MediaPlayer? = null
    /** いま鳴っているファイルのパス（画面で「再生中」を出すため） */
    var playing by mutableStateOf<String?>(null)
        private set

    fun play(file: File?, onDone: () -> Unit = {}) = playAll(listOfNotNull(file), onDone)

    fun playAll(files: List<File>, onDone: () -> Unit = {}) {
        stop()
        val queue = files.filter { it.exists() && it.length() > 0 }.toMutableList()
        fun next() {
            val f = queue.removeFirstOrNull()
            if (f == null) {
                playing = null
                onDone()
                return
            }
            try {
                val mp = MediaPlayer()
                mp.setDataSource(f.absolutePath)
                mp.setOnCompletionListener {
                    it.release()
                    if (player === it) player = null
                    next()
                }
                mp.prepare()
                mp.start()
                player = mp
                playing = f.absolutePath
            } catch (e: Exception) {
                next()
            }
        }
        next()
    }

    fun stop() {
        player?.let {
            runCatching { it.stop() }
            it.release()
        }
        player = null
        playing = null
    }
}

@Composable
fun rememberPlayer(): Player {
    val p = remember { Player() }
    DisposableEffect(p) { onDispose { p.stop() } }
    return p
}

@Composable
fun rememberRecorder(): Recorder {
    val context = LocalContext.current
    val r = remember { Recorder(context) }
    DisposableEffect(r) { onDispose { r.stop() } }
    return r
}
