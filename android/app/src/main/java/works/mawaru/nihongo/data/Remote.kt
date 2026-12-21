package works.mawaru.nihongo.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cloudflare の Worker（worker/）との通信。
 *   読む：アプリの鍵（X-App-Key）
 *   書く（カード・声）：作る人の鍵（Authorization: Bearer）
 *   進み具合：アプリの鍵＋端末の番号
 * 呼ぶ側で IO スレッドに載せる。
 */
class Remote(private val base: String, private val appKey: String) {

    class HttpError(val code: Int, message: String) : IOException("HTTP $code: $message")

    private fun open(path: String, method: String, creatorKey: String? = null): HttpURLConnection {
        val c = URL(base.trimEnd('/') + path).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.setRequestProperty("X-App-Key", appKey)
        if (creatorKey != null) c.setRequestProperty("Authorization", "Bearer $creatorKey")
        return c
    }

    private fun HttpURLConnection.readBody(): String {
        val code = responseCode
        val stream = if (code in 200..299) inputStream else errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw HttpError(code, text.take(200))
        return text
    }

    private fun sendJson(path: String, method: String, body: String, creatorKey: String? = null): String {
        val c = open(path, method, creatorKey)
        try {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.outputStream.use { it.write(body.toByteArray()) }
            return c.readBody()
        } finally {
            c.disconnect()
        }
    }

    /** 作る人の鍵が正しいか */
    fun checkCreator(creatorKey: String): Boolean {
        val c = open("/api/creator", "GET", creatorKey)
        return try { c.responseCode == 200 } finally { c.disconnect() }
    }

    /** since（ミリ秒）より後に変わったカード。消したカードも deleted=true で来る */
    fun pullCards(since: Long): Pair<List<Card>, Long> {
        val c = open("/api/cards?since=$since", "GET")
        try {
            val o = JSONObject(c.readBody())
            val a = o.getJSONArray("cards")
            val cards = List(a.length()) { Card.fromJson(a.getJSONObject(it)).copy(dirty = false) }
            return cards to o.optLong("now", System.currentTimeMillis())
        } finally {
            c.disconnect()
        }
    }

    fun pushCard(card: Card, creatorKey: String) {
        sendJson("/api/cards/${card.id}", "PUT", card.toRemoteJson().toString(), creatorKey)
    }

    /** 声を置く。返り値はサーバーでの置き場所（audioKey） */
    fun pushAudio(cardId: String, slot: String, file: File, creatorKey: String): String {
        val c = open("/api/audio/$cardId/$slot", "PUT", creatorKey)
        try {
            c.doOutput = true
            c.setRequestProperty("Content-Type", if (file.extension == "wav") "audio/wav" else "audio/mp4")
            c.setFixedLengthStreamingMode(file.length())
            c.outputStream.use { out -> file.inputStream().use { it.copyTo(out) } }
            return JSONObject(c.readBody()).getString("key")
        } finally {
            c.disconnect()
        }
    }

    fun downloadAudio(key: String, to: File) {
        val c = open("/api/audio/$key", "GET")
        try {
            if (c.responseCode !in 200..299) throw HttpError(c.responseCode, "audio")
            val tmp = File(to.parentFile, to.name + ".part")
            c.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            tmp.renameTo(to)
        } finally {
            c.disconnect()
        }
    }

    /** 自動入力。日本語か英語をひとつ送ると、AI が埋めたカードの項目が返る（作る人の鍵が要る） */
    fun fill(text: String, creatorKey: String, fresh: Boolean): AutoFill {
        val c = open("/api/fill", "POST", creatorKey)
        c.readTimeout = 90_000
        try {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            val body = JSONObject().put("text", text).put("fresh", fresh).toString()
            c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull().orEmpty()
                throw HttpError(code, msg.ifBlank { raw.take(120) })
            }
            return AutoFill.fromJson(JSONObject(raw))
        } finally {
            c.disconnect()
        }
    }

    fun pushProgress(deviceId: String, items: Collection<Progress>) {
        val a = JSONArray()
        items.forEach { a.put(it.toJson()) }
        sendJson("/api/progress/$deviceId", "PUT", JSONObject().put("items", a).toString())
    }

    fun pullProgress(deviceId: String): List<Progress> {
        val c = open("/api/progress/$deviceId", "GET")
        try {
            val a = JSONObject(c.readBody()).getJSONArray("items")
            return List(a.length()) { Progress.fromJson(a.getJSONObject(it)) }
        } finally {
            c.disconnect()
        }
    }
}
