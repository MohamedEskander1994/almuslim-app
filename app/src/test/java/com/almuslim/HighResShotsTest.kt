package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.TasmeeScreen
import com.almuslim.app.ui.TasbeehScreen
import com.almuslim.app.data.CustomAdhkar
import com.almuslim.app.ui.AdhkarScreen
import com.almuslim.app.ui.HadithScreen
import com.almuslim.app.ui.LibraryScreen
import com.almuslim.app.ui.HomeScreen
import com.almuslim.app.data.Governorates
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import java.time.ZonedDateTime
import com.almuslim.app.ui.AlTab
import com.almuslim.app.ui.QuranScreen
import com.almuslim.app.ui.RadioScreen
import com.almuslim.app.ui.SettingsScreen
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
class HighResShotsTest {

    private fun shot(name: String, dark: Boolean = name.contains("dark"), height: Int = 2400, content: @Composable () -> Unit) {
        androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().getSharedPreferences("almuslim", 0).edit().clear().commit()
        AlColors.dark = false
        com.almuslim.app.ui.AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = dark }
        activity.setContent { AlMuslimTheme { content() } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = 1080
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun mushaf31() = shot("hi-mushaf31.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).quranFontSize = 19 }
        QuranScreen(onSelectTab = {}, initialPage = 31)
    }

    @Test
    fun mushaf31Large() = shot("hi-mushaf31-large.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).quranFontSize = 23 }
        QuranScreen(onSelectTab = {}, initialPage = 31)
    }

    @Test
    fun radio() = shot("hi-radio.png") { RadioScreen(onBack = {}, onSelectTab = { _: AlTab -> }) }

    @Test
    fun hadithDay() = shot("hi-hadith.png") { HadithScreen(onBack = {}) }

    @Test
    fun hadithDark() = shot("hi-hadith-dark.png") { HadithScreen(onBack = {}) }

    @Test
    fun libraryDay() = shot("hi-library.png") { LibraryScreen(onBack = {}) }

    @Test
    fun libraryDark() = shot("hi-library-dark.png") { LibraryScreen(onBack = {}) }

    @Test
    fun settingsOn() = shot("hi-settings-on.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).setAdhkarOn("morning", true) }
        SettingsScreen(onBack = {})
    }

    @Test
    fun settingsOnDark() = shot("hi-settings-on-dark.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).setAdhkarOn("morning", true) }
        SettingsScreen(onBack = {})
    }

    @Test
    fun radioDark() = shot("hi-radio-dark.png") { RadioScreen(onBack = {}, onSelectTab = { _: AlTab -> }) }

    @Test
    fun settings() = shot("hi-settings.png") { SettingsScreen(onBack = {}) }

    @Test
    fun mushafSelected() = shot("hi-mushaf31-select.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).quranFontSize = 19 }
        QuranScreen(onSelectTab = {}, initialPage = 31, previewSelect = 2 to 198)
    }

    @Test
    fun adhkarReader() = shot("hi-adhkar.png") { AdhkarScreen(onSelectTab = {}, startCategory = "prayer") }

    @Test
    fun homeShot() = shot("hi-home.png") {
        HomeScreen(Governorates.default, ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {})
    }

    @Test
    fun prayerShot() = shot("hi-prayer.png") {
        val g = Governorates.default
        PrayerScreen(PrayerUiState(governorate = g, enabled = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"), remindBefore = true, adhanOn = true),
            ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {}, {})
    }

    @Test
    fun prayerTall() = shot("hi-prayer-tall.png", height = 4300) {
        val g = Governorates.default
        PrayerScreen(PrayerUiState(governorate = g, enabled = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"), remindBefore = true, adhanOn = true),
            ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {}, {})
    }

    @Test
    fun tasmeeShot() = shot("hi-tasmee.png") { TasmeeScreen(onBack = {}, initialPage = 31, previewPos = 14, previewWrong = setOf(6)) }

    @Test
    fun depthSoft() = shot("hi-depth-soft.png") {
        HomeScreen(Governorates.default, ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {}, {}, com.almuslim.app.ui.DepthStyle.Soft)
    }

    @Test
    fun depthEmbossed() = shot("hi-depth-embossed.png") {
        HomeScreen(Governorates.default, ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {}, {}, com.almuslim.app.ui.DepthStyle.Embossed)
    }

    @Test
    fun depthStacked() = shot("hi-depth-stacked.png") {
        HomeScreen(Governorates.default, ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {}, {}, com.almuslim.app.ui.DepthStyle.Stacked)
    }

    private fun themeShot(name: String, palette: com.almuslim.app.ui.AlPalette, dark: Boolean = false) =
        shot(name) {
            com.almuslim.app.ui.AlColors.palette = palette
            com.almuslim.app.ui.AlColors.dark = dark
            HomeScreen(Governorates.default, ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {}, {})
        }

    private fun c(v: Long) = androidx.compose.ui.graphics.Color(v)

    private val emerald = com.almuslim.app.ui.AlPalette(
        bg = c(0xFFF6F3E9), bg2 = c(0xFFEEEADD), card = c(0xFFFFFFFF), card2 = c(0xFFFAF8F0), raised = c(0xFFEFEBDD),
        line = c(0x332F5B48), line2 = c(0x552F5B48), ink = c(0xFF12241C), ink2 = c(0xFF4C5B52), ink3 = c(0xFF7A8A80),
        gold = c(0xFFC09A3E), gold2 = c(0xFFA57F27), goldInk = c(0xFFFFF9EC), goldWash = c(0x1FC09A3E),
        red = c(0xFFA4342A), heroA = c(0xFF10553F), marker = c(0xFF1F7A55), ok = c(0xFF1F7A55), mushafInk = c(0xFF14110C), onHero = c(0xFFFFF9EC)
    )
    private val navy = com.almuslim.app.ui.AlPalette(
        bg = c(0xFFF3F2EC), bg2 = c(0xFFEAE9E1), card = c(0xFFFFFFFF), card2 = c(0xFFF8F8F2), raised = c(0xFFEDEDE5),
        line = c(0x331C3550), line2 = c(0x551C3550), ink = c(0xFF101B28), ink2 = c(0xFF47535F), ink3 = c(0xFF7B8794),
        gold = c(0xFFC39B3C), gold2 = c(0xFFA8811F), goldInk = c(0xFFFFFBF0), goldWash = c(0x1FC39B3C),
        red = c(0xFFA4342A), heroA = c(0xFF16283F), marker = c(0xFF2A5F8F), ok = c(0xFF2A5F8F), mushafInk = c(0xFF14110C), onHero = c(0xFFFFF9EC)
    )
    private val burgundy = com.almuslim.app.ui.AlPalette(
        bg = c(0xFFFAF3EA), bg2 = c(0xFFF3E9DC), card = c(0xFFFFFFFF), card2 = c(0xFFFDF8F1), raised = c(0xFFF5EDE2),
        line = c(0x335B1F2A), line2 = c(0x555B1F2A), ink = c(0xFF2A151A), ink2 = c(0xFF5C4147), ink3 = c(0xFF8B7378),
        gold = c(0xFFC08A2E), gold2 = c(0xFFA5701E), goldInk = c(0xFFFFF9EE), goldWash = c(0x1FC08A2E),
        red = c(0xFFA4342A), heroA = c(0xFF5B1F2A), marker = c(0xFF8C3B4A), ok = c(0xFF8C3B4A), mushafInk = c(0xFF14110C), onHero = c(0xFFFFF9EC)
    )
    private val midnight = com.almuslim.app.ui.AlPalette(
        bg = c(0xFF14181C), bg2 = c(0xFF191E24), card = c(0xFF1E242B), card2 = c(0xFF232A32), raised = c(0xFF2A323A),
        line = c(0x33E3C98F), line2 = c(0x55E3C98F), ink = c(0xFFF3EAD7), ink2 = c(0xFFC9BDA6), ink3 = c(0xFF9A8E7A),
        gold = c(0xFFD9A94F), gold2 = c(0xFFE8BC6A), goldInk = c(0xFF1B1405), goldWash = c(0x29D9A94F),
        red = c(0xFFE0675C), heroA = c(0xFF1B2733), marker = c(0xFF63C28A), ok = c(0xFF63C28A), mushafInk = c(0xFFF6EEDC), onHero = c(0xFFFFF9EC)
    )

    @Test
    fun themeEmerald() = themeShot("hi-theme-emerald.png", emerald)

    @Test
    fun themeNavy() = themeShot("hi-theme-navy.png", navy)

    @Test
    fun themeBurgundy() = themeShot("hi-theme-burgundy.png", burgundy)

    @Test
    fun themeMidnight() = themeShot("hi-theme-midnight.png", midnight, dark = true)

    @Test
    fun darkHome() = shot("hi-home-dark.png") {
        HomeScreen(Governorates.default, ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {})
    }

    @Test
    fun darkMushaf() = shot("hi-mushaf-dark.png") {
        QuranScreen(onSelectTab = {}, initialPage = 31)
    }

    @Test
    fun prayerDark() = shot("hi-prayer-dark.png") {
        val g = Governorates.default
        PrayerScreen(PrayerUiState(governorate = g, enabled = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"), remindBefore = true, adhanOn = true),
            ZonedDateTime.of(2026, 12, 15, 10, 49, 0, 0, PrayerCalc.ZONE), {}, {}, {}, {})
    }

    @Test
    fun adhkarDark() = shot("hi-adhkar-dark.png") { AdhkarScreen(onSelectTab = {}, startCategory = "prayer") }

    @Test
    fun tasmeeDark() = shot("hi-tasmee-dark.png") { TasmeeScreen(onBack = {}, initialPage = 31, previewPos = 14, previewWrong = setOf(6)) }

    @Test
    fun adhkarIndexDark() = shot("hi-adhkar-index-dark.png") {
        val context = LocalContext.current
        remember(context) { CustomAdhkar.save(context, listOf(CustomAdhkar.Entry(1, "سبحان الله", 100))) }
        AdhkarScreen(onSelectTab = {})
    }

    @Test
    fun settingsDark() = shot("hi-settings-dark.png") { SettingsScreen(onBack = {}) }

    @Test
    fun tasbeehDark() = shot("hi-tasbeeh-dark.png") { TasbeehScreen(onBack = {}) }

    @Test
    fun adhkarIndexShot() = shot("hi-adhkar-index.png") {
        val context = LocalContext.current
        remember(context) { CustomAdhkar.save(context, listOf(CustomAdhkar.Entry(1, "سبحان الله", 100))) }
        AdhkarScreen(onSelectTab = {})
    }

    @Test
    fun adhkarMineReader() = shot("hi-adhkar-mine.png") {
        val context = LocalContext.current
        remember(context) { CustomAdhkar.save(context, listOf(CustomAdhkar.Entry(1, "سبحان الله", 100))) }
        AdhkarScreen(onSelectTab = {}, startCategory = "mine")
    }

    @Test
    fun tasbeehZero() = shot("hi-tasbeeh.png") { TasbeehScreen(onBack = {}) }

    @Test
    fun mushaf50() = shot("hi-mushaf50.png") { QuranScreen(onSelectTab = {}, initialPage = 50) }

    @Test
    fun tasmee50() = shot("hi-tasmee50.png") { TasmeeScreen(onBack = {}, initialPage = 50, previewPos = 30, previewWrong = setOf(12)) }
    @Test
    fun tasmeeSetup() = shot("hi-tasmee-setup.png") { TasmeeScreen(onBack = {}) }

    @Test
    fun tasmeeSetupOffline() = shot("hi-tasmee-setup-offline.png") {
        TasmeeScreen(onBack = {}, previewModel = com.almuslim.app.speech.OfflineModel.State.Absent)
    }

    @Test
    fun tasmeeDownloading() = shot("hi-tasmee-downloading.png") {
        TasmeeScreen(onBack = {}, previewModel = com.almuslim.app.speech.OfflineModel.State.Downloading(44_000_000L, 104_351_896L))
    }

    @Test
    fun tasmeeVoice() = shot("hi-tasmee-voice.png") {
        TasmeeScreen(
            onBack = {}, initialPage = 31,
            previewSaid = "الحج أشهر معلومات فمن فرض الحج فلا رفث ولا فسوق ولا جدال في الحج",
            previewModel = com.almuslim.app.speech.OfflineModel.State.Ready
        )
    }

    @Test
    fun khatmaSheet() = shot("hi-mushaf-khatma.png") {
        val context = LocalContext.current
        remember(context) {
            val prefs = Settings(context)
            prefs.lastPage = 31
            prefs.khatmaDaily = 4
            prefs.khatmaStartPage = 1
            prefs.khatmaStartDay = java.time.LocalDate.now().minusDays(2).toEpochDay()
        }
        QuranScreen(onSelectTab = {}, initialPage = 31, previewSheet = "khatma")
    }

    @Test
    fun tasmeeSurahList() = shot("tasmee-list.png") {
        TasmeeScreen(onBack = {})
    }

    @Test
    fun tasmeeBlankSurahs() {
        for ((n, slug) in listOf(79 to "naziat", 1 to "fatiha", 18 to "kahf", 36 to "yasin", 55 to "rahman", 67 to "mulk")) {
            shot("tasmee-zero-" + slug + ".png") {
                val c = LocalContext.current
                val page = remember(n) { com.almuslim.app.data.Quran.surahStartPage(c)[n] ?: 1 }
                TasmeeScreen(onBack = {}, initialPage = page, previewSurah = n, previewStarted = true, previewPos = 0)
            }
            shot("tasmee-two-" + slug + ".png") {
                val c = LocalContext.current
                val page = remember(n) { com.almuslim.app.data.Quran.surahStartPage(c)[n] ?: 1 }
                TasmeeScreen(onBack = {}, initialPage = page, previewSurah = n, previewStarted = true, previewPos = 2)
            }
        }
    }

    @Test
    fun marksSheet() = shot("hi-mushaf-marks.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).bookmarks = setOf(31, 50, 100) }
        QuranScreen(onSelectTab = {}, initialPage = 31, previewSheet = "marks")
    }



    private fun sheetShot(name: String, sheet: String, page: Int = 31, dark: Boolean = false) {
        androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("almuslim", 0).edit().clear().commit()
        AlColors.dark = dark
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            AlMuslimTheme {
                val context = LocalContext.current
                remember(context) {
                    val prefs = Settings(context)
                    prefs.lastPage = page
                    prefs.khatmaDaily = 4
                    prefs.khatmaStartPage = 1
                    prefs.khatmaStartDay = java.time.LocalDate.now().minusDays(2).toEpochDay()
                    prefs.bookmarks = setOf(31, 50, 100)
                }
                QuranScreen(onSelectTab = {}, initialPage = page, previewSheet = sheet)
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        val decor: View = dialog?.window?.decorView ?: activity.window.decorView
        val width = 1080
        val height = 2400
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST)
        )
        val w = if (decor.measuredWidth > 0) decor.measuredWidth else width
        val h = if (decor.measuredHeight > 0) decor.measuredHeight else height
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.rgb(248, 243, 231))
        decor.draw(canvas)
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHEET " + name + " dialog=" + (dialog != null) + " " + w + "x" + h)
    }

    @Test
    fun sheetKhatma() = sheetShot("sheet-khatma.png", "khatma")

    @Test
    fun sheetMarks() = sheetShot("sheet-marks.png", "marks")

    @Test
    fun sheetIndex() = sheetShot("sheet-index.png", "index")

    @Test
    fun sheetMore() = sheetShot("sheet-more.png", "more")

    @Test
    fun mushafBaqarah19() = shot("mushaf-baqarah-p3.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).quranFontSize = 19 }
        QuranScreen(onSelectTab = {}, initialPage = 3)
    }

    @Test
    fun mushafBaqarah23() = shot("mushaf-baqarah-23.png") {
        val context = LocalContext.current
        remember(context) { Settings(context).quranFontSize = 23 }
        QuranScreen(onSelectTab = {}, initialPage = 2)
    }

    @Test
    fun adhkarResume() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        com.almuslim.app.data.AdhkarState.record(ctx, "evening", 20, 27)
        shot("hi-adhkar-resume.png") { AdhkarScreen(onSelectTab = {}, startCategory = "evening") }
    }

    @Test
    fun adhkarSettings() = shot("hi-adhkar-settings.png") { com.almuslim.app.ui.AdhkarSettingsScreen(onBack = {}) }

    @Test
    fun adhkarClickPref() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SOUND_EFFECTS_ENABLED, 0)
        val st = com.almuslim.app.data.Settings(ctx)
        st.adhkarClick = "on"
        org.junit.Assert.assertTrue("on must click even with system touch sounds off", st.adhkarClickOn(ctx))
        st.adhkarClick = "off"
        org.junit.Assert.assertFalse("off must stay silent", st.adhkarClickOn(ctx))
        st.adhkarClick = "auto"
        org.junit.Assert.assertFalse("auto follows the system setting", st.adhkarClickOn(ctx))
    }

    @Test
    fun mushafImageP5() = shot("hi-mushaf-p5.png") { com.almuslim.app.ui.MushafImagePage(page = 5, demo = "word:2:25:3") }

    @Test
    fun mushafScreenP1() = shot("screen-p1.png") { com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 1) }

    @Test
    fun mushafScreenP5() = shot("screen-p5.png") { com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 5) }

    @Test
    fun mushafScreenP77() = shot("screen-p77.png") { com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 77) }

    @Test
    fun mushafScreenP517() = shot("screen-p517.png") { com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 517) }

    @Test
    fun mushafScreenP604() = shot("screen-p604.png") { com.almuslim.app.ui.QuranScreen(onSelectTab = {}, initialPage = 604) }
}
