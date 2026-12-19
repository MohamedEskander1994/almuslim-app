package com.almuslim.app.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * إعدادات التطبيق العامة اللي بتتحكم فيها لوحة التحكم (مفتاح app_config في جدول app_settings).
 * مستند JSON واحد: اسم التطبيق، سطر التواصل، رابط الخصوصية، دوائر الرئيسية،
 * تبويبات الشريط السفلي، ونصوص الواجهة.
 *
 * التطبيق بيقرأ آخر نسخة محفوظة عند الفتح (بيشتغل أوفلاين زي ما هو)،
 * وبيجيب الأحدث في الخلفية وبيطبّقه لو رقم النسخة أكبر.
 * الافتراضيات هنا هي القيم الحالية بالحرف، فلو المستند مش موجود مفيش أي تغيير.
 */
object AppConfig {

    private const val BASE = "https://syxjciwipyirpflovljv.supabase.co/rest/v1/app_settings"
    private const val KEY = "sb_publishable_4z61UsGfbA1NZMWcDaPipQ_d_6jrpi-"
    private const val PREFS = "almuslim"
    private const val CACHE = "app_config_json"
    private const val VERSION = "app_config_version"
    private const val APPLIED = "app_config_applied"
    private const val ADHKAR_CACHE = "app_adhkar_json"
    private const val ADHKAR_VERSION = "app_adhkar_version"
    private const val ANN_CACHE = "app_announcements_json"
    private const val ANN_VERSION = "app_announcements_version"

    const val DEFAULT_NAME = "المُسْلِم"
    const val DEFAULT_CONTACT_NAME = "محمد السيد إسكندر"
    const val DEFAULT_CONTACT_PHONE = "01013940384"
    const val DEFAULT_PRIVACY = "https://mohamedeskander1994.github.io/almuslim-app/privacy.html"

    data class Entry(val key: String, val label: String, val on: Boolean)

    data class Snapshot(
        val version: Int,
        val appName: String,
        val contactName: String,
        val contactPhone: String,
        val privacyUrl: String,
        val circles: List<Entry>,
        val tabs: List<Entry>,
        val strings: Map<String, String>,
        val announce: String,
        val defaults: JSONObject?,
        val reciters: List<Entry>,
        val tafsir: List<Entry>,
        val papers: List<Entry>,
        val hadith: List<Entry>,
        val stations: List<Station>,
        val podcasts: List<Podcast>,
        val adhkarVersion: Int,
        val announcementsVersion: Int,
        val surahs: List<Entry>
    )

    /** إعلان ظاهر فوق الرئيسية. */
    data class Announce(val title: String, val body: String, val level: String, val startsAt: Long, val endsAt: Long)

    /** سلسلة بودكاست زي ما بتيجي من اللوحة: اسم + رابط RSS. */
    data class Podcast(
        val id: String,
        val name: String,
        val badge: String,
        val feed: String,
        val filter: String,
        val series: Boolean = false,
        val seriesOrder: String = "",
        val on: Boolean = true
    )

    /** محطة إذاعة زي ما بتيجي من اللوحة. */
    data class Station(
        val id: String,
        val name: String,
        val group: String,
        val badge: String,
        val urls: List<String>,
        val on: Boolean = true
    )

    /** ترتيب دواير الرئيسية: الصف الأول ٤ والصف التاني ٤. */
    val CIRCLE_ORDER = listOf("prayer", "quran", "hadith", "tasbeeh", "tasmee", "qibla", "podcast", "library")

    val DEFAULT_CIRCLES = listOf(
        Entry("prayer", "الصلاة", true),
        Entry("quran", "القرآن", true),
        Entry("hadith", "الحديث", true),
        Entry("tasbeeh", "المسبحة", true),
        Entry("tasmee", "التسميع", true),
        Entry("qibla", "القبلة", true),
        Entry("podcast", "بودكاست", true),
        Entry("library", "المكتبة", true)
    )

    val DEFAULT_TABS = listOf(
        Entry("home", "الرئيسية", true),
        Entry("prayer", "الصلاة", true),
        Entry("quran", "القرآن", true),
        Entry("adhkar", "الأذكار", true),
        Entry("radio", "الإذاعة", true)
    )

    /** القراء الافتراضيون — نفس القائمة الحالية بالحرف. */
    val DEFAULT_RECITERS: List<Entry> = com.almuslim.app.quran.quranReciters.map { Entry(it.id, it.name, true) }

    /** نسخ التفسير الافتراضية. */
    val DEFAULT_TAFSIR: List<Entry> = Tafsir.editions.map { Entry(it.slug, it.name, true) }

    /** خلفيات صفحة المصحف. */
    val DEFAULT_PAPERS: List<Entry> = MushafPaper.options.map { Entry(it.id, it.label, true) }

    val DEFAULTS = Snapshot(
        version = 0,
        appName = DEFAULT_NAME,
        contactName = DEFAULT_CONTACT_NAME,
        contactPhone = DEFAULT_CONTACT_PHONE,
        privacyUrl = DEFAULT_PRIVACY,
        circles = DEFAULT_CIRCLES,
        tabs = DEFAULT_TABS,
        strings = emptyMap(),
        announce = "",
        defaults = null,
        reciters = DEFAULT_RECITERS,
        tafsir = DEFAULT_TAFSIR,
        papers = DEFAULT_PAPERS,
        hadith = emptyList(),
        stations = emptyList(),
        podcasts = emptyList(),
        adhkarVersion = 0,
        announcementsVersion = 0,
        surahs = emptyList()
    )

    @Volatile
    private var memo: Snapshot? = null

    @Volatile
    private var overrides: Map<String, String> = emptyMap()

    /** قراءة النسخة المحفوظة فورًا (من غير نت). */
    fun load(context: Context) {
        val raw = context.getSharedPreferences(PREFS, 0).getString(CACHE, null) ?: return
        val parsed = runCatching { parse(raw) }.getOrNull() ?: return
        memo = parsed
        overrides = parsed.strings
        restoreAdhkar(context)
        restoreAnnouncements(context)
        runCatching { applyDefaults(context) }
    }

    fun snapshot(context: Context?): Snapshot {
        memo?.let { return it }
        if (context != null) load(context)
        return memo ?: DEFAULTS
    }

    fun appName(context: Context?): String = snapshot(context).appName.ifBlank { DEFAULT_NAME }

    fun contactName(context: Context?): String = snapshot(context).contactName.ifBlank { DEFAULT_CONTACT_NAME }

    fun contactPhone(context: Context?): String = snapshot(context).contactPhone.ifBlank { DEFAULT_CONTACT_PHONE }

    fun privacyUrl(context: Context?): String = snapshot(context).privacyUrl.ifBlank { DEFAULT_PRIVACY }

    /** الدوائر الظاهرة بترتيبها، ولو كلهن مخفيين نرجع للافتراضي عشان الرئيسية ما تفضاش. */
    fun circles(context: Context?): List<Entry> {
        // الأذكار خرجت من الدواير (فضلت في الشريط تحت)، ومكانها بقى البودكاست.
        val mapped = snapshot(context).circles.filter { it.on }.ifEmpty { DEFAULT_CIRCLES }
            .map { if (it.key == "adhkar") it.copy(key = "podcast", label = "بودكاست") else it }
        // الترتيب ثابت مهما كان الترتيب المحفوظ من اللوحة.
        return mapped.sortedBy { e -> CIRCLE_ORDER.indexOf(e.key).let { if (it < 0) CIRCLE_ORDER.size else it } }
    }

    /** تبويبات الشريط السفلي الظاهرة بترتيبها. */
    fun tabs(context: Context?): List<Entry> =
        snapshot(context).tabs.filter { it.on }.ifEmpty { DEFAULT_TABS }

    fun reciters(context: Context?): List<Entry> =
        snapshot(context).reciters.filter { it.on }.ifEmpty { DEFAULT_RECITERS }

    fun tafsirEditions(context: Context?): List<Entry> =
        snapshot(context).tafsir.filter { it.on }.ifEmpty { DEFAULT_TAFSIR }

    fun papers(context: Context?): List<Entry> =
        snapshot(context).papers.filter { it.on }.ifEmpty { DEFAULT_PAPERS }

    /** مجموعات الحديث بترتيبها وظهورها من اللوحة (فاضية = الترتيب الأصلي). */
    fun hadith(context: Context?): List<Entry> = snapshot(context).hadith

    /** سور التسميع بترتيبها وظهورها (فاضية = الـ١١٤ كلها بالترتيب الأصلي). */
    fun surahs(context: Context?): List<Entry> = snapshot(context).surahs

    /** محطات الإذاعة من اللوحة (فاضية = المحطات المضمّنة). */
    fun stations(context: Context?): List<Station> = snapshot(context).stations

    fun podcasts(context: Context?): List<Podcast> = snapshot(context).podcasts

    fun announce(context: Context?): String = snapshot(context).announce

    /** نص الواجهة المعدّل من اللوحة، أو null لو مفيش تعديل. */
    fun text(ar: String): String? = overrides[ar]

    /** بينزّل أحدث نسخة في الخلفية ويطبّقها لو رقمها أكبر من المحفوظ. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        Thread {
            val raw = runCatching { download() }.getOrNull() ?: return@Thread
            val fresh = runCatching { parse(raw) }.getOrNull() ?: return@Thread
            val prefs = app.getSharedPreferences(PREFS, 0)
            if (fresh.version <= prefs.getInt(VERSION, 0)) return@Thread
            prefs.edit().putString(CACHE, raw).putInt(VERSION, fresh.version).apply()
            memo = fresh
            overrides = fresh.strings
            runCatching { applyDefaults(app) }
            if (fresh.announcementsVersion > prefs.getInt(ANN_VERSION, 0)) {
                runCatching { downloadKey("app_announcements") }.getOrNull()?.let { raw ->
                    if (raw.isNotBlank()) {
                        app.getSharedPreferences(PREFS, 0).edit()
                            .putString(ANN_CACHE, raw)
                            .putInt(ANN_VERSION, fresh.announcementsVersion)
                            .apply()
                    }
                }
            }
            if (fresh.adhkarVersion > prefs.getInt(ADHKAR_VERSION, 0)) {
                runCatching { downloadAdhkar() }.getOrNull()?.let { raw ->
                    if (storeAdhkar(app, raw, fresh.adhkarVersion)) Adhkar.setRemote(parseAdhkar(raw))
                }
            }
        }.apply { isDaemon = true }.start()
    }

    private fun download(): String {
        val conn = URL("$BASE?select=value&key=eq.app_config").openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("apikey", KEY)
            conn.setRequestProperty("Cache-Control", "no-cache")
            if (conn.responseCode != 200) throw IllegalStateException("HTTP " + conn.responseCode)
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val rows = org.json.JSONArray(body)
            val row = if (rows.length() > 0) rows.optJSONObject(0) else null
            row?.optString("value").orEmpty()
        } finally {
            conn.disconnect()
        }
    }

    private fun entries(root: JSONObject, name: String, defs: List<Entry>): List<Entry> {
        val arr = root.optJSONArray(name) ?: return defs
        val out = ArrayList<Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("key").trim()
            if (key.isEmpty()) continue
            val def = defs.firstOrNull { it.key == key }
            val label = o.optString("label").trim().ifBlank { def?.label ?: key }
            out.add(Entry(key, label, o.optBoolean("on", true)))
        }
        return out.ifEmpty { defs }
    }

    /** مجموعات الحديث: مفيش قايمة افتراضية هنا لأن الأسماء في ملفات التطبيق. */
    private fun hadithEntries(root: JSONObject): List<Entry> {
        val arr = root.optJSONArray("hadith") ?: return emptyList()
        val out = ArrayList<Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("key").trim()
            if (key.isEmpty()) continue
            out.add(Entry(key, o.optString("label").trim(), o.optBoolean("on", true)))
        }
        return out
    }

    private fun surahEntries(root: JSONObject): List<Entry> {
        val arr = root.optJSONArray("surahs") ?: return emptyList()
        val out = ArrayList<Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("key").trim()
            if (key.isEmpty()) continue
            out.add(Entry(key, o.optString("label").trim(), o.optBoolean("on", true)))
        }
        return out
    }

    private fun podcastEntries(root: JSONObject): List<Podcast> {
        val arr = root.optJSONArray("podcasts") ?: return emptyList()
        val out = ArrayList<Podcast>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val feed = o.optString("feed").trim()
            if (feed.isEmpty()) continue
            val name = o.optString("name").trim().ifBlank { feed }
            out.add(
                Podcast(
                    id = o.optString("id").trim().ifBlank { "p" + i },
                    name = name,
                    badge = o.optString("badge").trim().ifBlank { name.take(1) },
                    feed = feed,
                    filter = o.optString("filter").trim(),
                    series = o.optBoolean("series", false),
                    seriesOrder = o.optString("seriesOrder").trim(),
                    on = o.optBoolean("on", true)
                )
            )
        }
        return out
    }

    private fun stationEntries(root: JSONObject): List<Station> {
        val arr = root.optJSONArray("stations") ?: return emptyList()
        val out = ArrayList<Station>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim()
            if (id.isEmpty()) continue
            val urls = ArrayList<String>()
            val u = o.optJSONArray("urls")
            if (u != null) for (j in 0 until u.length()) u.optString(j).trim().takeIf { it.isNotEmpty() }?.let { urls.add(it) }
            if (urls.isEmpty()) continue
            out.add(
                Station(
                    id = id,
                    name = o.optString("name").trim().ifBlank { id },
                    group = o.optString("group").trim().ifBlank { "idhaat" },
                    badge = o.optString("badge").trim().ifBlank { "ق" },
                    urls = urls,
                    on = o.optBoolean("on", true)
                )
            )
        }
        return out
    }

    fun parse(raw: String): Snapshot {
        val root = JSONObject(raw)
        val app = root.optJSONObject("app") ?: JSONObject()
        val strings = LinkedHashMap<String, String>()
        root.optJSONObject("strings")?.let { o ->
            for (key in o.keys()) {
                val v = o.optString(key).trim()
                if (v.isNotEmpty() && v != key) strings[key] = v
            }
        }
        return Snapshot(
            version = root.optInt("version", 0),
            appName = app.optString("name").trim().ifBlank { DEFAULT_NAME },
            contactName = app.optString("contactName").trim().ifBlank { DEFAULT_CONTACT_NAME },
            contactPhone = app.optString("contactPhone").trim().ifBlank { DEFAULT_CONTACT_PHONE },
            privacyUrl = app.optString("privacyUrl").trim().ifBlank { DEFAULT_PRIVACY },
            circles = entries(root, "circles", DEFAULT_CIRCLES),
            tabs = entries(root, "tabs", DEFAULT_TABS),
            strings = strings,
            announce = root.optString("announce").trim(),
            defaults = root.optJSONObject("defaults"),
            reciters = entries(root, "reciters", DEFAULT_RECITERS),
            tafsir = entries(root, "tafsir", DEFAULT_TAFSIR),
            papers = entries(root, "papers", DEFAULT_PAPERS),
            hadith = hadithEntries(root),
            stations = stationEntries(root),
            podcasts = podcastEntries(root),
            adhkarVersion = root.optInt("adhkarVersion", 0),
            announcementsVersion = root.optInt("announcementsVersion", 0),
            surahs = surahEntries(root)
        )
    }

    private fun restoreAdhkar(context: Context) {
        val raw = context.getSharedPreferences(PREFS, 0).getString(ADHKAR_CACHE, null) ?: return
        runCatching { parseAdhkar(raw) }.getOrNull()?.let { Adhkar.setRemote(it) }
    }

    private fun storeAdhkar(context: Context, raw: String, version: Int): Boolean {
        if (raw.isBlank()) return false
        context.getSharedPreferences(PREFS, 0).edit()
            .putString(ADHKAR_CACHE, raw)
            .putInt(ADHKAR_VERSION, version)
            .apply()
        return true
    }

    private fun downloadAdhkar(): String = downloadKey("app_adhkar")

    private fun downloadKey(name: String): String {
        val conn = URL("$BASE?select=value&key=eq." + name).openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("apikey", KEY)
            conn.setRequestProperty("Cache-Control", "no-cache")
            if (conn.responseCode != 200) throw IllegalStateException("HTTP " + conn.responseCode)
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val rows = org.json.JSONArray(body)
            (if (rows.length() > 0) rows.optJSONObject(0) else null)?.optString("value").orEmpty()
        } finally {
            conn.disconnect()
        }
    }

    private fun restoreAnnouncements(context: Context) {
        val raw = context.getSharedPreferences(PREFS, 0).getString(ANN_CACHE, null) ?: return
        runCatching { parseAnnouncements(raw) }.getOrNull()?.let { memoAnn = it }
    }

    @Volatile
    private var memoAnn: List<Announce>? = null

    /** الإعلانات الظاهرة دلوقتي (بتحترم وقت البداية والنهاية)، بحد أقصى ٥. */
    fun announcements(context: Context?): List<Announce> {
        if (memoAnn == null && context != null) restoreAnnouncements(context)
        val now = System.currentTimeMillis()
        return (memoAnn ?: emptyList())
            .filter { (it.startsAt <= 0 || it.startsAt <= now) && (it.endsAt <= 0 || it.endsAt > now) }
            .take(5)
    }

    fun parseAnnouncements(raw: String): List<Announce> {
        val arr = org.json.JSONArray(raw)
        val out = ArrayList<Announce>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val body = o.optString("body").trim()
            if (body.isEmpty()) continue
            out.add(
                Announce(
                    title = o.optString("title").trim(),
                    body = body,
                    level = o.optString("level").trim().ifBlank { "info" },
                    startsAt = parseTime(o.optString("starts_at")),
                    endsAt = parseTime(o.optString("ends_at"))
                )
            )
        }
        return out
    }

    private fun parseTime(text: String): Long {
        if (text.isBlank()) return 0L
        return runCatching { java.time.Instant.parse(text).toEpochMilli() }
            .getOrElse { runCatching { java.time.OffsetDateTime.parse(text).toInstant().toEpochMilli() }.getOrDefault(0L) }
    }

    /** للاختبارات: إعلانات مباشرة. */
    fun useAnnouncementsForTest(raw: String) {
        memoAnn = parseAnnouncements(raw)
    }

    /** قراءة الأذكار المنشورة: أقسام فيها نصوص وأعداد ومصادر. */
    fun parseAdhkar(raw: String): List<Adhkar.Category> {
        val arr = org.json.JSONArray(raw)
        val out = ArrayList<Adhkar.Category>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val id = c.optString("id").trim()
            val title = c.optString("title").trim()
            if (id.isEmpty() || title.isEmpty()) continue
            val items = ArrayList<Adhkar.Item>()
            val ia = c.optJSONArray("items") ?: continue
            for (j in 0 until ia.length()) {
                val o = ia.optJSONObject(j) ?: continue
                val text = o.optString("text").trim()
                if (text.isEmpty()) continue
                items.add(Adhkar.Item(text, o.optInt("count", 1).coerceAtLeast(1), o.optString("ref")))
            }
            if (items.isEmpty()) continue
            out.add(Adhkar.Category(id, title, c.optString("hint"), items))
        }
        return out
    }

    /** للاختبارات: تطبيق أذكار منشورة مباشرة. */
    fun useAdhkarForTest(raw: String) {
        Adhkar.setRemote(parseAdhkar(raw))
    }

    /**
     * بيطبّق الافتراضيات الجديدة من اللوحة على الإعدادات المحلية، وبيسيب أي قيمة
     * المستخدم غيّرها بنفسه زي ما هي. الطريقة: بنسجّل آخر قيمة افتراضية طبّقناها
     * لكل مفتاح في cfgdef_<key>؛ لو القيمة الحالية مختلفة عنها يبقى المستخدم عدّلها.
     */
    fun applyDefaults(context: Context) {
        val snap = snapshot(context)
        val prefs = context.getSharedPreferences(PREFS, 0)
        if (prefs.getInt(APPLIED, -1) == snap.version) return
        val doc = snap.defaults
        if (doc == null) {
            prefs.edit().putInt(APPLIED, snap.version).apply()
            return
        }
        val ed = prefs.edit()
        for (key in doc.keys()) {
            val marker = "cfgdef_$key"
            val current = prefs.all[key]
            val last = prefs.all[marker]
            val untouched = current == null || (last != null && current == last)
            if (!untouched) continue
            when (val v = doc.get(key)) {
                is Boolean -> { ed.putBoolean(key, v); ed.putBoolean(marker, v) }
                is Int -> { ed.putInt(key, v); ed.putInt(marker, v) }
                is Double -> { ed.putInt(key, v.toInt()); ed.putInt(marker, v.toInt()) }
                is org.json.JSONArray -> {
                    val set = (0 until v.length()).mapNotNull { v.optString(it, null) }.toSet()
                    ed.putStringSet(key, set)
                    ed.putStringSet(marker, set)
                }
                is String -> { ed.putString(key, v); ed.putString(marker, v) }
            }
        }
        ed.putInt(APPLIED, snap.version).apply()
    }

    /** للاختبارات والرسم: تطبيق مستند مباشرة من غير نت. */
    fun useForTest(raw: String) {
        val parsed = parse(raw)
        memo = parsed
        overrides = parsed.strings
    }

    fun resetForTest() {
        memo = null
        overrides = emptyMap()
    }
}
