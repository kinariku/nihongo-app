package works.mawaru.nihongo.audio

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * 端末の中で動く日本語の音声合成（chibi-tts）と、読み・アクセント（chibi-yomi）。
 * simulacra-inc の chibi-runtime（WebAssembly、Apache-2.0）を、画面に出さない WebView で動かす。
 * モデルは APK の assets/chibi/models（ビルドで取る）。なければ最初の1回だけ Hugging Face から取る。
 */
class ChibiVoice(context: Context) {

    /** 読みとアクセント：tokens は ヘンコウヲ/プ'ッシュシマシタ の形（' の後で下がる、/ はアクセントの区切り） */
    data class Reading(val tokens: String, val long: List<Boolean>)

    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<JSONObject>>()
    private val ids = AtomicInteger(0)
    private val ready = CompletableDeferred<Unit>()
    private var web: WebView? = null

    /** 声の名前（chibi-tts の声）。最初は空、読み込めたら入る */
    @Volatile var voices: List<String> = listOf("mio", "yamato")
        private set

    @SuppressLint("SetJavaScriptEnabled")
    private fun start() {
        if (web != null) return
        val w = WebView(app)
        w.settings.javaScriptEnabled = true
        w.settings.allowFileAccess = false
        w.settings.allowContentAccess = false
        w.addJavascriptInterface(Bridge(), "Android")
        w.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val url = request.url
                if (url.host != HOST || url.path?.startsWith("/assets/") != true) return null
                val path = url.path!!.removePrefix("/assets/")
                return try {
                    val stream = app.assets.open(path)
                    WebResourceResponse(mime(path), if (mime(path).startsWith("text/")) "utf-8" else null, stream).apply {
                        responseHeaders = mapOf("Access-Control-Allow-Origin" to "*")
                    }
                } catch (e: Exception) {
                    WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), "".byteInputStream())
                }
            }
        }
        w.loadUrl("https://$HOST/assets/chibi/index.html")
        web = w
    }

    private fun mime(path: String): String = when (path.substringAfterLast('.').lowercase()) {
        "html" -> "text/html"
        "mjs", "js" -> "text/javascript"
        "wasm" -> "application/wasm"
        "tsv", "txt" -> "text/plain"
        "json" -> "application/json"
        else -> "application/octet-stream"
    }

    private inner class Bridge {
        @JavascriptInterface
        fun onReady() {
            ready.complete(Unit)
        }

        @JavascriptInterface
        fun onResult(id: Int, json: String) {
            pending.remove(id)?.complete(runCatching { JSONObject(json) }.getOrElse { JSONObject().put("ok", false).put("error", it.message) })
        }
    }

    private suspend fun call(fn: String, arg: String?, timeoutMs: Long): JSONObject? {
        withContext(Dispatchers.Main) { start() }
        if (withTimeoutOrNull(15_000) { ready.await() } == null) return null
        val id = ids.incrementAndGet()
        val result = CompletableDeferred<JSONObject>()
        pending[id] = result
        val js = if (arg == null) "window.chibi.$fn($id)" else "window.chibi.$fn($id, $arg)"
        main.post { web?.evaluateJavascript(js, null) }
        val r = withTimeoutOrNull(timeoutMs) { result.await() }
        if (r == null) pending.remove(id)
        return r
    }

    /** 先に読み込んでおく（最初の1回はモデルを開くので少し時間がかかる） */
    suspend fun warm(): Boolean {
        val r = call("warm", null, 60_000) ?: return false
        r.optJSONArray("voices")?.let { a -> voices = List(a.length()) { a.getString(it) } }
        return r.optBoolean("ok")
    }

    /** 日本語の文 → 読みとアクセント。読めなければ null */
    suspend fun read(text: String): Reading? {
        if (text.isBlank()) return null
        val r = call("read", JSONObject.quote(text), 60_000) ?: return null
        if (!r.optBoolean("ok")) {
            Log.w(TAG, "read: ${r.optString("error")}")
            return null
        }
        val longs = r.optJSONArray("long") ?: JSONArray()
        return Reading(r.optString("tokens"), List(longs.length()) { longs.optBoolean(it) })
    }

    /**
     * 声を作って [out]（WAV）に書く。reading を渡すとその読み（PT）で話す。返り値は長さ（ミリ秒）、失敗は null。
     * text は文の終わり（。？！）を見るのにも使う。
     */
    suspend fun speak(text: String, reading: Reading?, voice: String, out: File): Long? {
        val arg = JSONObject().put("text", text).put("voice", voice)
        if (reading != null) {
            arg.put("reading", reading.tokens)
            arg.put("long", JSONArray(reading.long))
        }
        val r = call("speak", arg.toString(), 60_000) ?: return null
        if (!r.optBoolean("ok")) {
            Log.w(TAG, "speak: ${r.optString("error")}")
            return null
        }
        r.optJSONArray("voices")?.let { a -> voices = List(a.length()) { a.getString(it) } }
        val bytes = Base64.decode(r.getString("wav"), Base64.DEFAULT)
        withContext(Dispatchers.IO) { out.writeBytes(bytes) }
        return r.optLong("ms")
    }

    fun destroy() {
        main.post {
            web?.destroy()
            web = null
        }
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val TAG = "ChibiVoice"
    }
}
