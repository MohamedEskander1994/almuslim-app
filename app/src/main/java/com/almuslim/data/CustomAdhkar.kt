package com.almuslim.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** أذكارى: أذكار يضيفها المستخدم بنص وعدد، تتحفظ على الجهاز. */
object CustomAdhkar {
    data class Entry(val id: Long, val text: String, val count: Int)

    private fun prefs(context: Context) = context.getSharedPreferences("almuslim", Context.MODE_PRIVATE)

    fun load(context: Context): List<Entry> {
        val raw = prefs(context).getString("custom_adhkar", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Entry(o.getLong("id"), o.getString("text"), o.getInt("count").coerceAtLeast(1))
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, items: List<Entry>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("text", it.text).put("count", it.count)) }
        prefs(context).edit().putString("custom_adhkar", arr.toString()).apply()
    }

    fun category(items: List<Entry>) = Adhkar.Category(
        id = "mine",
        title = com.almuslim.app.data.Strings.t("أذكاري"),
        hint = com.almuslim.app.data.Strings.t("أذكار أضفتها بنفسك"),
        items = items.map { Adhkar.Item(it.text, it.count, "") }
    )
}
