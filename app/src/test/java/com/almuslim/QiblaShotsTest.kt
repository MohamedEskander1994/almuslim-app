package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.almuslim.app.data.Governorates
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.HomeScreen
import com.almuslim.app.ui.QiblaScreen
import java.io.File
import java.time.ZonedDateTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class QiblaShotsTest {

    private fun shot(name: String, dark: Boolean = false, height: Int = 2400, content: @Composable () -> Unit) {
        androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("almuslim", 0).edit().clear().commit()
        AlColors.dark = false
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = dark }
        activity.setContent { AlMuslimTheme { content() } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = 1080
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun qiblaDay() = shot("hi-qibla-day.png") {
        val gharbia = Governorates.all.first { it.name == "الغربية" }
        QiblaScreen(lat = gharbia.lat, lng = gharbia.lng, placeName = gharbia.name, onBack = {})
    }

    @Test
    fun qiblaAlex() = shot("hi-qibla-alex.png") {
        val alex = Governorates.all.first { it.name == "الإسكندرية" }
        QiblaScreen(lat = alex.lat, lng = alex.lng, placeName = alex.name, onBack = {})
    }

    @Test
    fun qiblaNight() = shot("hi-qibla-night.png", dark = true) {
        val g = Governorates.default
        QiblaScreen(lat = g.lat, lng = g.lng, placeName = g.name, onBack = {})
    }

    @Test
    fun prayerMethods() = shot("hi-prayer-methods.png") {
        val gharbia = Governorates.all.first { it.name == "الغربية" }
        val base = PrayerUiState(governorate = gharbia, calcMethodId = "egypt")
        val n = com.almuslim.app.prayer.nextAlarmOf(base, ZonedDateTime.now(PrayerCalc.ZONE))
        PrayerScreen(
            state = base.copy(
                nextAlarmLabel = n?.first ?: "",
                nextAlarmAt = n?.second ?: 0L,
                nextAlarmIsReminder = n?.third ?: false
            ),
            now = ZonedDateTime.now(PrayerCalc.ZONE),
            onTogglePrayer = {},
            onToggleRemindBefore = {},
            onSelectGovernorate = {},
            onSelectTab = {}
        )
    }

    @Test
    fun prayerMethodsTall() = shot("hi-prayer-methods-tall.png", height = 4300) {
        val gharbia = Governorates.all.first { it.name == "الغربية" }
        val base = PrayerUiState(governorate = gharbia, calcMethodId = "egypt")
        val n = com.almuslim.app.prayer.nextAlarmOf(base, ZonedDateTime.now(PrayerCalc.ZONE))
        PrayerScreen(
            state = base.copy(
                nextAlarmLabel = n?.first ?: "",
                nextAlarmAt = n?.second ?: 0L,
                nextAlarmIsReminder = n?.third ?: false
            ),
            now = ZonedDateTime.now(PrayerCalc.ZONE),
            onTogglePrayer = {},
            onToggleRemindBefore = {},
            onSelectGovernorate = {},
            onSelectTab = {}
        )
    }

    @Test
    fun homeQibla() = shot("hi-home-qibla.png") {
        val gharbia = Governorates.all.first { it.name == "الغربية" }
        HomeScreen(
            governorate = gharbia,
            now = ZonedDateTime.now(PrayerCalc.ZONE),
            onOpenPrayer = {},
            onSelectTab = {},
            onOpenSection = {}
        )
    }
}
