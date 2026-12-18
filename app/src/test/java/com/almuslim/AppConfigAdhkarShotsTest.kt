package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.ui.AdhkarScreen
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري لدفعة «الأذكار من اللوحة». */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppConfigAdhkarShotsTest {

    private val doc = """
        [
          {
            "id": "morning", "title": "أذكار الصباح", "hint": "من الفجر لحد الضحى", "sort": 1,
            "items": [
              {"text": "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ", "count": 1, "ref": "مسلم"},
              {"text": "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "count": 100, "ref": "مسلم"},
              {"text": "ذكر جديد من اللوحة", "count": 3, "ref": "لوحة التحكم"}
            ]
          },
          {
            "id": "evening", "title": "أذكار المساء", "hint": "من العصر لحد المغرب", "sort": 2,
            "items": [
              {"text": "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ", "count": 1, "ref": "مسلم"}
            ]
          },
          {
            "id": "salah", "title": "أذكار بعد الصلاة", "hint": "بعد كل صلاة", "sort": 3,
            "items": [
              {"text": "أَسْتَغْفِرُ اللَّهَ", "count": 3, "ref": "مسلم"},
              {"text": "اللَّهُمَّ أَنْتَ السَّلَامُ", "count": 1, "ref": "مسلم"}
            ]
          }
        ]
    """.trimIndent()

    private fun shot(name: String, content: @Composable () -> Unit) {
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = false }
        activity.setContent { AlMuslimTheme { content() } }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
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
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun adhkarBefore() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.Adhkar.setRemote(null)
        println("ADHKAR before cats=" + com.almuslim.app.data.Adhkar.categories.size +
            " items=" + com.almuslim.app.data.Adhkar.categories.sumOf { it.items.size })
        shot("cfg-adhkar-before.png") { AdhkarScreen(onSelectTab = {}) }
    }

    @Test
    fun adhkarAfter() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useAdhkarForTest(doc)
        println("ADHKAR after cats=" + com.almuslim.app.data.Adhkar.categories.map { it.title } +
            " items=" + com.almuslim.app.data.Adhkar.categories.sumOf { it.items.size })
        shot("cfg-adhkar-after.png") { AdhkarScreen(onSelectTab = {}) }
    }
}
