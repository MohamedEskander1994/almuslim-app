package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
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
class PrayerScreenTest {

    @Test
    fun captureHomeScreen() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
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

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        decor.draw(canvas)

        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        val out = File(dir, "home.png")
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT ${out.absolutePath} ${bitmap.width}x${bitmap.height}")

        val tallHeight = (height * 1.45).toInt()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(tallHeight, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, tallHeight)
        shadowOf(Looper.getMainLooper()).idle()
        val tall = Bitmap.createBitmap(width, tallHeight, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(tall))
        val tallOut = File(dir, "home-tall.png")
        tallOut.outputStream().use { tall.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT ${tallOut.absolutePath} ${tall.width}x${tall.height}")
    }
}
