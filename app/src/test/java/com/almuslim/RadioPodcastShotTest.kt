package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import com.almuslim.app.radio.PodcastEpisode
import com.almuslim.app.radio.PodcastFeed
import com.almuslim.app.radio.builtinPodcastShows
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.PodcastBody
import com.almuslim.app.ui.RadioScreen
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
class RadioPodcastShotTest {

    private fun shot(activity: androidx.activity.ComponentActivity, name: String, tall: Double = 1.0) {
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val base = if (decor.height > 0) decor.height else 2673
        val h = (base * tall).toInt()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun radioNewOrder() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { RadioScreen(onBack = {}) } }
        shot(activity, "radio-order.png", 1.0)
        shot(activity, "radio-order-tall.png", 3.6)
    }

    @Test
    fun podcastEpisodes() {
        PodcastFeed.loader = { _ ->
            listOf(
                PodcastEpisode("20 سبب لدراسة السيرة النبوية السيرة النبوية (1)", "https://example.invalid/a.mp3"),
                PodcastEpisode("البداية الإبراهيمية ( السيرة النبوية 2)", "https://example.invalid/b.mp3"),
                PodcastEpisode("مكة قبل البعثة _ السيرة النبوية ( 3 )", "https://example.invalid/c.mp3"),
                PodcastEpisode("أول الوحي 😢 السيرة النبوية (4)", "https://example.invalid/d.mp3"),
                PodcastEpisode("شرح شجرة النسب النبوي ( السيرة النبوية ) ( 5)", "https://example.invalid/f.mp3"),
                PodcastEpisode("كونوا أنصار الله _ مدرسة قد سمع ( 9 )", "https://example.invalid/e.mp3")
            )
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val show = com.almuslim.app.radio.builtinPodcastShows.first()
        PodcastFeed.episodesFor(show)
        activity.setContent { AlMuslimTheme { PodcastBody(show, onPlay = {}) } }
        shot(activity, "podcast-episodes.png", 1.0)
        PodcastFeed.loader = { feed -> PodcastFeed.parse("") }
    }
}
