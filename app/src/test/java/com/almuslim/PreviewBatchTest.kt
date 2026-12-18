package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.ui.AlMuslimTheme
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
class PreviewBatchTest {
    private fun shot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        com.almuslim.app.ui.AlColors.palette = null
        com.almuslim.app.ui.AlColors.dark = dark
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { content() } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1233
        val h = if (decor.height > 0) decor.height else 2673
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/downloads").mkdirs()
        File("/downloads/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
        com.almuslim.app.ui.AlColors.dark = false
    }

    @Test fun home() = shot("prev-home") {
        com.almuslim.app.ui.HomeScreen(
            governorate = com.almuslim.app.data.Governorates.default,
            now = java.time.ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE),
            onOpenPrayer = {}, onSelectTab = {},
            placeLabel = com.almuslim.app.data.Governorates.default.name
        )
    }

    @Test fun adhkarSettings() = shot("prev-adhkar-settings") {
        com.almuslim.app.ui.AdhkarSettingsScreen(onBack = {})
    }

    @Test fun paperCream() = shot("prev-mushaf-cream") {
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).mushafPaper = "cream"
        com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 523)
    }
}
