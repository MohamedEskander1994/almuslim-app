package com.almuslim.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** بيتأكد إن كل بند فى «إعدادات المصحف» بيفتح الشاشة بتاعته فعلاً. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafSettingsFlowTest {

    @get:Rule
    val rule = createComposeRule()

    private fun openMore() {
        rule.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("المزيد").performClick()
        rule.waitForIdle()
    }

    @Test
    fun reciterRowOpensReciterList() {
        openMore()
        rule.onNodeWithText("القارئ").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("محمود خليل الحصري").assertIsDisplayed()
    }

    @Test
    fun tafsirRowOpensPicker() {
        openMore()
        rule.onNodeWithText("التفسير").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("تفسير ابن كثير").assertIsDisplayed()
    }

    @Test
    fun downloadsRowOpensDownloads() {
        openMore()
        rule.onNodeWithText("التنزيل والاستماع بدون نت").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("نزّل قراءة الكلمة").fetchSemanticsNodes().let {
            check(it.isNotEmpty()) { "downloads sheet did not open" }
        }
    }

    @Test
    fun tajweedRowToggles() {
        openMore()
        rule.onNodeWithText("تلوين أحكام التجويد").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("مفتوح").assertIsDisplayed()
    }
}
