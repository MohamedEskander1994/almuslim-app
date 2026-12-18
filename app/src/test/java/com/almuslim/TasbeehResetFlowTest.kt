package com.almuslim.app

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasText
import android.graphics.Canvas
import android.graphics.Bitmap
import java.io.File
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasbeehScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class TasbeehResetFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val prefs get() = RuntimeEnvironment.getApplication().getSharedPreferences("tasbeeh", Context.MODE_PRIVATE)

    @Test fun clearRemovesCountImmediatelyAndAfterReopen() {
        prefs.edit().putInt("day_2026-12-18", 279).putInt("count_first", 18).commit()
        val opened = mutableStateOf(true)
        rule.setContent { AlMuslimTheme { if (opened.value) TasbeehScreen(onBack = {}, initialMore = true) } }
        rule.onNode(hasText("2026-12-18") or hasText("٢٠٢٦-١٢-١٨")).assertIsDisplayed()
        rule.onNodeWithText("مسح الإحصائيات").performClick()
        rule.onNodeWithText("امسح").performClick()
        rule.onNode(hasText("2026-12-18") or hasText("٢٠٢٦-١٢-١٨")).assertDoesNotExist()
        rule.runOnIdle {
            assertFalse(prefs.contains("day_2026-12-18"))
            assertEquals(18, prefs.getInt("count_first", -1))
            opened.value = false
        }
        rule.waitForIdle()
        rule.runOnIdle { opened.value = true }
        rule.onNode(hasText("2026-12-18") or hasText("٢٠٢٦-١٢-١٨")).assertDoesNotExist()
        rule.onNodeWithText("مسح الإحصائيات").assertIsDisplayed()
        capture("tasbeeh-cleared-after-reopen")
    }

    @Test fun restartKeepsTheSelectedDhikrAndZeroesOnlyIt() {
        prefs.edit().putString("customs", """[{"id":"first","text":"سبحان الله","label":"الأول","target":100},{"id":"last","text":"الله أكبر","label":"الأخير","target":100}]""")
            .putString("chosen", "last").putInt("count_first", 100).putInt("count_last", 17).commit()
        val opened = mutableStateOf(true)
        rule.setContent { AlMuslimTheme { if (opened.value) TasbeehScreen(onBack = {}, initialManage = true) } }
        rule.onNodeWithText("سبحان الله").performClick()
        rule.onNodeWithText("بداية جديدة").performTouchInput { click() }
        rule.onNodeWithText("سبحان الله").assertIsDisplayed()
        capture("tasbeeh-restart-same-dhikr")
        rule.onNodeWithText("بداية جديدة").assertDoesNotExist()
        rule.runOnIdle {
            assertEquals("first", prefs.getString("chosen", ""))
            assertEquals(0, prefs.getInt("count_first", -1))
            assertEquals(17, prefs.getInt("count_last", -1))
            opened.value = false
        }
        rule.waitForIdle()
        rule.runOnIdle { opened.value = true }
        rule.onNodeWithText("سبحان الله").performClick()
        rule.onNodeWithText("بداية جديدة").assertDoesNotExist()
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
