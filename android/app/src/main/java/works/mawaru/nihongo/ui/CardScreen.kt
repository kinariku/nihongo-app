package works.mawaru.nihongo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import works.mawaru.nihongo.audio.LessonAudio
import works.mawaru.nihongo.audio.rememberPlayer
import works.mawaru.nihongo.data.AppState
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.BarIcon
import works.mawaru.uikit.containers.BarTitle

/** カードを開いたところ。開くとすぐ声が鳴る */
@Composable
fun CardScreen(
    app: AppState,
    cardId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onGo: (String) -> Unit,
    lessonAudio: LessonAudio,
) {
    val cards = app.box
    val index = cards.indexOfFirst { it.id == cardId }
    val card = cards.getOrNull(index)
    val player = rememberPlayer()
    val audio = card?.let { app.audioFile(it.audioFile) }
    // 開くとまず声。鳴り終わったら（止めたときも）実際の場面がくり返し流れはじめる
    var clipGo by remember(cardId) { mutableStateOf(false) }
    LaunchedEffect(cardId) {
        if (audio != null) {
            player.play(audio)
            delay(300)
            snapshotFlow { player.playing }.first { it == null }
        }
        clipGo = true
    }

    MawaruFrame(
        topBar = {
            BarIcon(MawaruIcons.ArrowBack, "Back", onClick = onBack)
            BarTitle(if (card != null) "${index + 1} / ${cards.size}" else "")
            if (card != null && app.isCreator) BarIcon(MawaruIcons.Pencil, "直す", onClick = { onEdit(card.id) })
        },
    ) {
        if (card == null) {
            Text("This card was removed.", modifier = Modifier.padding(24.dp), color = AppColors.SubText)
            return@MawaruFrame
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WhiteCard(padding = 24.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        card.phrase,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
                        color = Mw.colors.ink,
                        textAlign = TextAlign.Center,
                    )
                    if (card.pt.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        PtText(card.pt, MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, letterSpacing = 0.5.sp))
                    }
                    if (card.romaji.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(card.romaji, style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText)
                    }
                    Spacer(Modifier.height(16.dp))
                    PlayButton(audio, player, size = 64.dp, filled = true, label = "Play")
                    Spacer(Modifier.height(16.dp))
                    Text(card.meaning, style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink, textAlign = TextAlign.Center)
                    if (card.literal.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Literally: ${card.literal}", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, textAlign = TextAlign.Center)
                    }
                }
            }
            card.clip?.let { clip ->
                // 声のボタンを押している間は場面を止める（音が重ならないように）
                SceneClipCard(clip, start = clipGo, pausedForVoice = player.playing != null)
            }
            if (card.hasDialog) {
                WhiteCard {
                    FieldLabel("In a chat")
                    Spacer(Modifier.height(10.dp))
                    DialogLine("A", card.dialogA, app.audioFile(card.dialogAAudioFile), player, mine = false)
                    Spacer(Modifier.height(8.dp))
                    DialogLine("B", card.phrase, audio, player, mine = true)
                }
            }
            if (card.memo.isNotBlank()) {
                WhiteCard {
                    IconLine(AppIcons.Bulb) {
                        FieldLabel("Note")
                        Text(card.memo, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink)
                    }
                }
            }
            if (card.examples.isNotEmpty()) {
                WhiteCard {
                    FieldLabel("More ways to use it")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        card.examples.forEach { ex ->
                            Column {
                                SayText(ex.jp, lessonAudio, player)
                                if (ex.kana.isNotBlank()) {
                                    Text(works.mawaru.nihongo.data.Kana.romaji(ex.kana), style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = Modifier.padding(top = 4.dp))
                                }
                                if (ex.en.isNotBlank()) {
                                    Text(ex.en, style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText, modifier = Modifier.padding(top = 2.dp))
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MawaruButton(
                    "Previous",
                    onClick = { cards.getOrNull(index - 1)?.let { onGo(it.id) } },
                    kind = ButtonKind.Secondary,
                    icon = MawaruIcons.ArrowBack,
                    enabled = index > 0,
                )
                MawaruButton(
                    "Next",
                    onClick = { cards.getOrNull(index + 1)?.let { onGo(it.id) } },
                    kind = ButtonKind.Secondary,
                    icon = MawaruIcons.ArrowForward,
                    enabled = index < cards.lastIndex,
                )
            }
        }
    }
}

/** ミニ会話の1行。B（このカード）はピーチの吹き出し */
@Composable
fun DialogLine(who: String, text: String, audio: java.io.File?, player: works.mawaru.nihongo.audio.Player, mine: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(who, style = MaterialTheme.typography.labelLarge, color = AppColors.SubText, modifier = Modifier.padding(end = 10.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal),
            color = if (mine) AppColors.CoralDark else Mw.colors.ink,
            modifier = Modifier.weight(1f),
        )
        PlayButton(audio, player, size = 36.dp, label = "Play $who")
    }
}
