package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Governorates
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.KhatmaBody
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
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class BatchShots2Test {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        rule.waitForIdle()
        Thread.sleep(200)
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

    @Test fun prayerDstScrolled() {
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
        repeat(4) { rule.onRoot().performTouchInput { swipeUp() }; rule.waitForIdle() }
        capture("new-prayer-dst.png")
    }

    @Test fun wirdJuz() {
        ctx().getSharedPreferences("almuslim", 0).edit().clear().commit()
        Settings(ctx()).wirdMode = "juz"
        Settings(ctx()).wirdAmount = 1
        rule.setContent {
            AlMuslimTheme {
                Surface(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        KhatmaBody(Settings(ctx()), 1, {}, {}, {})
                    }
                }
            }
        }
        capture("new-wird-juz.png")
    }

    /** جزء واحد = ٢١ صفحة فعليًا (الجزء الأول)، فالأيام ٢٩ مش ٣١. */
    @Test fun wirdJuz21() {
        ctx().getSharedPreferences("almuslim", 0).edit().clear().commit()
        Settings(ctx()).wirdMode = "juz"
        Settings(ctx()).wirdAmount = 1
        rule.setContent {
            AlMuslimTheme {
                Surface(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        KhatmaBody(Settings(ctx()), 1, {}, {}, {})
                    }
                }
            }
        }
        capture("new-wird-juz.png")
    }

    @Test fun wirdPages() {
        ctx().getSharedPreferences("almuslim", 0).edit().clear().commit()
        Settings(ctx()).wirdMode = "pages"
        Settings(ctx()).wirdAmount = 5
        rule.setContent {
            AlMuslimTheme {
                Surface(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        KhatmaBody(Settings(ctx()), 1, {}, {}, {})
                    }
                }
            }
        }
        capture("new-wird-pages.png")
    }
}
