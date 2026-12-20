package works.mawaru.nihongo.data

/**
 * かな・ローマ字・PT（大文字が高い音）の下書きを作る。
 * 漢字の読みは辞書がないと出せないので、漢字があるときは「ひらがな」を作る人が入れる。
 * PT の下書きは「1拍目が低く、2拍目から高い」（平板型）で置くだけ。直すのは作る人。
 */
object Kana {

    private const val SMALL = "ゃゅょぁぃぅぇぉゎ"

    /** カタカナをひらがなに（長音記号ーはそのまま） */
    fun toHiragana(s: String): String = buildString {
        for (ch in s) {
            append(if (ch in 'ァ'..'ヶ') (ch.code - 0x60).toChar() else ch)
        }
    }

    private fun isKanaChar(ch: Char): Boolean =
        ch in 'ぁ'..'ゖ' || ch in 'ァ'..'ヺ' || ch == 'ー' || ch == '・'

    private fun isSeparator(ch: Char): Boolean =
        ch.isWhitespace() || ch in "、。！？!?,.　…「」『』（）()~〜"

    /** 漢字などが入っておらず、かなだけで書かれているか */
    fun isKanaOnly(s: String): Boolean =
        s.isNotBlank() && s.all { isKanaChar(it) || isSeparator(it) }

    /** 日本語のフレーズから、ひらがなの下書き（漢字が入っていれば null） */
    fun hiraganaDraft(phrase: String): String? =
        if (isKanaOnly(phrase)) toHiragana(phrase).trim() else null

    /** 1拍。text はかな、space は語の区切り */
    data class Mora(val text: String, val space: Boolean = false)

    /** ひらがなを拍に分ける。小さいゃゅょ等は前の字とまとめる。っ・ん・ーは1拍 */
    fun morae(kana: String): List<Mora> {
        val h = toHiragana(kana)
        val out = mutableListOf<Mora>()
        for (ch in h) {
            when {
                isSeparator(ch) -> {
                    if (out.isNotEmpty() && !out.last().space) out += Mora(" ", space = true)
                }
                ch in SMALL && out.isNotEmpty() && !out.last().space -> {
                    val last = out.removeAt(out.lastIndex)
                    out += Mora(last.text + ch)
                }
                else -> out += Mora(ch.toString())
            }
        }
        while (out.isNotEmpty() && out.last().space) out.removeAt(out.lastIndex)
        return out
    }

    private val table: Map<String, String> = buildMap {
        val rows = listOf(
            "あいうえお" to listOf("a", "i", "u", "e", "o"),
            "かきくけこ" to listOf("ka", "ki", "ku", "ke", "ko"),
            "さしすせそ" to listOf("sa", "shi", "su", "se", "so"),
            "たちつてと" to listOf("ta", "chi", "tsu", "te", "to"),
            "なにぬねの" to listOf("na", "ni", "nu", "ne", "no"),
            "はひふへほ" to listOf("ha", "hi", "fu", "he", "ho"),
            "まみむめも" to listOf("ma", "mi", "mu", "me", "mo"),
            "やゆよ" to listOf("ya", "yu", "yo"),
            "らりるれろ" to listOf("ra", "ri", "ru", "re", "ro"),
            "わをん" to listOf("wa", "o", "n"),
            "がぎぐげご" to listOf("ga", "gi", "gu", "ge", "go"),
            "ざじずぜぞ" to listOf("za", "ji", "zu", "ze", "zo"),
            "だぢづでど" to listOf("da", "ji", "zu", "de", "do"),
            "ばびぶべぼ" to listOf("ba", "bi", "bu", "be", "bo"),
            "ぱぴぷぺぽ" to listOf("pa", "pi", "pu", "pe", "po"),
            "ぁぃぅぇぉ" to listOf("a", "i", "u", "e", "o"),
            "ゃゅょゎ" to listOf("ya", "yu", "yo", "wa"),
            "ゐゑゔ" to listOf("i", "e", "vu"),
        )
        for ((kana, roma) in rows) kana.forEachIndexed { i, c -> put(c.toString(), roma[i]) }
        val yoon = mapOf('ゃ' to "a", 'ゅ' to "u", 'ょ' to "o")
        val heads = mapOf(
            'き' to "ky", 'ぎ' to "gy", 'し' to "sh", 'じ' to "j", 'ち' to "ch", 'ぢ' to "j",
            'に' to "ny", 'ひ' to "hy", 'び' to "by", 'ぴ' to "py", 'み' to "my", 'り' to "ry",
        )
        for ((h, r) in heads) for ((s, v) in yoon) put("$h$s", r + v)
        // 外来語でよく使うもの
        put("てぃ", "ti"); put("でぃ", "di"); put("ふぁ", "fa"); put("ふぃ", "fi"); put("ふぇ", "fe"); put("ふぉ", "fo")
        put("うぃ", "wi"); put("うぇ", "we"); put("うぉ", "wo"); put("しぇ", "she"); put("じぇ", "je"); put("ちぇ", "che")
        put("とぅ", "tu"); put("どぅ", "du"); put("ゔぁ", "va")
    }

    /** 拍ごとのローマ字（ヘボン式）。っ は次の子音、ー は前の母音 */
    fun romajiOf(morae: List<Mora>): List<String> {
        val out = MutableList(morae.size) { "" }
        for (i in morae.indices) {
            val m = morae[i]
            out[i] = when {
                m.space -> " "
                m.text == "っ" -> {
                    val next = morae.getOrNull(i + 1)?.let { n -> table[n.text] ?: table[n.text.take(1)] } ?: ""
                    when {
                        next.startsWith("ch") -> "t"
                        next.isNotEmpty() && next[0] !in "aiueon" -> next[0].toString()
                        else -> ""
                    }
                }
                m.text == "ー" -> out.getOrNull(i - 1)?.lastOrNull { it in "aiueo" }?.toString() ?: ""
                else -> table[m.text] ?: m.text.map { table[it.toString()] ?: it.toString() }.joinToString("")
            }
        }
        // ん の後ろに母音・y が続くときは n' にする（kon'ya と konya を分けるため）
        for (i in out.indices) {
            if (morae[i].text == "ん") {
                val next = out.getOrNull(i + 1).orEmpty()
                if (next.isNotEmpty() && next[0] in "aiueoy") out[i] = "n'"
            }
        }
        return out
    }

    fun romaji(kana: String): String = romajiOf(morae(kana)).joinToString("").replace(Regex(" +"), " ").trim()


    /** 拍の数（chibi-yomi の読みの1句ぶん。小さいャュョ等は前とまとめる） */
    private fun moraCount(kana: String): Int = morae(kana).count { !it.space }

    /** ひらがなをカタカナに */
    fun toKatakana(s: String): String = buildString {
        for (ch in s) append(if (ch in 'ぁ'..'ゖ') (ch.code + 0x60).toChar() else ch)
    }

    /**
     * chibi-yomi の読み（ヘンコウヲ/プ'ッシュシマシタ。' の後で下がる、/ と _ は句の区切り）から、
     * ひらがな（句の間は空白）と拍ごとの高さを作る。東京の型：' が1拍目なら 高低低…、
     * それ以外は 低高…高（' まで）低…、' がなければ 低高高…（平板）
     */
    fun fromAccentReading(tokens: String): Pair<String, List<Boolean>> {
        val phrases = tokens.split('/', '_').map { it.trim() }.filter { it.isNotEmpty() }
        val kanaParts = mutableListOf<String>()
        val highs = mutableListOf<Boolean>()
        for ((pi, phrase) in phrases.withIndex()) {
            val mark = phrase.indexOf('\'')
            val plain = phrase.replace("'", "")
            val nucleus = if (mark < 0) 0 else moraCount(phrase.substring(0, mark))
            val hira = toHiragana(plain)
            val n = moraCount(hira)
            if (pi > 0) highs += false // 句の間の空白
            for (i in 0 until n) {
                highs += when {
                    nucleus == 1 -> i == 0
                    i == 0 -> n == 1 && nucleus == 0
                    nucleus == 0 -> true
                    else -> i < nucleus
                }
            }
            kanaParts += hira
        }
        val kana = kanaParts.joinToString(" ")
        val size = morae(kana).size
        // 拍の数え方がずれたときは、下書きの型にそろえる
        return if (highs.size == size) kana to highs else kana to draftHighs(morae(kana))
    }

    /** 拍と高さから chibi-tts に渡す読み（カタカナ、' の後で下がる、/ は句の区切り） */
    fun toAccentReading(morae: List<Mora>, highs: List<Boolean>): String {
        val phrases = mutableListOf<MutableList<Int>>(mutableListOf())
        morae.forEachIndexed { i, m -> if (m.space) phrases += mutableListOf<Int>() else phrases.last() += i }
        return phrases.filter { it.isNotEmpty() }.joinToString("/") { idx ->
            val h = idx.map { highs.getOrElse(it) { false } }
            // 下がる位置：1拍目だけ高い → 1、低→高…高→低 → 最後の高い拍、下がらない → 平板
            val nucleus = when {
                h.size > 1 && h[0] && !h[1] -> 1
                else -> (1 until h.size).firstOrNull { h[it - 1] && !h[it] } ?: if (h.size == 1 && h[0]) 1 else 0
            }
            buildString {
                idx.forEachIndexed { k, i ->
                    append(toKatakana(morae[i].text))
                    if (k + 1 == nucleus) append('\'')
                }
            }
        }
    }

    /** PT の下書きの高さ：語ごとに1拍目は低く、2拍目から高い（1拍だけの語は高い） */
    fun draftHighs(morae: List<Mora>): List<Boolean> {
        val highs = MutableList(morae.size) { false }
        var pos = 0
        var wordLen = 0
        fun wordLength(from: Int): Int {
            var n = 0
            var j = from
            while (j < morae.size && !morae[j].space) { n++; j++ }
            return n
        }
        for (i in morae.indices) {
            if (morae[i].space) { pos = 0; continue }
            if (pos == 0) wordLen = wordLength(i)
            highs[i] = if (wordLen == 1) true else pos > 0
            pos++
        }
        return highs
    }

    /** 拍と高さから PT の文字列（高い拍は大文字） */
    fun pt(morae: List<Mora>, highs: List<Boolean>): String {
        val r = romajiOf(morae)
        return buildString {
            for (i in morae.indices) {
                val s = r[i]
                append(if (highs.getOrElse(i) { false } && !morae[i].space) s.uppercase() else s)
            }
        }.replace(Regex(" +"), " ").trim()
    }

    /** 保存してある PT から拍ごとの高さを読む。拍と合わなければ null（下書きを作り直す） */
    fun highsFromPt(morae: List<Mora>, pt: String): List<Boolean>? {
        if (pt.isBlank()) return null
        val r = romajiOf(morae)
        val highs = MutableList(morae.size) { false }
        var p = 0
        for (i in morae.indices) {
            if (morae[i].space) {
                while (p < pt.length && pt[p] == ' ') p++
                continue
            }
            val s = r[i]
            if (s.isEmpty()) continue
            if (p + s.length > pt.length) return null
            val part = pt.substring(p, p + s.length)
            if (!part.equals(s, ignoreCase = true)) return null
            highs[i] = part.first().isUpperCase()
            p += s.length
        }
        return if (pt.substring(p).isBlank()) highs else null
    }

    /** PT を「高い・低い」の塊に分ける（表示用） */
    fun ptSegments(pt: String): List<Pair<String, Boolean>> {
        val out = mutableListOf<Pair<String, Boolean>>()
        val sb = StringBuilder()
        var high: Boolean? = null
        for (ch in pt) {
            val h = if (ch.isLetter()) ch.isUpperCase() else high ?: false
            if (high != null && h != high) {
                out += sb.toString() to high
                sb.clear()
            }
            high = h
            sb.append(ch)
        }
        if (sb.isNotEmpty()) out += sb.toString() to (high ?: false)
        return out
    }
}
