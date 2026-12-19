package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasbeehScreen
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
class TasbihBlackoutShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun blackout() {
        val ctx = rule.activity
        ctx.getSharedPreferences("tasbeeh", 0).edit().putString(
            "customs",
            "[{\"id\":\"t1\",\"text\":\"سُبْحَانَ اللَّهِ وَبِحَمْدِهِ\",\"label\":\"\",\"target\":33}]"
        ).commit()
        rule.setContent { AlMuslimTheme { TasbeehScreen(onBack = {}, initialBlackout = true) } }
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
        File("/tmp/native/shots/new-tasbih-blackout.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
