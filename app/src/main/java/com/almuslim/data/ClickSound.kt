package com.almuslim.app.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * صوت تكة عند عدّ الذكر.
 * ملاحظات مهمة (اتصلحت بعد بلاغ المستخدم إن المفتاح شغال ومفيش صوت):
 *  - SoundPool بيحمّل الملف بشكل غير متزامن، فأول ضغطة كانت بتضيع قبل ما الملف يخلص تحميل.
 *    دلوقتي بنحفظ الطلب ونشغّله أول ما التحميل يخلص.
 *  - كنّا بنستخدم USAGE_ASSISTANCE_SONIFICATION اللي بيروح على قناة أصوات النظام،
 *    واللي بتسكت مع وضع الصامت/أصوات اللمس المقفولة. بقى USAGE_MEDIA عشان يشتغل مع صوت الميديا.
 */
object ClickSound {
    private var pool: SoundPool? = null
    private var soundId = 0
    private var loaded = false
    private var pending = false

    private fun ensure(context: Context): SoundPool? {
        pool?.let { return it }
        val p = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            ).build()
        p.setOnLoadCompleteListener { _, _, status ->
            if (status == 0) loaded = true
            if (loaded && pending) { pending = false; play(context) }
        }
        soundId = p.load(context.applicationContext, com.almuslim.app.R.raw.adhkar_click, 1)
        pool = p
        return p
    }

    fun play(context: Context) {
        try {
            val p = ensure(context) ?: return
            if (soundId == 0) return
            if (!loaded) { pending = true; return }
            p.play(soundId, 1f, 1f, 1, 0, 1f)
        } catch (_: Exception) {
        }
    }
}
