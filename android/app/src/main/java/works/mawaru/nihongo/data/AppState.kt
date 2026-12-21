package works.mawaru.nihongo.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import works.mawaru.nihongo.BuildConfig
import java.io.File
import java.util.UUID

/** 練習の形 */
enum class Drill { ListenRepeat, PickMeaning, DialogLine }

/** ミニ練習の1問 */
data class SessionItem(val card: Card, val drill: Drill, val choices: List<String> = emptyList())

/**
 * アプリ全体の状態。画面はここの cards / progress を見て描く。
 * 保存は端末の中が先、サーバーへはあとで（sync）。
 */
class AppState(context: Context) {
    val store = LocalStore(context.applicationContext)
    private val remote: Remote? =
        BuildConfig.API_BASE.takeIf { it.isNotBlank() }?.let { Remote(it, BuildConfig.APP_KEY) }
    private val syncLock = Mutex()

    var cards by mutableStateOf(store.loadCards())
        private set
    var progress by mutableStateOf(store.loadProgress())
        private set
    var creatorKey by mutableStateOf(store.creatorKey)
        private set
    var syncMessage by mutableStateOf<String?>(null)
        private set
    var syncing by mutableStateOf(false)
        private set

    val serverConfigured: Boolean get() = remote != null

    /** 作る側の画面を出すか。サーバーなしならいつでも、サーバーありなら作る人の鍵を入れた端末だけ */
    val isCreator: Boolean get() = remote == null || creatorKey.isNotBlank()

    /** 箱に入っているカード（消したものは除く）。新しいものが上 */
    val box: List<Card> get() = cards.filter { !it.deleted }.sortedByDescending { it.createdAt }

    fun card(id: String): Card? = cards.firstOrNull { it.id == id && !it.deleted }

    fun isNew(card: Card): Boolean = (progress[card.id]?.practiced ?: 0) == 0

    fun audioFile(name: String?): File? = store.audio(name)
    fun newAudioFile(ext: String = "m4a"): File = store.newAudioFile(ext)

    private fun persistCards(next: List<Card>) {
        cards = next
        store.saveCards(next)
    }

    fun newCardId(): String = UUID.randomUUID().toString()

    /** 作る人が保存。端末にすぐ入れ、サーバーには sync で送る */
    fun saveCard(card: Card) {
        val now = System.currentTimeMillis()
        val saved = card.copy(updatedAt = now, dirty = true)
        val exists = cards.any { it.id == card.id }
        persistCards(if (exists) cards.map { if (it.id == card.id) saved else it } else cards + saved)
    }

    fun deleteCard(id: String) {
        val now = System.currentTimeMillis()
        persistCards(cards.map { if (it.id == id) it.copy(deleted = true, dirty = true, updatedAt = now) else it })
    }

    /** 練習の結果。correct が null の形（聞いてまねる）は、練習した回数だけ数える */
    fun recordPractice(cardId: String, correct: Boolean?) {
        val now = System.currentTimeMillis()
        val p = progress[cardId] ?: Progress(cardId)
        val next = p.copy(
            practiced = p.practiced + 1,
            correct = p.correct + if (correct == true) 1 else 0,
            streak = when (correct) { true -> p.streak + 1; false -> 0; null -> p.streak },
            lastPracticed = now,
            updatedAt = now,
        )
        progress = progress + (cardId to next)
        store.saveProgress(progress)
    }

    /**
     * ミニ練習に出すカードを選ぶ。細かい復習の計算はしない：
     * まだ練習していないカード → 続けて正解した回数が少ないもの → しばらく練習していないもの の順。
     */
    fun pickSession(size: Int = 4): List<SessionItem> {
        val pool = box
        if (pool.isEmpty()) return emptyList()
        val ordered = pool.sortedWith(
            compareBy<Card>(
                { if (isNew(it)) 0 else 1 },
                { progress[it.id]?.streak ?: 0 },
                { progress[it.id]?.lastPracticed ?: 0L },
            ).thenByDescending { it.createdAt },
        )
        val picked = ordered.take(size.coerceIn(1, 5)).shuffled()
        val meanings = pool.map { it.meaning }.filter { it.isNotBlank() }.distinct()
        return picked.mapIndexed { i, card ->
            val hasAudio = audioFile(card.audioFile) != null
            val canPick = hasAudio && meanings.size >= 3 && card.meaning.isNotBlank()
            // 形が偏らないよう、順番に回す。その形が使えないカードは、使える形に替える
            val wanted = Drill.entries[i % Drill.entries.size]
            val drill = when {
                wanted == Drill.DialogLine && card.hasDialog -> Drill.DialogLine
                wanted == Drill.PickMeaning && canPick -> Drill.PickMeaning
                wanted == Drill.ListenRepeat -> Drill.ListenRepeat
                card.hasDialog -> Drill.DialogLine
                canPick -> Drill.PickMeaning
                else -> Drill.ListenRepeat
            }
            val choices = if (drill == Drill.PickMeaning) {
                (meanings.filter { it != card.meaning }.shuffled().take(3) + card.meaning).shuffled()
            } else emptyList()
            SessionItem(card, drill, choices)
        }
    }

    /** 自動入力（AI）が使えるか。サーバーがあって、作る人の鍵が入っている端末だけ */
    val canAutoFill: Boolean get() = remote != null && creatorKey.isNotBlank()

    /** 日本語か英語をひとつ送って、AI にカードの項目を埋めてもらう。fresh なら前の答えを使わず作り直す */
    suspend fun autoFill(text: String, fresh: Boolean = false): Result<AutoFill> = withContext(Dispatchers.IO) {
        val r = remote ?: return@withContext Result.failure(IllegalStateException("サーバーにつながっていません"))
        runCatching { r.fill(text.trim(), creatorKey, fresh) }
    }

    fun updateCreatorKey(key: String) {
        store.creatorKey = key
        creatorKey = key.trim()
    }

    /** 作る人の鍵がサーバーで通るか */
    suspend fun checkCreatorKey(key: String): Boolean = withContext(Dispatchers.IO) {
        val r = remote ?: return@withContext false
        runCatching { r.checkCreator(key.trim()) }.getOrDefault(false)
    }

    /**
     * サーバーと合わせる。
     * 1. 作る人なら、まだ送っていないカード（と声）を送る
     * 2. 変わったカードをもらう（声がなければ取ってくる）
     * 3. 進み具合を送る
     * 失敗しても端末の中のデータはそのまま。次の sync でまた試す。
     */
    suspend fun sync() {
        val r = remote ?: return
        if (syncing) return
        syncLock.withLock {
            syncing = true
            try {
                withContext(Dispatchers.IO) {
                    val key = creatorKey
                    if (key.isNotBlank()) {
                        for (card in cards.filter { it.dirty }) {
                            var c = card
                            val main = store.audio(c.audioFile)
                            if (main != null && c.audioKey == null) c = c.copy(audioKey = r.pushAudio(c.id, "phrase", main, key))
                            val a = store.audio(c.dialogAAudioFile)
                            if (a != null && c.dialogAAudioKey == null) c = c.copy(dialogAAudioKey = r.pushAudio(c.id, "dialog-a", a, key))
                            r.pushCard(c, key)
                            val sent = c.copy(dirty = false)
                            withContext(Dispatchers.Main) { persistCards(cards.map { if (it.id == sent.id) mergeLocal(it, sent) else it }) }
                        }
                    }
                    val (incoming, now) = r.pullCards(store.lastSync)
                    var next = cards
                    for (inc in incoming) {
                        val local = next.firstOrNull { it.id == inc.id }
                        // 手元に送っていない変更があれば、手元を優先する
                        if (local != null && local.dirty) continue
                        var c = inc.copy(audioFile = local?.audioFile, dialogAAudioFile = local?.dialogAAudioFile)
                        c = c.copy(
                            audioFile = fetchAudio(r, c.audioKey, local?.audioKey, c.audioFile),
                            dialogAAudioFile = fetchAudio(r, c.dialogAAudioKey, local?.dialogAAudioKey, c.dialogAAudioFile),
                        )
                        next = if (local == null) next + c else next.map { if (it.id == c.id) c else it }
                    }
                    withContext(Dispatchers.Main) { persistCards(next) }
                    store.lastSync = now
                    if (progress.isNotEmpty()) r.pushProgress(store.deviceId, progress.values)
                }
                syncMessage = null
            } catch (e: Exception) {
                syncMessage = e.message ?: e.javaClass.simpleName
            } finally {
                syncing = false
            }
        }
    }

    /** 送っている間に手元でまた直していたら、その印（dirty）は残す */
    private fun mergeLocal(current: Card, sent: Card): Card =
        if (current.updatedAt > sent.updatedAt) current.copy(audioKey = sent.audioKey, dialogAAudioKey = sent.dialogAAudioKey)
        else sent

    /** サーバーの声が手元になければ取ってくる。返り値は手元のファイル名 */
    private fun fetchAudio(r: Remote, key: String?, oldKey: String?, localName: String?): String? {
        if (key == null) return localName
        val local = store.audio(localName)
        if (local != null && key == oldKey) return localName
        val file = store.newAudioFile(key.substringAfterLast('.', "m4a"))
        return runCatching { r.downloadAudio(key, file); file.name }.getOrDefault(localName)
    }
}
