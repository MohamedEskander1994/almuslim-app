package com.almuslim.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * رقم مقطع صوت الكلمة.
 *
 * مشكلة حقيقية: أرقام مقاطع الصوت فى quran.com مش بترتيب الكلمة جوه الآية.
 * الملفات بتتحسب على ترتيب تانى (فيه علامات وقف بتاخد أرقام)، فمثلاً آخر كلمة فى
 * البقرة ٢٥ رقمها ٣٤ فى الآية لكن ملفها 039. عشان كده كان الضغط على الكلمة
 * بيشغّل كلمة تانية بعد أول علامة وقف. الجدول ده (٧٧٤٢٩ كلمة) جاي من
 * audio_url بتاع كل كلمة فى quran.com API v4، فبيحوّل رقم الكلمة لرقم الملف.
 */
object WordAudio {

    private var table: Map<String, IntArray>? = null

    private fun load(context: Context) {
        if (table != null) return
        table = runCatching {
            val text = context.assets.open("mushaf/word-audio.json").bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val out = HashMap<String, IntArray>(root.length() * 2)
            for (key in root.keys()) {
                val arr = root.getJSONArray(key)
                val v = IntArray(arr.length())
                for (i in 0 until arr.length()) {
                    v[i] = if (arr.isNull(i)) 0 else arr.getInt(i)
                }
                out[key] = v
            }
            out
        }.getOrElse { emptyMap() }
    }

    private fun key(surah: Int, ayah: Int) = surah.toString() + ":" + ayah

    /** رقم ملف الصوت للكلمة رقم [word] فى الآية، أو صفر لو مفيش مقطع ليها. */
    fun index(context: Context, surah: Int, ayah: Int, word: Int): Int {
        load(context)
        val arr = table?.get(key(surah, ayah)) ?: return word
        return arr.getOrNull(word - 1) ?: 0
    }

    /** عدد الكلمات فى الآية حسب ترقيم المصحف. */
    fun count(context: Context, surah: Int, ayah: Int): Int {
        load(context)
        return table?.get(key(surah, ayah))?.size ?: 0
    }
}
