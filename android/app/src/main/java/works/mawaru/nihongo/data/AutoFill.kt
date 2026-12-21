package works.mawaru.nihongo.data

import org.json.JSONObject

/**
 * 自動入力（Worker の /api/fill）の答え。AI（Claude）が埋めたカードの項目。
 * 高さ（pitch）は拍ごとの H/L。アプリの拍の分け方と合うときだけ使う。
 */
data class AutoFill(
    val ok: Boolean,
    val problem: String,
    val phrase: String,
    val kana: String,
    val morae: List<String>,
    val pitch: String,
    val meaning: String,
    val literal: String,
    val memo: String,
    val dialogA: String,
    val scene: String,
    val examples: List<Example>,
    val noteJa: String,
) {
    /** AI の高さを、アプリの拍（kana から分けたもの）に合わせる。合わなければ null */
    fun highsFor(appMorae: List<Kana.Mora>): List<Boolean>? {
        val real = appMorae.filter { !it.space }.map { it.text }
        val mine = morae.map { Kana.toHiragana(it) }
        if (real.isEmpty() || real != mine || pitch.length != real.size) return null
        var p = 0
        return appMorae.map { m -> if (m.space) false else pitch[p++].uppercaseChar() == 'H' }
    }

    companion object {
        fun fromJson(o: JSONObject) = AutoFill(
            ok = o.optBoolean("ok", false),
            problem = o.optString("problem"),
            phrase = o.optString("phrase"),
            kana = o.optString("kana"),
            morae = o.optJSONArray("morae")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList(),
            pitch = o.optString("pitch"),
            meaning = o.optString("meaning"),
            literal = o.optString("literal"),
            memo = o.optString("memo"),
            dialogA = o.optString("dialog_a"),
            scene = o.optString("scene"),
            examples = o.optJSONArray("examples")?.let { a ->
                List(a.length()) { Example.fromJson(a.getJSONObject(it)) }.filter { it.jp.isNotBlank() }
            } ?: emptyList(),
            noteJa = o.optString("note_ja"),
        )
    }
}
