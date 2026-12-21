package works.mawaru.nihongo.ui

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
                mutableStateOf(step !is LessonStep.Pick && step !is LessonStep.Build && !(step is LessonStep.Card && step.check != null))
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
                        CoralButton("Next", onClick = { player.stop(); index = i + 1 }, enabled = answered, modifier = Modifier.weight(1f))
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
                color = if (filled) Mw.colors.ink else AppColors.CoralDark,
            )
        } else {
            Icon(
                if (playing) AppIcons.Stop else AppIcons.Play,
                contentDescription = "Play",
                tint = if (filled) Mw.colors.ink else AppColors.CoralDark,
                modifier = Modifier.size(size * 0.42f),
            )
        }
    }
}

/** 日本語・ローマ字・英語の3段 */
@Composable
private fun JpText(line: JpLine, big: Boolean = false, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            line.jp,
            style = (if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.Bold),
            color = Mw.colors.ink,
        )
        if (line.r.isNotBlank()) Text(line.r, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        if (line.en.isNotBlank()) Text(line.en, style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText)
    }
}

/** 例文の行：左に再生、右に3段 */
@Composable
private fun ExampleRow(line: JpLine, audio: LessonAudio, player: Player) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SayButton(line.jp, audio, player)
        Spacer(Modifier.width(12.dp))
        JpText(line, modifier = Modifier.weight(1f))
    }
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
            Text(step.emoji, fontSize = 40.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            step.lines.forEach { line ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (line.who.isNotBlank()) {
                        Text(line.who, style = MaterialTheme.typography.labelMedium, color = AppColors.SubText, modifier = Modifier.width(44.dp))
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (line.isYou) AppColors.Peach else AppColors.Inside)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) { JpText(line) }
                    Spacer(Modifier.width(8.dp))
                    SayButton(line.jp, audio, player, voiceName = if (line.isYou) audio.mainVoice else audio.otherVoice, size = 36.dp)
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
            step.compare.forEach { row ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SayButton(row.jp, audio, player, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.width(44.dp)) {
                        Text(row.jp, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                        Text(row.r, style = MaterialTheme.typography.labelSmall, color = AppColors.SubText)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = AppColors.MintDark, fontWeight = FontWeight.Bold)) { append("like  ") }
                                append(row.like)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Mw.colors.ink,
                        )
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("not  ") }
                                append(row.unlike)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.SubText,
                        )
                    }
                }
            }
            if (hasDiff) {
                DiffLine("EN", step.english, AppColors.Inside, AppColors.SubText)
                DiffLine("JP", step.japanese, AppColors.Peach, AppColors.CoralDark)
            }
            step.show.forEach { line ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SayButton(line.jp, audio, player)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(line.jp, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                        val sub = listOf(line.r, line.en).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                }
            }
            step.say?.let { SayBlock(it, app, audio, player) }
            step.check?.let { CheckBlock(it, audio, player, onAnswered) }
        }
    }
}

/**
 * 母音の地図：横は舌の前→後ろ、縦は高い→低い。英語の母音（灰色の単語）と日本語の5つ（コーラルの丸、押すと鳴る）
 */
@Composable
private fun VowelMapView(map: VowelMap, audio: LessonAudio, player: Player) {
    val scope = rememberCoroutineScope()
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Inside),
    ) {
        val w = maxWidth
        val h = maxHeight
        val pad = 22.dp
        fun px(x: Float) = pad + (w - pad * 2) * x
        fun py(y: Float) = pad + (h - pad * 2) * y
        Text("tongue high", style = MaterialTheme.typography.labelSmall, color = AppColors.SubText, modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
        Text("tongue low", style = MaterialTheme.typography.labelSmall, color = AppColors.SubText, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
        Text("front", style = MaterialTheme.typography.labelSmall, color = AppColors.SubText, modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp))
        Text("back", style = MaterialTheme.typography.labelSmall, color = AppColors.SubText, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp))
        map.english.forEach { p ->
            Text(
                p.label + if (p.slide) " ↗" else "",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF8A8A8A),
                modifier = Modifier.offset(x = px(p.x) - 18.dp, y = py(p.y) - 8.dp),
            )
        }
        map.japanese.forEach { p ->
            Column(
                Modifier
                    .offset(x = px(p.x) - 21.dp, y = py(p.y) - 21.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(AppColors.Coral)
                    .clickable(onClickLabel = "Play") { scope.launch { audio.get(p.label)?.let { player.play(it) } } },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(p.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                Text(p.sub, style = MaterialTheme.typography.labelSmall, color = Mw.colors.ink)
            }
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
@Composable
private fun SayBlock(text: String, app: AppState, audio: LessonAudio, player: Player) {
    val recorder = rememberRecorder()
    val scope = rememberCoroutineScope()
    var mine by remember(text) { mutableStateOf<File?>(null) }
    if (mine != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SayButton(text, audio, player, size = 36.dp)
                Text("Model", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayButton(mine, player, size = 36.dp, label = "You")
                Text("You", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
    HoldToSpeak(app, recorder, player, label = "Hold to say it", onRecorded = { f ->
        mine = f
        scope.launch {
            val model = audio.get(text)
            player.playAll(listOfNotNull(model, f))
        }
    })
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
                    result = chosen.map { step.tiles[it].jp } == step.answer
                    onAnswered()
                    scope.launch { audio.get(step.full.jp)?.let { player.play(it) } }
                }, enabled = chosen.isNotEmpty(), modifier = Modifier.fillMaxWidth())
            } else {
                Text(
                    if (ok) "✓ Yes!" else "Here's the answer:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ok) AppColors.MintDark else AppColors.SubText,
                )
                ExampleRow(step.full, audio, player)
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
    StepTitle(if (step.canSay.isNotEmpty()) "You can now say" else "Done")
    // まとめも大きな白いカード1枚：言えるようになったフレーズ（My 100 へ）と、呼び名
    WhiteCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(AppColors.Mint).align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MawaruIcons.Check, contentDescription = null, tint = AppColors.MintDark, modifier = Modifier.size(24.dp))
            }
            step.canSay.forEach { line ->
                val inBox = app.box.any { it.phrase == line.jp }
                val busy = line.jp in adding
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SayButton(line.jp, audio, player)
                    Spacer(Modifier.width(12.dp))
                    JpText(line, modifier = Modifier.weight(1f))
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
                        Text(name.jp, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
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
