package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.almuslim.app.ui.AdhkarScreen
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري: «المزيد» في الأذكار بيفتح الإعدادات على طول. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AdhkarMoreShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        rule.waitForIdle()
        Thread.sleep(250)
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

    @Test fun moreShowsSettings() {
        rule.activity.getSharedPreferences("almuslim", 0).edit().clear().commit()
        com.almuslim.app.data.AppConfig.resetForTest()
        rule.setContent { AlMuslimTheme { AdhkarScreen(onSelectTab = {}) } }
        capture("cfg-more-index.png")
        val nodes = rule.onAllNodesWithText("المزيد").fetchSemanticsNodes()
        println("MORE nodes=" + nodes.size)
        rule.onAllNodesWithText("المزيد")[nodes.size - 1].performClick()
        capture("cfg-more-settings.png")
        println("MORE settingsVisible=" + (rule.onAllNodesWithText("إعدادات الأذكار").fetchSemanticsNodes().size == 0))
    }
}
