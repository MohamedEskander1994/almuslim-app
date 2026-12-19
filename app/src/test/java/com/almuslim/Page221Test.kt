package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.MushafImagePage
import com.almuslim.app.ui.MushafPage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** صفحة ٢٢١ (هود) في الوضعين: صورة ونص — للتأكد إن مفيش مربعات حوالين الكلمات. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class Page221Test {

    private fun render(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        val activity = Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup().get()
        activity.setContent { AlMuslimTheme { Box(Modifier.fillMaxSize()) { content() } } }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val decor = activity.window.decorView
        decor.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1233, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(2673, android.view.View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, 1233, 2673)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(1233, 2673, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/tmp/native/shots").mkdirs()
        File("/tmp/native/shots/$name").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun image221() = render("p221-image.png") { MushafImagePage(page = 221) }
    @Test fun text221() = render("p221-text.png") { MushafPage(page = 221, previewSelect = null, onPrev = {}, onNext = {}) }
}
