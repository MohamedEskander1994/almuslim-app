package com.almuslim.app.data

import android.content.Context
import org.json.JSONObject

/**
 * مكتبة أذكار حصن المسلم كاملة (١٣٢ باب) — النصوص من API حصن المسلم الرسمي كما هي.
 */
object AdhkarLibrary {

    data class Group(val id: String, val title: String, val chapters: List<Adhkar.Category>) {
        val items: Int get() = chapters.sumOf { it.items.size }
    }

    @Volatile
    private var cache: List<Group>? = null

    fun groups(context: Context): List<Group> {
        cache?.let { return it }
        val text = context.assets.open("adhkar-library.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val gs = root.getJSONArray("groups")
        val out = ArrayList<Group>(gs.length())
        for (i in 0 until gs.length()) {
            val g = gs.getJSONObject(i)
            val chs = g.getJSONArray("chapters")
            val chapters = ArrayList<Adhkar.Category>(chs.length())
            for (j in 0 until chs.length()) {
                val c = chs.getJSONObject(j)
                val its = c.getJSONArray("items")
                val items = ArrayList<Adhkar.Item>(its.length())
                for (k in 0 until its.length()) {
                    val it = its.getJSONObject(k)
                    items.add(Adhkar.Item(it.getString("t"), it.optInt("c", 1), it.optString("tk", "")))
                }
                chapters.add(Adhkar.Category(c.getString("id"), c.getString("title"), "", items))
            }
            out.add(Group(g.getString("id"), g.getString("title"), chapters))
        }
        cache = out
        return out
    }

    fun chapterCount(context: Context): Int = groups(context).sumOf { it.chapters.size }

    fun itemCount(context: Context): Int = groups(context).sumOf { it.items }
}
