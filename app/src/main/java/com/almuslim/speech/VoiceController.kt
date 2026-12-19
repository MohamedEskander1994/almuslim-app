package com.almuslim.app.speech

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.sqrt
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

interface VoiceCallback {
    fun onText(text: String, isFinal: Boolean)
    fun onError(message: String)
}

/**
 * يوجّه التسميع الصوتى: نموذج whisper المحلى لو المستخدم حمّله،
 * وإلا التعرّف العادى فى أندرويد. النص بيتراكم من كل الجُمل.
 */
class VoiceController(private val context: Context) {

    private val main = Handler(Looper.getMainLooper())
    private var system: SpeechRecognizer? = null
    private var systemRunning = false
    private var running = false
    private var worker: Thread? = null
    private var record: AudioRecord? = null
    private var accumulated = StringBuilder()
    private var callback: VoiceCallback? = null

    val offline: Boolean get() = OfflineModel.isReady(context)

    /** [keepText] = true عشان إعادة التشغيل بعد سكتة ما تمسحش اللى اتسمع قبلها. */
    fun start(cb: VoiceCallback, keepText: Boolean = false) {
        callback = cb
        running = true
        if (!keepText) accumulated = StringBuilder()
        if (OfflineModel.isReady(context)) startWhisper() else startSystem()
    }

    fun stop() {
        running = false
        systemRunning = false
        main.removeCallbacksAndMessages(null)
        system?.let {
            runCatching { it.stopListening() }
            runCatching { it.cancel() }
            runCatching { it.destroy() }
        }
        system = null
        runCatching { record?.stop() }
        runCatching { record?.release() }
        record = null
        worker = null
    }

    private fun startSystem() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            callback?.onError(com.almuslim.app.data.Strings.t("التعرّف على الكلام مش متاح على الجهاز ده. حمّل نموذج الأوفلاين."))
            return
        }
        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (sr == null) {
            callback?.onError(com.almuslim.app.data.Strings.t("التعرّف على الكلام مش متاح. حمّل نموذج الأوفلاين."))
            return
        }
        system = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                if (!systemRunning) return
                systemRunning = false
                callback?.onError(systemErrorText(error))
            }

            override fun onResults(results: Bundle?) {
                val text = firstResult(results)
                if (text.isNotBlank()) {
                    accumulated.append(' ').append(text)
                    callback?.onText(accumulated.toString().trim(), true)
                }
                if (systemRunning) main.postDelayed({ if (systemRunning) listen() }, 300L)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = firstResult(partialResults)
                if (text.isNotBlank()) callback?.onText((accumulated.toString() + " " + text).trim(), false)
            }
        })
        systemRunning = true
        listen()
    }

    private fun firstResult(b: Bundle?): String =
        b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

    private fun listen() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        runCatching { system?.startListening(i) }.onFailure {
            systemRunning = false
            callback?.onError(com.almuslim.app.data.Strings.t("التعرّف اتوقف، جرّب تانى."))
        }
    }

    private fun systemErrorText(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            com.almuslim.app.data.Strings.t("إذن الميكروفون مرفوض. اسمح للميكروفون من إعدادات التطبيق.")
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
            com.almuslim.app.data.Strings.t("التعرّف العادى محتاج إنترنت. اتأكد من الاتصال، أو حمّل نموذج الأوفلاين من فوق.")
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            com.almuslim.app.data.Strings.t("مسمعتش كلام واضح، دوس تانى واتكلم قريب من الميكروفون.")
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            com.almuslim.app.data.Strings.t("خدمة التعرّف مشغولة، استنى لحظة وجرّب تانى.")
        SpeechRecognizer.ERROR_AUDIO ->
            com.almuslim.app.data.Strings.t("فيه مشكلة فى الميكروفون.")
        SpeechRecognizer.ERROR_CLIENT ->
            com.almuslim.app.data.Strings.t("التعرّف اتوقف، جرّب تانى.")
        13 -> com.almuslim.app.data.Strings.t("اللغة العربية مش متاحة فى محرك التعرّف على الجهاز. حمّل نموذج الأوفلاين.")
        14 -> com.almuslim.app.data.Strings.t("حزمة اللغة العربية مش متاحة. حمّل نموذج الأوفلاين.")
        else -> com.almuslim.app.data.Strings.t("مشكلة فى التعرّف على الكلام، جرّب تانى.")
    }

    private fun startWhisper() {
        val path = OfflineModel.modelFile(context).absolutePath
        if (!WhisperAsr.load(path)) {
            callback?.onError(com.almuslim.app.data.Strings.t("نموذج الأوفلاين مش قادر يشتغل. امسحه وحمّله تانى."))
            return
        }
        val sr = 16000
        val cb = callback
        worker = Thread {
            val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = runCatching {
                AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, sr * 2))
            }.getOrNull()
            if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) {
                main.post { cb?.onError(com.almuslim.app.data.Strings.t("الميكروفون مش متاح.")) }
                return@Thread
            }
            record = rec
            runCatching { rec.startRecording() }
            val window = FloatArray(16 * sr)
            var len = 0
            var silenceSamples = 0
            var spoken = false
            val buf = ShortArray(1600)
            while (running) {
                val n = runCatching { rec.read(buf, 0, buf.size) }.getOrDefault(0)
                if (n <= 0) continue
                var sum = 0.0
                for (i in 0 until n) {
                    val v = buf[i] / 32768f
                    sum += (v * v).toDouble()
                }
                val rms = sqrt(sum / n)
                if (len + n > window.size) {
                    val drop = len + n - window.size
                    System.arraycopy(window, drop, window, 0, len - drop)
                    len -= drop
                }
                for (i in 0 until n) window[len + i] = buf[i] / 32768f
                len += n
                if (rms > 0.012) {
                    silenceSamples = 0
                    spoken = true
                } else if (spoken) {
                    silenceSamples += n
                }
                if (spoken && silenceSamples >= (sr * 0.6f).toInt() && len > sr * 0.8f) {
                    val chunk = window.copyOf(len)
                    val text = WhisperAsr.transcribe(chunk)
                    if (text.isNotBlank()) {
                        accumulated.append(' ').append(text.trim())
                        val joined = accumulated.toString().trim()
                        main.post { cb?.onText(joined, true) }
                    }
                    len = 0
                    silenceSamples = 0
                    spoken = false
                }
            }
            runCatching { rec.stop() }
            runCatching { rec.release() }
            record = null
        }.also { it.start() }
    }

}
