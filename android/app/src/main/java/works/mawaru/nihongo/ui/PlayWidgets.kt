package works.mawaru.nihongo.ui

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxSize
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

/** カタカナ語：表を押すとめくれて英語。右へ払う＝わかった、左へ＝わからなかった */
@Composable
internal fun DeckBlock(deck: List<works.mawaru.nihongo.data.DeckCard>, audio: LessonAudio, player: Player) {
    var i by remember(deck) { mutableStateOf(0) }
    var flipped by remember(deck, i) { mutableStateOf(false) }
    val res = remember(deck) { mutableStateListOf<Boolean>() }
    val scope = rememberCoroutineScope()
    val dx = remember(deck, i) { Animatable(0f) }
    fun answer(ok: Boolean) {
        scope.launch {
            dx.animateTo(if (ok) 1400f else -1400f, tween(220))
            res.add(ok); i += 1
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (i >= deck.size) {
            val ok = res.count { it }
            Text("$ok of ${deck.size}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
            Text(
                if (ok == deck.size) "All of them. Nice." else if (ok * 2 >= deck.size) "Most of them. The traps get everyone." else "The sound is the key: say them out loud.",
                style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText,
            )
            deck.forEachIndexed { k, c ->
                if (res.getOrNull(k) == false) {
                    val s = rememberPlay(c.jp, audio, player)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AppColors.Inside).clickable(onClick = s.toggle).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(c.jp, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (s.playing) AppColors.CoralDark else Mw.colors.ink)
                        Text(c.en, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                }
            }
            SmallPill("Again", primary = false) { res.clear(); i = 0 }
            return@Column
        }
        val c = deck[i]
        Text("${i + 1} / ${deck.size}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA3A3A3))
        val model = rememberPlay(c.jp, audio, player)
        Box(Modifier.fillMaxWidth().height(190.dp)) {
            if (i + 1 < deck.size) Box(Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 10.dp).offset(y = 6.dp).clip(RoundedCornerShape(20.dp)).background(AppColors.Inside))
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = dx.value; rotationZ = dx.value / 18f / density }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.5.dp, Color(0xFFEAEAEA), RoundedCornerShape(20.dp))
                    .pointerInput(i, flipped) {
                        awaitEachGesture {
                            val d = awaitFirstDown()
                            var moved = 0f
                            while (true) {
                                val e = awaitPointerEvent()
                                val ch = e.changes.firstOrNull() ?: break
                                if (!ch.pressed) break
                                moved = ch.position.x - d.position.x
                                if (flipped) scope.launch { dx.snapTo(moved) }
                                ch.consume()
                            }
                            if (!flipped) { if (kotlin.math.abs(moved) < 8 * density) { flipped = true; model.toggle() } }
                            else if (kotlin.math.abs(moved) > 70 * density) answer(moved > 0)
                            else scope.launch { dx.animateTo(0f, tween(160)) }
                        }
                    }
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                if (!flipped) {
                    Text(c.jp, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                    Text(c.r, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    Text("Tap to check", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA3A3A3))
                } else {
                    Text(c.jp, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = AppColors.SubText)
                    Text(c.en, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = AppColors.CoralDark, textAlign = TextAlign.Center)
                    if (c.note.isNotBlank()) Text(c.note, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, textAlign = TextAlign.Center)
                }
            }
        }
        if (flipped) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallPill("← Missed", primary = false) { answer(false) }
            SmallPill("Got it →", primary = true) { answer(true) }
        }
    }
}

/** 看板：押すと読み方と意味が出て、声が鳴る */
@Composable
internal fun SignsGrid(signs: List<works.mawaru.nihongo.data.SignPlate>, audio: LessonAudio, player: Player) {
    val open = remember(signs) { mutableStateListOf<Int>() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        signs.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { j, s ->
                    val idx = row * 2 + j
                    val play = rememberPlay(s.kana, audio, player)
                    val on = idx in open
                    val bg = when (s.tone) { "green" -> Color(0xFF3E8E6A); "blue" -> Color(0xFF3D6FA8); "red" -> Color(0xFFD9654B); else -> Color(0xFF6B6B6B) }
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 86.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .clickable { if (!on) open.add(idx); play.toggle() }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    ) {
                        Text(s.text, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = if (on) 18.sp else 24.sp, letterSpacing = 2.sp), color = Color.White)
                        if (on) {
                            Text("${s.kana}  ${s.r}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Text(
                                s.en,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 9.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** ていねい／くだけた：上のスイッチで全部の行が入れ替わる */
@Composable
internal fun TwinsBlock(twins: List<works.mawaru.nihongo.data.Twin>, audio: LessonAudio, player: Player) {
    var casual by remember(twins) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppColors.Inside).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(false to ("Polite" to "shops, work"), true to ("Casual" to "friends, family")).forEach { (c, lab) ->
                val on = c == casual
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (on) Color.White else Color.Transparent).clickable { casual = c }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(lab.first, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (on) AppColors.CoralDark else AppColors.SubText)
                    Text(lab.second, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (on) AppColors.CoralDark else AppColors.SubText)
                }
            }
        }
        twins.forEach { t ->
            val f = if (casual) t.casual else t.polite
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SayText(f.jp, audio, player)
                Text("${f.r} · ${t.en}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            }
        }
    }
}

/** 書くとこう → 聞くとこう */
@Composable
internal fun FastRows(rows: List<works.mawaru.nihongo.data.FastPair>, audio: LessonAudio, player: Player) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            val st = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.4.sp)
            Text("WRITTEN", style = st, color = Color(0xFFA3A3A3), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(18.dp))
            Text("HEARD", style = st, color = Color(0xFFA3A3A3), modifier = Modifier.weight(1f))
        }
        rows.forEach { x ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SayText(x.full.jp, audio, player, style = MaterialTheme.typography.titleSmall)
                        Text(x.full.r, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                    Text("→", color = Color(0xFFC9C9C9), modifier = Modifier.width(18.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SayText(x.fast.jp, audio, player, style = MaterialTheme.typography.titleSmall)
                        Text(x.fast.r, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                }
                Text(x.en, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText)
            }
        }
    }
}

/** その場で文を鳴らす（声がなければ作ってから） */
private fun playNow(scope: kotlinx.coroutines.CoroutineScope, audio: LessonAudio, player: Player, text: String) {
    scope.launch { audio.get(text)?.let { player.play(it) } }
}

private class Vt(val kana: String, val r: String, val open: Float, val round: Float)
private val VOWELS = listOf(Vt("い", "i", .08f, .05f), Vt("え", "e", .5f, .1f), Vt("あ", "a", .95f, .4f), Vt("お", "o", .55f, .92f), Vt("う", "u", .15f, .5f))
private fun nearVowel(o: Float, r: Float) = VOWELS.minBy { (it.open - o) * (it.open - o) + (it.round - r) * (it.round - r) }

/** 母音のつまみ：あごの開きと唇の丸さを動かすと、口の絵と聞こえる母音が変わる */
@Composable
internal fun MouthBlock(audio: LessonAudio, player: Player) {
    var o by remember { mutableStateOf(.95f) }
    var r by remember { mutableStateOf(.4f) }
    val scope = rememberCoroutineScope()
    val v = nearVowel(o, r)
    var last by remember { mutableStateOf(v.kana) }
    LaunchedEffect(v.kana) { if (v.kana != last) { last = v.kana; playNow(scope, audio, player, v.kana) } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(width = 140.dp, height = 116.dp)) {
                val k = size.width / 120f
                val cx = 60 * k; val cy = 50 * k
                val rx = (36 - 16 * r) * k; val ry = (4 + 24 * o) * k
                drawOval(AppColors.Peach, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))
                drawOval(AppColors.Coral, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), style = Stroke(3 * k))
                val irx = maxOf(4 * k, rx - 7 * k); val iry = ry - 6 * k
                if (iry > 0.5f * k) {
                    drawOval(Color(0xFF5A3A36), Offset(cx - irx, cy - iry), Size(irx * 2, iry * 2))
                    if (o > .35f && r < .6f) drawRoundRect(Color.White, Offset(cx - irx * .6f, cy - iry), Size(irx * 1.2f, minOf(6 * k, iry * .45f)), CornerRadius(2 * k))
                } else drawLine(Color(0xFF5A3A36), Offset(cx - irx, cy), Offset(cx + irx, cy), strokeWidth = 2 * k, cap = StrokeCap.Round)
            }
            Column(
                Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)).background(AppColors.Inside).clickable { playNow(scope, audio, player, v.kana) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(v.kana, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                Text(v.r, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText)
            }
        }
        SliderRow("closed", "open", o) { o = it }
        SliderRow("spread", "round", r) { r = it }
        Text("Slide to find each vowel. Japanese vowels sit at five fixed spots, and you hear the one you land on.", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
    }
}

@Composable
private fun SliderRow(left: String, right: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(left, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText, modifier = Modifier.width(52.dp))
        androidx.compose.material3.Slider(
            value = value, onValueChange = onChange, modifier = Modifier.weight(1f),
            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = AppColors.Coral, activeTrackColor = AppColors.Coral, inactiveTrackColor = AppColors.Inside),
        )
        Text(right, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText, textAlign = TextAlign.End, modifier = Modifier.width(52.dp))
    }
}

private enum class TMode(val label: String, val cap: String) {
    Ra("ら", "The tip taps the ridge behind your top teeth once, very fast, and drops. Like the tt in American “butter”."),
    R("English r", "The tip curls back and never touches anything."),
    L("English l", "The tip presses on the ridge and stays there while you hold the sound."),
}

private fun smooth(k: Float) = k.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
private fun lerpP(a: Offset, b: Offset, k: Float) = Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)

/** 舌の先の位置と、天井に触れているか（ページの tongueTip と同じ動き） */
private fun tongueTip(m: TMode, t: Float): Pair<Offset, Boolean> {
    val rest = Offset(152f, 118f); val ridge = Offset(158f, 70f); val curl = Offset(132f, 80f)
    return when (m) {
        TMode.Ra -> when { t < .35f -> lerpP(rest, ridge, smooth(t / .35f)) to (t > .3f); t < .42f -> ridge to true; else -> lerpP(ridge, rest, smooth((t - .42f) / .3f)) to false }
        TMode.L -> when { t < .3f -> lerpP(rest, ridge, smooth(t / .3f)) to (t > .27f); t < .8f -> ridge to true; else -> lerpP(ridge, rest, smooth((t - .8f) / .2f)) to false }
        TMode.R -> when { t < .35f -> lerpP(rest, curl, smooth(t / .35f)) to false; t < .75f -> curl to false; else -> lerpP(curl, rest, smooth((t - .75f) / .25f)) to false }
    }
}

/** ら・英語の r・l：横から見た口で、舌の先の動きを比べる */
@Composable
internal fun TongueBlock(audio: LessonAudio, player: Player) {
    var mode by remember { mutableStateOf(TMode.Ra) }
    var slow by remember { mutableStateOf(false) }
    val t = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    fun play() {
        scope.launch {
            if (mode == TMode.Ra && !slow) playNow(scope, audio, player, "ら")
            t.snapTo(0f); t.animateTo(1f, tween(if (slow) 2700 else 900, easing = LinearEasing)); t.snapTo(0f)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppColors.Inside).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TMode.entries.forEach { m ->
                val on = m == mode
                Text(
                    m.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (on) AppColors.CoralDark else AppColors.SubText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (on) Color.White else Color.Transparent).clickable { mode = m; play() }.padding(vertical = 9.dp),
                )
            }
        }
        val measurer = rememberTextMeasurer()
        val lab = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = Color(0xFFA3A3A3))
        Canvas(Modifier.fillMaxWidth().aspectRatio(220f / 150f).clip(RoundedCornerShape(16.dp)).background(AppColors.Inside)) {
            val k = size.width / 220f
            fun P(x: Float, y: Float) = Offset(x * k, y * k)
            val grey = Color(0xFFBDBDBD)
            val pal = Path().apply { moveTo(18 * k, 70 * k); cubicTo(50 * k, 30 * k, 120 * k, 26 * k, 150 * k, 50 * k); quadraticTo(156 * k, 60 * k, 166 * k, 62 * k) }
            drawPath(pal, grey, style = Stroke(4 * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val floor = Path().apply { moveTo(60 * k, 150 * k); cubicTo(100 * k, 146 * k, 140 * k, 140 * k, 170 * k, 134 * k) }
            drawPath(floor, grey, style = Stroke(4 * k, cap = StrokeCap.Round))
            listOf(Path().apply { moveTo(164 * k, 58 * k); lineTo(176 * k, 58 * k); lineTo(174 * k, 82 * k); lineTo(166 * k, 82 * k); close() },
                Path().apply { moveTo(162 * k, 132 * k); lineTo(174 * k, 132 * k); lineTo(172 * k, 112 * k); lineTo(164 * k, 112 * k); close() }).forEach {
                drawPath(it, Color.White); drawPath(it, grey, style = Stroke(1.5f * k))
            }
            val (tip, touch) = tongueTip(mode, t.value)
            val x = tip.x; val y = tip.y
            val curl = mode == TMode.R && t.value > .08f && t.value < .92f
            val lift = (112 - y) / 40f; val dx = x - 150
            val tong = Path().apply {
                moveTo(30 * k, 146 * k)
                cubicTo(34 * k, (104 - lift * 6) * k, (92 + dx * .2f) * k, (92 - lift * 10) * k, (x - 14) * k, (y + 4) * k)
                quadraticTo((x + if (curl) -4 else 2) * k, (y - if (curl) 9 else 3) * k, (x + 3) * k, (y + 2) * k)
                quadraticTo((x + 4) * k, (y + 9) * k, (x - 10) * k, (y + 14) * k)
                cubicTo(112 * k, (132 - lift * 4) * k, 72 * k, 140 * k, 30 * k, 150 * k)
                close()
            }
            drawPath(tong, Color(0xFFE9A493)); drawPath(tong, AppColors.CoralDark, style = Stroke(1.5f * k))
            if (touch) drawCircle(AppColors.Coral, 8 * k, P(160f, 66f), style = Stroke(2.5f * k))
            drawText(measurer.measure("ridge", lab), topLeft = P(132f, 34f))
            drawText(measurer.measure("teeth", lab), topLeft = P(182f, 66f))
        }
        Text(mode.cap, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            SmallPill(if (slow) "Normal speed" else "Slow motion", primary = false) { slow = !slow }
            SmallPill("Play", primary = true) { play() }
        }
    }
}

private class Greet(val from: Float, val to: Float, val jp: String, val r: String, val en: String)
private val GREETS = listOf(Greet(4f, 10.5f, "おはようございます", "ohayoo gozaimasu", "good morning"), Greet(10.5f, 18f, "こんにちは", "konnichiwa", "hello"), Greet(18f, 28f, "こんばんは", "konbanwa", "good evening"))
private fun greetAt(h: Float): Greet { val x = if (h < 4) h + 24 else h; return GREETS.firstOrNull { x >= it.from && x < it.to } ?: GREETS[2] }

/** あいさつの時計：針をくるっと回すと、あいさつが切り替わる */
@Composable
internal fun ClockBlock(audio: LessonAudio, player: Player) {
    var h by remember { mutableStateOf(8f) }
    val g = greetAt(h)
    val scope = rememberCoroutineScope()
    var last by remember { mutableStateOf(g.jp) }
    LaunchedEffect(g.jp) { if (g.jp != last) { last = g.jp; playNow(scope, audio, player, g.jp) } }
    val measurer = rememberTextMeasurer()
    val tick = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color(0xFFA3A3A3))
    val ink = Mw.colors.ink
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(
            Modifier.size(210.dp).pointerInput(Unit) {
                fun at(p: Offset) {
                    val a0 = kotlin.math.atan2(p.y - size.height / 2f, p.x - size.width / 2f) + Math.PI.toFloat() / 2
                    val a = if (a0 < 0) a0 + 2 * Math.PI.toFloat() else a0
                    h = (kotlin.math.round(a / (2 * Math.PI.toFloat()) * 24 * 4) / 4f) % 24f
                }
                awaitEachGesture {
                    val d = awaitFirstDown(); at(d.position)
                    while (true) { val e = awaitPointerEvent(); val c = e.changes.firstOrNull() ?: break; if (!c.pressed) break; at(c.position); c.consume() }
                }
            },
        ) {
            val k = size.width / 200f
            val c = Offset(100 * k, 100 * k); val R = 78 * k
            fun ang(hh: Float) = hh / 24f * 360f - 90f
            GREETS.forEach { gg ->
                drawArc(if (gg === g) AppColors.Peach else AppColors.Inside, ang(gg.from), (gg.to - gg.from) / 24f * 360f, false,
                    topLeft = Offset(c.x - R, c.y - R), size = Size(R * 2, R * 2), style = Stroke(16 * k))
            }
            listOf(0, 6, 12, 18).forEach { n ->
                val a = Math.toRadians(ang(n.toFloat()).toDouble())
                val l = measurer.measure("$n", tick)
                val p = Offset(c.x + ((R - 22 * k) * kotlin.math.cos(a)).toFloat(), c.y + ((R - 22 * k) * kotlin.math.sin(a)).toFloat())
                drawText(l, topLeft = Offset(p.x - l.size.width / 2, p.y - l.size.height / 2))
            }
            val a = Math.toRadians(ang(h).toDouble())
            val knob = Offset(c.x + (R * kotlin.math.cos(a)).toFloat(), c.y + (R * kotlin.math.sin(a)).toFloat())
            drawLine(ink, c, knob, strokeWidth = 2.5f * k, cap = StrokeCap.Round)
            drawCircle(ink, 4 * k, c)
            drawCircle(Color.White, 15 * k, knob); drawCircle(AppColors.Coral, 12 * k, knob)
        }
        val hh = h.toInt(); val mm = ((h - hh) * 60).toInt()
        Text("%02d:%02d".format(hh, mm), style = MaterialTheme.typography.labelMedium, color = AppColors.SubText)
        SayText(g.jp, audio, player, style = MaterialTheme.typography.titleLarge)
        Text("${g.r} · ${g.en}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        Text("Drag the hand round the day. Going to bed? That's おやすみなさい.", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
    }
}

private class Kz(val from: Float, val to: Float, val jp: String, val r: String, val en: String)
private val KZONES = listOf(Kz(0f, .36f, "これ", "kore", "this, near me"), Kz(.36f, .7f, "それ", "sore", "that, near you"), Kz(.7f, 1.01f, "あれ", "are", "that over there"))

/** パンを左右に動かすと、これ・それ・あれ が変わる */
@Composable
internal fun KosoaBlock(audio: LessonAudio, player: Player) {
    var x by remember { mutableStateOf(.12f) }
    val z = KZONES.first { x >= it.from && x < it.to }
    val scope = rememberCoroutineScope()
    var last by remember { mutableStateOf(z.jp) }
    LaunchedEffect(z.jp) { if (z.jp != last) { last = z.jp; playNow(scope, audio, player, z.jp) } }
    val measurer = rememberTextMeasurer()
    val lab = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color(0xFF8F8F8F))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(320f / 140f).pointerInput(Unit) {
                fun at(p: Offset) { x = ((p.x / size.width * 320f - 20f) / 280f).coerceIn(0f, 1f) }
                awaitEachGesture {
                    val d = awaitFirstDown(); at(d.position)
                    while (true) { val e = awaitPointerEvent(); val c = e.changes.firstOrNull() ?: break; if (!c.pressed) break; at(c.position); c.consume() }
                }
            },
        ) {
            val k = size.width / 320f
            fun P(a: Float, b: Float) = Offset(a * k, b * k)
            listOf(Triple(20f, 100.8f, KZONES[0]), Triple(122.8f, 93.2f, KZONES[1]), Triple(218f, 82f, KZONES[2])).forEach { (x0, w, zz) ->
                drawRoundRect(if (zz === z) AppColors.Peach else AppColors.Inside, P(x0, 20f), Size(w * k, 96 * k), CornerRadius(10 * k))
            }
            listOf(44f to "you", 190f to "friend").forEach { (cx, name) ->
                drawCircle(Color(0xFFC9C9C9), 9 * k, P(cx, 78f))
                drawPath(Path().apply { moveTo((cx - 14) * k, 116 * k); quadraticTo(cx * k, 90 * k, (cx + 14) * k, 116 * k); close() }, Color(0xFFC9C9C9))
                val l = measurer.measure(name, lab); drawText(l, topLeft = Offset(cx * k - l.size.width / 2, 126 * k))
            }
            val l = measurer.measure("over there", lab); drawText(l, topLeft = Offset(259 * k - l.size.width / 2, 126 * k))
            val bx = (20 + x * 280) * k; val by = 52 * k
            drawOval(Color(0xFFE3B37E), Offset(bx - 17 * k, by - 11 * k), Size(34 * k, 22 * k))
            drawOval(Color(0xFFB9824A), Offset(bx - 17 * k, by - 11 * k), Size(34 * k, 22 * k), style = Stroke(1.5f * k))
            listOf(-9f, 0f, 9f).forEach { o -> drawLine(Color(0xFFB9824A), Offset(bx + o * k, by - 7 * k), Offset(bx + (o + 3) * k, by + 7 * k), strokeWidth = 1.2f * k, cap = StrokeCap.Round) }
        }
        SayText(z.jp, audio, player, style = MaterialTheme.typography.headlineSmall)
        Text("${z.r} · ${z.en}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        Text("Drag the bread. The word changes with whose side it's on.", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = Modifier.fillMaxWidth())
    }
}

/** の のブロック：言葉と の を交互につなぐと、英語の意味ができる */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChainBlock(nouns: List<works.mawaru.nihongo.data.ChainNoun>, audio: LessonAudio, player: Player) {
    val chain = remember(nouns) { mutableStateListOf<String>() }
    val lastNo = chain.lastOrNull() == "の"
    val needNo = chain.isNotEmpty() && !lastNo
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Inside).padding(8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            if (chain.isEmpty()) Text("Tap the blocks to build", style = MaterialTheme.typography.bodySmall, color = Color(0xFFA3A3A3), modifier = Modifier.padding(10.dp))
            chain.forEachIndexed { i, w -> ChainPiece(w, null, enabled = true, inRow = true) { while (chain.size > i) chain.removeAt(chain.lastIndex) } }
        }
        if (chain.isNotEmpty() && !lastNo) {
            val ws = chain.filter { it != "の" }.mapNotNull { w -> nouns.firstOrNull { it.jp == w } }
            val en = ws.mapIndexed { i, w -> if (i < ws.lastIndex) w.poss.ifBlank { w.en + "'s" } else w.en }.joinToString(" ")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SayText(chain.joinToString(""), audio, player, style = MaterialTheme.typography.titleLarge)
                Text(en, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            }
        } else Text(if (lastNo) "Add a word after の." else "Start with a word.", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            nouns.forEach { n -> ChainPiece(n.jp, n.en, enabled = !needNo, inRow = false) { chain.add(n.jp) } }
            ChainPiece("の", null, enabled = needNo, inRow = false) { chain.add("の") }
        }
        if (chain.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { SmallPill("Clear", primary = false) { chain.clear() } }
    }
}

@Composable
private fun ChainPiece(text: String, sub: String?, enabled: Boolean, inRow: Boolean, onClick: () -> Unit) {
    val no = text == "の"
    val shape = RoundedCornerShape(if (no) 8.dp else 10.dp)
    Column(
        Modifier
            .padding(vertical = if (inRow) 2.dp else 0.dp)
            .graphicsLayer { alpha = if (enabled) 1f else .35f }
            .clip(shape)
            .background(if (no) AppColors.Coral else Color.White)
            .then(if (no) Modifier else Modifier.border(1.5.dp, Color(0xFFE2E2E2), shape))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (no) 10.dp else 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (no) Color.White else Mw.colors.ink)
        if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color(0xFF8F8F8F))
    }
}
