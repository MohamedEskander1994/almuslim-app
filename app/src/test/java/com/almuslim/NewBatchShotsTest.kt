package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Governorates
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.KhatmaBody
import com.almuslim.app.ui.QuranScreen
import java.io.File
import java.time.ZonedDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري: الورد اليومي، زرار التوقيت الصيفي، وشريط الجزء. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class NewBatchShotsTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shoot(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent { AlMuslimTheme { content() } }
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

    private fun ctx() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun wirdJuz() {
        ctx().getSharedPreferences("almuslim", 0).edit().clear().commit()
        Settings(ctx()).wirdMode = "juz"
        Settings(ctx()).wirdAmount = 1
        shoot("new-wird-juz.png") {
            Surface(Modifier.fillMaxSize()) { KhatmaBody(Settings(ctx()), 1, {}, {}, {}) }
        }
    }

    @Test fun wirdPages() {
        ctx().getSharedPreferences("almuslim", 0).edit().clear().commit()
        Settings(ctx()).wirdMode = "pages"
        Settings(ctx()).wirdAmount = 5
        shoot("new-wird-pages.png") {
            Surface(Modifier.fillMaxSize()) { KhatmaBody(Settings(ctx()), 1, {}, {}, {}) }
        }
    }

    @Test fun prayerDstRow() {
        shoot("new-prayer-dst.png") {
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

    @Test fun mushafStrip() {
        shoot("new-mushaf-strip.png") { QuranScreen(onSelectTab = {}, initialPage = 22) }
    }
}
