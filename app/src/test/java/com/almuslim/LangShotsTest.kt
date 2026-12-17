package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.data.Governorate
import com.almuslim.app.data.Strings
import com.almuslim.app.prayer.CalcMethods
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** ريندرز شاشة الرئيسية والمواقيت بعد توصيل اللغات. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class LangShotsTest {

    private fun shot(name: String, code: String, content: @Composable () -> Unit) {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        Strings.set(activity, Strings.Lang.entries.first { it.code == code })
        PrayerCalc.ZONE = ZoneId.of("Asia/Riyadh")
        activity.setContent { AlMuslimTheme { content() } }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        val decor: View = activity.window.decorView
        val w = 1080
        val h = 2400
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun home(name: String, code: String) {
        val t = ZonedDateTime.now(ZoneId.of("Asia/Riyadh"))
        shot(name, code) {
            com.almuslim.app.ui.HomeScreen(
                governorate = Governorate("مكة المكرمة", 21.4225, 39.8262),
                now = t,
                placeLabel = "مكة المكرمة · السعودية",
                onOpenPrayer = {},
                onSelectTab = {},
                onOpenSettings = {},
                method = CalcMethods.byId("umm_alqura")
            )
        }
    }

    @Test fun homeArabic() = home("lang-home-ar.png", "ar")
    @Test fun homeEnglish() = home("lang-home-en.png", "en")
    @Test fun homeFrench() = home("lang-home-fr.png", "fr")
    @Test fun homeTurkish() = home("lang-home-tr.png", "tr")

    @Test
    fun prayerEnglish() {
        val t = ZonedDateTime.now(ZoneId.of("Asia/Riyadh"))
        shot("lang-prayer-en.png", "en") {
            PrayerScreen(
                state = PrayerUiState(governorate = Governorate("مكة المكرمة", 21.4225, 39.8262), calcMethodId = "umm_alqura"),
                now = t,
                placeLabel = "مكة المكرمة · السعودية",
                onTogglePrayer = {}, onToggleRemindBefore = {}, onSelectGovernorate = {},
                onSelectTab = {}, onSelectMethod = {}, onOpenSettings = {}, onDetectLocation = {}
            )
        }
    }
}
