package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.KhatmaStopBody
import com.almuslim.app.ui.MushafActionBar
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class KhatmaStopShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        rule.waitForIdle(); Thread.sleep(200); rule.waitForIdle()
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

    private fun settings(stopPage: Int): Settings {
        ctx().getSharedPreferences("almuslim", 0).edit().clear().commit()
        val s = Settings(ctx())
        s.khatmaPage = stopPage
        s.wirdMode = "pages"
        s.wirdAmount = 5
        return s
    }

    @Test fun stopPoint() {
        val s = settings(42)
        rule.setContent {
            AlMuslimTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) { KhatmaStopBody(s, onClear = {}) }
                }
            }
        }
        capture("new-khatma-stop.png")
    }

    @Test fun notStarted() {
        val s = settings(0)
        rule.setContent {
            AlMuslimTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) { KhatmaStopBody(s, onStart = {}) }
                }
            }
        }
        capture("new-khatma-empty.png")
    }

    @Test fun actionBar() {
        rule.setContent {
            AlMuslimTheme {
                Surface(Modifier.fillMaxSize()) {
                    MushafActionBar(bookmarked = false, khatmaActive = true,
                        onHome = {}, onKhatma = {}, onIndex = {}, onMarks = {}, onMore = {})
                }
            }
        }
        capture("new-khatma-bar.png")
    }

    @Test fun clearConfirm() {
        val s = settings(42)
        rule.setContent {
            AlMuslimTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) {
                        KhatmaStopBody(s, onClear = {}, startConfirm = true)
                    }
                }
            }
        }
        capture("new-khatma-clear.png")
    }
}
