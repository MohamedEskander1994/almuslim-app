package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.data.Governorates
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import java.time.ZonedDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DstShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(sdk = [35], qualifiers = "w411dp-h1900dp-xxhdpi")
    fun dstRow() {
        rule.setContent {
            AlMuslimTheme {
                PrayerScreen(
                    state = PrayerUiState(
                        governorate = Governorates.all.first { it.name == "الغربية" },
                        remindMinutes = 10,
                        dstOn = true
                    ),
                    now = ZonedDateTime.now(PrayerCalc.ZONE),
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
        File("/tmp/native/shots/new-prayer-dst.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
