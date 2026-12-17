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
