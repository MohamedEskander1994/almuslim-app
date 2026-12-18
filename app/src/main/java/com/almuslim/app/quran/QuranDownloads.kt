package com.almuslim.app.quran

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * تنزيل صوت القرآن للاستماع بدون إنترنت.
 *
 * كل حاجة بتتخزن جوه مجلد التطبيق الخاص (مش محتاج أي صلاحية تخزين، وبيتمسح مع إلغاء التثبيت):
 *   files/quran/<reciter>/ayah/SSSAAA.mp3   ← آية آية للقارئ المختار
 *   files/quran/words/SSS_AAA_WWW.mp3       ← كلمة كلمة (قارئ واحد بس عند المصدر)
 *
 * كل سورة ليها حالتين مستقلتين (آية / كلمة)، وكل قارئ ليه مجلده — تبديل القارئ مابيمسحش
 * ومابيخلطش تنزيلات غيره.
 */
object QuranDownloads {

    enum class Kind { AYAH, WORD }

    /** حالة تنزيل سورة واحدة في نوع واحد. */
    data class State(
        val done: Int = 0,
        val total: Int = 0,
        val bytes: Long = 0,
        val running: Boolean = false,
        val failed: Int = 0
    ) {
        val finished: Boolean get() = total > 0 && done >= total
        val ratio: Float get() = if (total <= 0) 0f else done.toFloat() / total
    }

    private val exec = Executors.newFixedThreadPool(3)
    private val cancelled = AtomicBoolean(false)

    /** مفتاحها "<reciter>/<surah>" للنوع آية، و"<surah>" للنوع كلمة. */
    private val ayahStates = mutableStateMapOf<String, State>()
    private val wordStates = mutableStateMapOf<Int, State>()

    var allRunning by mutableStateOf(false)
        private set
    var allKind by mutableStateOf<Kind?>(null)
        private set
    var allDone by mutableStateOf(0)
        private set
    var allTotal by mutableStateOf(0)
        private set

    // ---------- مسارات الملفات ----------

    fun root(context: Context): File = File(context.filesDir, "quran")

    fun ayahFile(context: Context, reciterId: String, surah: Int, ayah: Int): File =
        File(File(root(context), reciterId + "/ayah"), pad3(surah) + pad3(ayah) + ".mp3")

    fun wordFile(context: Context, surah: Int, ayah: Int, word: Int): File =
        File(File(root(context), "words"), pad3(surah) + "_" + pad3(ayah) + "_" + pad3(word) + ".mp3")

    fun isAyahDownloaded(context: Context, reciterId: String, surah: Int, ayah: Int): Boolean {
        val f = ayahFile(context, reciterId, surah, ayah)
        return f.isFile && f.length() > 0
    }

    fun isWordDownloaded(context: Context, surah: Int, ayah: Int, word: Int): Boolean {
        val f = wordFile(context, surah, ayah, word)
        return f.isFile && f.length() > 0
    }

    /** الملف المحلي لو موجود، وإلا null (يعني نشغّل من الشبكة). */
    fun localAyah(context: Context, reciterId: String, surah: Int, ayah: Int): File? =
        ayahFile(context, reciterId, surah, ayah).takeIf { it.isFile && it.length() > 0 }

    fun localWord(context: Context, surah: Int, ayah: Int, word: Int): File? =
        wordFile(context, surah, ayah, word).takeIf { it.isFile && it.length() > 0 }

    // ---------- الحالة ----------

    private fun key(reciterId: String, surah: Int) = reciterId + "/" + surah

    fun state(reciterId: String, surah: Int, kind: Kind): State =
        if (kind == Kind.AYAH) ayahStates[key(reciterId, surah)] ?: State()
        else wordStates[surah] ?: State()

    /** بيحسب الحالة من الملفات على الجهاز (بعد فتح الشاشة أو بعد مسح). */
    fun refresh(context: Context, reciterId: String, surah: Int, kind: Kind) {
        val units = unitsOf(context, surah, kind)
        var done = 0
        var bytes = 0L
        units.forEach { (a, w) ->
            val f = if (kind == Kind.AYAH) ayahFile(context, reciterId, surah, a)
            else wordFile(context, surah, a, w)
            if (f.isFile && f.length() > 0) {
                done++
                bytes += f.length()
            }
        }
        val st = State(done = done, total = units.size, bytes = bytes, running = false)
        if (kind == Kind.AYAH) ayahStates[key(reciterId, surah)] = st else wordStates[surah] = st
    }

    fun bytesOnDisk(context: Context, reciterId: String, kind: Kind): Long {
        val dir = if (kind == Kind.AYAH) File(File(root(context), reciterId), "ayah") else File(root(context), "words")
        if (!dir.isDirectory) return 0L
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun freeSpace(context: Context): Long = context.filesDir.usableSpace

    // ---------- التنزيل ----------

    fun downloadSurah(context: Context, reciterId: String, surah: Int, kind: Kind, onDone: () -> Unit = {}) {
        if (state(reciterId, surah, kind).running) return
        cancelled.set(false)
        val units = unitsOf(context, surah, kind)
        setState(reciterId, surah, kind, State(done = 0, total = units.size, running = true))
        exec.execute {
            var done = 0
            var bytes = 0L
            var failed = 0
            units.forEach { (a, w) ->
                if (cancelled.get()) return@forEach
                val url = if (kind == Kind.AYAH) QuranAudio.ayahUrlFor(reciterId, surah, a)
                else QuranAudio.wordUrlFor(surah, a, w)
                val target = if (kind == Kind.AYAH) ayahFile(context, reciterId, surah, a)
                else wordFile(context, surah, a, w)
                val n = fetchTo(url, target)
                if (n > 0) {
                    done++
                    bytes += n
                } else failed++
                setState(reciterId, surah, kind, State(done, units.size, bytes, running = true, failed = failed))
            }
            setState(reciterId, surah, kind, State(done, units.size, bytes, running = false, failed = failed))
            onDone()
        }
    }

    /** ينزّل المصحف كله للنوع المطلوب، سورة ورا سورة. */
    fun downloadAll(context: Context, reciterId: String, kind: Kind, onDone: () -> Unit = {}) {
        if (allRunning) return
        cancelled.set(false)
        val surahs = 1..114
        allRunning = true
        allKind = kind
        allDone = 0
        allTotal = surahs.sumOf { unitsOf(context, it, kind).size }
        exec.execute {
            surahs.forEach { s ->
                if (cancelled.get()) return@forEach
                val units = unitsOf(context, s, kind)
                var done = 0
                var bytes = 0L
                units.forEach { (a, w) ->
                    if (cancelled.get()) return@forEach
                    val url = if (kind == Kind.AYAH) QuranAudio.ayahUrlFor(reciterId, s, a)
                    else QuranAudio.wordUrlFor(s, a, w)
                    val target = if (kind == Kind.AYAH) ayahFile(context, reciterId, s, a)
                    else wordFile(context, s, a, w)
                    if (fetchTo(url, target) > 0) {
                        done++
                        bytes += target.length()
                    }
                    allDone++
                }
                setState(reciterId, s, kind, State(done, units.size, bytes, running = false))
            }
            allRunning = false
            onDone()
        }
    }

    fun cancel() {
        cancelled.set(true)
        allRunning = false
    }

    fun deleteSurah(context: Context, reciterId: String, surah: Int, kind: Kind) {
        unitsOf(context, surah, kind).forEach { (a, w) ->
            val f = if (kind == Kind.AYAH) ayahFile(context, reciterId, surah, a) else wordFile(context, surah, a, w)
            runCatching { f.delete() }
        }
        setState(reciterId, surah, kind, State())
    }

    fun deleteAll(context: Context, reciterId: String, kind: Kind) {
        val dir = if (kind == Kind.AYAH) File(File(root(context), reciterId), "ayah") else File(root(context), "words")
        dir.deleteRecursively()
        if (kind == Kind.AYAH) ayahStates.keys.filter { it.startsWith("$reciterId/") }.forEach { ayahStates[it] = State() }
        else wordStates.keys.toList().forEach { wordStates[it] = State() }
        allDone = 0
    }

    // ---------- أدوات داخلية ----------

    private fun setState(reciterId: String, surah: Int, kind: Kind, st: State) {
        if (kind == Kind.AYAH) ayahStates[key(reciterId, surah)] = st else wordStates[surah] = st
    }

    /** وحدات التنزيل للسورة: (آية، كلمة) — الكلمة=0 في نوع الآية. */
    private fun unitsOf(context: Context, surah: Int, kind: Kind): List<Pair<Int, Int>> {
        val ayahs = com.almuslim.app.data.Quran.surahAyahs(context, surah)
        if (kind == Kind.AYAH) return ayahs.map { it.first to 0 }
        val out = ArrayList<Pair<Int, Int>>()
        ayahs.forEach { (n, _) ->
            // الرقم هنا هو رقم ملف الصوت (مش ترتيب الكلمة) عشان التنزيل والمقارنة يتطابقوا
            val count = com.almuslim.app.data.WordAudio.count(context, surah, n)
            for (w in 1..count) {
                val idx = com.almuslim.app.data.WordAudio.index(context, surah, n, w)
                if (idx > 0) out.add(n to idx)
            }
        }
        return out
    }

    private fun fetchTo(url: String, target: File): Long {
        if (target.isFile && target.length() > 0) return target.length()
        return runCatching {
            target.parentFile?.mkdirs()
            val part = File(target.path + ".part")
            if (part.exists()) part.delete()
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode != 200) return 0L
                conn.inputStream.use { input ->
                    part.outputStream().use { out -> input.copyTo(out) }
                }
            } finally {
                conn.disconnect()
            }
            if (part.length() <= 0) {
                part.delete()
                return 0L
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.delete()
                return 0L
            }
            target.length()
        }.getOrDefault(0L)
    }

    private fun pad3(n: Int) = n.toString().padStart(3, '0')
}
