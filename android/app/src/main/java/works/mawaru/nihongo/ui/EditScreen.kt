package works.mawaru.nihongo.ui

import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import works.mawaru.nihongo.audio.ChibiVoice
import works.mawaru.nihongo.audio.Recorder
import works.mawaru.nihongo.audio.rememberPlayer
import works.mawaru.nihongo.audio.rememberRecorder
import works.mawaru.nihongo.data.AppState
import works.mawaru.nihongo.data.AutoFill
import works.mawaru.nihongo.data.Remote
import works.mawaru.nihongo.data.Card
import works.mawaru.nihongo.data.Kana
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.ButtonSize
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruDialog
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.MawaruTextField
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.ui.BarIcon
import works.mawaru.uikit.containers.BarTitle

private val SCENES = listOf("あいさつ", "相づち", "ごはん", "お店", "気持ち", "おねがい", "家で", "外で")

/** カードを作る・直す（作る側。日本語の画面） */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditScreen(app: AppState, voice: ChibiVoice, cardId: String?, onDone: () -> Unit) {
    val original = remember(cardId) { cardId?.let { app.card(it) } }
    val id = remember(cardId) { original?.id ?: app.newCardId() }

    var phrase by remember { mutableStateOf(original?.phrase ?: "") }
    var meaning by remember { mutableStateOf(original?.meaning ?: "") }
    var kana by remember { mutableStateOf(original?.kana ?: "") }
    // ひらがなを自分で直したら、フレーズから自動で上書きしない
    var kanaTouched by remember { mutableStateOf(original != null) }
    var audioFile by remember { mutableStateOf(original?.audioFile) }
    var audioKey by remember { mutableStateOf(original?.audioKey) }
    var audioMs by remember { mutableStateOf(original?.audioMs ?: 0L) }
    var dialogA by remember { mutableStateOf(original?.dialogA ?: "") }
    var dialogFile by remember { mutableStateOf(original?.dialogAAudioFile) }
    var dialogKey by remember { mutableStateOf(original?.dialogAAudioKey) }
    var memo by remember { mutableStateOf(original?.memo ?: "") }
    var clip by remember { mutableStateOf(original?.clip) }
    var tags by remember { mutableStateOf(original?.tags ?: emptyList()) }
    var literal by remember { mutableStateOf(original?.literal ?: "") }
    var examples by remember { mutableStateOf(original?.examples ?: emptyList()) }
    // 自動入力（AI）
    var fillText by remember { mutableStateOf("") }
    var filling by remember { mutableStateOf(false) }
    var fillError by remember { mutableStateOf<String?>(null) }
    var aiFill by remember { mutableStateOf<AutoFill?>(null) }
    var highsOverride by remember { mutableStateOf<List<Boolean>?>(null) }
    // 自動の声（chibi-tts）。ttsVoice が空でなければ、いまの声は自動で作ったもの
    var ttsVoice by remember { mutableStateOf(original?.ttsVoice ?: "") }
    var voiceName by remember { mutableStateOf(original?.ttsVoice?.ifBlank { null } ?: app.store.voice) }
    var dialogAuto by remember { mutableStateOf(original?.dialogAAudioFile?.endsWith(".wav") == true) }
    // chibi-yomi の読み（漢字の読みとアクセント）
    var yomi by remember { mutableStateOf<ChibiVoice.Reading?>(null) }
    var yomiKana by remember { mutableStateOf<String?>(null) }
    var yomiHighs by remember { mutableStateOf<List<Boolean>?>(null) }
    var generating by remember { mutableStateOf(false) }
    var voiceFailed by remember { mutableStateOf(false) }
    var regen by remember { mutableIntStateOf(0) }
    var showMore by remember { mutableStateOf(original?.let { it.hasDialog || it.memo.isNotBlank() || it.tags.isNotEmpty() } ?: false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val morae = remember(kana) { Kana.morae(kana) }
    // PT：保存してあるもの → 下書き の順。拍が変わったら下書きに戻る
    val savedHighs = remember(morae) { original?.pt?.let { Kana.highsFromPt(morae, it) } }
    val highs = highsOverride?.takeIf { it.size == morae.size } ?: savedHighs
        ?: yomiHighs?.takeIf { it.size == morae.size && kana == yomiKana }
        ?: aiFill?.highsFor(morae)
        ?: Kana.draftHighs(morae)
    val pt = Kana.pt(morae, highs)
    val romaji = Kana.romaji(kana)
    val isDraft = highsOverride == null && savedHighs == null

    val player = rememberPlayer()
    val recorder = rememberRecorder()
    val dialogRecorder = rememberRecorder()
    val mic = rememberMicPermission()

    // フレーズを打ち終わったら、chibi-yomi で読みとアクセントを出す（ひらがなと PT の下書きになる）
    LaunchedEffect(phrase) {
        if (phrase.isBlank()) return@LaunchedEffect
        if (original != null && phrase == original.phrase) return@LaunchedEffect
        delay(500)
        val r = voice.read(phrase) ?: return@LaunchedEffect
        val (k, h) = Kana.fromAccentReading(r.tokens)
        yomi = r
        yomiKana = k
        yomiHighs = h
        if (!kanaTouched) {
            kana = k
            highsOverride = null
        }
    }

    // いま話させる読み：chibi-yomi の読みのままならそれを、直したなら ひらがな＋PT から作る
    fun speechReading(): ChibiVoice.Reading? = when {
        yomi != null && kana == yomiKana && highs == yomiHighs -> yomi
        morae.isNotEmpty() -> ChibiVoice.Reading(Kana.toAccentReading(morae, highs), emptyList())
        else -> null
    }

    // 録音がないか、いまの声が自動のものなら、読み・PT・声が変わるたびに作り直す
    val ttsKey = "$phrase|$kana|$pt|$voiceName|$regen"
    val firstKey = remember { if (original?.ttsVoice?.isNotBlank() == true) ttsKey else null }
    LaunchedEffect(ttsKey) {
        if (phrase.isBlank() || recorder.recording) return@LaunchedEffect
        if (audioFile != null && ttsVoice.isBlank()) return@LaunchedEffect
        if (ttsKey == firstKey) return@LaunchedEffect
        delay(700)
        generating = true
        val f = app.newAudioFile("wav")
        val ms = voice.speak(phrase, speechReading(), voiceName, f)
        generating = false
        if (ms != null && f.exists()) {
            audioFile = f.name
            audioKey = null
            audioMs = ms
            ttsVoice = voiceName
            voiceFailed = false
        } else {
            voiceFailed = true
        }
    }

    // ミニ会話の A は、もう1つの声で自動に
    val otherVoice = voice.voices.firstOrNull { it != voiceName } ?: voiceName
    LaunchedEffect(dialogA, otherVoice) {
        if (dialogA.isBlank() || dialogRecorder.recording) return@LaunchedEffect
        if (dialogFile != null && !dialogAuto) return@LaunchedEffect
        if (original != null && dialogA == original.dialogA && dialogFile != null) return@LaunchedEffect
        delay(900)
        val f = app.newAudioFile("wav")
        if (voice.speak(dialogA, null, otherVoice, f) != null && f.exists()) {
            dialogFile = f.name
            dialogKey = null
            dialogAuto = true
        }
    }

    val changed = original == null && (phrase.isNotBlank() || meaning.isNotBlank() || audioFile != null) ||
        original != null && (phrase != original.phrase || meaning != original.meaning || kana != original.kana ||
            audioFile != original.audioFile || dialogA != original.dialogA || dialogFile != original.dialogAAudioFile ||
            memo != original.memo || tags != original.tags || pt != original.pt ||
            literal != original.literal || examples != original.examples || clip != original.clip)
    val canSave = phrase.isNotBlank() && meaning.isNotBlank() && audioFile != null && !recorder.recording && !generating

    val scope = rememberCoroutineScope()

    // AI の答えをカードに入れる。読みは AI のものを使い、高さは chibi の読みと合えば chibi を、合わなければ AI のものを下書きに
    fun applyFill(f: AutoFill) {
        aiFill = f
        phrase = f.phrase
        meaning = f.meaning
        kana = f.kana
        kanaTouched = true
        highsOverride = null
        literal = f.literal
        memo = f.memo
        if (f.dialogA.isNotBlank()) dialogA = f.dialogA
        if (f.scene in SCENES && f.scene !in tags) tags = tags + f.scene
        examples = f.examples
        showMore = true
    }

    fun runFill(fresh: Boolean) {
        val text = fillText.ifBlank { phrase }.trim()
        if (text.isBlank() || filling) return
        fillText = text
        filling = true
        fillError = null
        scope.launch {
            app.autoFill(text, fresh)
                .onSuccess { f -> if (f.ok) applyFill(f) else fillError = f.problem.ifBlank { "この言葉はカードにできませんでした" } }
                .onFailure { e ->
                    fillError = when (e) {
                        is Remote.HttpError -> when (e.code) {
                            403 -> "作る人の鍵が通りません。設定を見てください"
                            else -> e.message?.substringAfter(": ")?.ifBlank { null } ?: "うまくいきませんでした"
                        }
                        else -> "サーバーにつながりませんでした"
                    }
                }
            filling = false
        }
    }

    fun leave() {
        if (changed) confirmDiscard = true else onDone()
    }
    BackHandler { leave() }

    fun save() {
        val base = original ?: Card(id = id, phrase = phrase, meaning = meaning)
        app.saveCard(
            base.copy(
                phrase = phrase.trim(),
                meaning = meaning.trim(),
                kana = kana.trim(),
                romaji = romaji,
                pt = pt,
                audioFile = audioFile,
                audioKey = audioKey,
                audioMs = audioMs,
                ttsVoice = ttsVoice,
                dialogA = dialogA.trim(),
                dialogAAudioFile = if (dialogA.isBlank()) null else dialogFile,
                dialogAAudioKey = if (dialogA.isBlank()) null else dialogKey,
                memo = memo.trim(),
                literal = literal.trim(),
                examples = examples,
                tags = tags,
                clip = clip,
            ),
        )
        onDone()
    }

    MawaruFrame(
        topBar = {
            BarIcon(MawaruIcons.Close, "閉じる", onClick = { leave() })
            BarTitle(if (original == null) "カードを作る" else "カードを直す")
            if (original != null) BarIcon(MawaruIcons.Trash, "このカードを消す", onClick = { confirmDelete = true })
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WhiteCard {
                FieldLabel("自動で埋める")
                Spacer(Modifier.height(8.dp))
                MawaruTextField(
                    value = fillText,
                    onValueChange = { fillText = it; fillError = null },
                    label = "言いたいことをひとこと（日本語でも英語でも）",
                    placeholder = "お腹すいた / I'm starving",
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoralButton(
                        if (filling) "埋めています…" else "自動で埋める",
                        onClick = { runFill(fresh = false) },
                        enabled = app.canAutoFill && !filling && (fillText.isNotBlank() || phrase.isNotBlank()),
                        modifier = Modifier.weight(1f),
                    )
                    if (aiFill != null && !filling) {
                        Spacer(Modifier.width(8.dp))
                        MawaruButton("作り直す", onClick = { runFill(fresh = true) }, kind = ButtonKind.Plain, size = ButtonSize.Small)
                    }
                }
                val note = when {
                    fillError != null -> fillError
                    !app.serverConfigured -> "サーバーにつないだアプリで使えます"
                    !app.canAutoFill -> "設定で作る人の鍵を入れると使えます"
                    aiFill?.noteJa?.isNotBlank() == true -> aiFill?.noteJa
                    aiFill != null -> "埋めました。どの項目も下で直せます"
                    else -> "日本語・英語・ひらがな・高さ・例文・ミニ会話・メモ・場面を埋めます"
                }
                if (note != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(note, style = MaterialTheme.typography.bodySmall, color = if (fillError != null) AppColors.CoralDark else AppColors.SubText)
                }
            }

            WhiteCard {
                MawaruTextField(
                    value = phrase,
                    onValueChange = {
                        phrase = it
                        if (!kanaTouched) kana = Kana.hiraganaDraft(it) ?: ""
                    },
                    label = "日本語",
                    placeholder = "ちょっと待って",
                )
                Spacer(Modifier.height(12.dp))
                MawaruTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = "英語の意味",
                    placeholder = "Hang on a sec.",
                    supporting = "直訳より、ふだんの感覚に近い言い方で",
                )
                Spacer(Modifier.height(12.dp))
                MawaruTextField(
                    value = kana,
                    onValueChange = {
                        kana = it
                        kanaTouched = true
                        highsOverride = null
                    },
                    label = "ひらがな",
                    placeholder = "ちょっとまって",
                    supporting = if (phrase.isNotBlank() && !Kana.isKanaOnly(phrase) && kana.isBlank()) "漢字の読みをひらがなで入れてください" else null,
                )
                if (romaji.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(romaji, style = MaterialTheme.typography.bodyMedium, color = AppColors.SubText, modifier = Modifier.padding(start = 4.dp))
                }
            }

            if (morae.isNotEmpty()) {
                WhiteCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FieldLabel("PT", Modifier.weight(1f))
                        if (isDraft) Tag("自動の下書き")
                    }
                    Spacer(Modifier.height(8.dp))
                    PtText(pt, MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        morae.forEachIndexed { i, m ->
                            if (m.space) {
                                Spacer(Modifier.width(8.dp))
                            } else {
                                MoraChip(m.text, high = highs[i]) {
                                    highsOverride = highs.toMutableList().also { it[i] = !it[i] }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "高い拍をタップで切りかえ。上の段が高い音です。読みとアクセントは自動の下書きです。",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.SubText,
                    )
                    if (!isDraft) {
                        MawaruButton("下書きに戻す", onClick = {
                            highsOverride = Kana.draftHighs(morae)
                        }, kind = ButtonKind.Plain, size = ButtonSize.Small)
                    }
                }
            }

            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FieldLabel("声", Modifier.weight(1f))
                    if (ttsVoice.isNotBlank() || audioFile == null) {
                        voice.voices.forEach { v ->
                            Spacer(Modifier.width(6.dp))
                            ChoiceChip(v.replaceFirstChar { it.uppercase() }, selected = v == voiceName) {
                                voiceName = v
                                app.store.voice = v
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                RecordRow(
                    title = when {
                        generating -> "自動で声を作っています…"
                        audioFile == null -> if (phrase.isBlank()) "日本語を入れると、声を自動で作ります" else "押して録音"
                        ttsVoice.isNotBlank() -> "自動の声 · ${formatSeconds(audioMs)}秒"
                        else -> "録音 · ${formatSeconds(audioMs)}秒"
                    },
                    hint = when {
                        ttsVoice.isNotBlank() -> "PT を直すと声も作り直します。マイクで自分の声に替えられます"
                        audioFile == null -> if (voiceFailed) "自動の声が作れませんでした。マイクで録音できます" else "マイクを押すと自分の声で録れます"
                        else -> "もう一度押すと録り直し"
                    },
                    recorder = recorder,
                    hasAudio = audioFile != null,
                    onPlay = { player.play(app.audioFile(audioFile)) },
                    playing = app.audioFile(audioFile)?.let { player.playing == it.absolutePath } == true,
                    onToggle = {
                        if (recorder.recording) {
                            val ms = recorder.stop()
                            val f = recorder.file
                            if (ms > 300 && f != null && f.exists()) {
                                audioFile = f.name
                                audioKey = null
                                audioMs = ms
                                ttsVoice = ""
                            }
                        } else {
                            player.stop()
                            mic.ask { recorder.start(app.newAudioFile()) }
                        }
                    },
                )
                if (audioFile != null && ttsVoice.isBlank() && phrase.isNotBlank()) {
                    MawaruButton("自動の声に戻す", onClick = {
                        audioFile = null
                        ttsVoice = voiceName
                        regen++
                    }, kind = ButtonKind.Plain, size = ButtonSize.Small)
                }
                if (mic.denied) {
                    Spacer(Modifier.height(8.dp))
                    Text("マイクの許可がないと録音できません。設定から許可してください。", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                }
            }

            if (!showMore) {
                MawaruButton(
                    "あとで足せるもの（ミニ会話・メモ・場面）",
                    onClick = { showMore = true },
                    kind = ButtonKind.Plain,
                    icon = MawaruIcons.Add,
                )
            } else {
                WhiteCard {
                    FieldLabel("ミニ会話（書きたいカードだけ）")
                    Spacer(Modifier.height(8.dp))
                    MawaruTextField(value = dialogA, onValueChange = { dialogA = it }, label = "A（相手）", placeholder = "もう行く？")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("B", style = MaterialTheme.typography.labelLarge, color = AppColors.SubText, modifier = Modifier.padding(end = 10.dp))
                        Text(
                            phrase.ifBlank { "このカード" },
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = AppColors.CoralDark,
                        )
                    }
                    if (dialogA.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        RecordRow(
                            title = when {
                                dialogFile == null -> "Aの声を自動で作っています…"
                                dialogAuto -> "Aの声 · 自動（${otherVoice.replaceFirstChar { it.uppercase() }}）"
                                else -> "Aの声 · 録音"
                            },
                            hint = if (dialogAuto || dialogFile == null) "マイクで録音にも替えられます" else "もう一度押すと録り直し",
                            recorder = dialogRecorder,
                            hasAudio = dialogFile != null,
                            small = true,
                            onPlay = { player.play(app.audioFile(dialogFile)) },
                            playing = app.audioFile(dialogFile)?.let { player.playing == it.absolutePath } == true,
                            onToggle = {
                                if (dialogRecorder.recording) {
                                    val ms = dialogRecorder.stop()
                                    val f = dialogRecorder.file
                                    if (ms > 300 && f != null && f.exists()) {
                                        dialogFile = f.name
                                        dialogKey = null
                                        dialogAuto = false
                                    }
                                } else {
                                    player.stop()
                                    mic.ask { dialogRecorder.start(app.newAudioFile()) }
                                }
                            },
                        )
                    }
                }
                if (examples.isNotEmpty()) {
                    WhiteCard {
                        FieldLabel("例文")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            examples.forEach { ex ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Column(Modifier.weight(1f)) {
                                        Text(ex.jp, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = Mw.colors.ink)
                                        if (ex.en.isNotBlank()) Text(ex.en, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = Modifier.padding(top = 2.dp))
                                    }
                                    BarIcon(MawaruIcons.Close, "この例文を外す", onClick = { examples = examples - ex })
                                }
                            }
                        }
                    }
                }
                WhiteCard {
                    MawaruTextField(
                        value = literal,
                        onValueChange = { literal = it },
                        label = "直訳（英語で）",
                        placeholder = "wait + a little",
                    )
                }
                WhiteCard {
                    MawaruTextField(
                        value = memo,
                        onValueChange = { memo = it },
                        label = "ひとことメモ（英語で）",
                        placeholder = "A light way to stop someone who's in a hurry.",
                        singleLine = false,
                        minLines = 2,
                    )
                }
                WhiteCard {
                    FieldLabel("場面")
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SCENES.forEach { s ->
                            ChoiceChip(s, selected = s in tags) { tags = if (s in tags) tags - s else tags + s }
                        }
                    }
                }
                SceneClipEditor(phrase, clip) { clip = it }
                WhiteCard {
                    IconLine(MawaruIcons.Photo) {
                        Text("イラスト", style = MaterialTheme.typography.titleMedium, color = Mw.colors.ink)
                        Text("まだなし · あとで差し込める", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            CoralButton(
                if (original == null) "保存して ${app.box.size + 1}枚目にする" else "保存する",
                onClick = { save() },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!canSave && phrase.isNotBlank() && meaning.isNotBlank() && audioFile == null && !generating) {
                Text("声ができると保存できます", style = MaterialTheme.typography.bodySmall, color = AppColors.SubText, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }

    if (confirmDiscard) {
        MawaruDialog(
            title = "書きかけを捨てますか？",
            body = null,
            confirmLabel = "捨てる",
            onConfirm = { confirmDiscard = false; onDone() },
            onDismiss = { confirmDiscard = false },
            dismissLabel = "続ける",
            destructive = true,
        )
    }
    if (confirmDelete && original != null) {
        MawaruDialog(
            title = "このカードを消しますか？",
            body = "学ぶ人の箱からも消えます。",
            confirmLabel = "消す",
            onConfirm = { confirmDelete = false; app.deleteCard(original.id); onDone() },
            onDismiss = { confirmDelete = false },
            dismissLabel = "やめる",
            destructive = true,
        )
    }
}

/** 拍の札。高い拍は上の段にコーラルで、低い拍は下の段に灰色で */
@Composable
private fun MoraChip(text: String, high: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val box = Modifier
            .size(width = 40.dp, height = 28.dp)
            .clip(RoundedCornerShape(8.dp))
        Box(
            box.background(if (high) AppColors.Peach else AppColors.Inside)
                .then(if (high) Modifier.border(1.5.dp, AppColors.Coral, RoundedCornerShape(8.dp)) else Modifier)
                .clickable(onClickLabel = "高さを切りかえる", onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { if (high) Text(text, style = MaterialTheme.typography.labelLarge, color = AppColors.CoralDark) }
        Spacer(Modifier.height(2.dp))
        Box(
            box.background(if (!high) Mw.colors.fill else AppColors.Inside).clickable(onClickLabel = "高さを切りかえる", onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { if (!high) Text(text, style = MaterialTheme.typography.labelLarge, color = Mw.colors.ink) }
    }
}

/** 録音の行：大きな丸（押すと録音、録音中にもう一度押すと止める）と、録れた声の再生 */
@Composable
private fun RecordRow(
    title: String,
    hint: String,
    recorder: Recorder,
    hasAudio: Boolean,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    playing: Boolean,
    small: Boolean = false,
) {
    val size = if (small) 48.dp else 64.dp
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (recorder.recording) AppColors.CoralDark else AppColors.Coral)
                .clickable(onClickLabel = if (recorder.recording) "止める" else "録音する", onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (recorder.recording) AppIcons.Stop else AppIcons.Mic,
                contentDescription = if (recorder.recording) "止める" else "録音する",
                tint = Color.White,
                modifier = Modifier.size(size * 0.42f),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (recorder.recording) "録音中… もう一度押すと止める" else title,
                style = MaterialTheme.typography.titleMedium,
                color = Mw.colors.ink,
            )
            if (!recorder.recording) Text(hint, style = MaterialTheme.typography.bodySmall, color = AppColors.SubText)
        }
        if (hasAudio && !recorder.recording) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(AppColors.Peach).clickable(onClickLabel = "聞く", onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (playing) AppIcons.Stop else AppIcons.Play, contentDescription = "聞く", tint = AppColors.CoralDark, modifier = Modifier.size(18.dp))
            }
        }
    }
}
