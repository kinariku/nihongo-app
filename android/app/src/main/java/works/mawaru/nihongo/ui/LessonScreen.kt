package works.mawaru.nihongo.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.drawBehind
import works.mawaru.nihongo.audio.PitchTrack
import works.mawaru.nihongo.audio.PitchAnalyzer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.IntrinsicSize
import works.mawaru.nihongo.data.MoraBox
import works.mawaru.nihongo.data.ScriptPart
import works.mawaru.nihongo.data.WordOrder
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.RowScope
import kotlin.math.roundToInt
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import works.mawaru.nihongo.audio.ChibiVoice
import works.mawaru.nihongo.audio.LessonAudio
import works.mawaru.nihongo.audio.Player
import works.mawaru.nihongo.audio.rememberPlayer
import works.mawaru.nihongo.audio.rememberRecorder
import works.mawaru.nihongo.data.AppState
import works.mawaru.nihongo.data.Card
import works.mawaru.nihongo.data.Check
import works.mawaru.nihongo.data.VowelMap
import works.mawaru.nihongo.data.Beats
import works.mawaru.nihongo.data.Pitch
import works.mawaru.nihongo.data.Morph
import works.mawaru.nihongo.data.Zone
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import works.mawaru.nihongo.data.JpLine
import works.mawaru.nihongo.data.Kana
import works.mawaru.nihongo.data.LessonBook
import works.mawaru.nihongo.data.LessonStep
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.BarIcon
import java.io.File

/** 「仕組み」の札の色（butter の濃い方。知識のメモだけに使う） */
private val WhyInk = Color(0xFF7A5F1A)
private val WhyBg = Color(0xFFFFF4D6)

/**
 * レッスン1回（学ぶ側。説明は英語、中身は日本語）。
 * ステップを1枚ずつ：場面 → 気づく → 仕組み → 使う → まとめ。選ぶ・並べるは答えるまで Next が押せない。
 */
@Composable
fun LessonScreen(
    book: LessonBook,
    app: AppState,
    voice: ChibiVoice,
    audio: LessonAudio,
    lessonId: String,
    onClose: () -> Unit,
    onNextLesson: (String) -> Unit,
) {
    val lesson = book.lesson(lessonId)
    val player = rememberPlayer()
    var index by rememberSaveable(lessonId) { mutableIntStateOf(0) }
    val steps = lesson?.steps.orEmpty()

    // 声のモデルを先に開いて、いまの回の声を前から順に作っておく
    LaunchedEffect(lessonId) {
        voice.warm()
        steps.forEach { step ->
            step.texts().forEach { audio.get(it) }
            if (step is LessonStep.Scene) step.lines.filter { !it.isYou }.forEach { audio.get(it.jp, audio.otherVoice) }
        }
    }

    MawaruFrame(
        topBar = {
            BarIcon(MawaruIcons.Close, "Close", onClick = onClose)
            if (steps.isNotEmpty()) {
                Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    CoralProgress((index + 1f) / steps.size)
                }
                Text(
                    "${index + 1} / ${steps.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = AppColors.SubText,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
        },
    ) {
        if (lesson == null || steps.isEmpty()) {
            Text("This lesson isn't available.", modifier = Modifier.padding(24.dp), color = AppColors.SubText)
            return@MawaruFrame
        }
        AnimatedContent(targetState = index, label = "step") { i ->
            val step = steps[i]
            var answered by remember(lessonId, i) {
                mutableStateOf(step !is LessonStep.Pick && step !is LessonStep.Build && step !is LessonStep.Write && !(step is LessonStep.Card && step.check != null))
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (step) {
                    is LessonStep.Scene -> SceneView(step, audio, player)
                    is LessonStep.Point -> PointView(step, audio, player)
                    is LessonStep.Why -> WhyView(step, audio, player)
                    is LessonStep.Diff -> DiffView(step, audio, player)
                    is LessonStep.Pick -> PickView(step, audio, player, onAnswered = { answered = true })
                    is LessonStep.Build -> BuildView(step, audio, player, onAnswered = { answered = true })
                    is LessonStep.Wrap -> WrapView(step, app, voice, audio, player)
                    is LessonStep.Write -> WriteView(step, audio, player, onAnswered = { answered = true })
                    is LessonStep.Card -> CardView(step, app, audio, player, onAnswered = { answered = true })
                }
                Spacer(Modifier.height(4.dp))
                val last = i == steps.lastIndex
                if (last) {
                    val next = book.next(lesson.id)
                    if (next != null) {
                        CoralButton("Next lesson: ${next.title}", onClick = {
                            player.stop()
                            book.markDone(lesson.id)
                            onNextLesson(next.id)
                        }, modifier = Modifier.fillMaxWidth())
                    }
                    MawaruButton(
                        "Back to lessons",
                        onClick = {
                            player.stop()
                            book.markDone(lesson.id)
                            onClose()
                        },
                        kind = if (next != null) ButtonKind.Secondary else ButtonKind.Primary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (i > 0) {
                            MawaruButton("Back", onClick = { player.stop(); index = i - 1 }, kind = ButtonKind.Secondary)
                        }
                        // 答えるまで待たずに先へ進める：答える前は灰色の Skip、答えたらコーラルの Next
                        if (answered) {
                            CoralButton("Next", onClick = { player.stop(); index = i + 1 }, modifier = Modifier.weight(1f))
                        } else {
                            MawaruButton("Skip", onClick = { player.stop(); index = i + 1 }, kind = ButtonKind.Secondary, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** 小さい見出し（Scene・Notice など）。仕組みだけ butter の色 */
@Composable
private fun Kind(text: String, why: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = if (why) WhyInk else AppColors.CoralDark,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
private fun StepTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, color = Mw.colors.ink, modifier = Modifier.padding(horizontal = 4.dp))
}

/** 押すと声が鳴る丸ボタン。声がまだなければ、その場で作る */
@Composable
fun SayButton(
    text: String,
    audio: LessonAudio,
    player: Player,
    modifier: Modifier = Modifier,
    voiceName: String = audio.mainVoice,
    size: Dp = 40.dp,
    filled: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    var loading by remember(text) { mutableStateOf(false) }
    val file = audio.cached(text, voiceName)
    val playing = file != null && player.playing == file.absolutePath
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) AppColors.Coral else AppColors.Peach)
            .clickable(onClickLabel = "Play") {
                if (playing) {
                    player.stop()
                } else if (!loading) {
                    scope.launch {
                        loading = true
                        val f = audio.get(text, voiceName)
                        loading = false
                        if (f != null) player.play(f)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(size * 0.4f),
                strokeWidth = 2.dp,
                color = if (filled) Color.White else AppColors.CoralDark,
            )
        } else {
            Icon(
                if (playing) AppIcons.Stop else AppIcons.Play,
                contentDescription = "Play",
                tint = if (filled) Color.White else AppColors.CoralDark,
                modifier = Modifier.size(size * 0.42f),
            )
        }
    }
}

/** 日本語・ローマ字・英語の3段 */
@Composable
private fun JpText(
    line: JpLine,
    big: Boolean = false,
    modifier: Modifier = Modifier,
    audio: LessonAudio? = null,
    player: Player? = null,
    voiceName: String? = null,
) {
    Column(modifier) {
        val st = if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium
        if (audio != null && player != null) {
            SayText(line.jp, audio, player, style = st, voiceName = voiceName ?: audio.mainVoice)
        } else {
            Text(line.jp, style = st.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
        }
        if (line.r.isNotBlank()) Text(line.r, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = Modifier.padding(top = 4.dp))
        if (line.en.isNotBlank()) Text(line.en, style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText, modifier = Modifier.padding(top = 2.dp))
    }
}

/** 例文の行：左に再生、右に3段 */
@Composable
private fun ExampleRow(line: JpLine, audio: LessonAudio, player: Player) {
    JpText(line, modifier = Modifier.fillMaxWidth(), audio = audio, player = player)
}

@Composable
private fun Examples(lines: List<JpLine>, audio: LessonAudio, player: Player) {
    if (lines.isEmpty()) return
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            lines.forEach { ExampleRow(it, audio, player) }
        }
    }
}

/** 場面：絵と場所、せりふの吹き出し */
@Composable
private fun SceneView(step: LessonStep.Scene, audio: LessonAudio, player: Player) {
    StepTitle(step.place)
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step.emoji.isNotBlank()) Text(step.emoji, fontSize = 40.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            // チャットのように：相手は左、自分は右
            step.lines.forEach { line ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (line.isYou) Alignment.End else Alignment.Start) {
                    if (line.who.isNotBlank()) {
                        Text(line.who, style = MaterialTheme.typography.labelMedium, color = AppColors.SubText, modifier = Modifier.padding(horizontal = 6.dp))
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(
                        Modifier
                            .fillMaxWidth(0.82f)
                            .wrapContentWidth(if (line.isYou) Alignment.End else Alignment.Start),
                    ) {
                        Box(
                            Modifier
                                .clip(if (line.isYou) RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
                                .background(if (line.isYou) AppColors.Peach else AppColors.Inside)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) { JpText(line, audio = audio, player = player, voiceName = if (line.isYou) audio.mainVoice else audio.otherVoice) }
                    }
                }
            }
        }
    }
}

/** 気づく：見出し、ブロックの図、ひと言の説明、例 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PointView(step: LessonStep.Point, audio: LessonAudio, player: Player) {
    Kind("Notice")
    StepTitle(step.title)
    if (step.blocks.isNotEmpty()) {
        WhiteCard {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                step.blocks.forEachIndexed { i, b ->
                    if (i > 0 && !step.beats) Text("+", style = MaterialTheme.typography.titleMedium, color = AppColors.SubText)
                    Column(
                        Modifier
                            .then(if (step.beats) Modifier.width(52.dp) else Modifier)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (b.key) AppColors.Peach else AppColors.Inside)
                            .then(if (b.key) Modifier.border(1.5.dp, AppColors.Coral, RoundedCornerShape(14.dp)) else Modifier)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            b.jp,
                            style = (if (step.beats) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.Bold),
                            color = if (b.key) AppColors.CoralDark else Mw.colors.ink,
                        )
                        if (b.en.isNotBlank()) Text(b.en, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText)
                    }
                }
            }
            if (step.beats) {
                Spacer(Modifier.height(8.dp))
                Text("${step.blocks.size} beats", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            }
        }
    }
    WhiteCard { Text(step.body, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink) }
    Examples(step.examples, audio, player)
}

/** 仕組み：知識のメモ。電球の丸＋見出し＋本文 */
@Composable
private fun WhyView(step: LessonStep.Why, audio: LessonAudio, player: Player) {
    Kind("How it works", why = true)
    WhiteCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(WhyBg), contentAlignment = Alignment.Center) {
                Icon(AppIcons.Bulb, contentDescription = null, tint = WhyInk, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(step.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                Spacer(Modifier.height(6.dp))
                Text(step.body, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink)
            }
        }
    }
    Examples(step.examples, audio, player)
}

/** 英語とここが違う：上に英語の考え方（灰色）、下に日本語（ピーチ） */
@Composable
private fun DiffView(step: LessonStep.Diff, audio: LessonAudio, player: Player) {
    Kind("Not like English")
    StepTitle(step.title)
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DiffSide("English", step.english, AppColors.Inside, AppColors.SubText)
            DiffSide("Japanese", step.japanese, AppColors.Peach, AppColors.CoralDark)
        }
    }
    Examples(step.examples, audio, player)
}

@Composable
private fun DiffSide(label: String, text: String, bg: Color, labelColor: Color) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = labelColor)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink)
    }
}

/**
 * 1枚のカード：見出し、ひと言の説明、英語との違い、聞く音、言ってみる、すぐ1問。
 * あるものだけを上から並べる。
 */
@Composable
private fun CardView(step: LessonStep.Card, app: AppState, audio: LessonAudio, player: Player, onAnswered: () -> Unit) {
    when (step.tag) {
        "why" -> Kind("How it works", why = true)
        "diff" -> Kind("Not like English")
    }
    StepTitle(step.title)
    val hasDiff = step.english.isNotBlank() || step.japanese.isNotBlank()
    // タイトルの下は大きな白いカード1枚。説明・違い・音・言ってみる・問題を全部この中に
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step.body.isNotBlank()) Text(step.body, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink)
            step.vowelMap?.let { VowelMapView(it, audio, player) }
            if (step.beats.isNotEmpty()) BeatsBlock(step.beats, audio, player)
            if (step.pitch.isNotEmpty()) PitchBlock(step.pitch, audio, player)
            if (step.morph.isNotEmpty()) MorphBlock(step.morph, audio, player)
            if (step.quiet.isNotEmpty()) MorphBlock(step.quiet, audio, player, quiet = true)
            if (step.scripts.isNotEmpty()) ScriptsRow(step.scripts, audio, player)
            step.order?.let { OrderBox(it) }
            if (step.zones.isNotEmpty()) ZonesRow(step.zones, step.focus, audio, player)
            step.tap?.let { TapBlock(it, audio, player) }
            step.trace?.let { TraceBlock(it, audio, player) }
            if (step.register.isNotEmpty()) RegisterBlock(step.register, audio, player)
            if (step.deck.isNotEmpty()) DeckBlock(step.deck, audio, player)
            if (step.signs.isNotEmpty()) SignsGrid(step.signs, audio, player)
            if (step.twins.isNotEmpty()) TwinsBlock(step.twins, audio, player)
            if (step.fast.isNotEmpty()) FastRows(step.fast, audio, player)
            if (step.mouth) MouthBlock(audio, player)
            if (step.tongue) TongueBlock(audio, player)
            if (step.clock) ClockBlock(audio, player)
            if (step.kosoa) KosoaBlock(audio, player)
            if (step.chain.isNotEmpty()) ChainBlock(step.chain, audio, player)
            if (step.compare.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                step.compare.forEach { row ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.width(64.dp)) {
                            SayText(row.jp, audio, player, style = MaterialTheme.typography.titleLarge)
                            Text(row.r, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = Color(0xFFA3A3A3), fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.4.sp)) { append("LIKE   ") }
                                    append(row.like)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Mw.colors.ink,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = Color(0xFFA3A3A3), fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.4.sp)) { append("NOT    ") }
                                    append(row.unlike)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppColors.SubText,
                            )
                        }
                    }
                }
            }
            if (hasDiff) {
                DiffLine("EN", step.english, AppColors.Inside, AppColors.SubText)
                DiffLine("JP", step.japanese, AppColors.Peach, AppColors.CoralDark)
            }
            step.show.forEach { line ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 言ってみるのお手本と同じ文は、カードの外の Model で鳴らすので、ここでは再生ボタンを出さない
                    Column(Modifier.weight(1f)) {
                        SayText(line.jp, audio, player)
                        val sub = listOf(line.r, line.en).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                }
            }
            step.check?.let { CheckBlock(it, audio, player, onAnswered) }
        }
    }
    // 録音だけはカードの外：お手本・録音・自分の声の3つの丸ボタン
    step.say?.let { SayDock(it, app, audio, player) }
}

/**
 * 母音の地図：横は舌の前→後ろ、縦は閉じた→開いた。座標はページと同じ 320×232 の枠で、
 * 英語は灰色の点＋単語（単語の置き場所 at は l/r/b を手で決めて重ならないようにしてある）、
 * 日本語は白いふちのコーラルの丸で、押すと鳴る。
 */
@Composable
private fun VowelMapView(map: VowelMap, audio: LessonAudio, player: Player) {
    val scope = rememberCoroutineScope()
    val gray = Color(0xFFC4C4C4)
    val label = Color(0xFF8F8F8F)
    val axis = Color(0xFFB0B0B0)
    val tz = Color(0xFFF5F5F5)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(320f / 232f)) {
            val s = maxWidth / 320f
            Canvas(Modifier.matchParentSize()) {
                val k = size.width / 320f
                val path = Path().apply {
                    moveTo(44 * k, 26 * k); lineTo(300 * k, 26 * k); lineTo(300 * k, 206 * k); lineTo(124 * k, 206 * k); close()
                }
                drawPath(path, tz, style = Stroke(width = 14 * k, join = StrokeJoin.Round))
                drawPath(path, tz)
                map.english.forEach { p -> drawCircle(gray, radius = 3 * k, center = Offset(p.x * k, p.y * k)) }
            }
            val small = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
            Text("front  ←  tongue  →  back", style = small, color = axis, modifier = Modifier.anchor(s * 172, s * 11, 0.5f, 0.5f))
            Text("closed", style = small, color = axis, modifier = Modifier.anchor(s * 30, s * 27, 1f, 0.5f))
            Text("open", style = small, color = axis, modifier = Modifier.anchor(s * 109, s * 206, 1f, 0.5f))
            val word = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal)
            map.english.forEach { p ->
                val m = when (p.at) {
                    "l" -> Modifier.anchor(s * (p.x - 7), s * p.y, 1f, 0.5f)
                    "b" -> Modifier.anchor(s * p.x, s * (p.y + 8), 0.5f, 0f)
                    "t" -> Modifier.anchor(s * p.x, s * (p.y - 6), 0.5f, 1f)
                    else -> Modifier.anchor(s * (p.x + 7), s * p.y, 0f, 0.5f)
                }
                Text(p.label, style = word, color = label, modifier = m)
            }
            map.japanese.forEach { p ->
                Box(
                    Modifier
                        .anchor(s * p.x, s * p.y, 0.5f, 0.5f)
                        .size(s * 36)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(s * 2)
                        .clip(CircleShape)
                        .background(AppColors.Coral)
                        .clickable(onClickLabel = "Play ${p.label}") { scope.launch { audio.get(p.label)?.let { player.play(it) } } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(p.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(gray, "English")
            Legend(AppColors.Coral, "Japanese")
        }
    }
}

@Composable
private fun Legend(c: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9A9A9A))
    }
}

/** 親の中の (x, y) に、自分の幅・高さの (ax, ay) の点を合わせて置く */
private fun Modifier.anchor(x: Dp, y: Dp, ax: Float, ay: Float): Modifier = layout { measurable, c ->
    val p = measurable.measure(c.copy(minWidth = 0, minHeight = 0))
    layout(0, 0) {
        p.place((x.roundToPx() - p.width * ax).roundToInt(), (y.roundToPx() - p.height * ay).roundToInt())
    }
}

/** 行全体を押すと鳴る。左の丸は鳴っている間は停止、読み込み中はくるくる */
internal class PlayState(val loading: Boolean, val playing: Boolean, val toggle: () -> Unit)

@Composable
internal fun rememberPlay(text: String, audio: LessonAudio, player: Player, voiceName: String = audio.mainVoice): PlayState {
    val scope = rememberCoroutineScope()
    var loading by remember(text, voiceName) { mutableStateOf(false) }
    val file = audio.cached(text, voiceName)
    val playing = file != null && player.playing == file.absolutePath
    return PlayState(loading, playing) {
        if (playing) {
            player.stop()
        } else if (!loading) {
            scope.launch {
                loading = true
                val f = audio.get(text, voiceName)
                loading = false
                if (f != null) player.play(f)
            }
        }
    }
}

private val SpkIdle = Color(0xFFD99583)
private val UnderDot = Color(0xFFE5A897)

/** 小さなスピーカーの印。読み込み中はくるくる、鳴っている間は濃いコーラル */
@Composable
internal fun SpkIcon(s: PlayState, size: Dp = 15.dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (s.loading) CircularProgressIndicator(Modifier.size(size * 0.8f), strokeWidth = 1.5.dp, color = AppColors.CoralDark)
        else Icon(AppIcons.Speaker, contentDescription = null, tint = if (s.playing) AppColors.CoralDark else SpkIdle, modifier = Modifier.size(size))
    }
}

/** 太字の日本語そのものを押すと鳴る。右に小さなスピーカーの印 */
@Composable
internal fun SayText(
    text: String,
    audio: LessonAudio,
    player: Player,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    voiceName: String = audio.mainVoice,
    highlight: String? = null,
) {
    val s = rememberPlay(text, audio, player, voiceName)
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = "Play $text", onClick = s.toggle),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val shown = if (highlight.isNullOrEmpty() || !text.contains(highlight)) AnnotatedString(text) else buildAnnotatedString {
            val i = text.indexOf(highlight)
            append(text.substring(0, i))
            withStyle(SpanStyle(color = AppColors.CoralDark)) { append(highlight) }
            append(text.substring(i + highlight.length))
        }
        Text(
            shown,
            style = style.copy(fontWeight = FontWeight.Bold),
            color = if (s.playing) AppColors.CoralDark else Mw.colors.ink,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(bottom = 5.dp)
                .drawBehind {
                    // 押せる日本語のしるし：点線の下線。鳴っている間は実線のコーラル
                    val y = size.height + 3.dp.toPx()
                    val w = 2.dp.toPx()
                    drawLine(
                        if (s.playing) AppColors.Coral else UnderDot,
                        Offset(0f, y), Offset(size.width, y), strokeWidth = w,
                        pathEffect = if (s.playing) null else PathEffect.dashPathEffect(floatArrayOf(w, w * 1.6f)),
                    )
                },
        )
        if (s.loading) CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp, color = AppColors.CoralDark)
    }
}

/** 音の印だけのボタン（書き練習の見出し用） */
@Composable
internal fun SpkButton(text: String, audio: LessonAudio, player: Player) {
    val s = rememberPlay(text, audio, player)
    Box(
        Modifier.size(32.dp).clip(CircleShape).clickable(onClickLabel = "Play $text", onClick = s.toggle),
        contentAlignment = Alignment.Center,
    ) { SpkIcon(s, 20.dp) }
}

@Composable
private fun VisRow(text: String, audio: LessonAudio, player: Player, content: @Composable RowScope.() -> Unit) {
    val s = rememberPlay(text, audio, player)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClickLabel = "Play $text", onClick = s.toggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SpkIcon(s, 18.dp)
        content()
    }
}

/** 右寄せの意味（太字の見出し＋灰色の英語） */
@Composable
private fun RowScope.Meaning(title: String?, en: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
        if (title != null) Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink, modifier = Modifier.padding(bottom = 3.dp))
        Text(en, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, textAlign = TextAlign.End)
    }
}

/** 拍の箱：1拍＝1マス（かな＋小さなローマ字）。ー と ん はピーチ、っ は細いふちの白いマス。2行ごとに区切る */
@Composable
private fun BeatsBlock(rows: List<Beats>, audio: LessonAudio, player: Player) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { i, b ->
            if (i > 0 && i % 2 == 0) Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(Color(0xFFEFEFEF)))
            VisRow(b.label, audio, player) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    b.morae.forEach { Mora(it) }
                }
                Meaning(null, b.en)
            }
        }
    }
}

@Composable
private fun Mora(m: MoraBox) {
    val k = m.kana
    val r = m.r
    val tsu = k == "っ"
    val hold = m.mark && !tsu
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier
            .size(width = 38.dp, height = 54.dp)
            .clip(shape)
            .background(if (hold) AppColors.Peach else if (tsu) Color.White else AppColors.Inside)
            .then(if (tsu) Modifier.border(1.5.dp, Color(0xFFE8A897), shape) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        Text(k, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 20.sp), color = if (hold || tsu) AppColors.CoralDark else Mw.colors.ink)
        Text(r, style = MaterialTheme.typography.labelSmall.copy(fontSize = if (tsu) 9.sp else 10.sp, lineHeight = 11.sp), color = if (hold || tsu) Color(0xFFD08A78) else Color(0xFF9A9A9A))
    }
}

/** 音の高さの線：かなの列の真上に点。上がる（2）は点の代わりに矢じり。点線は「高い」「低い」の目安 */
@Composable
private fun PitchBlock(rows: List<Pitch>, audio: LessonAudio, player: Player) {
    val coral = AppColors.Coral
    val guide = Color(0xFFECECEC)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEach { p ->
            VisRow(p.label, audio, player) {
                val n = p.morae.size
                Box(Modifier.size(width = 36.dp * n, height = 80.dp)) {
                    Canvas(Modifier.matchParentSize()) {
                        val u = 1.dp.toPx()
                        fun y(h: Int) = u * when (h) { 0 -> 44f; 1 -> 22f; else -> 8f }
                        val dash = PathEffect.dashPathEffect(floatArrayOf(3 * u, 3 * u))
                        listOf(22f, 44f).forEach { gy -> drawLine(guide, Offset(2 * u, gy * u), Offset(size.width - 2 * u, gy * u), strokeWidth = u, pathEffect = dash) }
                        val pts = List(n) { Offset(u * (18f + 36f * it), y(p.highs.getOrElse(it) { 0 })) }
                        val line = Path().apply { pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
                        drawPath(line, coral, style = Stroke(2.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        pts.forEachIndexed { i, o ->
                            if (p.highs.getOrElse(i) { 0 } == 2 && i > 0) {
                                val d = o - pts[i - 1]
                                val len = d.getDistance()
                                val ux = d.x / len; val uy = d.y / len
                                val tip = Offset(o.x + ux * 3 * u, o.y + uy * 3 * u)
                                val base = Offset(o.x - ux * 7 * u, o.y - uy * 7 * u)
                                val head = Path().apply {
                                    moveTo(tip.x, tip.y)
                                    lineTo(base.x - uy * 5 * u, base.y + ux * 5 * u)
                                    lineTo(base.x + uy * 5 * u, base.y - ux * 5 * u)
                                    close()
                                }
                                drawPath(head, coral)
                                drawPath(head, coral, style = Stroke(1.5f * u, join = StrokeJoin.Round))
                            } else drawCircle(coral, radius = 5 * u, center = o)
                        }
                    }
                    Row(Modifier.align(Alignment.BottomStart).padding(bottom = 4.dp)) {
                        p.morae.forEach { mb ->
                            val k = mb.kana
                            Text(k, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal), color = Mw.colors.ink, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp))
                        }
                    }
                }
                Meaning(p.label.trimEnd('。', '？'), p.en)
            }
        }
    }
}

/** 英語→日本語：小さく英語、その下にカタカナと、足された・変わった音だけコーラルのローマ字 */
@Composable
private fun MorphBlock(rows: List<Morph>, audio: LessonAudio, player: Player, quiet: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEach { m ->
            VisRow(m.jp, audio, player) {
                Column(Modifier.weight(1f)) {
                    Text(m.en, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), color = Color(0xFF9A9A9A))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(m.jp, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                        Text(
                            buildAnnotatedString {
                                var added = false
                                for (ch in m.r) when (ch) {
                                    '{' -> added = true
                                    '}' -> added = false
                                    else -> if (added) {
                                        withStyle(if (quiet) SpanStyle(color = Color(0xFFCDCDCD)) else SpanStyle(color = AppColors.CoralDark, fontWeight = FontWeight.Bold)) { append(ch) }
                                    } else append(ch)
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.SubText,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 1行に3つの文字：漢字は黒、ひらがなはコーラル、カタカナは灰色の線。押すとその部分が鳴る */
@Composable
private fun ScriptsRow(parts: List<ScriptPart>, audio: LessonAudio, player: Player) {
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
        parts.forEach { p ->
            val (bar, label) = when (p.kind) {
                "hiragana" -> AppColors.Coral to AppColors.CoralDark
                "katakana" -> Color(0xFFC9C9C9) to Color(0xFF8F8F8F)
                else -> Mw.colors.ink to Mw.colors.ink
            }
            Column(
                Modifier.width(IntrinsicSize.Max).clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Play ${p.text}") { scope.launch { audio.get(p.text)?.let { player.play(it) } } },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(p.text, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 28.sp), color = Mw.colors.ink)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(bar))
                Spacer(Modifier.height(6.dp))
                Text(p.kind, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp), color = label)
                Text(p.r, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = Color(0xFF9A9A9A))
            }
        }
    }
}

/** 語順：EN と JP の2段に語を並べ、見てほしい語だけピーチ */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderBox(o: WordOrder) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF7F7F7)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("EN" to o.english, "JP" to o.japanese).forEach { (lab, chips) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(lab, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color(0xFFA3A3A3), modifier = Modifier.width(30.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chips.forEach { c ->
                        val shape = RoundedCornerShape(10.dp)
                        Text(
                            c.text,
                            style = if (lab == "JP") MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp) else MaterialTheme.typography.bodyMedium.copy(fontWeight = if (c.on) FontWeight.Bold else FontWeight.Normal),
                            color = if (c.on) AppColors.CoralDark else if (lab == "JP") Mw.colors.ink else AppColors.SubText,
                            modifier = Modifier
                                .clip(shape)
                                .background(if (c.on) AppColors.Peach else Color.White)
                                .then(if (c.on) Modifier else Modifier.border(1.dp, Color(0xFFE6E6E6), shape))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/** これ・それ・あれ の縄張り：自分・相手・遠く の3マス。focus のマスだけピーチで、押すとその言葉が鳴る */
@Composable
private fun ZonesRow(zones: List<Zone>, focus: Int, audio: LessonAudio, player: Player) {
    val scope = rememberCoroutineScope()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        zones.forEachIndexed { i, z ->
            val on = i == focus
            val far = i == 2
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (on) AppColors.Peach else if (far) Color.White else AppColors.Inside)
                    .then(if (far && !on) Modifier.border(1.5.dp, Color(0xFFE6E6E6), shape) else Modifier)
                    .clickable(onClickLabel = "Play ${z.word}") { scope.launch { audio.get(z.word)?.let { player.play(it) } } }
                    .padding(top = 10.dp, bottom = 12.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(z.where, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp), color = if (on) AppColors.CoralDark else Color(0xFF9A9A9A))
                Spacer(Modifier.height(6.dp))
                ZoneIcon(far, if (on) AppColors.Coral else Color(0xFFCFCFCF))
                Spacer(Modifier.height(4.dp))
                Text(z.word, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = if (on) Mw.colors.ink else Color(0xFF8A8A8A))
                Text(z.r, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9A9A9A))
            }
        }
    }
}

/** 人（頭と肩）か、遠くの山。24 の枠で描く */
@Composable
private fun ZoneIcon(far: Boolean, c: Color) {
    Canvas(Modifier.size(30.dp)) {
        val k = size.width / 24f
        if (far) {
            val p = Path().apply { moveTo(2 * k, 21 * k); lineTo(9 * k, 9.5f * k); lineTo(13 * k, 15 * k); lineTo(16 * k, 11 * k); lineTo(22 * k, 21 * k); close() }
            drawPath(p, c)
        } else {
            drawCircle(c, radius = 4.5f * k, center = Offset(12 * k, 7 * k))
            val p = Path().apply {
                moveTo(3.5f * k, 22 * k)
                cubicTo(3.5f * k, 17 * k, 7.3f * k, 13.5f * k, 12 * k, 13.5f * k)
                cubicTo(16.7f * k, 13.5f * k, 20.5f * k, 17 * k, 20.5f * k, 22 * k)
                close()
            }
            drawPath(p, c)
        }
    }
}

/** 英語との違いの1行（EN・JP の小さな札＋文） */
@Composable
private fun DiffLine(label: String, text: String, bg: Color, labelColor: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = labelColor, modifier = Modifier.padding(top = 3.dp, end = 8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.ink)
    }
}

/** 言ってみる（カードの中）：録ったら お手本・自分の声 を1行で。マイクは押している間だけ録音 */
/**
 * 言ってみる：カードの外に置く3つの丸ボタン。左がお手本、真ん中の大きなコーラルを押している間だけ録音、
 * 離すとお手本→自分の声の順に鳴り、右の「You」でいつでも聞き直せる。
 */
@Composable
private fun SayDock(text: String, app: AppState, audio: LessonAudio, player: Player) {
    val recorder = rememberRecorder()
    val mic = rememberMicPermission()
    val scope = rememberCoroutineScope()
    var mine by remember(text) { mutableStateOf<File?>(null) }
    // 録ったら、お手本と自分の声の高さの線を出す
    var pitch by remember(text) { mutableStateOf<PitchResult?>(null) }
    LaunchedEffect(mine) {
        val f = mine ?: return@LaunchedEffect
        pitch = PitchResult(null, null, working = true)
        val you = PitchAnalyzer.track(f)
        val ref = audio.get(text)?.let { PitchAnalyzer.track(it) }
        pitch = PitchResult(ref, you, working = false)
    }
    // お手本はカードの中の太字をタップ。ここは録音の丸いボタンだけ
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(if (recorder.recording) AppColors.CoralDark else AppColors.Coral)
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        if (!mic.granted) {
                            mic.requestOnly()
                            return@detectTapGestures
                        }
                        player.stop()
                        val file = app.newAudioFile()
                        if (recorder.start(file)) {
                            tryAwaitRelease()
                            val ms = recorder.stop()
                            if (ms > 300 && file.exists()) {
                                mine = file
                                scope.launch { player.playAll(listOfNotNull(audio.get(text), file)) }
                            }
                        }
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Mic, contentDescription = "Hold to record", tint = Color.White, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(if (recorder.recording) "Recording…" else "Hold to say it", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
        if (mic.denied) {
            Spacer(Modifier.height(6.dp))
            Text("Allow the microphone in Settings to record.", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        }
        val f = mine
        if (f != null) {
            Spacer(Modifier.height(16.dp))
            val playing = player.playing == f.absolutePath
            PitchView(pitch ?: PitchResult(null, null, working = true), playing) {
                if (playing) player.stop() else player.play(f)
            }
        }
    }
}

private class PitchResult(val model: PitchTrack?, val you: PitchTrack?, val working: Boolean)

/** 録った声のパネル。押すと自分の声が鳴る。お手本（太いコーラル）と自分（濃い線）の声の高さを重ねる */
@Composable
private fun PitchView(r: PitchResult, playing: Boolean, onTap: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .clickable(onClickLabel = "Play your voice", onClick = onTap)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Your voice", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink, modifier = Modifier.weight(1f))
            Text(if (playing) "Playing…" else "Tap to play", style = MaterialTheme.typography.labelSmall, color = if (playing) AppColors.CoralDark else Color(0xFFA3A3A3))
        }
        Spacer(Modifier.height(8.dp))
        val you = r.you?.takeIf { it.runs.isNotEmpty() }
        when {
            r.working -> Text("Listening to your voice…", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            you == null -> Text("I couldn't hear a clear voice. Try again a little louder.", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            else -> {
                val model = r.model?.takeIf { it.runs.isNotEmpty() }
                val ink = if (playing) AppColors.CoralDark else Mw.colors.ink
                val coral = AppColors.Coral.copy(alpha = 0.55f)
                Canvas(Modifier.fillMaxWidth().height(84.dp)) {
                    val mid = size.height / 2
                    val k = (size.height / 2 - 6f) / 7f
                    drawLine(Color(0xFFEBEBEB), Offset(0f, mid), Offset(size.width, mid), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())))
                    fun line(t: PitchTrack, color: Color, wd: Float) {
                        val span = maxOf(0.2f, t.end - t.start)
                        t.runs.forEach { run ->
                            val path = Path()
                            run.forEachIndexed { i, p ->
                                val x = 4f + (p.t - t.start) / span * (size.width - 8f)
                                val y = mid - p.st.coerceIn(-7f, 7f) * k
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, color, style = Stroke(width = wd, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    model?.let { line(it, coral, 5.dp.toPx()) }
                    line(you, ink, 3.dp.toPx())
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (model != null) {
                        PitchLegend(coral, 5.dp, "Model")
                        Spacer(Modifier.width(12.dp))
                    }
                    PitchLegend(Mw.colors.ink, 3.dp, "You")
                    Spacer(Modifier.weight(1f))
                    Text("higher ↑ · lower ↓", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA3A3A3))
                }
            }
        }
    }
}

@Composable
private fun PitchLegend(color: Color, thick: Dp, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(14.dp).height(thick).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText)
    }
}

@Composable
private fun DockSide(label: String, button: @Composable () -> Unit) {
    Column(Modifier.padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        button()
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = AppColors.SubText)
    }
}

/** カードの外（灰色の地）に置く白い丸の再生ボタン */
@Composable
private fun RoundSide(enabled: Boolean, playing: Boolean, loading: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = AppColors.CoralDark)
        else Icon(if (playing) AppIcons.Stop else AppIcons.Play, contentDescription = label, tint = if (enabled) AppColors.CoralDark else Color(0xFFD0D0D0), modifier = Modifier.size(20.dp))
    }
}

/** 問題（カードの中）：1行の問い（声の問題なら横に再生）、選択肢、答えたら短いひと言 */
@Composable
private fun CheckBlock(check: Check, audio: LessonAudio, player: Player, onAnswered: () -> Unit) {
    var picked by remember(check) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val play = check.play
    if (play != null) {
        LaunchedEffect(check) { audio.get(play)?.let { player.play(it) } }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Text(check.prompt, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink, modifier = Modifier.weight(1f))
        if (play != null) {
            Spacer(Modifier.width(12.dp))
            SayButton(play, audio, player, size = 48.dp, filled = true)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceList(check.choices, check.answer, picked) { i ->
            picked = i
            onAnswered()
            val say = play ?: check.choices[check.answer].jp
            scope.launch { audio.get(say)?.let { player.play(it) } }
        }
    }
    picked?.let { p ->
        Text(
            (if (p == check.answer) "✓ " else "") + check.explain,
            style = MaterialTheme.typography.bodyMedium,
            color = if (p == check.answer) AppColors.MintDark else AppColors.SubText,
        )
    }
}

/** 選択肢の列（白いカードの中に置く薄いグレーの行）。答えたら正解をミント、選んだまちがいは少し濃い灰色 */
@Composable
private fun ChoiceList(choices: List<JpLine>, answer: Int, picked: Int?, onPick: (Int) -> Unit) {
    choices.forEachIndexed { i, choice ->
        val answered = picked != null
        val isAnswer = i == answer
        val bg = when {
            answered && isAnswer -> AppColors.Mint
            answered && i == picked -> PickedWrong
            else -> AppColors.Inside
        }
        val ink = when {
            answered && isAnswer -> AppColors.MintDark
            answered -> AppColors.SubText
            else -> Mw.colors.ink
        }
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(bg)
                .then(if (answered && isAnswer) Modifier.border(1.5.dp, AppColors.MintLine, RoundedCornerShape(16.dp)) else Modifier)
                .clickable(enabled = !answered) { onPick(i) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            if (choice.jp.isNotBlank()) {
                Text(choice.jp, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ink)
                if (choice.r.isNotBlank()) Text(choice.r, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            } else {
                Text(choice.en, style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (answered && isAnswer) FontWeight.Bold else FontWeight.Normal), color = ink)
            }
        }
    }
}

/** 選んだまちがいの行（灰色を少し濃く。赤は使わない） */
private val PickedWrong = Color(0xFFE3E3E3)

/** 選ぶ：play があれば声だけ。答えると正解をミント、選んだまちがいは灰色 */
@Composable
private fun PickView(step: LessonStep.Pick, audio: LessonAudio, player: Player, onAnswered: () -> Unit) {
    var picked by remember(step) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val play = step.play
    if (play != null) {
        LaunchedEffect(step) { audio.get(play)?.let { player.play(it) } }
    }
    Kind("Try it")
    StepTitle(step.prompt)
    if (play != null) {
        WhiteCard(padding = 24.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                SayButton(play, audio, player, size = 72.dp, filled = true)
                Spacer(Modifier.height(10.dp))
                Text("Sound only · tap to hear again", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            }
        }
    }
    step.choices.forEachIndexed { i, choice ->
        val answered = picked != null
        val isAnswer = i == step.answer
        val bg = when {
            answered && isAnswer -> AppColors.Mint
            answered && i == picked -> AppColors.Inside
            else -> Mw.colors.card
        }
        val ink = when {
            answered && isAnswer -> AppColors.MintDark
            answered -> AppColors.SubText
            else -> Mw.colors.ink
        }
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(bg)
                .then(if (answered && isAnswer) Modifier.border(1.5.dp, AppColors.MintLine, RoundedCornerShape(20.dp)) else Modifier)
                .clickable(enabled = !answered) {
                    picked = i
                    onAnswered()
                    val say = play ?: step.choices[step.answer].jp
                    scope.launch { audio.get(say)?.let { player.play(it) } }
                }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            if (choice.jp.isNotBlank()) {
                Text(choice.jp, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ink)
                if (choice.r.isNotBlank()) Text(choice.r, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
            } else {
                Text(choice.en, style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (answered && isAnswer) FontWeight.Bold else FontWeight.Normal), color = ink)
            }
        }
    }
    picked?.let { p ->
        WhiteCard {
            Text(
                (if (p == step.answer) "Yes! " else "Not quite. ") + step.explain,
                style = MaterialTheme.typography.bodyLarge,
                color = if (p == step.answer) AppColors.MintDark else Mw.colors.ink,
            )
        }
    }
}

/** 並べる：札を順に押して文を作る。上の枠の札を押すと戻せる */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildView(step: LessonStep.Build, audio: LessonAudio, player: Player, onAnswered: () -> Unit) {
    var chosen by remember(step) { mutableStateOf(listOf<Int>()) }
    var result by remember(step) { mutableStateOf<Boolean?>(null) }
    var note by remember(step) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val ok = result == true
    StepTitle(step.prompt)
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 並べた札の枠（薄いグレー。正解ならミント）
            FlowRow(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (ok) AppColors.Mint else AppColors.Inside)
                    .then(if (ok) Modifier.border(1.5.dp, AppColors.MintLine, RoundedCornerShape(16.dp)) else Modifier)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (chosen.isEmpty()) {
                    Text("Tap the pieces in order", style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText, modifier = Modifier.padding(6.dp))
                }
                chosen.forEachIndexed { k, ti ->
                    Tile(step.tiles[ti].jp, inSlot = true, enabled = result == null) {
                        chosen = chosen.toMutableList().also { it.removeAt(k) }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                step.tiles.forEachIndexed { i, t ->
                    Tile(t.jp, inSlot = false, enabled = result == null && i !in chosen, used = i in chosen) {
                        chosen = chosen + i
                    }
                }
            }
            if (result == null) {
                CoralButton("Check", onClick = {
                    val got = chosen.map { step.tiles[it].jp }
                    val alt = step.alts.firstOrNull { it.first == got }
                    result = got == step.answer || alt != null
                    note = alt?.second
                    onAnswered()
                    scope.launch { audio.get(step.full.jp)?.let { player.play(it) } }
                }, enabled = chosen.isNotEmpty(), modifier = Modifier.fillMaxWidth())
            } else {
                Text(
                    if (ok) "✓ Yes!" else "Not quite. Here's the answer:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ok) AppColors.MintDark else AppColors.SubText,
                )
                note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText) }
                ExampleRow(step.full, audio, player)
                if (!ok) {
                    MawaruButton("Try again", onClick = { chosen = emptyList(); result = null; note = null }, kind = ButtonKind.Secondary, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}

/** 札：枠の中は白にコーラルの字、手もとの札はピーチ、使った札は薄く */
@Composable
private fun Tile(text: String, inSlot: Boolean, enabled: Boolean, used: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = when {
            used -> AppColors.Inside
            else -> AppColors.CoralDark
        },
        textAlign = TextAlign.Center,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    used -> AppColors.Inside
                    inSlot -> Mw.colors.card
                    else -> AppColors.Peach
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** まとめ：これで言えること（1タップで My 100 へ）と、呼び名 */
@Composable
private fun WrapView(step: LessonStep.Wrap, app: AppState, voice: ChibiVoice, audio: LessonAudio, player: Player) {
    val scope = rememberCoroutineScope()
    var adding by remember(step) { mutableStateOf(setOf<String>()) }
    val name = step.name
    StepTitle(if (step.noAdd) "You can now write" else if (step.canSay.isNotEmpty()) "You can now say" else "Done")
    // まとめも大きな白いカード1枚：言えるようになったフレーズ（My 100 へ）と、呼び名
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(AppColors.Mint).align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MawaruIcons.Check, contentDescription = null, tint = AppColors.MintDark, modifier = Modifier.size(24.dp))
            }
            if (step.noAdd) {
                WriteWrapTiles(step.canSay, audio, player)
                Text(
                    "Tap one to hear it. Write the row once more on paper to make it stick.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.SubText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!step.noAdd) step.canSay.forEach { line ->
                val inBox = app.box.any { it.phrase == line.jp }
                val busy = line.jp in adding
                Row(verticalAlignment = Alignment.CenterVertically) {
                    JpText(line, modifier = Modifier.weight(1f), audio = audio, player = player)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            inBox -> "In My 100"
                            busy -> "Adding…"
                            else -> "+ My 100"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (inBox) AppColors.MintDark else AppColors.CoralDark,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (inBox) AppColors.Mint else AppColors.Peach)
                            .clickable(enabled = !inBox && !busy) {
                                adding = adding + line.jp
                                scope.launch {
                                    addToMy100(app, voice, audio, line)
                                    adding = adding - line.jp
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            if (name != null) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppColors.Inside).padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(WhyBg), contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Bulb, contentDescription = null, tint = WhyInk, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        FieldLabel("The proper name")
                        Spacer(Modifier.height(4.dp))
                        Text(name.jp, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                        Spacer(Modifier.height(4.dp))
                        Text("${name.r} · ${name.en}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                        if (step.nameBody.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(step.nameBody, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.ink)
                        }
                    }
                }
            }
        }
    }
}

/**
 * レッスンのフレーズを My 100 のカードにする。読みと PT は chibi-yomi から（取れなければ下書き）、
 * 声はその読みで作り直す。ローマ字はレッスンの手書き（助詞の wa・o が正しいので）。
 */
private suspend fun addToMy100(app: AppState, voice: ChibiVoice, audio: LessonAudio, line: JpLine) {
    val reading = voice.read(line.jp)
    val (kana, highs) = if (reading != null) {
        Kana.fromAccentReading(reading.tokens)
    } else {
        val k = Kana.hiraganaDraft(line.jp) ?: ""
        k to Kana.draftHighs(Kana.morae(k))
    }
    val morae = Kana.morae(kana)
    val pt = if (morae.isNotEmpty()) Kana.pt(morae, highs) else ""
    val name = audio.mainVoice
    val file = app.newAudioFile("wav")
    val ms = voice.speak(line.jp, reading, name, file)
    val hasAudio = ms != null && file.exists() && file.length() > 0
    if (!hasAudio) file.delete()
    if (app.box.any { it.phrase == line.jp }) return
    app.saveCard(
        Card(
            id = app.newCardId(),
            phrase = line.jp,
            meaning = line.en,
            pt = pt,
            kana = kana,
            romaji = line.r.ifBlank { Kana.romaji(kana) },
            audioFile = if (hasAudio) file.name else null,
            audioMs = ms ?: 0,
            ttsVoice = if (hasAudio) name else "",
        ),
    )
}
