package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.almuslim.app.data.Quran
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasmeeScreen
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري لدفعة «سور التسميع من اللوحة». */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppConfigSurahShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val doc = """
        {
          "version": 20,
          "surahs": [
            {"key": "1", "label": "الفاتحة", "on": true},
            {"key": "18", "label": "الكهف", "on": true},
            {"key": "36", "label": "يس", "on": true},
            {"key": "55", "label": "الرحمن", "on": true},
            {"key": "67", "label": "الملك", "on": true},
            {"key": "112", "label": "الإخلاص", "on": true}
          ]
        }
    """.trimIndent()

    private fun shot(name: String) {
        val ctx = RuntimeEnvironment.getApplication()
        val page = Quran.surahStartPage(ctx)[1] ?: 1
        rule.setContent {
            AlMuslimTheme {
                TasmeeScreen(onBack = {}, initialPage = page, previewSurah = 1, previewStarted = true, previewPos = 0, previewPicker = true)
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
        File(System.getProperty("shotDir") ?: "/tmp/native/shots").mkdirs()
        File(File(System.getProperty("shotDir") ?: "/tmp/native/shots"), name).outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun surahListBefore() {
        com.almuslim.app.data.AppConfig.resetForTest()
        shot("cfg-surah-before.png")
    }

    @Test fun surahListAfter() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(doc)
        println("SURAHS configured=" + com.almuslim.app.data.AppConfig.surahs(null).size)
        shot("cfg-surah-after.png")
    }
}
