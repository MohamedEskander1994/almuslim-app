package com.almuslim.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * الافتراضيات اللي بتتحكم فيها لوحة التحكم (جدول app_settings في سوبابيز):
 * أذكار المسبحة وأعدادها، ورد الختمة لكل صلاة، وكتب المكتبة المخفية.
 * التطبيق بيستخدم آخر نسخة محفوظة على طول، وبيجيب الأحدث في الخلفية،
 * فلو النت قطع بيكمل باللى عنده.
 */
object Defaults {

    private const val BASE = "https://syxjciwipyirpflovljv.supabase.co/rest/v1/app_settings"
    private const val KEY = "sb_publishable_4z61UsGfbA1NZMWcDaPipQ_d_6jrpi-"
    private const val PREFS = "almuslim"
    private const val CACHE = "app_defaults_json"
    private const val VERSION = "app_defaults_version"

    data class Item(val id: String, val text: String, val label: String, val target: Int)

    data class Snapshot(
        val version: Int,
        val tasbih: List<Item>,
        val khatmaDaily: Int,
        val wirds: Map<String, Int>,
        val hiddenBooks: Set<Int>,
        val prefs: JSONObject? = null
    )

    @Volatile
    private var memo: Snapshot? = null

    fun snapshot(context: Context): Snapshot? {
        memo?.let { return it }
        val raw = context.getSharedPreferences(PREFS, 0).getString(CACHE, null) ?: return null
        return runCatching { parse(raw) }.getOrNull()?.also { memo = it }
    }

    fun tasbih(context: Context): List<Item> = snapshot(context)?.tasbih.orEmpty()

    fun hiddenBooks(context: Context): Set<Int> = snapshot(context)?.hiddenBooks.orEmpty()

    /** بينزّل أحدث نسخة في الخلفية ويطبّقها لو رقمها أكبر من المحفوظ. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        Thread {
            val rows = runCatching { download() }.getOrNull() ?: return@Thread
            val fresh = runCatching { parse(rows) }.getOrNull() ?: return@Thread
            val prefs = app.getSharedPreferences(PREFS, 0)
            if (fresh.version <= prefs.getInt(VERSION, 0)) return@Thread
            prefs.edit().putString(CACHE, rows).putInt(VERSION, fresh.version).apply()
            memo = fresh
            apply(app, fresh)
        }.apply { isDaemon = true }.start()
    }

    /** قراءة app_settings (مفتوحة للقراءة) وترجيعها كـ JSON بالمفاتيح. */
    private fun download(): String {
        val conn = URL("$BASE?select=key,value").openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("apikey", KEY)
            conn.setRequestProperty("Cache-Control", "no-cache")
            if (conn.responseCode != 200) throw IllegalStateException("HTTP " + conn.responseCode)
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val rows = JSONArray(body)
            val out = JSONObject()
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val k = row.optString("key")
                if (k.startsWith("app_")) out.put(k, row.optString("value"))
            }
            out.toString()
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(rows: String): Snapshot {
        val root = JSONObject(rows)
        val tasbih = ArrayList<Item>()
        root.optString("app_tasbih_items").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONArray(raw) }.getOrNull()?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val text = o.optString("text").trim()
                    if (text.isEmpty()) continue
                    val id = o.optString("id").ifBlank { "app-" + (i + 1) }
                    tasbih.add(Item(id, text, o.optString("label"), o.optInt("target", 1).coerceAtLeast(1)))
                }
            }
        }
        val wirds = LinkedHashMap<String, Int>()
        var daily = 0
        root.optString("app_khatma_defaults").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()?.let { o ->
                daily = o.optInt("daily", 0).coerceIn(0, 100)
                for ((key, _) in Khatma.PRAYERS) {
                    val n = o.optInt(key, 0)
                    if (n > 0) wirds[key] = n.coerceAtMost(100)
                }
            }
        }
        val hidden = HashSet<Int>()
        root.optString("app_library_hidden").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONArray(raw) }.getOrNull()?.let { arr ->
                for (i in 0 until arr.length()) hidden.add(arr.optInt(i))
            }
        }
        val prefsJson = root.optString("app_prefs").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        }
        return Snapshot(
            version = root.optString("app_defaults_version").toIntOrNull() ?: 1,
            tasbih = tasbih,
            khatmaDaily = daily,
            wirds = wirds,
            hiddenBooks = hidden,
            prefs = prefsJson
        )
    }

    /** بيطبّق الافتراضيات من غير ما يمسح حاجة المستخدم عملها بنفسه. */
    fun apply(context: Context, snap: Snapshot) {
        val settings = Settings(context)
        val tasbeeh = context.getSharedPreferences("tasbeeh", 0)
        val editor = tasbeeh.edit()
        snap.tasbih.forEach { editor.putInt("target_" + it.id, it.target) }
        editor.apply()
        if (snap.wirds.isNotEmpty() && !settings.khatmaWirdCustom) {
            for ((key, pages) in snap.wirds) settings.setKhatmaWirdDefault(key, pages)
        }
        if (snap.khatmaDaily > 0 && settings.khatmaDaily <= 0 && !settings.khatmaPlanCustom) {
            settings.khatmaDaily = snap.khatmaDaily
        }
        // افتراضيات المواقيت والتنبيهات والأذكار من اللوحة — بس للمفاتيح اللى المستخدم ما ظبطهاش
        snap.prefs?.let {
            runCatching {
                settings.applyPanelDefaults(it)
                // الافتراضيات ممكن تغيّر مكان أو مواقيت أو تنبيهات — نعيد الجدولة
                com.almuslim.app.prayer.PrayerCalc.ZONE = settings.zone
                com.almuslim.app.notify.AdhanScheduler.rescheduleAsync(context, settings)
                com.almuslim.app.notify.SalawatReminder.reschedule(context, settings)
                com.almuslim.app.notify.AdhkarReminder.rescheduleAll(context, settings)
            }
        }
    }
}
