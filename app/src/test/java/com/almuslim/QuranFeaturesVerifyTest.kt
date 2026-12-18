package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.compose.setContent
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.quran.QuranAudio
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.json.JSONArray
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** تحقّق من: (١) ورقة الآية بالضغط المطوّل + التفسير، (٢) تشغيل الآية، (٣) تشغيل السورة كاملة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class QuranFeaturesVerifyTest {

    @Test fun verify() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        // (٣) السورة كاملة
        QuranAudio.startSurah(ctx, 2, 1, 286)
        println("SURAH continuous=${QuranAudio.continuous} queueSurah=${QuranAudio.queueSurah} playing=${QuranAudio.playingAyah}")
        // (١) التفسير: النص بيحمّل فعلًا
        val t = com.almuslim.app.data.Tafsir.textOf(ctx, "muyassar", 5, 2, 5)
        println("TAFSIR text_len=${t?.length ?: -1} head=${t?.take(40)?.replace("\n", " ")}")

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = 5) } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1080
        val h = if (decor.height > 0) decor.height else 2400
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val before = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(before))

        // نلاقى شرائط الحبر ونضغط على أول سطر
        val rowInk = IntArray(h)
        for (y in 0 until h) {
            var c = 0
            for (x in 0 until w) {
                val p = before.getPixel(x, y)
                val lum = ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
                if (lum < 110) c++
            }
            rowInk[y] = c
        }
        val bands = ArrayList<IntArray>()
        var st = -1
        for (y in 0 until h) {
            if (rowInk[y] > 4 && st < 0) st = y
            else if (rowInk[y] <= 4 && st >= 0) { if (y - st >= 12) bands.add(intArrayOf(st, y)); st = -1 }
        }
        println("BANDS ${bands.size}")
        val band = bands[2]
        var rx = -1
        for (x in w - 1 downTo 0) {
            var hit = false
            for (y in band[0] until band[1]) {
                val p = before.getPixel(x, y)
                val lum = ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
                if (lum < 110) { hit = true; break }
            }
            if (hit) { rx = x; break }
        }
        val sy = ((band[0] + band[1]) / 2).toFloat()
        val sx = (rx - 20).toFloat()
        println("TAP_POINT $sx,$sy band=${band[0]}..${band[1]}")
        val t0 = SystemClock.uptimeMillis()
        // (٢) ضغطة قصيرة = تشغيل الآية
        QuranAudio.stop()
        decor.dispatchTouchEvent(MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, sx, sy, 0))
        decor.dispatchTouchEvent(MotionEvent.obtain(t0, t0 + 40, MotionEvent.ACTION_UP, sx, sy, 0))
        shadowOf(Looper.getMainLooper()).idle()
        println("AYAH_TAP playingAyah=${QuranAudio.playingAyah}")
        val direct = QuranAudio.playAyah(2, 5)
        println("PLAY_AYAH_DIRECT ret=$direct playingAyah=${QuranAudio.playingAyah}")

        // (١) ضغط مطوّل = ورقة الآية (التفسير جواها)
        val t1 = SystemClock.uptimeMillis()
        decor.dispatchTouchEvent(MotionEvent.obtain(t1, t1, MotionEvent.ACTION_DOWN, sx, sy, 0))
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(900))
        decor.dispatchTouchEvent(MotionEvent.obtain(t1, t1 + 900, MotionEvent.ACTION_UP, sx, sy, 0))
        shadowOf(Looper.getMainLooper()).idle()
        val after = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(after))
        var changed = 0; var total = 0
        for (y in (h * 5 / 10) until h) for (x in 0 until w) { total++; if (after.getPixel(x, y) != before.getPixel(x, y)) changed++ }
        println("LONGPRESS sheet_changed=%.1f%%".format(100.0 * changed / total))
        File("/downloads/verify-longpress.png").outputStream().use { after.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
