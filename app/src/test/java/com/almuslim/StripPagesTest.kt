package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.geometry.Offset
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class StripPagesTest {

    private fun shot(activity: androidx.activity.ComponentActivity, name: String) {
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun pageShot(page: Int, name: String) {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        Settings(ctx).lastPage = page
        Settings(ctx).khatmaPage = 0
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}) } }
        shot(activity, name)
    }

    @get:org.junit.Rule
    val compose = createComposeRule()

    /** السحب بيقلّب الصفحة والعدّاد في الشريط بيتغيّر معاه في نفس التركيب. */
    @Test
    fun turnUpdatesCounter() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        Settings(ctx).lastPage = 1
        Settings(ctx).khatmaPage = 0
        compose.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}) } }
        compose.waitForIdle()
        compose.onNodeWithText("صفحة \u0661").assertExists()
        compose.onRoot().performTouchInput { swipeRight() }
        compose.waitForIdle()
        compose.onNodeWithText("صفحة \u0662").assertExists()
        compose.onRoot().performTouchInput { swipeRight() }
        compose.waitForIdle()
        compose.onNodeWithText("صفحة \u0663").assertExists()
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("صفحة \u0662").assertExists()
    }

    @Test
    fun stripFollowsPage() {
        pageShot(1, "strip-p1.png")
        pageShot(5, "strip-p5.png")
        pageShot(42, "strip-p42.png")
    }
}
