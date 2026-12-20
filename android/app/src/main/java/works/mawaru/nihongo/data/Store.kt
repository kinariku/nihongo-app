package works.mawaru.nihongo.data

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.util.UUID

/**
 * この端末の中の保存先。カードと進み具合は JSON、声は files/audio/ の m4a。
 * サーバーがなくても、これだけで全部動く。サーバーがあるときは、ここが手元のコピー（すぐ鳴らせて、電波がなくても使える）。
 */
class LocalStore(private val context: Context) {
    private val dir: File get() = context.filesDir
    val audioDir: File get() = File(dir, "audio").apply { mkdirs() }
    private val cardsFile get() = File(dir, "cards.json")
    private val progressFile get() = File(dir, "progress.json")
    private val prefs = context.getSharedPreferences("my100", Context.MODE_PRIVATE)

    fun loadCards(): List<Card> = runCatching {
        val a = JSONArray(cardsFile.readText())
        List(a.length()) { Card.fromJson(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    fun saveCards(cards: List<Card>) {
        val a = JSONArray()
        cards.forEach { a.put(it.toLocalJson()) }
        writeAtomic(cardsFile, a.toString())
    }

    fun loadProgress(): Map<String, Progress> = runCatching {
        val a = JSONArray(progressFile.readText())
        List(a.length()) { Progress.fromJson(a.getJSONObject(it)) }.associateBy { it.cardId }
    }.getOrDefault(emptyMap())

    fun saveProgress(progress: Map<String, Progress>) {
        val a = JSONArray()
        progress.values.forEach { a.put(it.toJson()) }
        writeAtomic(progressFile, a.toString())
    }

    private fun writeAtomic(file: File, text: String) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }

    /** 新しい録音のファイル（名前だけ決める）。自動の声は wav */
    fun newAudioFile(ext: String = "m4a"): File = File(audioDir, "${UUID.randomUUID()}.$ext")

    fun audio(name: String?): File? = name?.let { File(audioDir, it) }?.takeIf { it.exists() && it.length() > 0 }

    /** 学ぶ人の端末を見分ける番号（ログインの代わり）。最初に1回だけ作る */
    val deviceId: String
        get() = prefs.getString("deviceId", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("deviceId", it).apply()
        }

    /** 作る人の鍵（サーバーがあるときだけ使う） */
    var creatorKey: String
        get() = prefs.getString("creatorKey", "") ?: ""
        set(v) = prefs.edit().putString("creatorKey", v.trim()).apply()

    /** 自動の声でいつも使う声 */
    var voice: String
        get() = prefs.getString("voice", "mio") ?: "mio"
        set(v) = prefs.edit().putString("voice", v).apply()

    var lastSync: Long
        get() = prefs.getLong("lastSync", 0)
        set(v) = prefs.edit().putLong("lastSync", v).apply()
}
