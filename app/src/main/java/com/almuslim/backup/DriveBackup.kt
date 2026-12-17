package com.almuslim.backup

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import com.almuslim.app.data.Cloud
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL

/**
 * نسخة احتياطية على Google Drive فى مساحة التطبيق المخفية (appDataFolder).
 * المستخدم بيسجل دخول جوجل مرة واحدة، وبعدها الرفع/الاسترجاع من غير ما يشوف ملفات درايف.
 */
object DriveBackup {

    /** متقفول لحد ما إعداد Google Cloud يخلص — هيتفتح فى 2.0.5. */
    const val ENABLED = true

    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val FILE_NAME = "almuslim-backup.json"
    const val RC_SIGN_IN = 4242

    fun client(context: Context): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(SCOPE))
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    fun signInIntent(context: Context): Intent = client(context).signInIntent

    fun account(context: Context): GoogleSignInAccount? = runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull()

    fun token(context: Context, account: Account): String? = runCatching {
        GoogleAuthUtil.getToken(context, account, "oauth2:$SCOPE")
    }.getOrNull()

    fun tokenFor(context: Context): String? {
        val acc = account(context) ?: return null
        val a = Account(acc.email ?: return null, "com.google")
        return token(context, a)
    }

    fun signOut(context: Context) {
        runCatching { client(context).signOut() }
    }

    /** يرفع نسخة الإعدادات الحالية. يرجّع null لو نجح، أو رسالة خطأ. */
    fun upload(context: Context): String? = uploadWith(context, tokenFor(context))

    fun uploadWith(context: Context, token: String?): String? {
        if (token.isNullOrBlank()) return com.almuslim.app.data.Strings.t("محتاج تسجيل دخول بجوجل الأول.")
        val payload = JSONObject().put("version", 1).put("settings", Cloud.snapshot(context)).toString()
        return runCatching {
            val existing = findFileId(token)
            if (existing == null) createFile(token, payload) else updateFile(token, existing, payload)
            null
        }.getOrElse { "الرفع فشل: " + (it.message ?: com.almuslim.app.data.Strings.t("خطأ شبكة")) }
    }

    /** يرجّع عدد المفاتيح اللى اترجعت، أو null لو مفيش نسخة. */
    fun restore(context: Context): Int? = restoreWith(context, tokenFor(context))

    fun restoreWith(context: Context, token: String?): Int? {
        if (token.isNullOrBlank()) return null
        val id = runCatching { findFileId(token) }.getOrNull() ?: return null
        val body = runCatching { download(token, id) }.getOrNull() ?: return null
        val settings = runCatching { JSONObject(body).optJSONObject("settings") }.getOrNull() ?: return null
        Cloud.apply(context, settings)
        return settings.length()
    }

    private fun findFileId(token: String): String? {
        val url = URL("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&fields=files(id,name)&q=" +
            java.net.URLEncoder.encode("name='$FILE_NAME'", "UTF-8"))
        val conn = (url.openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer $token")
            connectTimeout = 10000
            readTimeout = 10000
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val files = JSONObject(text).optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        return files.getJSONObject(0).optString("id", null)
    }

    private fun createFile(token: String, payload: String) {
        val boundary = "almuslim" + System.currentTimeMillis()
        val meta = JSONObject().put("name", FILE_NAME).put("parents", org.json.JSONArray().put("appDataFolder"))
        val body = buildString {
            append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
            append(meta.toString()).append("\r\n")
            append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
            append(payload).append("\r\n")
            append("--$boundary--")
        }
        val conn = (URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        }
        conn.outputStream.use { it.write(body.toByteArray()) }
        if (conn.responseCode !in 200..299) throw FileNotFoundException("HTTP " + conn.responseCode)
        conn.disconnect()
    }

    private fun updateFile(token: String, id: String, payload: String) {
        val conn = (URL("https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media").openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        conn.outputStream.use { it.write(payload.toByteArray()) }
        if (conn.responseCode !in 200..299) throw FileNotFoundException("HTTP " + conn.responseCode)
        conn.disconnect()
    }

    private fun download(token: String, id: String): String {
        val conn = (URL("https://www.googleapis.com/drive/v3/files/$id?alt=media").openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer $token")
            connectTimeout = 10000
            readTimeout = 10000
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        return text
    }
}
