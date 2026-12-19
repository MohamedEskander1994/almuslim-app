package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.compose.setContent
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafStripPageTurnTest {

    private fun shot(activity: androidx.activity.ComponentActivity, name: String) {
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun swipe(view: View, fromX: Float, toX: Float, y: Float) {
        val t = SystemClock.uptimeMillis()
        view.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, fromX, y, 0))
        var x = fromX
        val steps = 8
        repeat(steps) { i ->
            x += (toX - fromX) / steps
            view.dispatchTouchEvent(MotionEvent.obtain(t, t + 16L * (i + 1), MotionEvent.ACTION_MOVE, x, y, 0))
            shadowOf(Looper.getMainLooper()).idle()
        }
        view.dispatchTouchEvent(MotionEvent.obtain(t, t + 200, MotionEvent.ACTION_UP, toX, y, 0))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun stripFollowsPageTurn() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        Settings(ctx).lastPage = 1
        Settings(ctx).khatmaPage = 0
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}) } }
        shot(activity, "strip-page-1.png")
        swipe(activity.window.decorView, 950f, 250f, 1300f)
        shot(activity, "strip-page-2.png")
        swipe(activity.window.decorView, 950f, 250f, 1300f)
        shot(activity, "strip-page-3.png")
    }
}
