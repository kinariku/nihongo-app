package works.mawaru.nihongo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import works.mawaru.nihongo.data.SceneClip
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.ButtonSize
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruTextField
import works.mawaru.uikit.theme.Mw

/**
 * 作る人の画面：カードに「実際の場面」をつける。
 * 1. YouTube でフレーズを探す（YouTube のアプリが開く）
 * 2. 公式の動画のリンクを貼る
 * 3. 見ながら「ここから」「ここまで」を押して区間を決める（0.1 秒ずつ直せる）
 * 4. くり返して確かめる
 */
@Composable
fun SceneClipEditor(phrase: String, clip: SceneClip?, onChange: (SceneClip?) -> Unit) {
    val uri = LocalUriHandler.current
    var link by remember { mutableStateOf(clip?.let { "https://youtu.be/${it.videoId}" } ?: "") }
    val parsed = remember(link) { SceneClip.parse(link) }
    val videoId = parsed?.first
    var title by remember { mutableStateOf(clip?.title ?: "") }
    var channel by remember { mutableStateOf(clip?.channel ?: "") }
    var start by remember { mutableDoubleStateOf(clip?.start ?: 0.0) }
    var end by remember { mutableDoubleStateOf(clip?.end ?: 0.0) }
    var looping by remember { mutableStateOf(false) }
    val c = remember(videoId) { ClipController() }

    // 新しい動画を貼ったら、題名とチャンネル名を取る
    LaunchedEffect(videoId) {
        if (videoId == null) return@LaunchedEffect
        if (videoId != clip?.videoId) {
            start = 0.0
            end = 3.0
            title = ""
            channel = ""
            looping = false
        }
        withContext(Dispatchers.IO) { SceneClip.lookup(videoId) }?.let { (ti, ch) ->
            title = ti
            channel = ch
        }
    }
    // リンクに t=（開始の秒）があれば、そこを「ここから」にする
    val linkT = parsed?.second
    LaunchedEffect(videoId, linkT) {
        if (videoId == null || linkT == null || (videoId == clip?.videoId && linkT == clip?.start)) return@LaunchedEffect
        start = linkT
        end = linkT + 3.0
        c.seek(linkT)
    }

    val len = end - start
    val valid = videoId != null && len >= SceneClip.MIN_LEN && len <= SceneClip.MAX_LEN
    LaunchedEffect(videoId, start, end, title, channel) {
        if (videoId == null) return@LaunchedEffect
        if (valid) onChange(SceneClip(videoId, start, end, title, channel))
    }

    WhiteCard {
        FieldLabel("実際の場面（YouTube）")
        Text(
            "そのフレーズを言っている場面を、公式の動画から数秒だけ選びます。カードを開くとくり返し流れます。",
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.SubText,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            MawaruButton(
                "YouTubeで「${phrase.trim().ifBlank { "…" }.take(12)}」を探す",
                onClick = { if (phrase.isNotBlank()) uri.openUri(SceneClip.searchUrl(phrase)) },
                kind = ButtonKind.Secondary,
                size = ButtonSize.Small,
                icon = ClipIcons.Search,
                enabled = phrase.isNotBlank(),
            )
        }
        Spacer(Modifier.height(10.dp))
        MawaruTextField(
            value = link,
            onValueChange = { link = it },
            label = "動画のリンク",
            placeholder = "https://youtu.be/…",
        )
        if (link.isNotBlank() && videoId == null) {
            Note("YouTube の動画のリンクを貼ってください")
        }
        if (videoId == null) return@WhiteCard

        Spacer(Modifier.height(12.dp))
        if (c.error != 0) {
            Note(
                if (c.error == 101 || c.error == 150) "この動画は、持ち主が埋め込みを許していないので使えません"
                else "この動画は流せませんでした（${c.error}）",
            )
        } else {
            ClipView(SceneClip(videoId, start, maxOf(end, start + 1)), c, mode = "edit", wantPlay = false, muted = false)
        }
        if (channel.isNotBlank()) {
            Text(channel, style = MaterialTheme.typography.labelLarge, color = Mw.colors.ink, modifier = Modifier.padding(top = 10.dp))
            if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, maxLines = 2)
            Note("公式のチャンネル（作品や会社のもの）か確かめてください")
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "動画を流しながら、言い始めで「ここから」、言い終わりで「ここまで」",
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.SubText,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Mark("ここから", start, Modifier.weight(1f), onSet = { start = c.time; looping = false }, onNudge = { start = maxOf(0.0, start + it) })
            Mark("ここまで", end, Modifier.weight(1f), onSet = { end = c.time; looping = false }, onNudge = { end = maxOf(0.0, end + it) })
        }
        Spacer(Modifier.height(10.dp))
        when {
            len < SceneClip.MIN_LEN -> Note("「ここまで」は「ここから」より後にしてください")
            len > SceneClip.MAX_LEN -> Note("長すぎます。${SceneClip.MAX_LEN.toInt()} 秒までにしてください")
            else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("%.1f 秒".format(len), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.ink, modifier = Modifier.weight(1f))
                MawaruButton(
                    if (looping) "くり返しを止める" else "くり返して確かめる",
                    onClick = {
                        looping = !looping
                        if (looping) c.setRange(start, end, loop = true) else { c.pause(); c.setRange(start, end, loop = false) }
                    },
                    kind = ButtonKind.Secondary,
                    size = ButtonSize.Small,
                    icon = ClipIcons.Repeat,
                    enabled = c.ready,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        MawaruButton("場面を外す", onClick = {
            link = ""
            onChange(null)
        }, kind = ButtonKind.Plain, size = ButtonSize.Small)
    }
}

/** 「ここから」「ここまで」の枠。押すといまの位置が入る。下の −・＋ で 0.1 秒ずつ */
@Composable
private fun Mark(label: String, value: Double, modifier: Modifier, onSet: () -> Unit, onNudge: (Double) -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(AppColors.Inside),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.fillMaxWidth().clickable(onClickLabel = label, onClick = onSet).padding(top = 10.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = AppColors.CoralDark)
            Text(
                SceneClip.format(value),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Mw.colors.ink,
                textAlign = TextAlign.Center,
            )
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Nudge("−0.1") { onNudge(-0.1) }
            Nudge("＋0.1") { onNudge(0.1) }
        }
    }
}

@Composable
private fun Nudge(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = Mw.colors.ink,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = Modifier.padding(top = 6.dp))
}
