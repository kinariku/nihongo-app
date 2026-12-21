package works.mawaru.nihongo.audio

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.security.MessageDigest

/**
 * レッスンの声。chibi-tts で端末の中で作って files/lesson-audio/ にためておく（2回目からはすぐ鳴る）。
 * 同じ文・同じ声なら同じファイル。
 */
class LessonAudio(context: Context, private val voice: ChibiVoice) {
    private val dir = File(context.applicationContext.filesDir, "lesson-audio").apply { mkdirs() }
    private val lock = Mutex()

    /** ふだんの声と、場面の相手の声 */
    val mainVoice: String get() = voice.voices.getOrNull(0) ?: "mio"
    val otherVoice: String get() = voice.voices.getOrNull(1) ?: mainVoice

    private fun file(text: String, name: String): File {
        val hash = MessageDigest.getInstance("SHA-1").digest("$name|$text".toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(dir, "$hash.wav")
    }

    /** もう作ってあれば、そのファイル */
    fun cached(text: String, name: String = mainVoice): File? =
        file(text, name).takeIf { it.exists() && it.length() > 0 }

    /** 声のファイル。なければ作る（1つずつ順に）。作れなければ null */
    suspend fun get(text: String, name: String = mainVoice): File? {
        if (text.isBlank()) return null
        cached(text, name)?.let { return it }
        return lock.withLock {
            cached(text, name) ?: run {
                val f = file(text, name)
                val tmp = File(dir, f.name + ".tmp")
                val ms = voice.speak(text, null, name, tmp)
                if (ms != null && tmp.exists() && tmp.length() > 0 && tmp.renameTo(f)) f else {
                    tmp.delete()
                    null
                }
            }
        }
    }
}
