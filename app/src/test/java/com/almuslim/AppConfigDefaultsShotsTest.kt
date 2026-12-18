package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.data.Governorates
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import java.time.ZonedDateTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * إثبات بصري لدفعة «افتراضيات الصلاة والقرآن»:
 * نفس الشاشة قبل ما اللوحة تنشر افتراضيات، وبعدها.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppConfigDefaultsShotsTest {

    private val doc = """
        {
          "version": 9,
          "defaults": {
            "calc_method": "umm_alqura",
            "asr_hanafi": true,
            "enabled": ["fajr", "dhuhr", "asr", "maghrib", "isha"],
            "remind_minutes": 20,
            "adhan_on": true,
            "adhan_sound": "short",
            "quran_reciter": "Husary_128kbps",
            "quran_font_size": 24,
            "mushaf_image_pages_v2": true,
            "mushaf_paper": "cream",
            "tafsir_slug": "ar-tafsir-ibn-kathir",
            "library_font_size": 22,
            "hadith_font_size": 20,
            "khatma_start_page": 42
          },
          "reciters": [
            {"key": "Alafasy_128kbps", "label": "مشاري العفاسي", "on": true},
            {"key": "Husary_128kbps", "label": "محمود خليل الحصري", "on": true},
            {"key": "Minshawy_Murattal_128kbps", "label": "محمد صديق المنشاوي", "on": true},
            {"key": "Abdul_Basit_Murattal_192kbps", "label": "عبدالباسط عبدالصمد", "on": false},
            {"key": "Abdurrahmaan_As-Sudais_192kbps", "label": "عبدالرحمن السديس", "on": false}
          ],
          "papers": [
            {"key": "white", "label": "أبيض ناصع", "on": true},
            {"key": "cream", "label": "ورق كريمي", "on": true},
            {"key": "parchment", "label": "ورق دافئ", "on": false}
          ]
        }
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
        val height = 4200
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

    @Composable
    private fun prayer(settings: Settings) {
        PrayerScreen(
            state = PrayerUiState(
                governorate = Governorates.all.first { it.name == "الغربية" },
                enabled = settings.enabled,
                remindBefore = settings.remindBefore,
                remindMinutes = settings.remindBeforeMinutes,
                adhanOn = settings.adhanOn,
                calcMethodId = settings.calcMethodId,
                asrHanafi = settings.asrHanafi
            ),
            now = ZonedDateTime.now(PrayerCalc.ZONE),
            onTogglePrayer = {},
            onToggleRemindBefore = {},
            onSelectGovernorate = {},
            onSelectTab = {}
        )
    }

    @Test
    fun prayerBeforeDefaults() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        com.almuslim.app.data.AppConfig.resetForTest()
        val settings = Settings(ctx)
        println("CFG before: method=" + settings.calcMethodId + " remind=" + settings.remindBeforeMinutes +
            " asr=" + settings.asrHanafi + " reciter=" + settings.quranReciter + " qfont=" + settings.quranFontSize +
            " paper=" + settings.mushafPaper + " tafsir=" + settings.tafsirSlug)
        println("CFG before reciters=" + com.almuslim.app.data.AppConfig.reciters(ctx).size +
            " papers=" + com.almuslim.app.data.AppConfig.papers(ctx).size)
        shot("cfg-prayer-before.png") { prayer(settings) }
    }

    @Test
    fun prayerAfterDefaults() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(doc)
        com.almuslim.app.data.AppConfig.applyDefaults(ctx)
        val settings = Settings(ctx)
        println("CFG after: method=" + settings.calcMethodId + " remind=" + settings.remindBeforeMinutes +
            " asr=" + settings.asrHanafi + " reciter=" + settings.quranReciter + " qfont=" + settings.quranFontSize +
            " paper=" + settings.mushafPaper + " tafsir=" + settings.tafsirSlug + " libfont=" + settings.libraryFontSize +
            " hadfont=" + settings.hadithFontSize + " sound=" + settings.adhanSound + " khatmaStart=" + settings.khatmaStartPage)
        println("CFG after reciters=" + com.almuslim.app.data.AppConfig.reciters(ctx).size +
            " papers=" + com.almuslim.app.data.AppConfig.papers(ctx).size +
            " tafsir=" + com.almuslim.app.data.AppConfig.tafsirEditions(ctx).size)
        shot("cfg-prayer-after.png") { prayer(settings) }
    }

    @Test
    fun defaultsRespectUserChoice() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(doc)
        com.almuslim.app.data.AppConfig.applyDefaults(ctx)
        // المستخدم بيغيّر حاجة بنفسه
        Settings(ctx).remindBeforeMinutes = 5
        Settings(ctx).quranReciter = "MaherAlMuaiqly128kbps"
        // نسخة جديدة من اللوحة بتغيّر نفس الافتراضيات
        com.almuslim.app.data.AppConfig.useForTest(doc.replace("\"version\": 9", "\"version\": 10")
            .replace("\"remind_minutes\": 20", "\"remind_minutes\": 30")
            .replace("\"Husary_128kbps\", \"label\"", "\"Hudhaify_128kbps\", \"label\""))
        com.almuslim.app.data.AppConfig.applyDefaults(ctx)
        val s = Settings(ctx)
        println("CFG keep: remind=" + s.remindBeforeMinutes + " (لازم 5) reciter=" + s.quranReciter +
            " (لازم MaherAlMuaiqly128kbps) method=" + s.calcMethodId + " (لازم umm_alqura من النسخة الجديدة)")
    }
}
