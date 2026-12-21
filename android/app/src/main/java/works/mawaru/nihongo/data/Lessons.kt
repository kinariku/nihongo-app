package works.mawaru.nihongo.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * 基本のレッスン。中身は assets/lessons/lessons.json（プレビューのページと同じデータ）。
 * 1回の流れ：場面 → 気づく → 仕組み → 使う（選ぶ・並べる）→ まとめ
 */

/** 日本語のひと言（ローマ字は助詞の wa・o も正しく書いた手書き） */
data class JpLine(
    val jp: String,
    val r: String = "",
    val en: String = "",
    /** 場面のせりふの話し手（You・Staff など） */
    val who: String = "",
    /** 図のブロックでいちばん大事なもの */
    val key: Boolean = false,
) {
    val isYou: Boolean get() = who == "You"

    companion object {
        fun fromJson(o: JSONObject) = JpLine(
            jp = o.optString("jp"),
            r = o.optString("r"),
            en = o.optString("en"),
            who = o.optString("who"),
            key = o.optBoolean("key", false),
        )
    }
}

sealed interface LessonStep {
    /** 場面：実際のやりとりから入る */
    data class Scene(val place: String, val emoji: String, val lines: List<JpLine>) : LessonStep
    /** 気づく：スライド1枚に1点 */
    /** beats = true のときは、ブロックを「1拍1箱」の図として並べる（＋でつながない） */
    data class Point(val title: String, val body: String, val blocks: List<JpLine>, val examples: List<JpLine>, val beats: Boolean = false) : LessonStep
    /** 仕組み：ちゃんとした知識をひと言で */
    data class Why(val title: String, val body: String, val examples: List<JpLine>) : LessonStep
    /** 英語とここが違う：英語ならこう・日本語ならこう、を並べる */
    data class Diff(val title: String, val english: String, val japanese: String, val examples: List<JpLine>) : LessonStep
    /** 選ぶ：play があれば声だけで出す */
    data class Pick(val prompt: String, val play: String?, val choices: List<JpLine>, val answer: Int, val explain: String) : LessonStep
    /** 並べる：札を順に押して文を作る */
    /** alts：ほかにも自然な並べ方（a）と、そのときに出すひと言（note） */
    data class Build(val prompt: String, val tiles: List<JpLine>, val answer: List<String>, val full: JpLine, val alts: List<Pair<List<String>, String>> = emptyList()) : LessonStep
    /** まとめ：これで言えること＋呼び名（呼び名はない回もある） */
    data class Wrap(val canSay: List<JpLine>, val name: JpLine?, val nameBody: String, val noAdd: Boolean = false) : LessonStep

    /** 書き練習：見る → なぞる → 何も見ずに書く。書き順は KanjiVG（CC BY-SA 3.0） */
    data class Write(val kana: String, val r: String, val tip: String, val strokes: List<WStroke>, val word: JpLine? = null, val lead: String = "") : LessonStep

    /**
     * 1枚のカード：ひと言の説明＋聞く音（show）＋すぐ1問（check）＋言ってみる（say）。どれも無い枚もある。
     * tag は見出しの種類（why＝仕組み、diff＝英語との違い、say＝言ってみる）。diff のときは english／japanese を並べる。
     */
    data class Card(
        val title: String,
        val tag: String,
        val body: String,
        val show: List<JpLine>,
        val english: String,
        val japanese: String,
        val check: Check?,
        val say: String?,
        /** 母音の地図（英語の母音と日本語の5つを舌の位置で並べる） */
        val vowelMap: VowelMap? = null,
        /** 近い英語・わなの英語を1行ずつ */
        val compare: List<CompareRow> = emptyList(),
        /** 拍の箱：1拍＝1マス */
        val beats: List<Beats> = emptyList(),
        /** 音の高さの線：h は 0＝低い、1＝高い、2＝上がる（質問） */
        val pitch: List<Pitch> = emptyList(),
        /** 英語→日本語の変身：r の {…} が足された・変わった音 */
        val morph: List<Morph> = emptyList(),
        /** これ・それ・あれ の縄張り */
        val zones: List<Zone> = emptyList(),
        /** zones のうち、このカードで光らせるマス */
        val focus: Int = 0,
        /** 聞こえない母音：r の {…} がほとんど言わない音 */
        val quiet: List<Morph> = emptyList(),
        /** 1行に3つの文字（漢字・ひらがな・カタカナ） */
        val scripts: List<ScriptPart> = emptyList(),
        /** 語順：英語と日本語を並べ、見てほしい語（on）を光らせる */
        val order: WordOrder? = null,
        /** メトロノームに合わせて拍を叩く */
        val tap: TapSet? = null,
        /** 指で高低の線をなぞる */
        val trace: TraceLine? = null,
        /** レジで金額を聞いて払う */
        val register: List<Price> = emptyList(),
        /** カタカナ語のカード：めくって左右に振り分ける */
        val deck: List<DeckCard> = emptyList(),
        /** 街の看板：さわるとめくれる */
        val signs: List<SignPlate> = emptyList(),
        /** ていねい／くだけた の組 */
        val twins: List<Twin> = emptyList(),
        /** 書くとこう／聞くとこう */
        val fast: List<FastPair> = emptyList(),
        /** 母音のつまみ（あごの開き・唇の丸さ） */
        val mouth: Boolean = false,
        /** ら・英語の r・l の舌の動き */
        val tongue: Boolean = false,
        /** あいさつの時計 */
        val clock: Boolean = false,
        /** パンを動かして これ・それ・あれ */
        val kosoa: Boolean = false,
        /** の のブロック */
        val chain: List<ChainNoun> = emptyList(),
    ) : LessonStep

    /** 先に声を作っておく文 */
    fun texts(): List<String> = when (this) {
        is Scene -> lines.map { it.jp }
        is Point -> examples.map { it.jp }
        is Why -> examples.map { it.jp }
        is Diff -> examples.map { it.jp }
        is Pick -> listOfNotNull(play) + choices.map { it.jp }.filter { it.isNotBlank() }
        is Build -> listOf(full.jp)
        is Wrap -> canSay.map { it.jp }
        is Write -> listOfNotNull(kana, word?.jp)
        is Card -> show.map { it.jp } + beats.map { it.label } + pitch.map { it.label } + morph.map { it.jp } + zones.map { it.word } + quiet.map { it.jp } + scripts.map { it.text } + compare.map { it.jp } + vowelMap?.japanese?.map { it.label }.orEmpty() + tap?.words?.map { it.label }.orEmpty() + listOfNotNull(trace?.label) + register.map { it.say } + deck.map { it.jp } + signs.map { it.kana } + twins.flatMap { listOf(it.polite.jp, it.casual.jp) } + fast.flatMap { listOf(it.full.jp, it.fast.jp) } + (if (mouth) listOf("あ", "い", "う", "え", "お") else emptyList()) + (if (tongue) listOf("ら") else emptyList()) + (if (clock) listOf("おはようございます", "こんにちは", "こんばんは") else emptyList()) + (if (kosoa) listOf("これ", "それ", "あれ") else emptyList()) + listOfNotNull(check?.play, say) + check?.choices?.map { it.jp }?.filter { it.isNotBlank() }.orEmpty()
    }
}

/** 地図の点。x は前→後ろ、y は高い→低い（0〜1）。slide は英語の滑る母音（day・go） */
/** x, y は 320×232 の枠での位置。at は英語の単語を点の l（左）r（右）b（下）t（上）のどこに置くか */
data class VPoint(val label: String, val sub: String, val x: Float, val y: Float, val at: String = "r")

data class VowelMap(val english: List<VPoint>, val japanese: List<VPoint>)

/** 1拍：かな、ローマ字、見てほしいマスか */
data class MoraBox(val kana: String, val r: String, val mark: Boolean)

data class Beats(val label: String, val en: String, val morae: List<MoraBox>)
data class TapWord(val label: String, val en: String, val morae: List<MoraBox>, val note: String)
data class TapSet(val bpm: Int, val words: List<TapWord>)
data class TraceLine(val label: String, val r: String, val en: String, val morae: List<MoraBox>, val highs: List<Int>, val explain: String)
data class Price(val yen: Int, val say: String, val r: String)
data class DeckCard(val jp: String, val r: String, val en: String, val note: String)
data class SignPlate(val text: String, val kana: String, val r: String, val en: String, val tone: String)
data class JpR(val jp: String, val r: String)
data class Twin(val polite: JpR, val casual: JpR, val en: String)
data class FastPair(val full: JpR, val fast: JpR, val en: String)
data class ChainNoun(val jp: String, val r: String, val en: String, val poss: String)
data class Pitch(val label: String, val en: String, val morae: List<MoraBox>, val highs: List<Int>)
data class Morph(val en: String, val jp: String, val r: String)
data class ScriptPart(val text: String, val r: String, val kind: String)
data class Chip(val text: String, val on: Boolean)
data class WordOrder(val english: List<Chip>, val japanese: List<Chip>)
/** 1画：SVG の道筋 d（109×109 の枠）、長さで等分した24点、書き順の数字の位置 */
data class WStroke(val d: String, val points: List<Pair<Float, Float>>, val number: Pair<Float, Float>)

data class Zone(val word: String, val r: String, val where: String)

data class CompareRow(val jp: String, val r: String, val like: String, val unlike: String)

/** カードの中の1問 */
data class Check(val prompt: String, val play: String?, val choices: List<JpLine>, val answer: Int, val explain: String)

data class Lesson(val id: String, val title: String, val goal: String, val minutes: Int, val steps: List<LessonStep>, val unit: String = "")

/** テーマ（母音・長さ…）。part は大きなまとまり（Start from zero・First conversations） */
data class LessonUnit(val id: String, val title: String, val goal: String, val part: String = "")

data class LessonPart(val id: String, val title: String)

private fun JSONArray?.lines(): List<JpLine> =
    if (this == null) emptyList() else List(length()) { JpLine.fromJson(getJSONObject(it)) }

private fun <T> JSONArray?.objs(f: (JSONObject) -> T): List<T> =
    if (this == null) emptyList() else List(length()) { f(getJSONObject(it)) }

/** [["ビ","bi",0], ...] を拍のマスに */
private fun JSONArray?.morae(): List<MoraBox> =
    if (this == null) emptyList() else List(length()) { i ->
        val a = optJSONArray(i)
        if (a != null) MoraBox(a.optString(0), a.optString(1), a.optInt(2) == 1) else MoraBox(optString(i), "", false)
    }

private fun JSONObject?.jpr(): JpR = JpR(this?.optString("jp").orEmpty(), this?.optString("r").orEmpty())

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else List(length()) { optString(it) }

private fun stepFrom(o: JSONObject): LessonStep? = when (o.optString("type")) {
    "scene" -> LessonStep.Scene(o.optString("place"), o.optString("emoji"), o.optJSONArray("lines").lines())
    "point" -> LessonStep.Point(o.optString("title"), o.optString("body"), o.optJSONArray("blocks").lines(), o.optJSONArray("examples").lines(), o.optBoolean("beats", false))
    "why" -> LessonStep.Why(o.optString("title"), o.optString("body"), o.optJSONArray("examples").lines())
    "diff" -> LessonStep.Diff(o.optString("title"), o.optString("english"), o.optString("japanese"), o.optJSONArray("examples").lines())
    "pick" -> LessonStep.Pick(
        prompt = o.optString("prompt"),
        play = o.optString("play").takeIf { it.isNotBlank() },
        choices = o.optJSONArray("choices").lines(),
        answer = o.optInt("answer"),
        explain = o.optString("explain"),
    )
    "build" -> LessonStep.Build(
        prompt = o.optString("prompt"),
        tiles = o.optJSONArray("tiles").lines(),
        answer = o.optJSONArray("answer")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
        full = o.optJSONObject("full")?.let { JpLine.fromJson(it) } ?: JpLine(""),
        alts = o.optJSONArray("alts").objs { a -> a.optJSONArray("a").strings() to a.optString("note") },
    )
    "wrap" -> {
        val n = o.optJSONObject("name")
        LessonStep.Wrap(o.optJSONArray("canSay").lines(), n?.let { JpLine.fromJson(it) }, n?.optString("body").orEmpty(), o.optBoolean("noAdd", false))
    }
    "write" -> LessonStep.Write(
        word = o.optJSONObject("word")?.let { JpLine.fromJson(it) },
        lead = o.optString("lead"),
        kana = o.optString("kana"),
        r = o.optString("r"),
        tip = o.optString("tip"),
        strokes = o.optJSONArray("strokes").objs { st ->
            val pa = st.optJSONArray("p")
            val na = st.optJSONArray("n")
            WStroke(
                d = st.optString("d"),
                points = if (pa == null) emptyList() else List(pa.length()) { i -> pa.getJSONArray(i).let { it.optDouble(0).toFloat() to it.optDouble(1).toFloat() } },
                number = na?.let { it.optDouble(0).toFloat() to it.optDouble(1).toFloat() } ?: (0f to 0f),
            )
        },
    )
    "card" -> {
        val d = o.optJSONObject("diff")
        LessonStep.Card(
            title = o.optString("title"),
            tag = o.optString("tag"),
            body = o.optString("body"),
            show = o.optJSONArray("show").lines(),
            english = d?.optString("english").orEmpty(),
            japanese = d?.optString("japanese").orEmpty(),
            check = o.optJSONObject("check")?.let { c ->
                Check(
                    prompt = c.optString("prompt"),
                    play = c.optString("play").takeIf { it.isNotBlank() },
                    choices = c.optJSONArray("choices").lines(),
                    answer = c.optInt("answer"),
                    explain = c.optString("explain"),
                )
            },
            say = o.optString("say").takeIf { it.isNotBlank() },
            vowelMap = o.optJSONObject("vmap")?.let { m ->
                fun pts(key: String, label: String, sub: String) = m.optJSONArray(key)?.let { a ->
                    List(a.length()) { i ->
                        val p = a.getJSONObject(i)
                        VPoint(p.optString(label), p.optString(sub), p.optDouble("x").toFloat(), p.optDouble("y").toFloat(), p.optString("at", "r"))
                    }
                } ?: emptyList()
                VowelMap(pts("en", "w", "_"), pts("jp", "k", "r"))
            },
            beats = o.optJSONArray("beats").objs { Beats(it.optString("label"), it.optString("en"), it.optJSONArray("m").morae()) },
            pitch = o.optJSONArray("pitch").objs { p ->
                Pitch(p.optString("label"), p.optString("en"), p.optJSONArray("m").morae(), p.optJSONArray("h")?.let { a -> List(a.length()) { a.optInt(it) } } ?: emptyList())
            },
            morph = o.optJSONArray("morph").objs { Morph(it.optString("en"), it.optString("jp"), it.optString("r")) },
            focus = o.optInt("focus", 0),
            quiet = o.optJSONArray("quiet").objs { Morph(it.optString("en"), it.optString("jp"), it.optString("r")) },
            scripts = o.optJSONArray("scripts").objs { ScriptPart(it.optString("t"), it.optString("r"), it.optString("k")) },
            order = o.optJSONObject("order")?.let { w ->
                fun chips(key: String) = w.optJSONArray(key)?.let { a -> List(a.length()) { i -> a.getJSONArray(i).let { Chip(it.optString(0), it.optInt(1) == 1) } } } ?: emptyList()
                WordOrder(chips("en"), chips("jp"))
            },
            zones = o.optJSONArray("zones").objs { Zone(it.optString("word"), it.optString("r"), it.optString("where")) },
            tap = o.optJSONObject("tap")?.let { t ->
                TapSet(t.optInt("bpm", 92), t.optJSONArray("words").objs { TapWord(it.optString("label"), it.optString("en"), it.optJSONArray("m").morae(), it.optString("note")) })
            },
            trace = o.optJSONObject("trace")?.let { t ->
                val h = t.optJSONArray("h")
                TraceLine(t.optString("label"), t.optString("r"), t.optString("en"), t.optJSONArray("m").morae(), List(h?.length() ?: 0) { h!!.optInt(it) }, t.optString("explain"))
            },
            register = o.optJSONObject("register")?.optJSONArray("rounds").objs { Price(it.optInt("yen"), it.optString("say"), it.optString("r")) },
            deck = o.optJSONArray("deck").objs { DeckCard(it.optString("jp"), it.optString("r"), it.optString("en"), it.optString("note")) },
            signs = o.optJSONArray("signs").objs { SignPlate(it.optString("text"), it.optString("kana"), it.optString("r"), it.optString("en"), it.optString("tone")) },
            twins = o.optJSONArray("twins").objs { Twin(it.optJSONObject("polite").jpr(), it.optJSONObject("casual").jpr(), it.optString("en")) },
            fast = o.optJSONArray("fast").objs { FastPair(it.optJSONObject("full").jpr(), it.optJSONObject("fast").jpr(), it.optString("en")) },
            mouth = o.optBoolean("mouth"),
            tongue = o.optBoolean("tongue"),
            clock = o.optBoolean("clock"),
            kosoa = o.optBoolean("kosoa"),
            chain = o.optJSONObject("chain")?.optJSONArray("nouns").objs { ChainNoun(it.optString("jp"), it.optString("r"), it.optString("en"), it.optString("poss")) },
            compare = o.optJSONArray("compare")?.let { a ->
                List(a.length()) { i -> a.getJSONObject(i).let { CompareRow(it.optString("jp"), it.optString("r"), it.optString("like"), it.optString("unlike")) } }
            } ?: emptyList(),
        )
    }
    else -> null
}

/** レッスンの本棚：中身と、終えたレッスン（この端末に保存） */
class LessonBook(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("lessons", Context.MODE_PRIVATE)

    private val root: JSONObject = runCatching {
        JSONObject(context.applicationContext.assets.open("lessons/lessons.json").bufferedReader().use { it.readText() })
    }.getOrDefault(JSONObject())

    val units: List<LessonUnit> = root.optJSONArray("units")?.let { a ->
        List(a.length()) { i -> a.getJSONObject(i).let { LessonUnit(it.optString("id"), it.optString("title"), it.optString("goal"), it.optString("part")) } }
    } ?: emptyList()

    val parts: List<LessonPart> = root.optJSONArray("parts")?.let { a ->
        List(a.length()) { i -> a.getJSONObject(i).let { LessonPart(it.optString("id"), it.optString("title")) } }
    } ?: emptyList()

    val lessons: List<Lesson> = runCatching {
        val a = root.getJSONArray("lessons")
        List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val steps = o.getJSONArray("steps")
            Lesson(
                id = o.getString("id"),
                title = o.optString("title"),
                goal = o.optString("goal"),
                minutes = o.optInt("minutes", 4),
                steps = List(steps.length()) { stepFrom(steps.getJSONObject(it)) }.filterNotNull(),
                unit = o.optString("unit"),
            )
        }
    }.getOrDefault(emptyList())

    var done by mutableStateOf(prefs.getStringSet("done", emptySet())?.toSet() ?: emptySet())
        private set

    fun lesson(id: String): Lesson? = lessons.firstOrNull { it.id == id }

    fun next(after: String): Lesson? {
        val i = lessons.indexOfFirst { it.id == after }
        return lessons.getOrNull(i + 1)
    }

    /** 次にやるレッスン：まだ終えていない最初の回 */
    val upNext: Lesson? get() = lessons.firstOrNull { it.id !in done }

    fun markDone(id: String) {
        if (id in done) return
        done = done + id
        prefs.edit().putStringSet("done", done).apply()
    }
}
