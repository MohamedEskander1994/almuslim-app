package com.almuslim.app.data

import android.content.Context
import org.json.JSONArray

/**
 * إحداثيات كل كلمة على صفحة المصحف.
 * المصدر: quran-svg-elements v2.0.1 (quran.ws) — نفس مصدر رسم الصفحات،
 * فالصناديق تقع على الحبر بالظبط. الإحداثيات على مساحة 1380×2200 بكسل.
 */
data class WordBox(
    val surah: Int,
    val ayah: Int,
    val wordIndex: Int,
    val line: Int,
    val wordInLine: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

object MushafWords {
    /** حدود كل سطر: [sy0,sy1, dy0,dy1, sx0,sx1, dx0,dx1] — src فى مساحة المربعات، dst فى بكسل الصورة. */
    fun align(context: android.content.Context, page: Int): List<FloatArray?>? = runCatching {
        val text = context.assets.open("mushaf/align/" + page.toString().padStart(3, '0') + ".json")
            .bufferedReader().use { it.readText() }
        val arr = org.json.JSONObject(text).optJSONArray("lines") ?: return null
        val out = ArrayList<FloatArray?>(arr.length())
        for (i in 0 until arr.length()) {
            val r = arr.optJSONArray(i)
            if (r == null) out.add(null) else {
                val f = FloatArray(8) { k -> r.optDouble(k, 0.0).toFloat() }
                out.add(f)
            }
        }
        out
    }.getOrNull()

    const val SRC_W = 1380f
    const val SRC_H = 2200f

    private val cache = HashMap<Int, List<WordBox>>()

    fun list(context: Context, page: Int): List<WordBox> {
        cache[page]?.let { return it }
        val rows = runCatching {
            context.assets.open("mushaf/words/" + page.toString().padStart(3, '0') + ".json").use { ins ->
                val arr = JSONArray(ins.readBytes().toString(Charsets.UTF_8))
                (0 until arr.length()).map { i ->
                    val r = arr.getJSONArray(i)
                    WordBox(
                        surah = r.getInt(0),
                        ayah = r.getInt(1),
                        wordIndex = r.getInt(2),
                        line = r.getInt(3),
                        wordInLine = r.getInt(4),
                        x = r.getDouble(5).toFloat(),
                        y = r.getDouble(6).toFloat(),
                        w = r.getDouble(7).toFloat(),
                        h = r.getDouble(8).toFloat()
                    )
                }
            }
        }.getOrDefault(emptyList())
        cache[page] = rows
        return rows
    }

    /** ترتيب التسميع: سطر ثم موضع الكلمة على السطر (من اليمين) */
    fun readingOrder(words: List<WordBox>): List<WordBox> =
        words.sortedWith(compareBy({ it.line }, { it.wordInLine }))
}
