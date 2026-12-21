package works.mawaru.nihongo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.launch
import works.mawaru.nihongo.audio.LessonAudio
import works.mawaru.nihongo.audio.Player
import works.mawaru.nihongo.data.LessonStep
import works.mawaru.uikit.theme.Mw
import kotlin.math.hypot

private const val BOX = 109f
private val Ink = Color(0xFF1F1F1F)
private val Faint = Color(0xFFE6E6E6)
private val Paper = Color(0xFFF7F7F7)

private enum class Phase(val label: String) { Watch("Watch"), Trace("Trace"), Write("Write"), Done("") }

/**
 * 書き練習の1文字：見る（1画ずつ動く）→ なぞる（薄いお手本の上）→ 何も見ずに書く。
 * 1画ごとに、長さで等分した24点どうしの平均のずれで判定し、合っていればお手本の線に置き換える。
 * 逆向きは向きだけ伝え、まちがいに赤は使わない。ページ（基本のレッスン）と同じ判定。
 */
@Composable
internal fun WriteView(step: LessonStep.Write, audio: LessonAudio, player: Player, onAnswered: () -> Unit) {
    val paths = remember(step) { step.strokes.map { PathParser().parsePathString(it.d).toPath() } }
    val templ = remember(step) { step.strokes.map { s -> s.points.map { Offset(it.first, it.second) } } }
    var phase by remember(step) { mutableStateOf(Phase.Watch) }
    var n by remember(step) { mutableIntStateOf(0) }
    var hint by remember(step) { mutableStateOf<Int?>(null) }
    var msg by remember(step) { mutableStateOf<String?>(null) }
    var watchKey by remember(step) { mutableIntStateOf(0) }
    val live = remember(step) { mutableStateListOf<Offset>() }

    val watchMs = remember(step) { Animatable(0f) }
    val total = step.strokes.size * 800f + 300f
    LaunchedEffect(phase, watchKey) {
        if (phase == Phase.Watch) {
            watchMs.snapTo(0f)
            watchMs.animateTo(total, tween(total.toInt(), easing = LinearEasing))
        }
    }
    val hintT = remember(step) { Animatable(0f) }
    LaunchedEffect(hint, msg) {
        if (hint != null) {
            hintT.snapTo(0f)
            hintT.animateTo(1f, tween(650))
        }
    }
    val pulse by rememberInfiniteTransition(label = "dot").animateFloat(1f, 1.35f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "dot")
    val measurer = rememberTextMeasurer()

    fun judge(user: List<Offset>) {
        val u = resample(user) ?: run { live.clear(); return }
        if (n >= templ.size) return
        val t = templ[n]
        var a = 0f
        var b = 0f
        for (k in t.indices) {
            a += (u[k] - t[k]).getDistance()
            b += (u[k] - t[t.size - 1 - k]).getDistance()
        }
        a /= t.size; b /= t.size
        val limit = if (phase == Phase.Trace) 12f else 16f
        live.clear()
        if (a < limit && a <= b) {
            n += 1
            hint = null
            msg = null
            if (n == templ.size) {
                if (phase == Phase.Trace) {
                    phase = Phase.Write; n = 0; msg = "Nice. Now write it from memory."
                } else {
                    phase = Phase.Done; onAnswered()
                }
            }
        } else {
            hint = n
            msg = when {
                b < a && b < limit -> "Right line, other way round. Start from the other end."
                phase == Phase.Trace -> "Start at the dot and follow the gray line."
                else -> "Not quite. Here is stroke ${n + 1}; try it again."
            }
        }
    }

    Text("Write it", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = AppColors.CoralDark, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
    Text(
        buildAnnotatedString {
            append("Write ${step.kana}")
            withStyle(SpanStyle(color = AppColors.SubText, fontSize = 16.sp, fontWeight = FontWeight.Normal)) { append("  ${step.r}") }
        },
        style = MaterialTheme.typography.headlineSmall,
        color = Mw.colors.ink,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    listOf(Phase.Watch, Phase.Trace, Phase.Write).forEachIndexed { i, p ->
                        if (i > 0) Box(Modifier.padding(horizontal = 5.dp).width(8.dp).height(1.5.dp).background(Color(0xFFE2E2E2)))
                        val done = phase == Phase.Done || phase.ordinal > p.ordinal
                        val on = phase == p
                        Text(
                            (if (done) "✓ " else "") + p.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when { on -> AppColors.CoralDark; done -> Mw.colors.ink; else -> Color(0xFFB0B0B0) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (on) AppColors.Peach else AppColors.Inside)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                SpkButton(step.kana, audio, player)
            }

            val drawing = phase == Phase.Trace || phase == Phase.Write
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier
                        .widthIn(max = 270.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .pointerInput(phase) {
                            if (!drawing) return@pointerInput
                            awaitEachGesture {
                                val k = size.width / BOX
                                val down = awaitFirstDown()
                                down.consume()
                                live.clear()
                                live.add(down.position / k)
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!c.pressed) break
                                    live.add(c.position / k)
                                    c.consume()
                                }
                                judge(live.toList())
                            }
                        },
                ) {
                    val k = size.width / BOX
                    drawRoundRect(Paper, cornerRadius = CornerRadius(10 * k))
                    val dash = PathEffect.dashPathEffect(floatArrayOf(2 * k, 2 * k))
                    drawLine(Color(0xFFE4E4E4), Offset(54.5f * k, 6 * k), Offset(54.5f * k, 103 * k), strokeWidth = 0.6f * k, pathEffect = dash)
                    drawLine(Color(0xFFE4E4E4), Offset(6 * k, 54.5f * k), Offset(103 * k, 54.5f * k), strokeWidth = 0.6f * k, pathEffect = dash)
                    val numStyle = TextStyle(fontSize = (6.5f * k).toSp(), fontWeight = FontWeight.Bold)
                    withTransform({ scale(k, k, pivot = Offset.Zero) }) {
                        when (phase) {
                            Phase.Watch -> paths.forEachIndexed { i, p ->
                                val f = ((watchMs.value - (200f + 800f * i)) / 650f).coerceIn(0f, 1f)
                                if (f > 0f) drawPart(p, f, Ink, 4.2f)
                            }
                            else -> {
                                if (phase == Phase.Trace) paths.forEach { drawPath(it, Faint, style = Stroke(6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                                val inked = if (phase == Phase.Done) paths.size else n
                                paths.take(inked).forEach { drawPath(it, Ink, style = Stroke(4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                                hint?.let { drawPart(paths[it], hintT.value, AppColors.Coral.copy(alpha = 0.7f), 4.2f) }
                                if (phase == Phase.Trace && n < templ.size) {
                                    val p0 = templ[n].first()
                                    drawCircle(AppColors.Coral, radius = 3.4f * pulse, center = p0)
                                }
                                if (live.size > 1) {
                                    val lp = Path().apply { live.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
                                    drawPath(lp, Color(0xFF3A3A3A), style = Stroke(4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                            }
                        }
                    }
                    // 書き順の数字（見る：描き始めた画から、なぞる：次の画だけコーラル）
                    step.strokes.forEachIndexed { i, s ->
                        val show = when (phase) {
                            Phase.Watch -> watchMs.value > 200f + 800f * i
                            Phase.Trace -> i == n
                            else -> false
                        }
                        if (show) {
                            val col = if (phase == Phase.Trace) AppColors.CoralDark else Color(0xFFB0B0B0)
                            val r = measurer.measure("${i + 1}", numStyle.copy(color = col))
                            drawText(r, topLeft = Offset(s.number.first * k, s.number.second * k - r.size.height * 0.8f))
                        }
                    }
                }
            }

            val text = when (phase) {
                Phase.Watch -> "${step.strokes.size} strokes. Watch the order, then trace it."
                Phase.Trace -> msg ?: "Stroke ${n + 1} of ${step.strokes.size}: start at the dot."
                Phase.Write -> msg ?: "Now from memory. Stroke ${n + 1} of ${step.strokes.size}."
                Phase.Done -> "✓ Written in the right order."
            }
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (phase == Phase.Done) FontWeight.Bold else FontWeight.Normal),
                color = if (phase == Phase.Done) AppColors.MintDark else Mw.colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                fun reset(p: Phase) { phase = p; n = 0; hint = null; msg = null; live.clear() }
                when (phase) {
                    Phase.Watch -> {
                        SmallPill("Watch again", primary = false) { watchKey += 1 }
                        SmallPill("Trace it", primary = true) { reset(Phase.Trace) }
                    }
                    Phase.Done -> SmallPill("Write it again", primary = false) { reset(Phase.Write) }
                    else -> SmallPill("Watch", primary = false) { reset(Phase.Watch); watchKey += 1 }
                }
            }
            // 書き終わったら、その字で始まる単語。押すと鳴る
            val word = step.word
            if (phase == Phase.Done && word != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.Peach)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (step.lead.isNotBlank()) Text(step.lead, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AppColors.CoralDark)
                    SayText(word.jp, audio, player, style = MaterialTheme.typography.headlineSmall, highlight = step.kana)
                    Text("${word.r} · ${word.en}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEFEFEF)))
            Text(step.tip, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            Text(
                "Stroke data: KanjiVG, CC BY-SA 3.0",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFFB5B5B5),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun SmallPill(text: String, primary: Boolean, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = if (primary) Color.White else Ink,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (primary) AppColors.Coral else AppColors.Inside)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}

/** 画の先頭から f（0〜1）の長さだけ描く */
private fun DrawScope.drawPart(p: Path, f: Float, c: Color, w: Float) {
    val m = PathMeasure()
    m.setPath(p, false)
    val dst = Path()
    m.getSegment(0f, m.length * f, dst, true)
    drawPath(dst, c, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** 線を長さで等分した n 点に。短すぎる線は null */
private fun resample(pts: List<Offset>, n: Int = 24): List<Offset>? {
    if (pts.size < 2) return null
    val acc = FloatArray(pts.size)
    for (i in 1 until pts.size) acc[i] = acc[i - 1] + hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
    val total = acc.last()
    if (total < 2f) return null
    var j = 0
    return List(n) { k ->
        val t = total * k / (n - 1)
        while (j < pts.size - 2 && acc[j + 1] < t) j++
        val seg = (acc[j + 1] - acc[j]).takeIf { it > 0f } ?: 1f
        val f = (t - acc[j]) / seg
        Offset(pts[j].x + (pts[j + 1].x - pts[j].x) * f, pts[j].y + (pts[j + 1].y - pts[j].y) * f)
    }
}

/** 書き練習のまとめ：その行の5文字をタイルで。押すと鳴る */
@Composable
internal fun WriteWrapTiles(lines: List<works.mawaru.nihongo.data.JpLine>, audio: LessonAudio, player: Player) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { l ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.Inside)
                    .clickable { scope.launch { audio.get(l.jp)?.let { player.play(it) } } }
                    .padding(top = 14.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(l.jp, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 30.sp), color = Mw.colors.ink)
                Text(l.r, style = MaterialTheme.typography.labelMedium, color = AppColors.SubText)
                Text(l.en, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color(0xFFA3A3A3))
            }
        }
    }
    Spacer(Modifier.size(0.dp))
}
