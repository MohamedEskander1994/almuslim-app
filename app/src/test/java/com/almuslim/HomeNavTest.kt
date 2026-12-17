package com.almuslim.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HomeNavTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun backHome() {
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
    }

    @Test
    fun everyHomeEntryOpens() {
        val cases = listOf(
            "الصلاة" to "تنبيه الصلوات",
            "القرآن" to "السور",
            "الأذكار" to "أذكار الصباح",
            "المسبحة" to "المسبحة",
            "الإذاعة" to "تشغيل البث"
        )
        var i = 0
        fun seen(m: String) = rule.onAllNodesWithText(m).fetchSemanticsNodes().size + rule.onAllNodesWithContentDescription(m).fetchSemanticsNodes().size
        for ((icon, marker) in cases) {
            i++
            backHome()
            val iconNode = rule.onAllNodesWithContentDescription(icon).onFirst()
            runCatching { iconNode.performScrollTo() }
            iconNode.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            rule.waitForIdle()
            println("NAVCASE $i opened=" + (seen(marker) > 0))
        }
        backHome()
        rule.onNodeWithText("ابدأ الآن").performScrollTo().performClick(); rule.waitForIdle()
        println("NAVCASE start opened=" + (seen("السور") > 0))
        backHome()
        rule.onNodeWithText("افتح المصحف").performScrollTo().performClick(); rule.waitForIdle()
        println("NAVCASE mushaf opened=" + (seen("السور") > 0))
        backHome()
        rule.onNodeWithText("أكمل أذكار الصباح").performScrollTo().performClick(); rule.waitForIdle()
        println("NAVCASE adhkarcard opened=" + (seen("أذكار الصباح") > 0))
    }
}
