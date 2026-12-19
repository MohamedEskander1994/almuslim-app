package com.almuslim.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Small persistent store for the choices made on the prayer screen. */
class Settings(context: Context) {

    private val prefs = context.getSharedPreferences("almuslim", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    var governorateName: String
        get() = prefs.getString("gov_name", Governorates.default.name) ?: Governorates.default.name
        set(value) = prefs.edit { putString("gov_name", value) }

    val governorate: Governorate
        get() = Governorates.all.firstOrNull { it.name == governorateName } ?: Governorates.default

    // === الدول والمدن ===

    /** كود الدولة المختارة (ISO2) — مصر هى الافتراضى. */
    var countryIso: String
        get() {
            val saved = prefs.getString("country_iso", null)
            if (saved != null) return saved
            // ترحيل: الاختيار القديم كان محافظة مصرية
            return Places.DEFAULT_ISO
        }
        set(value) = prefs.edit { putString("country_iso", value) }

    /** اسم المدينة/المحافظة المختارة (بالعربي للمحافظات المصرية). */
    var cityName: String
        get() = prefs.getString("city_name", null) ?: governorateName
        set(value) = prefs.edit { putString("city_name", value) }

    /** لو مفتوح: نستخدم توقيت الجهاز بدل توقيت المدينة. */
    var useDeviceZone: Boolean
        get() = prefs.getBoolean("use_device_zone", false)
        set(value) = prefs.edit { putBoolean("use_device_zone", value) }

    val city: Places.City?
        get() = Places.city(appContext, countryIso, cityName)

    /** المكان الحالى للصلاة: المدينة المختارة، ولو مش موجودة نرجع للافتراضى. */
    val place: Governorate
        get() {
            val c = Places.city(appContext, countryIso, cityName)
            if (c != null) return Governorate(c.display, c.lat, c.lng)
            return Governorates.all.firstOrNull { it.name == cityName } ?: Governorates.default
        }

    /**
     * تثبيت المكان المختار (محافظة/مدينة) فى الحقول التلاتة مع بعض.
     * `place` بيقرا city_name الأول، فلو كتبنا governorateName بس الأذان يفضل
     * محسوب على مكان قديم والشاشة تعرض مكان تانى — وده كان بيفرق دقيقتين فى المواقيت.
     */
    fun setPlace(gov: Governorate, countryIso2: String? = "EG") {
        governorateName = gov.name
        cityName = gov.name
        if (countryIso2 != null) countryIso = countryIso2
    }

    /** اسم الدولة/المدينة للعرض، مثال: «مكة المكرمة · السعودية». */
    val placeLabel: String
        get() {
            val countryAr = Places.country(appContext, countryIso)?.display ?: ""
            val cityAr = Places.city(appContext, countryIso, cityName)?.display ?: place.name
            return if (countryAr.isBlank() || cityAr.isBlank()) cityAr else "$cityAr · $countryAr"
        }

    /** التوقيت الصيفي: "auto" يتبع قواعد المنطقة، "on" يزوّد ساعة، "off" يثبّت على التوقيت الشتوي. */
    var dstMode: String
        get() = prefs.getString("dst_mode", "auto") ?: "auto"
        set(value) = prefs.edit { putString("dst_mode", value) }

    /** المنطقة الزمنية الطبيعية للمكان (بقواعدها الكاملة، بما فيها التوقيت الصيفي). */
    private val baseZone: java.time.ZoneId
        get() {
            val base = if (useDeviceZone) java.time.ZoneId.systemDefault()
            else {
                val tz = Places.city(appContext, countryIso, cityName)?.tz
                runCatching { java.time.ZoneId.of(tz ?: "Africa/Cairo") }.getOrElse { java.time.ZoneId.of("Africa/Cairo") }
            }
            return base
        }

    /** المنطقة الزمنية المستخدمة فى حساب المواقيت (بتحترم اختيار التوقيت الصيفي). */
    val zone: java.time.ZoneId
        get() {
            val standard = baseZone.rules.getStandardOffset(java.time.Instant.now()).totalSeconds
            return when (dstMode) {
                "on" -> java.time.ZoneOffset.ofTotalSeconds(standard + 3600)
                "off" -> java.time.ZoneOffset.ofTotalSeconds(standard)
                else -> baseZone
            }
        }

    /** هل التوقيت الصيفي مطبّق دلوقتي فعليًا؟ «auto» بيتبع تاريخ اليوم، والباقى اختيار صريح. */
    fun dstActive(now: java.time.ZonedDateTime = java.time.ZonedDateTime.now()): Boolean = when (dstMode) {
        "on" -> true
        "off" -> false
        else -> baseZone.rules.getOffset(now.toInstant()).totalSeconds >
            baseZone.rules.getStandardOffset(now.toInstant()).totalSeconds
    }

    /** طريقة الحساب: اختيار المستخدم لو موجود، وإلا الافتراضى حسب الدولة. */
    var calcMethodOverride: String
        get() = prefs.getString("calc_method_override", "") ?: ""
        set(value) = prefs.edit { putString("calc_method_override", value) }

    var enabled: Set<String>
        get() = prefs.getStringSet("enabled", DEFAULT_ENABLED) ?: DEFAULT_ENABLED
        set(value) = prefs.edit { putStringSet("enabled", value) }

    /** لغة الواجهة: ar / en / fr / tr. الافتراضي عربي. */
    var lang: String
        get() = prefs.getString("ui_lang", "ar") ?: "ar"
        set(value) = prefs.edit { putString("ui_lang", value) }

    var remindBefore: Boolean
        get() = prefs.getBoolean("remind_before", true)
        set(value) = prefs.edit { putBoolean("remind_before", value) }

    /** دقايق التنبيه قبل الأذان (افتراضي ١٠، وبتتظبط من لوحة التحكم). */
    var remindBeforeMinutes: Int
        get() = prefs.getInt("remind_minutes", 10)
        set(value) = prefs.edit { putInt("remind_minutes", value.coerceIn(0, 60)) }

    var adhanOn: Boolean
        get() = prefs.getBoolean("adhan_on", true)
        set(value) = prefs.edit { putBoolean("adhan_on", value) }

    var adhanSound: String
        get() = prefs.getString("adhan_sound", "full") ?: "full"
        set(value) = prefs.edit { putString("adhan_sound", value) }

    /** التفسير المختار (slug من Tafsir.editions). */
    var tafsirSlug: String
        get() = prefs.getString("tafsir_slug", "ar-tafsir-muyassar") ?: "ar-tafsir-muyassar"
        set(value) = prefs.edit { putString("tafsir_slug", value) }

    /** طريقة حساب المواقيت (الهيئة المصرية افتراضيًا). */
    var calcMethodId: String
        get() = prefs.getString("calc_method", "egypt") ?: "egypt"
        set(value) = prefs.edit { putString("calc_method", value) }

    val calcMethod: com.almuslim.app.prayer.CalcMethod
        get() = com.almuslim.app.prayer.CalcMethods.byId(calcMethodId)

    /** العصر بالظل مرتين (حنفي) بدل مرة واحدة (شافعي). */
    var asrHanafi: Boolean
        get() = prefs.getBoolean("asr_hanafi", false)
        set(value) = prefs.edit { putBoolean("asr_hanafi", value) }

    /** حجم خط قارئ الكتب — إعداد واحد للتطبيق كله. */
    var libraryFontSize: Int
        get() = prefs.getInt("library_font_size", 18)
        set(value) = prefs.edit { putInt("library_font_size", value.coerceIn(14, 30)) }

    /** حجم نص الحديث فى قارئ الحديث. */
    var hadithFontSize: Int
        get() = prefs.getInt("hadith_font_size", 17)
        set(value) = prefs.edit { putInt("hadith_font_size", value.coerceIn(15, 26)) }

    /** آخر موضع فى كل كتاب: رقم صفحة الكتاب. */
    fun libraryPosition(bookId: Int): Int = prefs.getInt("lib_pos_$bookId", 1)
    fun setLibraryPosition(bookId: Int, page: Int) = prefs.edit { putInt("lib_pos_$bookId", page) }

    fun libraryBookmarks(bookId: Int): Set<Int> =
        prefs.getStringSet("lib_marks_$bookId", emptySet())?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()

    fun toggleLibraryBookmark(bookId: Int, page: Int): Boolean {
        val current = libraryBookmarks(bookId)
        val added = page !in current
        prefs.edit {
            putStringSet("lib_marks_$bookId", (if (added) current + page else current - page).map { it.toString() }.toSet())
        }
        return added
    }

    /** عرض صفحات المصحف كصور من المطبوع بدل رسم الخطوط. */
    // الافتراضي بقى وضع النص (زي الويب). المفتاح الجديد عشان الأجهزة القديمة تبدأ بالوضع ده كمان.
    var mushafImagePages: Boolean
        get() = prefs.getBoolean("mushaf_image_pages_v2", true)
        set(value) = prefs.edit { putBoolean("mushaf_image_pages_v2", value) }

    /** اتشال: المستخدم مش عايز أى علامات قراءة على الصفحة. */

    /** خلفية صفحة المصحف المختارة (معرّف من MushafPaper). */
    var mushafPaper: String
        get() = prefs.getString("mushaf_paper", "white") ?: "cream"
        set(value) = prefs.edit { putString("mushaf_paper", value) }

    var quranFontSize: Int
        get() = prefs.getInt("quran_font_size", 19)
        set(value) = prefs.edit { putInt("quran_font_size", value) }

    fun adhkarOn(key: String): Boolean = prefs.getBoolean("adhkar_${key}_on", false)
    fun setAdhkarOn(key: String, on: Boolean) = prefs.edit { putBoolean("adhkar_${key}_on", on) }
    fun adhkarTime(key: String, defHour: Int, defMin: Int): Pair<Int, Int> =
        prefs.getInt("adhkar_${key}_h", defHour) to prefs.getInt("adhkar_${key}_m", defMin)
    fun setAdhkarTime(key: String, hour: Int, minute: Int) = prefs.edit { putInt("adhkar_${key}_h", hour); putInt("adhkar_${key}_m", minute) }

    /** آخر يوم اتنشر فيه تذكير الذكر (رقم اليوم) — عشان مايتكررش لو التطبيق اتفتح تانى. */
    fun adhkarFiredDay(key: String): Int = prefs.getInt("adhkar_${key}_fired_day", -1)
    fun setAdhkarFiredDay(key: String, day: Int) = prefs.edit { putInt("adhkar_${key}_fired_day", day) }

    /** تذكير سورة الكهف يوم الجمعة: -1 معناها مقفول. */
    val kahfOn: Boolean get() = prefs.getInt("kahf_h", -1) >= 0
    fun kahfTime(): Pair<Int, Int> = prefs.getInt("kahf_h", -1) to prefs.getInt("kahf_m", 0)
    fun setKahfTime(hour: Int, minute: Int) = prefs.edit { putInt("kahf_h", hour); putInt("kahf_m", minute) }
    fun clearKahfTime() = prefs.edit { putInt("kahf_h", -1) }

    /** تذكير ورد الختمة اليومى: -1 معناها مقفول لحد ما المستخدم يختار وقت. */
    val khatmaRemindOn: Boolean get() = prefs.getInt("khatma_remind_h", -1) >= 0
    fun khatmaRemindTime(): Pair<Int, Int> =
        prefs.getInt("khatma_remind_h", -1) to prefs.getInt("khatma_remind_m", 0)
    fun setKhatmaRemindTime(hour: Int, minute: Int) =
        prefs.edit { putInt("khatma_remind_h", hour); putInt("khatma_remind_m", minute) }
    fun clearKhatmaRemind() = prefs.edit { putInt("khatma_remind_h", -1) }

    /**
     * افتراضيات لوحة التحكم (app_prefs): بتتطبّق بس على المفاتيح اللى المستخدم
     * ما ظبطهاش بنفسه. أى مفتاح موجود بالفعل فى التخزين بيتساب زى ما هو.
     */
    fun applyPanelDefaults(j: org.json.JSONObject) {
        fun putStr(key: String, field: String) {
            if (!prefs.contains(key)) j.optString(field, "").takeIf { it.isNotBlank() }?.let { v -> prefs.edit { putString(key, v) } }
        }
        fun putBool(key: String, field: String) {
            if (!prefs.contains(key) && j.has(field)) prefs.edit { putBoolean(key, j.optBoolean(field)) }
        }
        fun putInt(key: String, field: String, min: Int = 0, max: Int = 100000) {
            if (!prefs.contains(key) && j.has(field)) prefs.edit { putInt(key, j.optInt(field).coerceIn(min, max)) }
        }
        putStr("country_iso", "country_iso")
        putStr("city_name", "city_name")
        putStr("dst_mode", "dst_mode")
        putStr("calc_method", "calc_method")
        putBool("asr_hanafi", "asr_hanafi")
        if (!prefs.contains("enabled") && j.has("enabled")) {
            val arr = j.optJSONArray("enabled")
            if (arr != null) {
                val set = HashSet<String>()
                for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { set.add(it) }
                if (set.isNotEmpty()) prefs.edit { putStringSet("enabled", set) }
            }
        }
        putBool("remind_before", "remind_before")
        putInt("remind_minutes", "remind_minutes", 0, 60)
        putBool("adhan_on", "adhan_on")
        putStr("adhan_sound", "adhan_sound")
        putStr("adhan_voice", "adhan_voice")
        for (k in listOf("morning", "evening", "sleep")) {
            putBool("adhkar_${k}_on", "${k}_on")
            putInt("adhkar_${k}_h", "${k}_h", 0, 23)
            putInt("adhkar_${k}_m", "${k}_m", 0, 59)
        }
        putInt("kahf_h", "kahf_h", 0, 23)
        putInt("kahf_m", "kahf_m", 0, 59)
        putInt("khatma_remind_h", "khatma_remind_h", 0, 23)
        putInt("khatma_remind_m", "khatma_remind_m", 0, 59)
        putBool("salawat_on", "salawat_on")
        putInt("salawat_per_day", "salawat_per_day", 1, 20)
        putInt("salawat_from", "salawat_from", 0, 23)
        putInt("salawat_to", "salawat_to", 0, 23)
        putInt("quran_font_size", "quran_font_size", 12, 40)
        putInt("hadith_font_size", "hadith_font_size", 12, 40)
        putInt("library_font_size", "library_font_size", 12, 40)
        putStr("mushaf_paper", "mushaf_paper")
        putStr("quran_reciter", "quran_reciter")
        putBool("dark_mode", "dark_mode")
    }

    /** تنبيه الصلاة على النبي ﷺ: مقفول افتراضيًا، وعدد مرات فى اليوم بين ١ و٢٠. */
    var salawatOn: Boolean
        get() = prefs.getBoolean("salawat_on", false)
        set(value) = prefs.edit { putBoolean("salawat_on", value) }
    var salawatPerDay: Int
        get() = prefs.getInt("salawat_per_day", 3).coerceIn(1, 20)
        set(value) = prefs.edit { putInt("salawat_per_day", value.coerceIn(1, 20)) }
    val salawatFromHour: Int get() = prefs.getInt("salawat_from", 8)
    val salawatToHour: Int get() = prefs.getInt("salawat_to", 22)

    /** صوت ضغطة عند عدّ الذكر: "auto" = حسب أصوات اللمس في التليفون، "on" / "off" = اختيار المستخدم. */
    /** ملف صوتى من جهاز المستخدم يشتغل أذان (content:// URI). */
    var adhanCustomUri: String
        get() = prefs.getString("adhan_custom_uri", "") ?: ""
        set(value) = prefs.edit { putString("adhan_custom_uri", value) }

    /** اهتزاز عند الانتقال للذكر اللى بعده. */
    var adhkarVibrate: Boolean
        get() = prefs.getBoolean("adhkar_vibrate", true)
        set(value) = prefs.edit { putBoolean("adhkar_vibrate", value) }

    var adhkarClick: String
        get() = prefs.getString("adhkar_click", "auto") ?: "auto"
        set(value) = prefs.edit { putString("adhkar_click", value) }

    fun systemTouchSounds(context: android.content.Context): Boolean = try {
        android.provider.Settings.System.getInt(
            context.contentResolver, android.provider.Settings.System.SOUND_EFFECTS_ENABLED, 1
        ) == 1
    } catch (e: Exception) { true }

    fun adhkarClickOn(context: android.content.Context): Boolean = when (adhkarClick) {
        "on" -> true
        "off" -> false
        else -> systemTouchSounds(context)
    }

    var darkMode: Boolean
        get() = prefs.getBoolean("dark_mode", false)
        set(value) = prefs.edit { putBoolean("dark_mode", value) }

    var quranReciter: String
        get() = prefs.getString("quran_reciter", "Alafasy_128kbps") ?: "Alafasy_128kbps"
        set(value) = prefs.edit { putString("quran_reciter", value) }

    var adhanVoice: String
        get() = prefs.getString("adhan_voice", "qatami") ?: "qatami"
        set(value) = prefs.edit { putString("adhan_voice", value) }

    /** آخر نسبة تسميع لكل سوره (0-100)، و0 معناها لسه ماتسمعتش. */
    fun tasmeeScore(surah: Int): Int = prefs.getInt("tasmee_score_" + surah, 0)
    fun setTasmeeScore(surah: Int, percent: Int) =
        prefs.edit { putInt("tasmee_score_" + surah, percent.coerceIn(0, 100)) }

    var lastPage: Int
        get() = prefs.getInt("last_page", 1)
        set(value) = prefs.edit { putInt("last_page", value) }

    /** صفحة الوقوف فى الختمة — منفصلة تمامًا عن صفحة القراءة الحرة (lastPage). */
    var khatmaPage: Int
        get() = prefs.getInt("khatma_page", 0)
        set(value) = prefs.edit { putInt("khatma_page", value.coerceIn(0, 604)) }

    var bookmarks: Set<Int>
        get() {
            val stored = prefs.getStringSet("bookmarks", emptySet()).orEmpty()
            val valid = stored.mapNotNull { it.toIntOrNull()?.takeIf { page -> page in 1..604 } }
            // Old versions stored a set with no timestamps. Keep the last-read page if marked.
            val selected = lastPage.takeIf { it in valid } ?: valid.maxOrNull()
            val normalized = selected?.let { setOf(it.toString()) }.orEmpty()
            if (stored != normalized) prefs.edit { putStringSet("bookmarks", normalized) }
            return selected?.let { setOf(it) }.orEmpty()
        }
        set(value) = prefs.edit { putStringSet("bookmarks", value.singleOrNull()?.takeIf { it in 1..604 }?.let { setOf(it.toString()) }.orEmpty()) }

    /** عدد صفحات ورد كل صلاة من الخمس. */
    fun khatmaWird(key: String): Int = prefs.getInt("khatma_wird_" + key, 0)

    /** تعديل المستخدم نفسه — بعد كده افتراضيات اللوحة ما بتغيّرش ورده. */
    fun setKhatmaWird(key: String, pages: Int) = prefs.edit {
        putInt("khatma_wird_" + key, pages.coerceIn(0, 100))
        putBoolean("khatma_wird_custom", true)
    }

    /** قيمة افتراضية من لوحة التحكم، من غير ما تتعلّم كتعديل من المستخدم. */
    fun setKhatmaWirdDefault(key: String, pages: Int) =
        prefs.edit { putInt("khatma_wird_" + key, pages.coerceIn(0, 100)) }

    val khatmaWirdCustom: Boolean get() = prefs.getBoolean("khatma_wird_custom", false)

    val khatmaPlanCustom: Boolean get() = prefs.getBoolean("khatma_plan_custom", false)

    fun markKhatmaPlanCustom() = prefs.edit { putBoolean("khatma_plan_custom", true) }
    /** إجمالى ورد اليوم من الخمس صلوات. */
    val khatmaDailyTotal: Int
        get() = listOf("fajr", "dhuhr", "asr", "maghrib", "isha").sumOf { khatmaWird(it) }

    /** تاريخ ختم القرآن (ملى ثانية) — صفر لو لسه ماختمش. */
    var khatmaDoneAt: Long
        get() = prefs.getLong("khatma_done_at", 0L)
        set(value) = prefs.edit { putLong("khatma_done_at", value) }

    /** علامات على مستوى الآية: "سورة:آية:صفحة". منفصلة عن علامات الصفحات القديمة. */
    var ayahMarks: Set<String>
        get() = prefs.getStringSet("ayah_marks", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit { putStringSet("ayah_marks", value.toSet()) }

    fun toggleAyahMark(surah: Int, ayah: Int, page: Int): Boolean {
        val key = "$surah:$ayah:$page"
        val cur = ayahMarks
        val added = key !in cur
        ayahMarks = if (added) cur + key else cur - key
        return added
    }

    fun toggleBookmark(page: Int): Boolean {
        val current = bookmarks
        val added = page !in current
        bookmarks = if (added) setOf(page) else emptySet()
        return added
    }

    /** طريقة الورد اليومي: "juz" أو "pages"، وكميته. */
    var wirdMode: String
        get() = prefs.getString("wird_mode", "pages") ?: "pages"
        set(value) = prefs.edit { putString("wird_mode", value) }

    var wirdAmount: Int
        get() = prefs.getInt("wird_amount", 4)
        set(value) {
            val n = value.coerceIn(1, 60)
            prefs.edit {
                putInt("wird_amount", n)
                // الورد بالصفحات محفوظ كمان عشان باقي الحسابات (التقدم/الباقي) تفضل مظبوطة
                putInt(
                    "khatma_daily",
                    if (wirdMode == "juz") Khatma.pagesForJuzs(Khatma.juzStartPages(appContext), 1, n) else n
                )
            }
        }

    var khatmaDaily: Int
        get() = prefs.getInt("khatma_daily", 0)
        set(value) = prefs.edit { putInt("khatma_daily", value) }

    var khatmaStartDay: Long
        get() = prefs.getLong("khatma_start_day", 0L)
        set(value) = prefs.edit { putLong("khatma_start_day", value) }

    var khatmaStartPage: Int
        get() = prefs.getInt("khatma_start_page", 1)
        set(value) = prefs.edit { putInt("khatma_start_page", value) }

    val khatmaCompletedPage: Int get() = prefs.getInt("khatma_completed_page", -1)
    val khatmaCompletedSlot: Long get() = prefs.getLong("khatma_completed_slot", Long.MIN_VALUE)

    fun resetKhatmaProgress(page: Int = -1) = prefs.edit {
        putInt("khatma_completed_page", page)
        remove("khatma_completed_slot")
    }

    fun completeKhatmaWird(slot: Long, page: Int): Boolean {
        if (slot <= khatmaCompletedSlot || page <= khatmaCompletedPage) return false
        prefs.edit {
            putInt("khatma_completed_page", page)
            putLong("khatma_completed_slot", slot)
        }
        return true
    }

    fun observeQuranFontSize(onChange: (Int) -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "quran_font_size") onChange(quranFontSize)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    companion object {
        val DEFAULT_ENABLED = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    }
}
