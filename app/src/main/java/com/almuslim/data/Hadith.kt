package com.almuslim.app.data

import android.content.Context
import org.json.JSONObject

data class HadithCollection(val id: String, val name: String, val author: String, val count: Int, val books: Int)
data class HadithItem(val number: String, val text: String)
data class HadithBook(val number: Int, val title: String, val count: Int)

object Hadith {

    private var manifestCache: List<HadithCollection>? = null
    private val bookCache = HashMap<String, List<HadithItem>>()

    @Synchronized
    fun collections(context: Context): List<HadithCollection> {
        manifestCache?.let { return it }
        val text = context.assets.open("hadith/manifest.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val arr = root.getJSONArray("collections")
        val out = ArrayList<HadithCollection>()
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            out.add(
                HadithCollection(
                    id = c.getString("id"),
                    name = c.getString("name"),
                    author = c.optString("author"),
                    count = c.optInt("count"),
                    books = c.optInt("books")
                )
            )
        }
        manifestCache = out
        return out
    }

    private val bookIndexCache = HashMap<String, List<HadithBook>>()

    /** فهرس كتب المجموعة (البخاري ١٠٠ كتاب مثلًا) — من غير ما نلمس أى أحاديث. */
    @Synchronized
    fun books(context: Context, collectionId: String): List<HadithBook> {
        bookIndexCache[collectionId]?.let { return it }
        val indexText = runCatching {
            context.assets.open("hadith/" + collectionId + "/index.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()
        val books = runCatching { JSONObject(indexText).optJSONArray("books") }.getOrNull() ?: return emptyList()
        val out = ArrayList<HadithBook>(books.length())
        for (i in 0 until books.length()) {
            val b = books.getJSONObject(i)
            out.add(HadithBook(b.optInt("b", i + 1), b.optString("t"), b.optInt("n")))
        }
        bookIndexCache[collectionId] = out
        return out
    }

    private val oneBookCache = HashMap<String, List<HadithItem>>()

    /** أحاديث كتاب واحد بس من المجموعة — ده اللى بيتحمّل وقت الفتح. */
    @Synchronized
    fun hadithsOfBook(context: Context, collectionId: String, bookNumber: Int): List<HadithItem> {
        val key = collectionId + "/" + bookNumber
        oneBookCache[key]?.let { return it }
        val body = runCatching {
            context.assets.open("hadith/" + collectionId + "/b" + bookNumber + ".json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()
        val arr = runCatching { JSONObject(body).optJSONArray("h") }.getOrNull() ?: return emptyList()
        val out = ArrayList<HadithItem>(arr.length())
        for (j in 0 until arr.length()) {
            val h = arr.getJSONObject(j)
            out.add(HadithItem(h.optString("n"), h.optString("t")))
        }
        if (oneBookCache.size > 12) oneBookCache.keys.firstOrNull()?.let { oneBookCache.remove(it) }
        oneBookCache[key] = out
        return out
    }

    @Synchronized
    fun hadiths(context: Context, collectionId: String): List<HadithItem> {
        bookCache[collectionId]?.let { return it }
        val out = ArrayList<HadithItem>()
        val indexText = runCatching {
            context.assets.open("hadith/" + collectionId + "/index.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return out
        val index = JSONObject(indexText)
        val books = index.optJSONArray("books")
        if (books == null) return out
        for (i in 0 until books.length()) {
            val b = books.getJSONObject(i).optInt("b", i + 1)
            val body = runCatching {
                context.assets.open("hadith/" + collectionId + "/b" + b + ".json").bufferedReader().use { it.readText() }
            }.getOrNull() ?: continue
            val arr = JSONObject(body).optJSONArray("h") ?: continue
            for (j in 0 until arr.length()) {
                val h = arr.getJSONObject(j)
                out.add(HadithItem(h.optString("n"), h.optString("t")))
            }
        }
        bookCache[collectionId] = out
        return out
    }
}
