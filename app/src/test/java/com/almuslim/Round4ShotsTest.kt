package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.data.Adhkar
import com.almuslim.app.data.AdhkarState
import com.almuslim.app.data.Governorates
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.AdhkarScreen
import com.almuslim.app.ui.HomeScreen
import java.io.File
import java.time.ZonedDateTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** ريندرز جولة الرئيسية/الأذكار: صباح مكتمل، مساء، وشاشة قراءة الأذكار بالخط الجديد. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class Round4ShotsTest {

    private fun nowAt(hour: Int): ZonedDateTime =
        ZonedDateTime.now(PrayerCalc.ZONE).withHour(hour).withMinute(10).withSecond(0).withNano(0)

    private fun shot(
        name: String,
        dark: Boolean,
        prepare: (android.content.Context) -> Unit = {},
        content: @Composable () -> Unit
    ) {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        ctx.getSharedPreferences("adhkar_state", 0).edit().clear().commit()
        AlColors.palette = null
        prepare(ctx)
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = dark }
        activity.setContent { AlMuslimTheme { content() } }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        val decor: View = activity.window.decorView
        val width = 1080
        val height = 2400
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun homeMorningDone() {
        val t = nowAt(8)
        shot("r4-home-morning-done.png", dark = false, prepare = { ctx ->
            val total = Adhkar.categories.first { it.id == "morning" }.items.size
            AdhkarState.record(ctx, "morning", total, total, t)
        }) {
            HomeScreen(governorate = Governorates.all.first { it.name == "الغربية" }, now = t, onOpenPrayer = {}, onSelectTab = {}, onOpenSection = {})
        }
    }

    @Test
    fun homeEvening() {
        val t = nowAt(18)
        shot("r4-home-evening.png", dark = false) {
            HomeScreen(governorate = Governorates.all.first { it.name == "الغربية" }, now = t, onOpenPrayer = {}, onSelectTab = {}, onOpenSection = {})
        }
    }

    @Test
    fun adhkarReading() {
        val t = nowAt(8)
        shot("r4-adhkar-reading.png", dark = false) {
            AdhkarScreen(onSelectTab = {}, startCategory = "morning")
        }
    }

    @Test
    fun adhkarReadingNight() {
        val t = nowAt(20)
        shot("r4-adhkar-reading-night.png", dark = true) {
            AdhkarScreen(onSelectTab = {}, startCategory = "evening")
        }
    }
}
