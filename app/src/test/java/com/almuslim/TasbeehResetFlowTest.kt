package com.almuslim.app

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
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

    @Test fun advancesInOrderAndRestartsTheWholeListWithoutClearingStats() {
        prefs.edit().putString("customs", """[{"id":"first","text":"سبحان الله","label":"الأول","target":1},{"id":"second","text":"الحمد لله","label":"الثاني","target":2},{"id":"last","text":"الله أكبر","label":"الأخير","target":1}]""")
            .putString("chosen", "first").putInt("day_2026-12-18", 279).putBoolean("haptic", false).putBoolean("sound", false).commit()
        val opened = mutableStateOf(true)
        rule.setContent { AlMuslimTheme { if (opened.value) TasbeehScreen(onBack = {}) } }
        fun countOnce() { rule.onNodeWithTag("tasbeeh-count-area").performClick(); rule.waitForIdle() }
        rule.onNodeWithText("سبحان الله").assertIsDisplayed()
        countOnce()
        rule.onNodeWithText("الحمد لله").assertIsDisplayed()
        rule.onNodeWithText("بداية جديدة").assertDoesNotExist()
        countOnce()
        rule.onNodeWithText("الحمد لله").assertIsDisplayed()
        countOnce()
        rule.onNodeWithText("الله أكبر").assertIsDisplayed()
        rule.onNodeWithText("بداية جديدة").assertDoesNotExist()
        countOnce()
        rule.onNodeWithText("اكتمل").assertIsDisplayed()
        rule.onNodeWithText("بداية جديدة").assertIsDisplayed()
        capture("tasbeeh-list-complete")
        rule.onNodeWithText("بداية جديدة").performTouchInput { click() }
        rule.onNodeWithText("سبحان الله").assertIsDisplayed()
        rule.onNodeWithText("بداية جديدة").assertDoesNotExist()
        capture("tasbeeh-list-restart")
        rule.runOnIdle {
            assertEquals("first", prefs.getString("chosen", ""))
            for (id in listOf("first", "second", "last")) assertEquals(0, prefs.getInt("count_" + id, -1))
            assertEquals(283, prefs.all.filterKeys { it.startsWith("day_") }.values.sumOf { it as Int })
            opened.value = false
        }
        rule.waitForIdle()
        rule.runOnIdle { opened.value = true }
        rule.onNodeWithText("سبحان الله").assertIsDisplayed()
        rule.onNodeWithText("اكتمل").assertDoesNotExist()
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
