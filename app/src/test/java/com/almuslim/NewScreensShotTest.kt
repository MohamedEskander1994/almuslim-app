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

    @Test fun hitMap() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        // الضغطه لازم ترجّع الكلمه نفسها على صفحات مختلفه وفى أكتر من مقاس شاشه
        val boxes = listOf(1233f to 2673f, 1080f to 1920f, 800f to 1400f, 1440f to 3200f)
        val pages = listOf(2, 50, 302, 304, 604)
        var total = 0; var ok = 0; val bad = ArrayList<String>()
        for (pg in pages) {
            val words = com.almuslim.app.data.MushafWords.list(ctx, pg)
            if (words.isEmpty()) { println("HITMAP page $pg has no words"); continue }
            val bw = 998f; val bh = 1607f
            val cropX0 = 6; val cropY0 = 8
            for ((boxW, boxH) in boxes) {
                val imgAspect = bw / bh; val boxAspect = boxW / boxH
                val dw: Float; val dh: Float
                if (boxAspect > imgAspect) { dh = boxH; dw = dh * imgAspect } else { dw = boxW; dh = dw / imgAspect }
                val ox = (boxW - dw) / 2f; val shift = 12f
                words.forEach { wb ->
                    val cx = ox + (wb.x + wb.w / 2f - cropX0 * (com.almuslim.app.data.MushafWords.SRC_W / bw)) * (dw / com.almuslim.app.data.MushafWords.SRC_W)
                    val cy = shift + (wb.y + wb.h / 2f - cropY0 * (com.almuslim.app.data.MushafWords.SRC_H / bh)) * (dh / com.almuslim.app.data.MushafWords.SRC_H)
                    val h = com.almuslim.app.ui.mushafHitWord(cx, cy, ox, 0f, shift, dw, dh, bw, bh, cropX0, cropY0, words)
                    total++
                    if (h === wb) ok++ else if (bad.size < 6) bad.add("p$pg box${boxW.toInt()}: ${wb.ayah}:${wb.wordIndex}->${h?.ayah}:${h?.wordIndex}")
                }
            }
        }
        println("HITMAP total=" + total + " exact=" + ok + " sample=" + bad)
        check(ok == total) { "hit map wrong: $ok / $total" }
    }

    @Test fun tasmeeEmpty604() = shot("prev-tasmee-604") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 604, bottomPad = 0.dp, tasmee = com.almuslim.app.ui.TasmeeMask(0, emptySet()))
        }
    }

    @Test fun bookmarkMark() = shot("prev-bookmark-mark") {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        com.almuslim.app.data.Settings(ctx).bookmarks = setOf(302)
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 302, bottomPad = 0.dp)
        }
    }

    @Test fun tafsirSurahMatch() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        // لكل سوره: نص التفسير الميسر لازم يطابق المفتاح (سوره*1000+آيه) فى ملف الجزء
        val bad = ArrayList<String>()
        var checked = 0
        for (sn in 1..114) {
            val t = com.almuslim.app.data.Tafsir.textOf(ctx, "muyassar", 0, sn, 1)
            val key = (sn * 1000 + 1).toString()
            var raw: String? = null
            for (j in 1..30) {
                val chunk = runCatching {
                    org.json.JSONObject(ctx.assets.open("tafsir/j" + j.toString().padStart(2, '0') + ".json")
                        .bufferedReader().use { it.readText() })
                }.getOrNull() ?: continue
                if (chunk.has(key)) { raw = chunk.optString(key, ""); break }
            }
            checked++
            if (t != raw) bad.add("surah $sn: got=${t?.take(20)} want=${raw?.take(20)}")
        }
        println("TAFSIRCHECK checked=" + checked + " mismatches=" + bad.size + " " + bad.take(5))
        check(bad.isEmpty()) { "tafsir mismatch: ${bad.take(5)}" }
    }

    @Test fun hadithCollections() = shot("prev-hadith-collections") {
        com.almuslim.app.ui.HadithScreen(onBack = {}, initialCollectionId = "ahmad")
    }

    @Test fun tasbihStats() = shot("prev-tasbih-stats") {
        com.almuslim.app.ui.TasbeehScreen(onBack = {}, initialMore = true)
    }

    @Test fun tasbihDone() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val prefs = ctx.getSharedPreferences("tasbeeh", android.content.Context.MODE_PRIVATE)
        val id = com.almuslim.app.ui.TASBEEH_PRESETS.firstOrNull()?.id ?: ""
        prefs.edit().putString("chosen", id).putInt("count_" + id, 100).putInt("target_" + id, 100).apply()
        shot("prev-tasbih-done") { com.almuslim.app.ui.TasbeehScreen(onBack = {}) }
    }

    @Test fun tasmee604After() = shot("prev-tasmee-604-after") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 604, bottomPad = 0.dp, tasmee = com.almuslim.app.ui.TasmeeMask(2, emptySet()))
        }
    }

    @Test fun tafsirNaziat() = shot("prev-tafsir-naziat") {
        com.almuslim.app.ui.TafsirSurahScreen(slug = "muyassar", surah = 79, onBack = {})
    }

    @Test fun bookmarkOff() = shot("prev-bookmark-off") {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        com.almuslim.app.data.MushafPaper.select(ctx, "cream")
        com.almuslim.app.data.Settings(ctx).bookmarks = emptySet()
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 304, bottomPad = 0.dp)
        }
    }

    @Test fun bookmarkOn304() = shot("prev-bookmark-on") {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        com.almuslim.app.data.MushafPaper.select(ctx, "cream")
        com.almuslim.app.data.Settings(ctx).bookmarks = setOf(304)
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
            com.almuslim.app.ui.MushafImagePage(page = 304, bottomPad = 0.dp)
        }
    }
}
