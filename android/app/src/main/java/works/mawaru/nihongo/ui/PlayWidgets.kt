package works.mawaru.nihongo.ui

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.nihongo.audio.LessonAudio
import works.mawaru.nihongo.audio.Player
import works.mawaru.nihongo.data.LessonStep
import works.mawaru.nihongo.data.MoraBox
import works.mawaru.nihongo.data.Price
import works.mawaru.nihongo.data.TapSet
import works.mawaru.nihongo.data.TraceLine
import works.mawaru.uikit.theme.Mw
// ===== 触って試す画面：メトロノーム（拍を叩く）・ピッチをなぞる・レジで払う =====

private enum class TapPhase { Ready, Run, Done }

/** メトロノームに合わせて、拍ごとに大きなボタンを叩く。っ・ー・ん の拍も叩く */
@Composable
internal fun TapBlock(set: TapSet, audio: LessonAudio, player: Player) {
    var which by remember(set) { mutableStateOf(0) }
    val w = set.words[which.coerceIn(0, set.words.lastIndex)]
    val iv = 60000L / set.bpm
    var phase by remember(set, which) { mutableStateOf(TapPhase.Ready) }
    var beat by remember(set, which) { mutableStateOf(-1) } // 0,1 は合図、2〜 が拍
    var hits by remember(set, which) { mutableStateOf<List<Boolean>>(emptyList()) }
    val taps = remember(set, which) { mutableListOf<Long>() }
    var t0 by remember(set, which) { mutableStateOf(0L) }
    var runId by remember { mutableStateOf(0) }
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { tone?.release() } }
    LaunchedEffect(runId) {
        if (runId == 0) return@LaunchedEffect
        val n = w.morae.size
        t0 = SystemClock.uptimeMillis() + 250
        for (i in 0 until n + 2) {
            val due = t0 + i * iv
            delay((due - SystemClock.uptimeMillis()).coerceAtLeast(0))
            beat = i
            tone?.startTone(if (i < 2) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP, 40)
        }
        delay(iv + 200)
        val used = mutableSetOf<Int>()
        hits = List(n) { k ->
            val b = t0 + (k + 2) * iv
            var best = -1; var bd = Long.MAX_VALUE
            taps.forEachIndexed { j, x -> val d = kotlin.math.abs(x - b); if (j !in used && d < bd) { bd = d; best = j } }
            if (best >= 0 && bd <= minOf(180L, (iv * 0.4).toLong())) { used.add(best); true } else false
        }
        phase = TapPhase.Done
        beat = -1
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (set.words.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            set.words.forEachIndexed { i, x ->
                val on = i == which
                Text(
                    x.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (on) AppColors.CoralDark else Mw.colors.ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (on) AppColors.Peach else AppColors.Inside)
                        .clickable(enabled = phase != TapPhase.Run) { which = i }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val angle by animateFloatAsState(if (beat < 0) -24f else if (beat % 2 == 0) -24f else 24f, tween(iv.toInt()), label = "arm")
            Canvas(Modifier.size(width = 46.dp, height = 60.dp)) {
                val sx = size.width / 64f; val sy = size.height / 84f
                val body = Path().apply { moveTo(20 * sx, 80 * sy); lineTo(44 * sx, 80 * sy); lineTo(38 * sx, 18 * sy); lineTo(26 * sx, 18 * sy); close() }
                drawPath(body, AppColors.Inside)
                val px = 32 * sx; val py = 72 * sy
                val rad = Math.toRadians(angle.toDouble())
                fun pt(len: Float) = Offset(px + (len * kotlin.math.sin(rad)).toFloat() * sy, py - (len * kotlin.math.cos(rad)).toFloat() * sy)
                drawLine(Color(0xFF1F1F1F), Offset(px, py), pt(62f), strokeWidth = 2.5f * sx, cap = StrokeCap.Round)
                drawCircle(AppColors.Coral, 4.5f * sx, pt(46f))
                drawCircle(Color(0xFF1F1F1F), 3f * sx, Offset(px, py))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                w.morae.forEachIndexed { i, m -> TapMora(m, on = beat - 2 == i, result = if (phase == TapPhase.Done) hits.getOrNull(i) else null) }
            }
        }
        val run = phase == TapPhase.Run
        Box(
            Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (run) AppColors.Coral else AppColors.Inside)
                .pointerInput(phase, which) {
                    awaitEachGesture {
                        awaitFirstDown()
                        if (phase == TapPhase.Run) taps.add(SystemClock.uptimeMillis())
                        else { taps.clear(); hits = emptyList(); phase = TapPhase.Run; runId += 1 }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(if (run) "Tap" else if (phase == TapPhase.Done) "Again" else "Start", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (run) Color.White else Mw.colors.ink)
        }
        val n = w.morae.size
        val ok = hits.count { it }
        val good = phase == TapPhase.Done && ok == n
        Text(
            when (phase) {
                TapPhase.Run -> "Tap on every beat, the quiet ones too."
                TapPhase.Done -> (if (good) "✓ " else "") + "$ok of $n on the beat. ${w.note}"
                TapPhase.Ready -> "$n beats. Press start, wait for two clicks, then tap along."
            },
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (good) FontWeight.Bold else FontWeight.Normal),
            color = if (good) AppColors.MintDark else Mw.colors.ink,
            textAlign = TextAlign.Center,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SayText(w.label, audio, player, style = MaterialTheme.typography.titleLarge)
            Text(w.en, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        }
    }
}

@Composable
private fun TapMora(m: MoraBox, on: Boolean, result: Boolean?) {
    val tsu = m.kana == "っ"
    val hold = m.mark && !tsu
    val shape = RoundedCornerShape(10.dp)
    val bg = when (result) {
        true -> AppColors.Mint
        false -> Color(0xFFE3E3E3)
        null -> if (hold) AppColors.Peach else if (tsu) Color.White else AppColors.Inside
    }
    Column(
        Modifier
            .graphicsLayer { translationY = if (on) -4.dp.toPx() else 0f }
            .size(width = 38.dp, height = 54.dp)
            .clip(shape)
            .background(bg)
            .then(if (on) Modifier.border(2.dp, AppColors.Coral, shape) else if (tsu && result == null) Modifier.border(1.5.dp, Color(0xFFE8A897), shape) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        val c = if (result == true) AppColors.MintDark else if (hold || tsu) AppColors.CoralDark else Mw.colors.ink
        Text(m.kana, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 20.sp), color = c)
        Text(m.r, style = MaterialTheme.typography.labelSmall.copy(fontSize = if (tsu) 9.sp else 10.sp, lineHeight = 11.sp), color = Color(0xFF9A9A9A))
    }
}

/** 指でなぞって、拍ごとの高い・低いを決める。Check で本当の線（太いコーラル）と比べる */
@Composable
internal fun TraceBlock(t: TraceLine, audio: LessonAudio, player: Player) {
    val n = t.morae.size
    val mine = remember(t) { mutableStateListOf<Int?>().apply { repeat(n) { add(null) } } }
    var checked by remember(t) { mutableStateOf(false) }
    val full = mine.all { it != null }
    val ok = checked && t.highs.indices.all { mine[it] == t.highs[it] }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SayText(t.label, audio, player, style = MaterialTheme.typography.titleLarge)
            Text("${t.r} · ${t.en}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        }
        val ink = Mw.colors.ink
        val measurer = rememberTextMeasurer()
        val kStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = ink)
        val rStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color(0xFF8F8F8F))
        val axStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color(0xFFA3A3A3))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(t, checked) {
                    if (checked) return@pointerInput
                    fun at(p: Offset) {
                        val left = 34.dp.toPx()
                        val cw = (size.width - left) / n
                        val fx = (p.x - left) / cw
                        val i = kotlin.math.floor(fx).toInt()
                        val off = fx - i
                        if (i !in 0 until n || off < 0.2f || off > 0.8f) return
                        if (p.y < 6.dp.toPx() || p.y > 106.dp.toPx()) return
                        mine[i] = if (p.y < 56.dp.toPx()) 1 else 0
                    }
                    awaitEachGesture {
                        val d = awaitFirstDown()
                        at(d.position)
                        while (true) {
                            val e = awaitPointerEvent()
                            val c = e.changes.firstOrNull() ?: break
                            if (!c.pressed) break
                            at(c.position); c.consume()
                        }
                    }
                },
        ) {
            val left = 34.dp.toPx()
            val cw = (size.width - left) / n
            val hiY = 30.dp.toPx(); val loY = 78.dp.toPx()
            drawRoundRect(Color(0xFFF7F7F7), Offset(left, 12.dp.toPx()), Size(size.width - left, 42.dp.toPx()), CornerRadius(8.dp.toPx()))
            drawRoundRect(AppColors.Inside, Offset(left, 58.dp.toPx()), Size(size.width - left, 42.dp.toPx()), CornerRadius(8.dp.toPx()))
            listOf("high" to 30.dp, "low" to 78.dp).forEach { (s, y) ->
                val l = measurer.measure(s, axStyle)
                drawText(l, topLeft = Offset(left - 8.dp.toPx() - l.size.width, y.toPx() - l.size.height / 2))
            }
            fun cx(i: Int) = left + (i + 0.5f) * cw
            fun yy(h: Int) = if (h == 1) hiY else loY
            if (checked) {
                val p = Path(); t.highs.forEachIndexed { i, h -> if (i == 0) p.moveTo(cx(i), yy(h)) else p.lineTo(cx(i), yy(h)) }
                drawPath(p, AppColors.Coral.copy(alpha = 0.45f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            var seg: Path? = null
            for (i in 0 until n) {
                val h = mine[i]
                if (h == null) { seg?.let { drawPath(it, ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }; seg = null; continue }
                if (seg == null) seg = Path().apply { moveTo(cx(i), yy(h)) } else seg.lineTo(cx(i), yy(h))
            }
            seg?.let { drawPath(it, ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            for (i in 0 until n) mine[i]?.let { h ->
                val c = if (!checked) ink else if (h == t.highs[i]) AppColors.MintDark else Color(0xFFB5B5B5)
                drawCircle(c, 5.5.dp.toPx(), Offset(cx(i), yy(h)))
            }
            t.morae.forEachIndexed { i, m ->
                val k = measurer.measure(m.kana, kStyle)
                drawText(k, topLeft = Offset(cx(i) - k.size.width / 2, 110.dp.toPx()))
                val r = measurer.measure(m.r, rStyle)
                drawText(r, topLeft = Offset(cx(i) - r.size.width / 2, 134.dp.toPx()))
            }
        }
        Text(
            if (checked) (if (ok) "✓ " else "") + t.explain else if (full) "Done? Check it against the real melody." else "Listen, then drag your finger across the boxes: up for high, down for low.",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (ok) FontWeight.Bold else FontWeight.Normal),
            color = if (ok) AppColors.MintDark else Mw.colors.ink,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            fun clear() { for (i in 0 until n) mine[i] = null; checked = false }
            if (checked) SmallPill("Try again", primary = false) { clear() }
            else {
                SmallPill("Clear", primary = false) { clear() }
                if (full) SmallPill("Check", primary = true) { checked = true }
            }
        }
    }
}

private val Money = listOf(1000, 500, 100, 50, 10, 5, 1)

/** レジ：値段を聞いて、お札と硬貨をトレーに出して払う */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RegisterBlock(rounds: List<Price>, audio: LessonAudio, player: Player) {
    var k by remember(rounds) { mutableStateOf(0) }
    val rd = rounds[k.coerceIn(0, rounds.lastIndex)]
    val tray = remember(rounds, k) { mutableStateListOf<Int>() }
    var res by remember(rounds, k) { mutableStateOf<Boolean?>(null) }
    val price = rememberPlay(rd.say, audio, player)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Customer ${k + 1} of ${rounds.size}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(if (price.playing) AppColors.CoralDark else AppColors.Coral).clickable(onClickLabel = "Hear the price", onClick = price.toggle),
                contentAlignment = Alignment.Center,
            ) {
                if (price.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                else Icon(AppIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Text("Tap to hear\nthe price", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA3A3A3))
        }
        FlowRow(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (res == true) AppColors.Mint else AppColors.Inside)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (tray.isEmpty()) Text("Your tray", style = MaterialTheme.typography.bodySmall, color = Color(0xFFA3A3A3), modifier = Modifier.padding(vertical = 12.dp))
            tray.forEachIndexed { i, v ->
                Box(Modifier.clickable(enabled = res != true) { tray.removeAt(i); res = null }) { MoneyPiece(v, small = true) }
            }
        }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 4,
        ) {
            Money.forEach { v ->
                Box(Modifier.clickable(enabled = res != true) { tray.add(v); tray.sortDescending(); if (res == false) res = null }) { MoneyPiece(v, small = false) }
            }
        }
        val sum = tray.sum()
        when (res) {
            true -> {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppColors.Mint).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("✓ ${rd.r} · ${"%,d".format(rd.yen)} yen", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.MintDark)
                    Text(rd.say, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    if (k < rounds.lastIndex) SmallPill("Next customer", primary = true) { k += 1 }
                    else SmallPill("Play again", primary = false) { k = 0 }
                }
            }
            false -> {
                Text("That's ${"%,d".format(sum)} yen. Listen again and fix your tray.", style = MaterialTheme.typography.bodyMedium, color = Mw.colors.ink)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    if (tray.isNotEmpty()) SmallPill("Pay", primary = true) { res = sum == rd.yen }
                }
            }
            null -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                if (tray.isNotEmpty()) {
                    SmallPill("Clear", primary = false) { tray.clear() }
                    SmallPill("Pay", primary = true) { res = sum == rd.yen }
                }
            }
        }
    }
}

@Composable
private fun MoneyPiece(v: Int, small: Boolean) {
    if (v == 1000) {
        Box(
            Modifier.size(width = if (small) 60.dp else 74.dp, height = if (small) 32.dp else 40.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFD9E4D6)),
            contentAlignment = Alignment.Center,
        ) { Text("1000", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF3F5A3A)) }
        return
    }
    val (bg, fg) = when (v) {
        500 -> Color(0xFFE9D9A8) to Color(0xFF6E5A1E)
        100, 50 -> Color(0xFFE2E2E2) to Color(0xFF555555)
        10 -> Color(0xFFE3B896) to Color(0xFF6B3F22)
        5 -> Color(0xFFEBD9A0) to Color(0xFF6E5A1E)
        else -> Color(0xFFF4F4F4) to Color(0xFF8A8A8A)
    }
    val d = (if (v == 1) (if (small) 32 else 40) else (if (small) 36 else 50)).dp
    val holed = v == 50 || v == 5
    Box(Modifier.size(d).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        if (holed) Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White))
        Text(
            "$v",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = if (holed) 10.sp else if (small) 11.sp else 13.sp),
            color = fg,
            modifier = if (holed) Modifier.offset(y = -(d / 3.6f)) else Modifier,
        )
    }
}
