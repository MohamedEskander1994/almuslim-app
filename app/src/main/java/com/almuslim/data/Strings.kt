package com.almuslim.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import org.json.JSONObject

/**
 * ترجمة واجهة التطبيق. المفتاح هو النص العربي نفسه، فالترجمة بتحصل وقت الرسم
 * من غير ما يتغيّر أي نص في العربي. المحتوى الشرعي وأسماء الأعلام ما بيدخلوش هنا.
 */
object Strings {

    enum class Lang(val code: String, val label: String) {
        AR("ar", "العربية"),
        EN("en", "English"),
        FR("fr", "Français"),
        TR("tr", "Türkçe")
    }

    var lang by mutableStateOf(Lang.AR)
        private set

    private var map: Map<String, Map<String, String>> = emptyMap()

    fun load(context: Context) {
        if (map.isNotEmpty()) return
        map = runCatching {
            val text = context.assets.open("strings_ui.json").bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val out = HashMap<String, Map<String, String>>(root.length())
            for (ar in root.keys()) {
                val o = root.getJSONObject(ar)
                out[ar] = mapOf(
                    "en" to o.optString("en"),
                    "fr" to o.optString("fr"),
                    "tr" to o.optString("tr")
                )
            }
            out
        }.getOrElse { emptyMap() }
    }

    fun set(context: Context, lang: Lang) {
        load(context)
        this.lang = lang
        Settings(context).lang = lang.code
    }

    /** التطبيق عربى بس — أى اختيار لغة قديم محفوظ بيتجاهَل. */
    fun restore(context: Context) {
        load(context)
        lang = Lang.AR
    }

    /** ترجمة نص واجهة. لو مفيش ترجمة أو اللغة عربي بيرجّع العربي زي ما هو. */
    fun t(ar: String): String {
        if (lang == Lang.AR) return AppConfig.text(ar) ?: ar
        val v = map[ar]?.get(lang.code)
        if (v.isNullOrBlank()) return AppConfig.text(ar) ?: ar
        return digits(v)
    }

    /** أرقام لاتينية في غير العربي، وعربي-هندي في العربي. */
    fun digits(s: String): String {
        if (lang == Lang.AR) return s
        val sb = StringBuilder(s.length)
        for (ch in s) {
            sb.append(
                when (ch) {
                    in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                    in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    /** «منذ ١٩ دقيقة» / «19 minutes ago» / «il y a 19 minutes» / «19 dakika önce» */
    fun since(text: String): String = when (lang) {
        Lang.AR -> "منذ $text"
        Lang.EN -> "$text ago"
        Lang.FR -> "il y a $text"
        Lang.TR -> "$text önce"
    }

    /** «تبقى ٣ ساعات» / «3 hours left» */
    fun remaining(text: String): String = when (lang) {
        Lang.AR -> "تبقى $text"
        Lang.EN -> "$text left"
        Lang.FR -> "$text restantes"
        Lang.TR -> "$text kaldı"
    }

    fun tomorrow(): String = when (lang) {
        Lang.AR -> "بكرة · "
        Lang.EN -> "Tomorrow · "
        Lang.FR -> "Demain · "
        Lang.TR -> "Yarın · "
    }

    /** صيغة المدة: «٣ ساعات و٥٩ دقيقة» عربي، و«3h 59m» لغيره. */
    fun duration(minutes: Long): String {
        val total = minutes.coerceAtLeast(0)
        val h = total / 60
        val m = total % 60
        if (lang == Lang.AR) return ""
        val hUnit = if (lang == Lang.FR) "h" else if (lang == Lang.TR) "sa" else "h"
        val mUnit = if (lang == Lang.FR) "min" else if (lang == Lang.TR) "dk" else "m"
        return when {
            h > 0 && m > 0 -> "$h$hUnit $m$mUnit"
            h > 0 -> "$h$hUnit"
            else -> "$m$mUnit"
        }
    }

    val rtl: Boolean get() = lang == Lang.AR
    val layoutDirection: LayoutDirection
        get() = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
}
