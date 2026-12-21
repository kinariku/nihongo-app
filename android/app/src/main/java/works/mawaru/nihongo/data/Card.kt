package works.mawaru.nihongo.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * フレーズカード1枚。
 * 声はこの端末のファイル（audioFile）と、サーバーの置き場所（audioKey）の2つで持つ。
 * ミニ会話は「相手（A）のせりふ」＋「このカードのフレーズ（B）」の1往復。
 */
data class Card(
    val id: String,
    val phrase: String,
    val meaning: String,
    val pt: String = "",
    val kana: String = "",
    val romaji: String = "",
    val audioFile: String? = null,
    val audioKey: String? = null,
    val audioMs: Long = 0,
    /** 自動の声（chibi-tts）で作ったときの声の名前。録音なら空 */
    val ttsVoice: String = "",
    val dialogA: String = "",
    val dialogAAudioFile: String? = null,
    val dialogAAudioKey: String? = null,
    val memo: String = "",
    /** 直訳（英語）。例 stomach + got empty */
    val literal: String = "",
    /** 例文。自動入力で入る。書かなくてもよい */
    val examples: List<Example> = emptyList(),
    val tags: List<String> = emptyList(),
    /** 実際の場面（YouTube の数秒）。なくてもよい */
    val clip: SceneClip? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** サーバーにまだ送っていない変更がある */
    val dirty: Boolean = true,
    val deleted: Boolean = false,
) {
    val hasDialog: Boolean get() = dialogA.isNotBlank()

    /** サーバーに送る中身（端末のファイル名と dirty は送らない） */
    fun toRemoteJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("phrase", phrase)
        put("meaning", meaning)
        put("pt", pt)
        put("kana", kana)
        put("romaji", romaji)
        put("audioKey", audioKey ?: JSONObject.NULL)
        put("audioMs", audioMs)
        put("ttsVoice", ttsVoice)
        put("dialogA", dialogA)
        put("dialogAAudioKey", dialogAAudioKey ?: JSONObject.NULL)
        put("memo", memo)
        put("literal", literal)
        put("examples", JSONArray().apply { examples.forEach { put(it.toJson()) } })
        put("tags", JSONArray(tags))
        put("clip", clip?.toJson() ?: JSONObject.NULL)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("deleted", deleted)
    }

    fun toLocalJson(): JSONObject = toRemoteJson().apply {
        put("audioFile", audioFile ?: JSONObject.NULL)
        put("dialogAAudioFile", dialogAAudioFile ?: JSONObject.NULL)
        put("dirty", dirty)
    }

    companion object {
        fun fromJson(o: JSONObject): Card = Card(
            id = o.getString("id"),
            phrase = o.optString("phrase"),
            meaning = o.optString("meaning"),
            pt = o.optString("pt"),
            kana = o.optString("kana"),
            romaji = o.optString("romaji"),
            audioFile = o.optStringOrNull("audioFile"),
            audioKey = o.optStringOrNull("audioKey"),
            audioMs = o.optLong("audioMs"),
            ttsVoice = o.optString("ttsVoice"),
            dialogA = o.optString("dialogA"),
            dialogAAudioFile = o.optStringOrNull("dialogAAudioFile"),
            dialogAAudioKey = o.optStringOrNull("dialogAAudioKey"),
            memo = o.optString("memo"),
            literal = o.optString("literal"),
            examples = o.optJSONArray("examples")?.let { a ->
                List(a.length()) { Example.fromJson(a.getJSONObject(it)) }.filter { it.jp.isNotBlank() }
            } ?: emptyList(),
            tags = o.optJSONArray("tags")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
            clip = SceneClip.fromJson(o.optJSONObject("clip")),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            dirty = o.optBoolean("dirty", false),
            deleted = o.optBoolean("deleted", false),
        )
    }
}

/** 例文1つ。jp は日本語、kana はその読み、en は英語 */
data class Example(val jp: String, val kana: String = "", val en: String = "") {
    fun toJson(): JSONObject = JSONObject().put("jp", jp).put("kana", kana).put("en", en)

    companion object {
        fun fromJson(o: JSONObject) = Example(o.optString("jp"), o.optString("kana"), o.optString("en"))
    }
}

/** 学ぶ人の進み具合（カード1枚ぶん）。端末ごとに持つ */
data class Progress(
    val cardId: String,
    val practiced: Int = 0,
    val correct: Int = 0,
    /** 続けて正解した回数。まちがえると 0 */
    val streak: Int = 0,
    val lastPracticed: Long = 0,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("cardId", cardId)
        put("practiced", practiced)
        put("correct", correct)
        put("streak", streak)
        put("lastPracticed", lastPracticed)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(o: JSONObject) = Progress(
            cardId = o.getString("cardId"),
            practiced = o.optInt("practiced"),
            correct = o.optInt("correct"),
            streak = o.optInt("streak"),
            lastPracticed = o.optLong("lastPracticed"),
            updatedAt = o.optLong("updatedAt"),
        )
    }
}

internal fun JSONObject.optStringOrNull(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
