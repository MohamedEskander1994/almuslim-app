package com.almuslim.app.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * صوت ضغطة عند عدّ الذكر. مش بنستخدم أصوات النظام (playSoundEffect) لأنها بتتوقف
 * لما "أصوات اللمس" في إعدادات التليفون تكون مقفولة، فالمفتاح كان بيبان مش شغال.
 */
object ClickSound {
    private var pool: SoundPool? = null
    private var soundId = 0

    fun play(context: Context) {
        try {
            val p = pool ?: SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                ).build().also {
                    soundId = it.load(context.applicationContext, com.almuslim.app.R.raw.adhkar_click, 1)
                    pool = it
                }
            if (soundId != 0) p.play(soundId, 0.75f, 0.75f, 1, 0, 1f)
        } catch (_: Exception) {
        }
    }
}
