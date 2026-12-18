package com.almuslim

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.data.Khatma
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.KhatmaBody
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class KhatmaWirdShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun fresh(): Settings {
        val s = Settings(RuntimeEnvironment.getApplication())
        Khatma.reset(s)
        for (p in Khatma.PRAYERS) s.setKhatmaWird(p.first, 4)
        Khatma.start(s, 20, 1)
        return s
    }

    @Test fun dueWird() {
        val s = fresh()
        val now = java.time.ZonedDateTime.now(s.zone)
        val wird = Khatma.currentWird(now, s, 18)!!
        rule.setContent {
            AlMuslimTheme { KhatmaBody(settings = s, currentPage = 18, onGo = {}, onAdvance = {}, onClose = {}, scrollStart = 4000) }
        }
        rule.waitForIdle()
        capture("prev-khatma-wird-" + wird.key)
    }

    @Test fun nextWirdAfterFinishing() {
        val s = fresh()
        val now = java.time.ZonedDateTime.now(s.zone)
        val first = Khatma.currentWird(now, s, 18)!!
        s.completeKhatmaWird(first.slotAt, first.pages.last)
        val next = Khatma.currentWird(now, s, first.pages.last)!!
        rule.setContent {
            AlMuslimTheme { KhatmaBody(settings = s, currentPage = 22, onGo = {}, onAdvance = {}, onClose = {}, scrollStart = 4000) }
        }
        rule.waitForIdle()
        capture("prev-khatma-wird-" + next.key)
    }

    private fun capture(name: String) {
        lateinit var bitmap: Bitmap
        rule.runOnIdle {
            val decor = rule.activity.window.decorView
            bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bitmap))
        }
        File("/downloads/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
