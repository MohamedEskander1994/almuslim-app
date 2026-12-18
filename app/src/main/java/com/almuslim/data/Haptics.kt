package com.almuslim.app.data

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * اهتزاز التطبيق. بنستخدم Vibrator مباشرة بدل performHapticFeedback
 * عشان ما يعتمدش على إعداد «أصوات اللمس/الاهتزاز اللمسي» في التليفون،
 * ولإننا محتاجين شدة أعلى من اهتزاز النظام الخفيف.
 */
object Haptics {
    private fun vib(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31)
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }.getOrNull()

    private fun play(context: Context, effect: VibrationEffect?) {
        val v = vib(context) ?: return
        if (v.hasVibrator().not()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(effect ?: return)
            else @Suppress("DEPRECATION") v.vibrate(40)
        }
    }

    /** ضغطة ذكر: نبضة واضحة (أقوى من اهتزاز النظام الخفيف). */
    fun tap(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) play(context, VibrationEffect.createOneShot(35L, 220))
        else play(context, null)
    }

    /** إتمام العدد / الانتقال للذكر اللي بعده: نبضتين أقوى. */
    fun strong(context: Context) {
        if (Build.VERSION.SDK_INT >= 26)
            play(context, VibrationEffect.createWaveform(longArrayOf(0L, 45L, 45L, 70L), intArrayOf(0, 255, 0, 255), -1))
        else play(context, null)
    }
}
