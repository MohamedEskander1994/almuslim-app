package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.speech.OfflineModel
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasmeeScreen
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
class TasmeeShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        lateinit var bmp: Bitmap
        rule.runOnIdle {
            val decor = rule.activity.window.decorView
            bmp = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bmp))
        }
        File("/tmp/native/shots").mkdirs()
        File("/tmp/native/shots/$name").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** الفاتحة بعد ما اتسمع ١٠ كلمات، والوقوف محفوظ بعد سكتة. */
    @Test fun heldAfterPause() {
        rule.setContent {
            AlMuslimTheme {
                TasmeeScreen(
                    onBack = {},
                    initialPage = 1,
                    previewPos = 10,
                    previewStarted = true,
                    previewModel = OfflineModel.State.Ready
                )
            }
        }
        capture("new-tasmee-held.png")
    }
}
