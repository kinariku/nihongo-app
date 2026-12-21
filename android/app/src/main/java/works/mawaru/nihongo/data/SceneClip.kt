package works.mawaru.nihongo.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * カードの「実際の場面」。YouTube の動画の一部（start〜end 秒）を、公式の埋め込みプレーヤーで流す。
 * 動画そのものは持たない（YouTube の決まりで、保存や切り出しはしない）。持つのは動画の番号と区間だけ。
 * title と channel は作る人が「公式の動画か」を確かめるためと、カードの下に出所を出すため。
 */
data class SceneClip(
    val videoId: String,
    val start: Double,
    val end: Double,
    val title: String = "",
    val channel: String = "",
) {
    val length: Double get() = end - start
    val watchUrl: String get() = "https://www.youtube.com/watch?v=$videoId&t=${start.toInt()}s"

    fun toJson(): JSONObject = JSONObject().apply {
        put("videoId", videoId)
        put("start", round(start))
        put("end", round(end))
        put("title", title)
        put("channel", channel)
    }

    companion object {
        /** 区間は 1〜15 秒。それより長いと GIF のようではなくなる */
        const val MIN_LEN = 0.8
        const val MAX_LEN = 15.0

        private val ID = Regex("^[A-Za-z0-9_-]{11}$")

        fun fromJson(o: JSONObject?): SceneClip? {
            if (o == null) return null
            val id = o.optString("videoId")
            if (!ID.matches(id)) return null
            val s = o.optDouble("start", 0.0)
            val e = o.optDouble("end", 0.0)
            if (e - s < MIN_LEN) return null
            return SceneClip(id, s, e, o.optString("title"), o.optString("channel"))
        }

        private fun round(x: Double) = Math.round(x * 10) / 10.0

        /**
         * 貼られた文字から動画の番号と、あれば開始の秒（t=）を取り出す。
         * youtube.com/watch?v= ・ youtu.be/ ・ /shorts/ ・ /embed/ ・ /live/ ・ 番号だけ、に対応。
         */
        fun parse(text: String): Pair<String, Double?>? {
            val t = text.trim()
            if (ID.matches(t)) return t to null
            val m = Regex("""(?:v=|youtu\.be/|/shorts/|/embed/|/live/)([A-Za-z0-9_-]{11})""").find(t) ?: return null
            val time = Regex("""[?&#](?:t|start)=([0-9hms.]+)""").find(t)?.groupValues?.get(1)?.let(::seconds)
            return m.groupValues[1] to time
        }

        /** 1m23s・83・83.5 を秒に */
        private fun seconds(s: String): Double? {
            s.toDoubleOrNull()?.let { return it }
            val m = Regex("""(?:(\d+)h)?(?:(\d+)m)?(?:(\d+)s)?""").matchEntire(s) ?: return null
            val (h, mi, se) = m.destructured
            if (h.isEmpty() && mi.isEmpty() && se.isEmpty()) return null
            return (h.toIntOrNull() ?: 0) * 3600.0 + (mi.toIntOrNull() ?: 0) * 60.0 + (se.toIntOrNull() ?: 0)
        }

        /** 動画の題名とチャンネル名（YouTube の oEmbed）。IO スレッドで呼ぶ。取れなければ null */
        fun lookup(videoId: String): Pair<String, String>? = try {
            val u = "https://www.youtube.com/oembed?format=json&url=" +
                URLEncoder.encode("https://www.youtube.com/watch?v=$videoId", "UTF-8")
            val c = URL(u).openConnection() as HttpURLConnection
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            try {
                if (c.responseCode != 200) null
                else JSONObject(c.inputStream.bufferedReader().use { it.readText() }).let {
                    it.optString("title") to it.optString("author_name")
                }
            } finally {
                c.disconnect()
            }
        } catch (_: Exception) {
            null
        }

        /** 作る人が YouTube で探すためのページ（YouTube のアプリかブラウザで開く） */
        fun searchUrl(phrase: String): String =
            "https://www.youtube.com/results?search_query=" + URLEncoder.encode(phrase.trim(), "UTF-8")

        fun format(sec: Double): String {
            val t = Math.round(sec * 10) / 10.0
            val m = (t / 60).toInt()
            val s = t - m * 60
            return "%d:%04.1f".format(m, s)
        }
    }
}
