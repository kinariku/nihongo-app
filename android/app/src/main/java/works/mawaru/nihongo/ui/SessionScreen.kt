package works.mawaru.nihongo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import works.mawaru.nihongo.audio.Player
import works.mawaru.nihongo.audio.Recorder
import works.mawaru.nihongo.audio.rememberPlayer
import works.mawaru.nihongo.audio.rememberRecorder
import works.mawaru.nihongo.data.AppState
import works.mawaru.nihongo.data.Card
import works.mawaru.nihongo.data.Drill
import works.mawaru.nihongo.data.Kana
import works.mawaru.nihongo.data.SessionItem
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.BarIcon
import java.io.File

/** ミニ練習（学ぶ側。英語の画面）。3〜5枚、1〜2分 */
@Composable
fun SessionScreen(app: AppState, onClose: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val items = remember(round) { app.pickSession() }
    var index by remember(round) { mutableIntStateOf(0) }
    val startedAt = remember(round) { System.currentTimeMillis() }
    var finishedAt by remember(round) { mutableLongStateOf(0L) }
    val player = rememberPlayer()
    val done = index >= items.size

    MawaruFrame(
        topBar = {
            BarIcon(MawaruIcons.Close, "Close", onClick = onClose)
            if (!done && items.isNotEmpty()) {
                Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    CoralProgress((index + 1f) / items.size)
                }
                Text(
                    "${index + 1} / ${items.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = AppColors.SubText,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
        },
    ) {
        if (items.isEmpty()) {
            Text("Add some cards first.", modifier = Modifier.padding(24.dp), color = AppColors.SubText)
            return@MawaruFrame
        }
        AnimatedContent(targetState = index, label = "drill") { i ->
            val item = items.getOrNull(i)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (item == null) {
                    DoneView(
                        app = app,
                        items = items,
                        seconds = ((if (finishedAt > 0) finishedAt else System.currentTimeMillis()) - startedAt) / 1000,
                        player = player,
                        onBack = onClose,
                        onAgain = { round++ },
                    )
                } else {
                    val next: (Boolean?) -> Unit = { correct ->
                        player.stop()
                        app.recordPractice(item.card.id, correct)
                        if (i + 1 >= items.size) finishedAt = System.currentTimeMillis()
                        index = i + 1
                    }
                    when (item.drill) {
                        Drill.ListenRepeat -> ListenRepeat(app, item.card, player, next)
                        Drill.PickMeaning -> PickMeaning(app, item, player, next)
                        Drill.DialogLine -> YourLine(app, item.card, player, next)
                    }
                }
            }
        }
    }
}

@Composable
private fun DrillTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, color = Mw.colors.ink, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
}

/** 聞いてまねる：お手本と PT を見て、押している間だけ録音。離すと お手本 → 自分の声 */
@Composable
private fun ListenRepeat(app: AppState, card: Card, player: Player, next: (Boolean?) -> Unit) {
    val model = app.audioFile(card.audioFile)
    val recorder = rememberRecorder()
    var mine by remember(card.id) { mutableStateOf<File?>(null) }
    LaunchedEffect(card.id) { player.play(model) }

    DrillTitle("Listen and repeat")
    WhiteCard(padding = 24.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PlayButton(model, player, size = 56.dp, label = "Play the model")
            Spacer(Modifier.height(12.dp))
            Text(card.phrase, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold), color = Mw.colors.ink, textAlign = TextAlign.Center)
            if (card.pt.isNotBlank()) PtText(card.pt, MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(card.meaning, style = MaterialTheme.typography.bodyLarge, color = AppColors.SubText, textAlign = TextAlign.Center)
        }
    }
    if (mine != null) {
        WhiteCard {
            FieldLabel("Compare")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayButton(model, player, size = 40.dp, label = "Model")
                    Text("Model", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayButton(mine, player, size = 40.dp, label = "You")
                    Text("You", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
    HoldToSpeak(app, recorder, player, onRecorded = { f ->
        mine = f
        player.playAll(listOfNotNull(model, f))
    })
    CoralButton("Next", onClick = { next(null) }, modifier = Modifier.fillMaxWidth())
}

/** 押している間だけ録音するボタン */
@Composable
internal fun HoldToSpeak(app: AppState, recorder: Recorder, player: Player, onRecorded: (File) -> Unit, label: String = "Hold to speak · let go to compare") {
    val mic = rememberMicPermission()
    // 録音中の表示が変わっても押している指を見失わないよう、ジェスチャーは作り直さず、最新の処理だけ差し替える
    val latestOnRecorded by rememberUpdatedState(onRecorded)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(84.dp)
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
                            if (ms > 300 && file.exists()) latestOnRecorded(file)
                        }
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Mic, contentDescription = label, tint = if (recorder.recording) Mw.colors.card else Mw.colors.ink, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (recorder.recording) "Recording… let go to compare" else label,
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.SubText,
        )
        if (mic.denied) Text("Allow the microphone in Settings to record.", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
    }
}

/** 音で選ぶ：文字は出さず、声だけ聞いて英語の意味を選ぶ */
@Composable
private fun PickMeaning(app: AppState, item: SessionItem, player: Player, next: (Boolean?) -> Unit) {
    val card = item.card
    val audio = app.audioFile(card.audioFile)
    var picked by remember(card.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(card.id) { player.play(audio) }

    DrillTitle("What does it mean?")
    WhiteCard(padding = 24.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PlayButton(audio, player, size = 72.dp, filled = true, label = "Hear it again")
            Spacer(Modifier.height(10.dp))
            Text("Sound only · tap to hear again", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        }
    }
    item.choices.forEach { choice ->
        val isAnswer = choice == card.meaning
        val answered = picked != null
        val bg = when {
            answered && isAnswer -> AppColors.Mint
            answered && choice == picked -> AppColors.Inside
            else -> Mw.colors.card
        }
        Text(
            choice,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (answered && isAnswer) FontWeight.Bold else FontWeight.Normal),
            color = when {
                answered && isAnswer -> AppColors.MintDark
                answered && choice != picked -> AppColors.SubText
                else -> Mw.colors.ink
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(bg)
                .then(if (answered && isAnswer) Modifier.border(1.5.dp, AppColors.MintLine, RoundedCornerShape(20.dp)) else Modifier)
                .clickable(enabled = !answered) {
                    picked = choice
                    player.play(audio)
                }
                .padding(horizontal = 20.dp, vertical = 16.dp),
        )
    }
    if (picked != null) {
        val right = picked == card.meaning
        WhiteCard {
            Text(
                (if (right) "Nice! " else "It's ") + card.phrase,
                style = MaterialTheme.typography.titleMedium,
                color = if (right) AppColors.MintDark else Mw.colors.ink,
            )
        }
        CoralButton("Next", onClick = { next(right) }, modifier = Modifier.fillMaxWidth())
    }
}

/** 会話の「ここ！」：相手のせりふを聞いて、自分の番を声で言う */
@Composable
private fun YourLine(app: AppState, card: Card, player: Player, next: (Boolean?) -> Unit) {
    val model = app.audioFile(card.audioFile)
    val aAudio = app.audioFile(card.dialogAAudioFile)
    val recorder = rememberRecorder()
    var shown by remember(card.id) { mutableStateOf(false) }
    var mine by remember(card.id) { mutableStateOf<File?>(null) }
    LaunchedEffect(card.id) { if (aAudio != null) player.play(aAudio) }

    DrillTitle("Your line")
    WhiteCard {
        DialogLine("A", card.dialogA, aAudio, player, mine = false)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("B", style = MaterialTheme.typography.labelLarge, color = AppColors.SubText, modifier = Modifier.padding(end = 10.dp))
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(AppColors.Peach).padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Column {
                    Text(
                        if (shown) card.phrase else "ここ！",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AppColors.CoralDark,
                    )
                    Text(card.meaning, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                }
            }
            if (shown) {
                Spacer(Modifier.width(8.dp))
                PlayButton(model, player, size = 36.dp, label = "Play B")
            }
        }
        if (!shown && card.pt.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text("Hint: " + hint(card.pt), style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText)
        }
    }
    if (mine != null) {
        WhiteCard {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                FieldLabel("You", Modifier.weight(1f))
                PlayButton(mine, player, size = 40.dp, label = "You")
            }
        }
    }
    HoldToSpeak(app, recorder, player, label = "Hold to say your line", onRecorded = { f ->
        mine = f
        shown = true
        player.playAll(listOfNotNull(f, model))
    })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (!shown) {
            MawaruButton("Show answer", onClick = { shown = true; player.play(model) }, kind = ButtonKind.Secondary, modifier = Modifier.weight(1f))
        }
        CoralButton("Next", onClick = { next(null) }, modifier = Modifier.weight(1f))
    }
}

/** ヒント：語ごとの最初の拍だけ（CHO… MA…） */
private fun hint(pt: String): String =
    pt.split(' ').filter { it.isNotBlank() }.joinToString(" ") { w ->
        val first = Kana.ptSegments(w).firstOrNull()?.first.orEmpty()
        first.take(3) + "…"
    }

/** 終わり：練習したカードを見せる */
@Composable
private fun DoneView(
    app: AppState,
    items: List<SessionItem>,
    seconds: Long,
    player: Player,
    onBack: () -> Unit,
    onAgain: () -> Unit,
) {
    WhiteCard(padding = 24.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(AppColors.Mint), contentAlignment = Alignment.Center) {
                Icon(MawaruIcons.Check, contentDescription = null, tint = AppColors.MintDark, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text("Done!", style = MaterialTheme.typography.headlineSmall, color = Mw.colors.ink)
            val m = seconds / 60
            val s = seconds % 60
            Text(
                "${items.size} cards · " + (if (m > 0) "$m min $s s" else "$s s"),
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.SubText,
            )
        }
    }
    items.map { it.card }.distinctBy { it.id }.forEach { card ->
        WhiteCard(padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayButton(app.audioFile(card.audioFile), player, size = 40.dp, label = "Play")
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.phrase, style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink)
                    Text(card.meaning, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                }
            }
        }
    }
    WhiteCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("My 100", style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink, modifier = Modifier.weight(1f))
            Text("${app.box.size} / 100", style = MaterialTheme.typography.titleMedium, color = AppColors.CoralDark)
        }
        Spacer(Modifier.height(8.dp))
        CoralProgress(app.box.size / 100f)
    }
    CoralButton("Back to My 100", onClick = onBack, modifier = Modifier.fillMaxWidth())
    MawaruButton("One more round", onClick = onAgain, kind = ButtonKind.Secondary, icon = AppIcons.Repeat, modifier = Modifier.fillMaxWidth())
}
