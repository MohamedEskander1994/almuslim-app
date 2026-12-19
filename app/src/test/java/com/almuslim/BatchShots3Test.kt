package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.almuslim.app.radio.PodcastEpisode
import com.almuslim.app.radio.PodcastFeed
import com.almuslim.app.radio.PodcastShow
import com.almuslim.app.radio.podcastShowsOverride
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.PodcastBody
import com.almuslim.app.ui.PodcastScreen
import com.almuslim.app.ui.RadioScreen
import com.almuslim.app.ui.TasbeehScreen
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
class BatchShots3Test {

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
    fun radioNoPodcast() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { RadioScreen(onBack = {}) } }
        shot(activity, "radio-final.png", 2.2)
    }

    @Test
    fun podcastScreenOneShow() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { PodcastScreen(onBack = {}) } }
        shot(activity, "podcast-screen.png", 1.0)
    }

    @Test
    fun podcastScreenTwoShowsWithEpisodes() {
        podcastShowsOverride = listOf(
            PodcastShow("alaa_seerah", "السيرة النبوية · الشيخ علاء حامد", "س", "https://anchor.fm/s/1022903e4/podcast/rss", "السيرة النبوية"),
            PodcastShow("fahem", "فاهم · هلال السيد", "ف", "https://feeds.simplecast.com/flyig0Ev", "", true),
            PodcastShow("mukhtasar", "المختصر في تفسير القرآن الكريم", "م", "https://anchor.fm/s/fbad4c00/podcast/rss"),
            PodcastShow("amjad", "الشيخ أمجد سمير", "أ", "https://anchor.fm/s/105b13b94/podcast/rss", "", true),
            PodcastShow("samir", "الشيخ سمير مصطفى", "س", "https://storage.googleapis.com/cvsender/cv/podcast_feed.xml", "", true)
        )
        PodcastFeed.loader = { feed ->
            if (feed.contains("flyig0Ev")) listOf(
                PodcastEpisode("فاهم 94 | سلسلة رحلة الخلود - (3) يوم القيامة", "https://example.invalid/f1.mp3"),
                PodcastEpisode("فاهم 91 | سلسلة رحلة الخلود - (2) القبر", "https://example.invalid/f2.mp3"),
                PodcastEpisode("فاهم 86 | سلسلة رحلة الخلود - (1) الموت", "https://example.invalid/f3.mp3"),
                PodcastEpisode("فاهم 90 | مشاهد قدرة الله - سلسلة حدثني عن ربي", "https://example.invalid/f4.mp3"),
                PodcastEpisode("فاهم 88 | مشاهد رحمة الله في الآخرة - سلسلة حدثني عن ربي", "https://example.invalid/f5.mp3"),
                PodcastEpisode("فاهم 89 | المزاح والضحك والسخرية", "https://example.invalid/f6.mp3")
            ) else if (feed.contains("1022903e4")) listOf(
                PodcastEpisode("20 سبب لدراسة السيرة النبوية السيرة النبوية (1)", "https://example.invalid/a.mp3"),
                PodcastEpisode("البداية الإبراهيمية ( السيرة النبوية 2)", "https://example.invalid/b.mp3"),
                PodcastEpisode("مكة قبل البعثة _ السيرة النبوية ( 3 )", "https://example.invalid/c.mp3")
            ) else if (feed.contains("fbad4c00")) listOf(
                PodcastEpisode("سورة الفاتحة", "https://example.invalid/m1.mp3"),
                PodcastEpisode("سورة البقرة ١", "https://example.invalid/m2.mp3")
            ) else listOf(
                PodcastEpisode("وللقصة بقية (قصة المسيح عليه السلام)", "https://example.invalid/d.mp3"),
                PodcastEpisode("توكل وعمل", "https://example.invalid/e.mp3")
            )
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { PodcastScreen(onBack = {}) } }
        shot(activity, "podcast-screen-two.png", 1.0)
        val show = podcastShowsOverride!!.first()
        PodcastFeed.episodesFor(show)
        val a2 = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        a2.setContent { AlMuslimTheme { Surface(Modifier.fillMaxSize()) { Column { PodcastBody(show, onPlay = {}) } } } }
        shot(a2, "podcast-episodes-added.png", 1.0)
        val fahem = podcastShowsOverride!!.last()
        PodcastFeed.episodesFor(fahem)
        val a3 = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        a3.setContent { AlMuslimTheme { Surface(Modifier.fillMaxSize()) { Column { PodcastBody(fahem, onPlay = {}) } } } }
        shot(a3, "podcast-fahem-series.png", 1.0)
        podcastShowsOverride = null
    }

    @Test
    fun tasbihBlackoutTop() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { TasbeehScreen(onBack = {}, initialBlackout = true) } }
        shot(activity, "tasbih-blackout-full.png", 1.0)
    }
}
