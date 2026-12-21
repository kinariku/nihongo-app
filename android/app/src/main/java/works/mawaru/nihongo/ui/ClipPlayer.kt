package works.mawaru.nihongo.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import works.mawaru.nihongo.data.SceneClip
import works.mawaru.uikit.theme.Mw

/**
 * YouTube の公式埋め込みプレーヤー（IFrame Player API）を WebView で出す。
 * YouTube の決まり（Required Minimum Functionality）に合わせて：
 *  - プレーヤーの上には何も重ねない（ボタンは下に置く）
 *  - 大きさは 200×200 以上
 *  - 自動で流すのは半分より多く見えているときだけ。画面に1つだけ
 *  - Referer はアプリの ID（https://works.mawaru.nihongo）
 */
class ClipController {
    internal var web: WebView? = null
    var ready by mutableStateOf(false)
        internal set
    var playing by mutableStateOf(false)
        internal set
    /** いまの位置（秒）。edit のときだけ動く */
    var time by mutableDoubleStateOf(0.0)
        internal set
    /** 0 でなければ YouTube のエラー番号（101・150 は埋め込みが許されていない動画） */
    var error by mutableIntStateOf(0)
        internal set

    private fun js(code: String) {
        web?.post { web?.evaluateJavascript(code, null) }
    }

    fun play() = js("play()")
    fun pause() = js("pause()")
    fun setMuted(m: Boolean) = js("setMuted($m)")
    fun seek(t: Double) = js("seek($t)")
    fun setRange(start: Double, end: Double, loop: Boolean) = js("setRange($start,$end,$loop)")
}

private const val REFERER = "https://works.mawaru.nihongo/"

@SuppressLint("SetJavaScriptEnabled")
private fun makeWeb(context: Context, c: ClipController, clip: SceneClip, mode: String, muted: Boolean): WebView {
    val main = Handler(Looper.getMainLooper())
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        // アプリの中では音つきで自動再生できる（ブラウザと違ってタップが要らない）
        settings.mediaPlaybackRequiresUserGesture = false
        setBackgroundColor(android.graphics.Color.BLACK)
        webChromeClient = WebChromeClient()
        addJavascriptInterface(object {
            @JavascriptInterface fun onReady() { main.post { c.ready = true } }
            @JavascriptInterface fun onState(s: Int) { main.post { c.playing = s == 1 || s == 3 } }
            @JavascriptInterface fun onTime(t: Double) { main.post { c.time = t } }
            @JavascriptInterface fun onError(e: Int) { main.post { c.error = e } }
        }, "Android")
        val html = context.assets.open("clip/player.html").bufferedReader().use { it.readText() }
            .replace(
                "</body>",
                "<script>setup(\"${clip.videoId}\",${clip.start},${clip.end},\"$mode\",$muted)</script></body>",
            )
        loadDataWithBaseURL(REFERER, html, "text/html", "utf-8", null)
        c.web = this
    }
}

/**
 * プレーヤー本体。key が変わる（別の動画になる）と作り直す。
 * wantPlay が true で、半分より多く見えているときだけ流す。
 */
@Composable
fun ClipView(
    clip: SceneClip,
    controller: ClipController,
    mode: String,
    wantPlay: Boolean,
    muted: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var visible by remember { mutableFloatStateOf(0f) }
    var resumed by remember { mutableStateOf(true) }
    val life = LocalLifecycleOwner.current
    DisposableEffect(life) {
        val o = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) resumed = false
            if (e == Lifecycle.Event.ON_RESUME) resumed = true
        }
        life.lifecycle.addObserver(o)
        onDispose { life.lifecycle.removeObserver(o) }
    }
    LaunchedEffect(controller.ready, wantPlay, visible > 0.5f, resumed) {
        if (!controller.ready) return@LaunchedEffect
        if (wantPlay && visible > 0.5f && resumed) controller.play() else controller.pause()
    }
    LaunchedEffect(controller.ready, muted) { if (controller.ready) controller.setMuted(muted) }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        // 16:9。ただし YouTube の決まりで高さも 200 以上
        val h = maxOf(200.dp, maxWidth * 9f / 16f)
        androidx.compose.runtime.key(clip.videoId, mode) {
            AndroidView(
                factory = { makeWeb(context, controller, clip, mode, muted) },
                onRelease = { w ->
                    if (controller.web === w) {
                        controller.web = null
                        controller.ready = false
                        controller.playing = false
                    }
                    w.destroy()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(h)
                    .clip(RoundedCornerShape(16.dp))
                    .onGloballyPositioned { co ->
                        val b = co.boundsInWindow()
                        visible = if (co.size.height > 0) b.height / co.size.height else 0f
                    },
            )
        }
    }
}

/**
 * カードの「実際の場面」。開くと区間を GIF のようにくり返す。
 * 下に出所（チャンネル名）と音のオン・オフ。プレーヤーの上には何も置かない。
 */
@Composable
fun SceneClipCard(clip: SceneClip, start: Boolean, pausedForVoice: Boolean) {
    val c = remember(clip) { ClipController() }
    var muted by remember { mutableStateOf(false) }
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    WhiteCard {
        FieldLabel("In real life")
        androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
        if (c.error != 0) {
            Text(
                "This scene can't be played here anymore.",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.SubText,
            )
            return@WhiteCard
        }
        ClipView(clip, c, mode = "loop", wantPlay = start && !pausedForVoice, muted = muted)
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f).clickable { uri.openUri(clip.watchUrl) }) {
                Text(
                    clip.channel.ifBlank { "YouTube" },
                    style = MaterialTheme.typography.labelLarge,
                    color = Mw.colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (clip.title.isNotBlank()) {
                    Text(
                        clip.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.SubText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            RoundIcon(if (muted) ClipIcons.VolumeOff else ClipIcons.Volume, if (muted) "Sound on" else "Sound off") { muted = !muted }
        }
    }
}

@Composable
internal fun RoundIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        Modifier.size(40.dp).clip(CircleShape).background(AppColors.Inside).clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Mw.colors.ink, modifier = Modifier.size(20.dp))
    }
}

/** 場面まわりのアイコン（Tabler Icons、MIT。AppIcons と同じ線） */
internal object ClipIcons {
    private fun line(name: String, path: String) = ImageVector.Builder(
        name = "Clip.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(path), fill = null, stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()

    val Volume: ImageVector by lazy { line("Volume", "M15 8a5 5 0 0 1 0 8 M17.7 5a9 9 0 0 1 0 14 M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5") }
    val VolumeOff: ImageVector by lazy { line("VolumeOff", "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5 M16 10l4 4m0 -4l-4 4") }
    val Search: ImageVector by lazy { line("Search", "M3 10a7 7 0 1 0 14 0a7 7 0 1 0 -14 0 M21 21l-6 -6") }
    val Repeat: ImageVector by lazy { line("Repeat", "M4 12v-3a3 3 0 0 1 3 -3h13m-3 -3l3 3l-3 3 M20 12v3a3 3 0 0 1 -3 3h-13m3 3l-3 -3l3 -3") }
}
