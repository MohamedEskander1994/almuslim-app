package com.almuslim.app.speech

/** جسر JNI لمحرك whisper.cpp (MIT). الموديل ملف ggml واحد. */
object WhisperAsr {

    private var ctx: Long = 0L
    private var loadedPath: String? = null
    private var failedPath: String? = null

    private external fun nativeInit(path: String): Long
    private external fun nativeTranscribe(ptr: Long, samples: FloatArray, n: Int, threads: Int): String
    private external fun nativeRelease(ptr: Long)

    @Synchronized
    fun load(path: String): Boolean {
        if (ctx != 0L && loadedPath == path) return true
        if (failedPath == path) return false
        release()
        return try {
            System.loadLibrary("almuslim_asr")
            ctx = nativeInit(path)
            loadedPath = path
            if (ctx == 0L) {
                failedPath = path
                false
            } else true
        } catch (t: Throwable) {
            failedPath = path
            false
        }
    }

    @Synchronized
    fun transcribe(samples: FloatArray, threads: Int = 4): String {
        if (ctx == 0L || samples.isEmpty()) return ""
        return runCatching { nativeTranscribe(ctx, samples, samples.size, threads) }.getOrDefault("")
    }

    @Synchronized
    fun release() {
        if (ctx != 0L) {
            runCatching { nativeRelease(ctx) }
            ctx = 0L
        }
        loadedPath = null
    }
}
