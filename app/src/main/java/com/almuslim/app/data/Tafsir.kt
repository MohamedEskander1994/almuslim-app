package com.almuslim.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * التفاسير: أكتر من تفسير، والمستخدم يختار اللى يعجبه وينزّله عشان يشتغل بلا إنترنت.
 * الميسر مضمّن جوه التطبيق (assets/tafsir)، والباقى بيتنزّل سورة سورة من
 * مستودع tafsir_api (نفس نص quran.com) ويتخزن فى filesDir/tafsir/<slug>/<surah>.json.
 */
object Tafsir {

    data class Edition(val slug: String, val name: String, val author: String, val bundled: Boolean = false)

    val editions = listOf(
        Edition("ar-tafsir-muyassar", "التفسير الميسر", "مضمّن — يعمل بلا إنترنت", bundled = true),
        Edition("ar-tafseer-al-saddi", "تفسير السعدي", "تيسير الكريم الرحمن"),
        Edition("ar-tafsir-al-wasit", "التفسير الوسيط", "مجمع البحوث الإسلامية"),
        Edition("ar-tafsir-ibn-kathir", "تفسير ابن كثير", "مختصر تفسير ابن كثير"),
        Edition("ar-tafsir-al-tabari", "تفسير الطبري", "جامع البيان"),
        Edition("ar-tafseer-al-qurtubi", "تفسير القرطبي", "الجامع لأحكام القرآن"),
        Edition("ar-tafsir-al-baghawi", "تفسير البغوي", "معالم التنزيل")
    )

    private const val BASE = "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/"

    fun bySlug(slug: String): Edition = editions.firstOrNull { it.slug == slug } ?: editions.first()

    fun dir(context: Context, slug: String): File = File(File(context.filesDir, "tafsir"), slug)

    fun surahFile(context: Context, slug: String, surah: Int): File =
        File(dir(context, slug), surah.toString() + ".json")

    /** عدد السور المنزّلة (١١٤ = خلص). */
    fun downloaded(context: Context, slug: String): Int {
        if (bySlug(slug).bundled) return 114
        val d = dir(context, slug)
        if (!d.isDirectory) return 0
        var n = 0
        for (s in 1..114) if (File(d, "$s.json").isFile && File(d, "$s.json").length() > 0) n++
        return n
    }

    fun isReady(context: Context, slug: String): Boolean = downloaded(context, slug) >= 114

    fun bytesOnDisk(context: Context, slug: String): Long {
        val d = dir(context, slug)
        if (!d.isDirectory) return 0L
        return d.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    /** حالة التنزيل لكل تفسير: (عدد السور اللى خلصت، شغال دلوقتي؟). */
    val states = mutableStateMapOf<String, Pair<Int, Boolean>>()

    private val exec = Executors.newSingleThreadExecutor()

    fun download(context: Context, slug: String, onDone: () -> Unit = {}) {
        if (states[slug]?.second == true) return
        states[slug] = downloaded(context, slug) to true
        val app = context.applicationContext
        exec.execute {
            for (s in 1..114) {
                val f = surahFile(app, slug, s)
                if (!(f.isFile && f.length() > 0)) {
                    runCatching {
                        f.parentFile?.mkdirs()
                        val conn = URL(BASE + slug + "/" + s + ".json").openConnection() as HttpURLConnection
                        conn.connectTimeout = 15_000
                        conn.readTimeout = 20_000
                        if (conn.responseCode == 200) {
                            val bytes = conn.inputStream.use { it.readBytes() }
                            if (bytes.isNotEmpty()) {
                                val part = File(f.path + ".part")
                                part.writeBytes(bytes)
                                part.renameTo(f)
                            }
                        }
                        conn.disconnect()
                    }
                }
                states[slug] = s to true
            }
            states[slug] = 114 to false
            onDone()
        }
    }

    fun delete(context: Context, slug: String) {
        runCatching { dir(context, slug).deleteRecursively() }
        cache.clear()
        states[slug] = 0 to false
    }

    private val cache = HashMap<String, JSONArray>()

    /** نص تفسير الآية بالتفسير المختار، أو null لو مش منزّل/مش موجود. */
    @Synchronized
    fun text(context: Context, page: Int, surah: Int, ayah: Int): String? =
        textOf(context, Settings(context).tafsirSlug, page, surah, ayah)

    /** نص تفسير آية بتفسير محدد (مش بالضرورة المختار في الإعدادات). */
    @Synchronized
    fun textOf(context: Context, slug: String, page: Int, surah: Int, ayah: Int): String? {
        if (bySlug(slug).bundled) {
            // شاشة المكتبة بتبعت page = 0، فبنجيب صفحة الآية من المصحف نفسه
            val p = if (page > 0) page else Quran.pageOfAyah(context, surah, ayah) ?: 0
            return Quran.tafsir(context, p, surah, ayah)
        }
        val key = slug + "/" + surah
        val arr = cache[key] ?: runCatching {
            val f = surahFile(context, slug, surah)
            if (f.isFile && f.length() > 0) JSONArray(f.readText()) else null
        }.getOrNull()?.also { cache[key] = it } ?: return null
        val i = ayah - 1
        if (i < 0 || i >= arr.length()) return null
        val t = arr.optJSONObject(i)?.optString("text").orEmpty()
        return t.takeIf { it.isNotBlank() }
    }
}
