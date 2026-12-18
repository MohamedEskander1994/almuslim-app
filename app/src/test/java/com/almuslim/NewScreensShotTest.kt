package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.dp
import com.almuslim.app.ui.AlMuslimTheme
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
class NewScreensShotTest {
    private fun shot(name: String, content: @Composable () -> Unit) {
        com.almuslim.app.ui.AlColors.palette = null
        com.almuslim.app.ui.AlColors.dark = false
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { content() } }
        repeat(25) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(60) }
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1233
        val h = if (decor.height > 0) decor.height else 2673
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, w, h)
        repeat(25) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(60) }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/downloads").mkdirs()
        File("/downloads/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test fun tafsir() = shot("prev-tafsir") {
        com.almuslim.app.ui.TafsirSurahScreen(slug = "muyassar", surah = 2, onBack = {})
    }

    @Test fun ayahMenu() = shot("prev-ayah-menu") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(com.almuslim.app.ui.AlColors.bg)) {
            com.almuslim.app.ui.AyahMenu(
                surah = 18, ayah = 77, page = 302,
                at = androidx.compose.ui.geometry.Offset(320f, 700f),
                onDismiss = {}, onTafsir = {}
            )
        }
    }

    @Test fun page302() = shot("prev-page302") {
        com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 302)
    }

    @Test fun khatmaStart() = shot("prev-khatma-start") {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val s = com.almuslim.app.data.Settings(ctx)
        listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { s.setKhatmaWird(it, 4) }
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(com.almuslim.app.ui.AlColors.bg).padding(16.dp)) {
            com.almuslim.app.ui.KhatmaBody(settings = s, currentPage = 120, onGo = {}, onAdvance = {}, onClose = {}, scrollStart = 4000)
        }
    }

    @Test fun ayahSheet() = shot("prev-ayah-sheet") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(com.almuslim.app.ui.AlColors.bg).padding(10.dp)) {
            com.almuslim.app.ui.AyahSheetContent(
                surah = 18, ayah = 77, page = 302,
                onClose = {}, onTafsir = {}, onReciter = {}
            )
        }
    }

    @Test fun khatmaBottom() = shot("prev-khatma-2") {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val s = com.almuslim.app.data.Settings(ctx)
        com.almuslim.app.data.Khatma.start(s, 20, 120)
        listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { s.setKhatmaWird(it, 4) }
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(com.almuslim.app.ui.AlColors.bg).padding(16.dp)) {
            com.almuslim.app.ui.KhatmaBody(settings = s, currentPage = 120, onGo = {}, onAdvance = {}, onClose = {}, scrollStart = 4000)
        }
    }

    @Test fun khatma() = shot("prev-khatma") {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val s = com.almuslim.app.data.Settings(ctx)
        com.almuslim.app.data.Khatma.start(s, 20, 120)
        listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { s.setKhatmaWird(it, 4) }
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(com.almuslim.app.ui.AlColors.bg).padding(16.dp)) {
            com.almuslim.app.ui.KhatmaBody(settings = s, currentPage = 120, onGo = {}, onAdvance = {}, onClose = {})
        }
    }

    @Test fun libraryList() = shot("prev-library-list") {
        com.almuslim.app.ui.LibraryScreen(onBack = {})
    }

    @Test fun mutunBook() = shot("prev-mutun-book") {
        com.almuslim.app.ui.LibraryScreen(onBack = {}, initialBookId = 9110)
    }

    @Test fun page304() = shot("prev-page304") {
        com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 304)
    }

    @Test fun ayahCardOnPage() = shot("prev-ayah-card") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 302, bottomPad = 0.dp)
            com.almuslim.app.ui.AyahMenu(
                surah = 18, ayah = 77, page = 302,
                at = androidx.compose.ui.geometry.Offset(320f, 700f),
                onDismiss = {}, onTafsir = {}
            )
        }
    }

    @Test fun tafsirAlImran() = shot("prev-tafsir-alimran") {
        com.almuslim.app.ui.TafsirSurahScreen(slug = "muyassar", surah = 3, onBack = {})
    }

    @Test fun hadithBook() = shot("prev-hadith-book") {
        com.almuslim.app.ui.HadithScreen(onBack = {}, initialCollectionId = "bukhari", initialBook = 1)
    }

    @Test fun tasmeeBefore() = shot("prev-tasmee-before") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 1, bottomPad = 0.dp, tasmee = com.almuslim.app.ui.TasmeeMask(0, emptySet()))
        }
    }

    @Test fun tasmeeAfter() = shot("prev-tasmee-after") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 1, bottomPad = 0.dp, tasmee = com.almuslim.app.ui.TasmeeMask(9, emptySet()))
        }
    }
}
