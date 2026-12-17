package com.almuslim.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import com.almuslim.app.data.AdhkarLibrary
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
class AdhkarLibraryTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun shot(sc: ActivityScenario<MainActivity>, name: String) {
        sc.onActivity { a ->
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
    fun libraryCounts() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val groups = AdhkarLibrary.groups(ctx)
        println("LIB groups=" + groups.size + " chapters=" + groups.sumOf { it.chapters.size } + " items=" + groups.sumOf { it.items })
        groups.forEach { println("LIB " + it.title + " chapters=" + it.chapters.size + " items=" + it.items) }
    }

    @Test
    fun libraryScreens() {
        ActivityScenario.launch<MainActivity>(Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)).use { sc ->
            compose.waitForIdle()
            compose.onAllNodesWithContentDescription("الأذكار").onFirst().performClick()
            compose.waitForIdle()
            shot(sc, "lib-index.png")
            compose.onAllNodesWithText("المزيد من الأذكار").onFirst().performScrollTo().performClick()
            compose.waitForIdle()
            compose.onAllNodesWithText("المسجد والطهارة").onFirst().performScrollTo().performClick()
            compose.waitForIdle()
            shot(sc, "lib-group.png")
            compose.onAllNodesWithText("دعاء دخول المسجد").onFirst().performScrollTo().performClick()
            compose.waitForIdle()
            shot(sc, "lib-chapter.png")
        }
    }
}
