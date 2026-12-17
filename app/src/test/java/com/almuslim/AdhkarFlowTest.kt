package com.almuslim.app

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AdhkarFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun allTexts(): List<String> {
        val root = compose.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode): List<String> {
            val here = n.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()
            return here + n.children.flatMap { walk(it) }
        }
        return walk(root)
    }

    private fun shot(scenario: ActivityScenario<MainActivity>, name: String) {
        scenario.onActivity { a ->
            val decor = a.window.decorView
            decor.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.EXACTLY))
            decor.layout(0, 0, 1080, 2400)
            val bmp = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bmp))
            File("/tmp/native/shots").mkdirs()
            File("/tmp/native/shots/$name").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun warmNotificationOpensMorningReader() {
        ActivityScenario.launch<MainActivity>(Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)).use { sc ->
            compose.waitForIdle()
            println("FLOW before=" + allTexts().take(6).joinToString("|"))
            sc.onActivity { a ->
                a.runOnUiThread {
                    val m = MainActivity::class.java.getDeclaredMethod("onNewIntent", Intent::class.java)
                    m.isAccessible = true
                    m.invoke(a, Intent(a, MainActivity::class.java).putExtra("openAdhkar", "morning"))
                }
            }
            compose.waitForIdle()
            val t = allTexts()
            println("FLOW warm hasCounter=" + t.any { it.matches(Regex("\\\\d+ / \\\\d+")) } + " texts=" + t.take(10).joinToString("|"))
            shot(sc, "adhkar-warm-morning.png")
        }
    }

    @Test
    fun indexShowsCounts() {
        ActivityScenario.launch<MainActivity>(Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)).use { sc ->
            compose.waitForIdle()
            compose.onAllNodesWithContentDescription("الأذكار").onFirst().performClick()
            compose.waitForIdle()
            shot(sc, "adhkar-index.png")
            println("FLOW index shot texts=" + allTexts().take(6).joinToString("|"))
        }
    }

    @Test
    fun moreScreenShowsSettings() {
        ActivityScenario.launch<MainActivity>(Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).putExtra("openAdhkar", "sleep")).use { sc ->
            compose.waitForIdle()
            compose.onAllNodesWithText("المزيد").onFirst().performClick()
            compose.waitForIdle()
            val t = allTexts()
            println("FLOW more hasSettingsRow=" + t.any { it.contains("إعدادات") } + " texts=" + t.take(8).joinToString("|"))
            shot(sc, "adhkar-more.png")
        }
    }

    @Test
    fun coldNotificationOpensEveningReader() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).putExtra("openAdhkar", "evening")
        ActivityScenario.launch<MainActivity>(intent).use { sc ->
            compose.waitForIdle()
            val t = allTexts()
            println("FLOW cold hasCounter=" + t.any { it.matches(Regex("\\\\d+ / \\\\d+")) } + " texts=" + t.take(10).joinToString("|"))
            shot(sc, "adhkar-cold-evening.png")
        }
    }
}
