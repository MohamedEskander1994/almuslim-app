package com.almuslim.app.quran

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** صوت الآية والكلمة: نفس مصادر نسخة الموقع (everyayah.com و audio.qurancdn.com). يحتاج إنترنت. */
data class Reciter(val id: String, val name: String)

/** القراء المتحقق منهم على everyayah.com (كل رابط اتجاب 200 وaudio/mpeg). */
val quranReciters = listOf(
    Reciter("Alafasy_128kbps", "مشاري العفاسي"),
    Reciter("Husary_128kbps", "محمود خليل الحصري"),
    Reciter("Minshawy_Murattal_128kbps", "محمد صديق المنشاوي"),
    Reciter("Abdul_Basit_Murattal_192kbps", "عبدالباسط عبدالصمد"),
    Reciter("Abdurrahmaan_As-Sudais_192kbps", "عبدالرحمن السديس"),
    Reciter("MaherAlMuaiqly128kbps", "ماهر المعيقلي"),
    Reciter("Yasser_Ad-Dussary_128kbps", "ياسر الدوسري"),
    Reciter("Nasser_Alqatami_128kbps", "ناصر القطامي"),
    Reciter("Hudhaify_128kbps", "علي الحذيفي"),
    Reciter("Husary_Mujawwad_64kbps", "الحصري مجوّد"),
    Reciter("Minshawy_Teacher_128kbps", "المنشاوي معلّم"),
    Reciter("Ghamadi_40kbps", "سعد الغامدي")
)

object QuranAudio {
    var reciterId by mutableStateOf("Alafasy_128kbps")
        private set

    fun reciterName(): String = quranReciters.firstOrNull { it.id == reciterId }?.name ?: ""

    private var appContext: android.content.Context? = null

    fun loadReciter(context: android.content.Context) {
        appContext = context.applicationContext
        reciterId = com.almuslim.app.data.Settings(context).quranReciter
    }

    fun selectReciter(context: android.content.Context, id: String) {
        reciterId = id
        com.almuslim.app.data.Settings(context).quranReciter = id
    }
    private var player: MediaPlayer? = null
    var loading by mutableStateOf(false)
        private set
    var playingAyah by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    var error by mutableStateOf<String?>(null)
    // تشغيل السورة كاملة: بنمشى آية آية لحد آخر السورة
    var continuous by mutableStateOf(false)
        private set
    var queueSurah by mutableStateOf(0)
        private set
    var queueAyah by mutableStateOf(0)
        private set
    var queueLast by mutableStateOf(0)
        private set

    /** يبدأ تشغيل السورة من آية معيّنة ويكمّل لوحده لآخر السورة. */
    fun startSurah(context: android.content.Context, s: Int, fromAyah: Int, lastAyah: Int) {
        appContext = context.applicationContext
        queueSurah = s
        queueAyah = fromAyah.coerceAtLeast(1)
        queueLast = lastAyah.coerceAtLeast(queueAyah)
        continuous = true
        playAyah(queueSurah, queueAyah)
    }

    fun stopSurah() {
        continuous = false
        stop()
    }

    private fun pad(n: Int) = n.toString().padStart(3, '0')
    fun ayahUrl(s: Int, a: Int) = ayahUrlFor(reciterId, s, a)
    fun ayahUrlFor(reciter: String, s: Int, a: Int) = "https://everyayah.com/data/$reciter/${pad(s)}${pad(a)}.mp3"
    fun wordUrlFor(s: Int, a: Int, w: Int) = wordUrl(s, a, w)
    fun wordUrl(s: Int, a: Int, w: Int) = "https://audio.qurancdn.com/wbw/${pad(s)}_${pad(a)}_${pad(w)}.mp3"

    fun playAyah(s: Int, a: Int): Boolean {
        val local = appContext?.let { QuranDownloads.localAyah(it, reciterId, s, a) }
        // بنعلّم الآية الشغالة على طول (مش بعد ما الصوت يتحمّل) عشان التظليل مايتأخرش آية
        playingAyah = s to a
        return play(local?.path ?: ayahUrl(s, a), s to a)
    }

    /**
     * بيشغّل صوت الكلمة. بياخد الـContext من بره عشان ما يعتمدش على إن شاشة تانية
     * نادت loadReciter الأول (ده كان بيخلى الصوت ساكت على صفحة الصور).
     */
    /** آخر كلمة اتطلب تشغيلها (surah, ayah, word) — بيستخدمها الاختبار الآلى. */
    var lastWord: Triple<Int, Int, Int>? = null

    fun playWord(context: android.content.Context, s: Int, a: Int, w: Int): Boolean {
        lastWord = Triple(s, a, w)
        if (appContext == null) appContext = context.applicationContext
        val ctx = context.applicationContext
        // رقم ملف الصوت مش دايمًا نفس ترتيب الكلمة فى الآية (فيه علامات وقف بتاخد أرقام)
        val idx = com.almuslim.app.data.WordAudio.index(ctx, s, a, w)
        if (idx <= 0) return false
        val local = QuranDownloads.localWord(ctx, s, a, idx)
        // لو مقطع الكلمة مش موجود على السيرفر (فيه كلمات ناقصة عند quran.com)، نشغّل الآية نفسها
        // بدل ما يفضل ساكت من غير أى صوت.
        return play(local?.path ?: wordUrl(s, a, idx), null) { playAyah(s, a) }
    }

    private fun play(url: String, ayah: Pair<Int, Int>?, onFail: (() -> Unit)? = null): Boolean {
        stop()
        // stop() بينضّف playingAyah، فبنعلّم الآية الشغالة تانى بعد التنضيف
        playingAyah = ayah
        error = null
        loading = true
        val p = MediaPlayer()
        player = p
        runCatching {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            p.setDataSource(url)
            p.setOnPreparedListener { if (player === it) { loading = false; playingAyah = ayah; it.start() } }
            p.setOnCompletionListener { if (player === it) {
                playingAyah = null; loading = false
                if (continuous) {
                    val next = queueAyah + 1
                    if (next <= queueLast) { queueAyah = next; playAyah(queueSurah, next) } else { continuous = false }
                }
            } }
            p.setOnErrorListener { failed, _, _ ->
                if (player === failed) {
                    stop()
                    error = "الصوت محتاج إنترنت. اتأكد من الاتصال وجرّب تاني."
                    onFail?.invoke()
                }
                true
            }
            p.prepareAsync()
        }.onFailure { stop(); error = "الصوت محتاج إنترنت. اتأكد من الاتصال وجرّب تاني." }
        return true
    }

    /** بيستخدمها المشغّل نفسه، وبتخلي شاشة المصحف تعرف الآية الشغالة. */
    internal fun markPlaying(ayah: Pair<Int, Int>?) {
        playingAyah = ayah
    }

    fun stop() {
        val old = player
        player = null
        loading = false
        playingAyah = null
        runCatching { old?.release() }
    }
}
