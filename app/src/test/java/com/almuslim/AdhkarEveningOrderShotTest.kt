package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.data.Adhkar
import com.almuslim.app.data.AdhkarState
import com.almuslim.app.ui.AdhkarScreen
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import java.time.ZonedDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري: الصباح والمساء على نفس الترتيب — نفس الذكر في نفس الموضع. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AdhkarEveningOrderShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, category: String, index: Int) {
        val ctx = rule.activity
        ctx.getSharedPreferences("adhkar_state", 0).edit().clear().commit()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        com.almuslim.app.data.AppConfig.resetForTest()
        val total = Adhkar.categories.first { it.id == category }.items.size
        AdhkarState.record(ctx, category, index, total)
        rule.setContent { AlMuslimTheme { AdhkarScreen(onSelectTab = {}, startCategory = category) } }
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

    @Test fun morningAtSix() { shot("cfg-evening-morning.png", "morning", 5) }

    @Test fun eveningAtSix() { shot("cfg-evening-evening.png", "evening", 6) }

    @Test fun orderList() {
        val m = Adhkar.categories.first { it.id == "morning" }.items
        val e = Adhkar.categories.first { it.id == "evening" }.items
        println("ORDER morning=" + m.size + " evening=" + e.size)
        e.forEachIndexed { i, t -> println("EV $i " + t.text.take(34)) }
        m.forEachIndexed { i, t -> println("MO $i " + t.text.take(34)) }
    }
}
