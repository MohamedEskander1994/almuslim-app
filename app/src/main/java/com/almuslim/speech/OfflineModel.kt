package com.almuslim.app.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * نموذج التعرّف الأوفلاين: whisper base q5_1 (ggml) من مشروع whisper.cpp.
 * تحميل اختيارى من شاشة التسميع، مرة واحدة، وبعدها التسميع بيشتغل من غير إنترنت.
 */
object OfflineModel {

    const val SOURCE_URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base-q5_1.bin"
    const val ZIP_BYTES = 59_707_625L
    const val SHA256 = "422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898"
    const val FILE_NAME = "ggml-base-q5_1.bin"

    sealed class State {
        object Absent : State()
        data class Downloading(val done: Long, val total: Long) : State() {
            val percent: Int get() = if (total <= 0L) 0 else ((done * 100) / total).toInt().coerceIn(0, 100)
        }
        object Unpacking : State()
        object Ready : State()
        data class Failed(val message: String) : State()
    }

    var state: State by mutableStateOf(State.Absent)
        private set

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var running = false

    fun baseDir(context: Context): File = File(context.filesDir, "whisper")
    fun modelFile(context: Context): File = File(baseDir(context), FILE_NAME)
    fun partFile(context: Context): File = File(baseDir(context), FILE_NAME + ".part")

    fun isReady(context: Context): Boolean {
        val f = modelFile(context)
        return f.exists() && f.length() == ZIP_BYTES
    }

    fun refresh(context: Context) {
        if (running) return
        state = if (isReady(context)) State.Ready else State.Absent
    }

    private fun post(s: State) {
        main.post { state = s }
    }

    fun download(context: Context) {
        if (running) return
        val app = context.applicationContext
        if (isReady(app)) {
            state = State.Ready
            return
        }
        running = true
        io.execute {
            try {
                val base = baseDir(app)
                base.mkdirs()
                val target = modelFile(app)
                val part = partFile(app)
                if (base.usableSpace in 1 until (ZIP_BYTES + 20L * 1024 * 1024)) {
                    throw NotEnoughSpace()
                }
                var have = if (part.exists()) part.length() else 0L
                if (have > ZIP_BYTES) {
                    part.delete()
                    have = 0L
                }
                post(State.Downloading(have, ZIP_BYTES))
                val conn = (URL(SOURCE_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    if (have > 0) setRequestProperty("Range", "bytes=$have-")
                }
                conn.connect()
                val code = conn.responseCode
                if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                    throw java.io.IOException("HTTP " + code)
                }
                val append = code == HttpURLConnection.HTTP_PARTIAL && have > 0
                if (!append) have = 0L
                val total = if (conn.contentLengthLong > 0) have + conn.contentLengthLong else ZIP_BYTES
                conn.inputStream.use { input ->
                    FileOutputStream(part, append).use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = have
                        var lastPost = done
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            done += n
                            if (done - lastPost >= 1L * 1024 * 1024) {
                                lastPost = done
                                post(State.Downloading(done, total))
                            }
                        }
                        out.flush()
                        post(State.Downloading(done, total))
                    }
                }
                val actual = sha256(part)
                if (!actual.equals(SHA256, ignoreCase = true)) {
                    part.delete()
                    throw BadFile()
                }
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                post(if (isReady(app)) State.Ready else State.Failed(com.almuslim.app.data.Strings.t("الملف مش مكتمل، جرّب تحمّل تانى.")))
            } catch (e: NotEnoughSpace) {
                post(State.Failed(com.almuslim.app.data.Strings.t("المساحة مش كفاية للتحميل.")))
            } catch (e: BadFile) {
                post(State.Failed(com.almuslim.app.data.Strings.t("الملف نزل ناقص أو تالف، جرّب تانى.")))
            } catch (e: Exception) {
                post(State.Failed(com.almuslim.app.data.Strings.t("التحميل وقف. اتأكد من الإنترنت وجرّب تانى، وهيكمّل من حيث وقف.")))
            } finally {
                running = false
            }
        }
    }

    fun delete(context: Context) {
        val app = context.applicationContext
        running = false
        WhisperAsr.release()
        baseDir(app).deleteRecursively()
        state = State.Absent
    }

    private class NotEnoughSpace : Exception()
    private class BadFile : Exception()

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(256 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
