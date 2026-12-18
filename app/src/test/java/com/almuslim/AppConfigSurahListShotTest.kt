package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.speech.OfflineModel
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasmeeSurahList
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري لقائمة سور التسميع: الـ١١٤ قبل، وقائمة اللوحة بعد. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppConfigSurahListShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val doc = """
        {
          "version": 21,
          "surahs": [
            {"key": "112", "label": "الإخلاص", "on": true},
            {"key": "67", "label": "الملك", "on": true},
            {"key": "55", "label": "الرحمن", "on": true},
            {"key": "36", "label": "يس", "on": true},
            {"key": "18", "label": "الكهف", "on": true},
            {"key": "1", "label": "الفاتحة", "on": true}
          ]
        }
    """.trimIndent()

    private fun shot(name: String) {
        rule.setContent {
            AlMuslimTheme {
                TasmeeSurahList(
                    scores = { 0 },
                    onStart = {},
                    onResume = {},
                    onBack = {},
                    modelState = OfflineModel.State.Ready,
                    onDownload = {},
                    onDelete = {}
                )
            }
        }
        rule.waitForIdle()
        Thread.sleep(200)
        rule.waitForIdle()
        lateinit var bitmap: Bitmap
        rule.runOnIdle {
            val decor = rule.activity.window.decorView
            bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bitmap))
        }
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun listBefore() {
        com.almuslim.app.data.AppConfig.resetForTest()
        shot("cfg-surahlist-before.png")
    }

    @Test fun listAfter() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(doc)
        shot("cfg-surahlist-after.png")
    }
}
