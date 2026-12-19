package com.almuslim.app.data

import android.content.Context
import org.json.JSONObject

private fun arabic(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

object Quran {

    private var cache: Map<Int, List<Pair<Int, String>>>? = null

    @Synchronized
    fun surahAyahs(context: Context, surah: Int): List<Pair<Int, String>> {
        val all = cache ?: load(context).also { cache = it }
        return all[surah] ?: emptyList()
    }

    @Synchronized
    fun ayahCount(context: Context, surah: Int): Int = surahAyahs(context, surah).size


    data class WordRef(val start: Int, val end: Int, val surah: Int, val ayah: Int, val word: Int)

    private var pageCache: List<List<String>>? = null
    private var refCache: List<List<List<WordRef>>>? = null

    @Synchronized
    fun pageRefs(context: Context): List<List<List<WordRef>>> {
        pageLines(context)
        return refCache ?: emptyList()
    }

    private var ayahPageCache: Map<Long, Int>? = null

    /** رقم الصفحة (١-based) اللي فيها آية معيّنة. */
    @Synchronized
    fun pageOfAyah(context: Context, surah: Int, ayah: Int): Int? {
        val cache = ayahPageCache ?: run {
            val map = HashMap<Long, Int>()
            pageRefs(context).forEachIndexed { pi, lines ->
                lines.forEach { line ->
                    line.forEach { r ->
                        if (r.word > 0) map[(r.surah.toLong() shl 32) or r.ayah.toLong()] = pi + 1
                    }
                }
            }
            map.also { ayahPageCache = it }
        }
        return cache[(surah.toLong() shl 32) or ayah.toLong()]
    }

    @Synchronized
    fun pageLines(context: Context): List<List<String>> {
        pageCache?.let { return it }
        val text = context.assets.open("quran-lines.json").bufferedReader().use { it.readText() }
        val pages = JSONObject(text).getJSONArray("pages")
        val out = ArrayList<List<String>>()
        val refsOut = ArrayList<List<List<WordRef>>>()
        val wordCount = HashMap<Int, Int>()
        for (p in 0 until pages.length()) {
            val lines = pages.getJSONObject(p).getJSONArray("l")
            val pageLines = ArrayList<String>()
            val pageRefs = ArrayList<List<WordRef>>()
            for (li in 0 until lines.length()) {
                val line = lines.getJSONArray(li)
                val sb = StringBuilder()
                val refs = ArrayList<WordRef>()
                fun add(token: String, surah: Int, ayah: Int, word: Int) {
                    if (sb.isNotEmpty()) sb.append(' ')
                    val start = sb.length
                    sb.append(token)
                    refs.add(WordRef(start, sb.length, surah, ayah, word))
                }
                for (ri in 0 until line.length()) {
                    val run = line.getJSONArray(ri)
                    if (run.get(0) !is Number) {
                        when (run.getString(0)) {
                            "@surah" -> { sb.setLength(0); sb.append("@surah:" + run.optInt(1)) }
                            "@basmala" -> { sb.setLength(0); sb.append("@basmala") }
                        }
                        continue
                    }
                    val surah = run.getInt(0)
                    val ayah = run.getInt(1)
                    val words = run.getJSONArray(2)
                    val key = surah * 1000 + ayah
                    if (words.length() == 0) {
                        add("\u2067" + arabic(ayah) + "\u2069", surah, ayah, 0)
                    } else {
                        for (w in 0 until words.length()) {
                            val n = (wordCount[key] ?: 0) + 1
                            wordCount[key] = n
                            add(words.getString(w), surah, ayah, n)
                        }
                    }
                }
                pageLines.add(sb.toString())
                pageRefs.add(refs)
            }
            // رؤوس السور اللي بتبدأ في نص الصفحة: السطرين الفاضيين مكان اسم السورة والبسملة
            var lastSurah = 0
            for (li in pageLines.indices) {
                val t = pageLines[li]
                if (t.startsWith("@surah:")) {
                    lastSurah = t.substringAfter(':').toIntOrNull() ?: lastSurah
                    continue
                }
                if (t.startsWith("@")) continue
                val first = pageRefs[li].firstOrNull { it.word > 0 } ?: continue
                if (lastSurah != 0 && first.surah != lastSurah && first.ayah == 1) {
                    // سورة بتبدأ في نص الصفحة: اسم السورة بيتكتب في آخر سطر فاضي قبلها
                    // (زي 2.4.21 بالظبط — مفيش سطر بسملة مضاف، والأسطر اللي بعدها مكانها ما بيتغيّرش)
                    val s = first.surah
                    if (li - 1 >= 0 && pageLines[li - 1].isEmpty()) {
                        pageLines[li - 1] = "@surah:$s"
                    }
                }
                lastSurah = first.surah
            }
            out.add(pageLines)
            refsOut.add(pageRefs)
        }
        pageCache = out
        refCache = refsOut
        return out
    }

    private val tafsirCache = HashMap<Int, JSONObject>()

    /** التفسير الميسر المضمّن داخل التطبيق (يعمل بلا إنترنت). */
    @Synchronized
    fun tafsir(context: Context, page: Int, surah: Int, ayah: Int): String? {
        val key = (surah * 1000 + ayah).toString()
        val juz = pageMeta(context)[page]?.juz ?: 1
        // لو الصفحة مش معروفة (أو الآية مش فى الجزء ده) بندوّر فى كل الأجزاء
        val order = (listOf(juz, juz - 1, juz + 1) + (1..30).toList()).distinct()
        for (j in order) {
            if (j !in 1..30) continue
            val chunk = tafsirCache[j] ?: runCatching {
                val name = "tafsir/j" + j.toString().padStart(2, '0') + ".json"
                JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
            }.getOrNull()?.also { tafsirCache[j] = it } ?: continue
            val value = chunk.optString(key, "")
            if (value.isNotEmpty()) return value
        }
        return null
    }

    /** أول آية فى الصفحة: (رقم السورة، رقم الآية) — دى نقطة الاستكمال فى الختمة. */
    fun pageStartAyah(context: Context, page: Int): Pair<Int, Int>? =
        com.almuslim.app.data.MushafWords.list(context, page).firstOrNull()?.let { it.surah to it.ayah }

    data class PageMeta(val juz: Int, val hizb: Int, val surah: Int, val rub: Int = 1, val juzRub: Int = 1)

    private var metaCache: Map<Int, PageMeta>? = null

    @Synchronized
    fun pageMeta(context: Context): Map<Int, PageMeta> {
        metaCache?.let { return it }
        val text = context.assets.open("quran-lines.json").bufferedReader().use { it.readText() }
        val pages = JSONObject(text).getJSONArray("pages")
        val out = LinkedHashMap<Int, PageMeta>()
        val qa = org.json.JSONArray(context.assets.open("page-quarters.json").bufferedReader().use { it.readText() })
        val quarters = (0 until qa.length()).map { qa.getInt(it) }
        for (p in 0 until pages.length()) {
            val page = pages.getJSONObject(p)
            val quarter = quarters.getOrElse(p) { 1 }
            out[p + 1] = PageMeta(
                juz = page.optInt("j", 1),
                hizb = (quarter - 1) / 4 + 1,
                surah = page.optInt("s", 1),
                rub = (quarter - 1) % 4 + 1,
                juzRub = (quarter - 1) % 8 + 1
            )
        }
        metaCache = out
        return out
    }

    private var surahPageCache: Map<Int, Int>? = null

    @Synchronized
    fun surahStartPage(context: Context): Map<Int, Int> {
        surahPageCache?.let { return it }
        val text = context.assets.open("quran-lines.json").bufferedReader().use { it.readText() }
        val pages = JSONObject(text).getJSONArray("pages")
        val out = LinkedHashMap<Int, Int>()
        for (p in 0 until pages.length()) {
            val lines = pages.getJSONObject(p).getJSONArray("l")
            for (li in 0 until lines.length()) {
                val line = lines.getJSONArray(li)
                // علامة «@surah:N» = أول صفحه فيها السوره دى، وأدق من الدوران على آيه ١
                for (ri in 0 until line.length()) {
                    val run = line.getJSONArray(ri)
                    if (run.length() == 1 && run.get(0) is String) {
                        val tag = run.getString(0)
                        if (tag.startsWith("@surah:")) {
                            val sn = tag.removePrefix("@surah:").toIntOrNull()
                            if (sn != null && !out.containsKey(sn)) out[sn] = p + 1
                        }
                    }
                }
                for (ri in 0 until line.length()) {
                    val run = line.getJSONArray(ri)
                    if (run.get(0) !is Number) continue
                    val surah = run.getInt(0)
                    val ayah = run.getInt(1)
                    if (ayah == 1 && !out.containsKey(surah)) out[surah] = p + 1
                }
            }
        }
        surahPageCache = out
        return out
    }

    @Synchronized
    fun surahOfPage(context: Context, page: Int): Int {
        val lines = pageLines(context).getOrNull(page - 1) ?: return 1
        return lines.firstOrNull { it.startsWith("@surah:") }?.removePrefix("@surah:")?.toIntOrNull() ?: -1
    }

    private fun load(context: Context): Map<Int, List<Pair<Int, String>>> {
        val text = context.assets.open("quran-lines.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val pages = root.getJSONArray("pages")
        val out = LinkedHashMap<Int, MutableList<Pair<Int, String>>>()
        for (p in 0 until pages.length()) {
            val page = pages.getJSONObject(p)
            val lines = page.getJSONArray("l")
            for (li in 0 until lines.length()) {
                val line = lines.getJSONArray(li)
                for (ri in 0 until line.length()) {
                    val run = line.getJSONArray(ri)
                    if (run.length() < 3) continue
                    if (run.get(0) !is Number) continue
                    val surah = run.getInt(0)
                    val ayah = run.getInt(1)
                    val words = run.getJSONArray(2)
                    if (words.length() == 0) continue
                    val sb = StringBuilder()
                    for (w in 0 until words.length()) {
                        if (sb.isNotEmpty()) sb.append(' ')
                        sb.append(words.getString(w))
                    }
                    val list = out.getOrPut(surah) { mutableListOf() }
                    val last = list.lastOrNull()
                    if (last != null && last.first == ayah) {
                        list[list.size - 1] = last.first to (last.second + " " + sb.toString())
                    } else {
                        list.add(ayah to sb.toString())
                    }
                }
            }
        }
        return out.mapValues { (_, v) -> v.toList() }
    }
}
