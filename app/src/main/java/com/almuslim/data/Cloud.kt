package com.almuslim.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * مزامنة إعدادات المستخدم مع سوبابيز (جدول user_settings).
 * التخزين المحلى هو الأساس، والسحابة نسخة احتياطية بتتقرأ عند الفتح وبتتكتب عند التغيير.
 */
object Cloud {

    private const val BASE = "https://syxjciwipyirpflovljv.supabase.co/rest/v1/user_settings"
    private const val KEY = "sb_publishable_4z61UsGfbA1NZMWcDaPipQ_d_6jrpi-"
    private const val PREFS = "almuslim"
    private const val DEVICE = "cloud_device_id"
    private val INTERNAL = setOf(DEVICE, "adhan_codes", "adhan_swept")

    fun deviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, 0)
        prefs.getString(DEVICE, null)?.let { return it }
        val id = UUID.randomUUID().toString()
        prefs.edit().putString(DEVICE, id).apply()
        return id
    }

    fun snapshot(context: Context): JSONObject {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val out = JSONObject()
        prefs.all.forEach { (k, v) ->
            if (k in INTERNAL) return@forEach
            when (v) {
                is Set<*> -> out.put(k, JSONArray(v.toList()))
                is Boolean, is Int, is Long, is String -> out.put(k, v)
            }
        }
        return out
    }

    fun apply(context: Context, json: JSONObject) {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val editor = prefs.edit()
        json.keys().forEach { k ->
            if (k in INTERNAL) return@forEach
            when (val v = json.get(k)) {
                is JSONArray -> {
                    val set = (0 until v.length()).mapNotNull { i -> v.optString(i, null) }.toSet()
                    editor.putStringSet(k, set)
                }
                is Boolean -> editor.putBoolean(k, v)
                is Int -> editor.putInt(k, v)
                is Long -> editor.putLong(k, v)
                is String -> editor.putString(k, v)
            }
        }
        editor.apply()
    }

    /** يرجّع true لو فيه نسخة سحابية اتطبقت. */
    fun pull(context: Context): Boolean = runCatching {
        val id = deviceId(context)
        val conn = (URL("$BASE?device_id=eq.$id&select=settings").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("apikey", KEY)
            setRequestProperty("Authorization", "Bearer $KEY")
            setRequestProperty("Accept", "application/json")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val arr = JSONArray(body)
        if (arr.length() == 0) return false
        val settings = arr.getJSONObject(0).optJSONObject("settings") ?: return false
        apply(context, settings)
        true
    }.getOrDefault(false)

    fun push(context: Context) = runCatching {
        val id = deviceId(context)
        val body = JSONObject()
            .put("device_id", id)
            .put("settings", snapshot(context))
            .put("updated_at", java.time.Instant.now().toString())
        val conn = (URL("$BASE?on_conflict=device_id").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("apikey", KEY)
            setRequestProperty("Authorization", "Bearer $KEY")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
        }
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        conn.responseCode
        conn.disconnect()
    }
}
