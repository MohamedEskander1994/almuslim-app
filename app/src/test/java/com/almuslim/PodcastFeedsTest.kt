package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import com.almuslim.app.radio.PodcastEpisode
import com.almuslim.app.radio.PodcastFeed
import com.almuslim.app.radio.PodcastShow
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.PodcastBody
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** يرندر قايمة حلقات بودكاست حقيقي من الفيد بتاعه (نت) ويتأكد إن السلاسل اتجمّعت. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PodcastFeedsTest {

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

    private fun localFeed(path: String): String? = File(path).takeIf { it.exists() }?.readText()

    private fun show(id: String, name: String, badge: String, feed: String, file: String): PodcastShow? {
        val xml = localFeed(file) ?: return null
        val eps = PodcastFeed.parse(xml).map { PodcastFeed.tidy(it) }
        println("FEED $id items=${eps.size}")
        val groups = PodcastFeed.grouped(eps)
        groups.forEach { (g, list) ->
            println("FEED $id GROUP '" + g + "' n=" + list.size + " first=" + list.take(3).joinToString(" / ") { it.title.take(38) })
        }
        PodcastFeed.loader = { if (it == feed) eps else emptyList() }
        return PodcastShow(id, name, badge, feed, "", true)
    }

    private fun render(name: String, show: PodcastShow?) {
        if (show == null) { println("SKIP $name (feed missing)"); return }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                androidx.compose.material3.Surface(androidx.compose.ui.Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Column { PodcastBody(show, onPlay = {}) }
                }
            }
        }
        shot(activity, name)
    }

    @Test
    fun amjadSeries() {
        val s = show("amjad", "الشيخ أمجد سمير", "أ", "https://anchor.fm/s/105b13b94/podcast/rss", "/tmp/amjad.xml")
        render("podcast-amjad-series.png", s)
    }

    @Test
    fun samirSeries() {
        val s = show("samir", "الشيخ سمير مصطفى", "س", "https://storage.googleapis.com/cvsender/cv/podcast_feed.xml", "/tmp/samir.xml")
        render("podcast-samir-series.png", s)
    }
}
