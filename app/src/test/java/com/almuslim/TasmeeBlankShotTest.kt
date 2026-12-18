package com.almuslim

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.data.Quran
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasmeeScreen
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
class TasmeeBlankShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, surah: Int, words: Int) {
        val ctx = RuntimeEnvironment.getApplication()
        val page = Quran.surahStartPage(ctx)[surah] ?: 1
        rule.setContent {
            AlMuslimTheme {
                TasmeeScreen(
                    onBack = {},
                    initialPage = page,
                    previewSurah = surah,
                    previewStarted = true,
                    previewPos = words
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
        File("/downloads/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun zero() {
        for ((n, s) in listOf(79 to "naziat", 1 to "fatiha", 18 to "kahf", 36 to "yasin", 55 to "rahman", 67 to "mulk")) {
            shot("tasmee-zero-$s", n, 0)
        }
    }

    @Test fun twoWords() {
        for ((n, s) in listOf(79 to "naziat", 1 to "fatiha", 18 to "kahf", 36 to "yasin", 55 to "rahman", 67 to "mulk")) {
            shot("tasmee-two-$s", n, 2)
        }
    }
}
