package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Governorates
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1900dp-xxhdpi")
class DstShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shoot(name: String, now: ZonedDateTime) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        val settings = Settings(ctx)
        settings.governorateName = "الغربية"
        PrayerCalc.ZONE = settings.zone
        val state = PrayerUiState(
            governorate = Governorates.all.first { it.name == "الغربية" },
            remindMinutes = 10,
            dstOn = settings.dstActive(now)
        )
        rule.setContent {
            AlMuslimTheme {
                PrayerScreen(
                    state = state,
                    now = now,
                    onTogglePrayer = {}, onToggleRemindBefore = {}, onSelectGovernorate = {}, onSelectTab = {}
                )
            }
        }
        rule.waitForIdle()
        Thread.sleep(250)
        rule.waitForIdle()
        lateinit var bmp: Bitmap
        rule.runOnIdle {
            val decor = rule.activity.window.decorView
            bmp = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bmp))
        }
        File("/tmp/native/shots").mkdirs()
        File("/tmp/native/shots/$name").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun winterToday() {
        shoot("new-prayer-dst.png", ZonedDateTime.now())
    }

    @Test fun summerDay() {
        shoot("new-prayer-dst-summer.png", LocalDate.of(2026, 7, 15).atTime(12, 0).atZone(java.time.ZoneId.of("Africa/Cairo")))
    }
}
