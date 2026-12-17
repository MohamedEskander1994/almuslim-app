package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.HadithScreen
import com.almuslim.app.ui.LibraryScreen
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class LibraryShotsTest {

    private fun shot(name: String, content: @Composable () -> Unit) {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        Settings(ctx).setLibraryPosition(9010, 5200)
        Settings(ctx).toggleLibraryBookmark(9010, 5200)
        AlColors.dark = false
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { content() } }
        repeat(160) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(50)
        }
        val decor: View = activity.window.decorView
        val width = 1080
        val height = 2400
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        repeat(20) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(50)
        }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun libraryList() = shot("lib-list.png") { LibraryScreen(onBack = {}) }

    @Test
    fun libraryReader() = shot("lib-reader.png") { LibraryScreen(onBack = {}, initialBookId = 9010) }

    @Test
    fun hadithList() = shot("lib-hadith.png") { HadithScreen(onBack = {}) }

    @Test
    fun mutunReader() = shot("lib-matn.png") { LibraryScreen(onBack = {}, initialBookId = 9101) }


    @Test
    fun aqeedahReader() = shot("lib-aqeedah.png") { LibraryScreen(onBack = {}, initialBookId = 9012) }


    @Test
    fun musnadBook() = shot("lib-musnad.png") { HadithScreen(onBack = {}, initialCollectionId = "musnad", initialBook = 1) }

    @Test
    fun hadithBook() = shot("lib-hadith-book.png") { HadithScreen(onBack = {}, initialCollectionId = "bukhari", initialBook = 2) }
}
