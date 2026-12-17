package com.almuslim.app.data

import android.content.Context
import org.json.JSONObject

/** موضع اسم السورة المطبوع في صورة الصفحة (بالبكسل داخل الصورة) + عدد آيات السورة. */
object MushafHeads {
    data class Head(val surah: Int, val ayahs: Int, val x0: Int, val y0: Int, val x1: Int, val y1: Int)

    private var cache: Map<Int, Head>? = null
    private var counts: Map<Int, Int>? = null

    /** عدد آيات السورة من بيانات المصحف نفسها. */
    @Synchronized
    fun ayahCount(context: Context, surah: Int): Int {
        val map = counts ?: run {
            val out = HashMap<Int, Int>()
            runCatching {
                val text = context.assets.open("mushaf/surah-ayah-counts.json").bufferedReader().use { it.readText() }
                val root = JSONObject(text)
                root.keys().forEach { k -> out[k.toInt()] = root.getInt(k) }
            }
            out.also { counts = it }
        }
        return map[surah] ?: 0
    }

    @Synchronized
    fun get(context: Context, page: Int): Head? {
        val map = cache ?: run {
            val out = HashMap<Int, Head>()
            runCatching {
                val text = context.assets.open("mushaf/surah-heads.json").bufferedReader().use { it.readText() }
                val root = JSONObject(text)
                root.keys().forEach { k ->
                    val o = root.getJSONObject(k)
                    out[k.toInt()] = Head(
                        o.getInt("surah"), o.optInt("ayahs", 0),
                        o.getInt("x0"), o.getInt("y0"), o.getInt("x1"), o.getInt("y1")
                    )
                }
            }
            out.also { cache = it }
        }
        return map[page]
    }
}
