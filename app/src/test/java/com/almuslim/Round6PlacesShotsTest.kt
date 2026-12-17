package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import com.almuslim.app.data.Governorate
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

/** ريندرز الدول والمدن: شاشة اختيار الدولة + مواقيت مكة ولندن والقاهرة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class Round6PlacesShotsTest {

    private var zoneForShot: String? = null

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        zoneForShot?.let { PrayerCalc.ZONE = ZoneId.of(it) }
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = dark }
        activity.setContent {
            // المنطقة الزمنية بتتظبط جوّه الكومبوزيشن كمان، لأن MainActivity بيرجّعها للقاهرة
            zoneForShot?.let { PrayerCalc.ZONE = ZoneId.of(it) }
            AlMuslimTheme { content() }
        }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        val decor: View = activity.window.decorView
        val w = 1080
        val h = 2400
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        decor.draw(canvas)
        val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        if (dlg != null && dlg.isShowing) {
            val dv = dlg.window?.decorView
            if (dv != null) {
                dv.measure(
                    View.MeasureSpec.makeMeasureSpec(w * 95 / 100, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(h * 95 / 100, View.MeasureSpec.AT_MOST)
                )
                dv.layout(0, 0, dv.measuredWidth, dv.measuredHeight)
                repeat(6) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
                canvas.save()
                canvas.translate((w - dv.measuredWidth) / 2f, (h - dv.measuredHeight) / 2f)
                dv.draw(canvas)
                canvas.restore()
            }
        }
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun prayer(name: String, city: Governorate, zone: String, method: String, label: String = "") {
        zoneForShot = zone
        val t = ZonedDateTime.now(ZoneId.of(zone))
        shot(name, dark = false) {
            PrayerScreen(
                state = PrayerUiState(governorate = city, calcMethodId = method),
                placeLabel = label,
                now = t,
                onTogglePrayer = {},
                onToggleRemindBefore = {},
                onSelectGovernorate = {},
                onSelectTab = {},
                onSelectMethod = {},
                onOpenSettings = {},
                onDetectLocation = {}
            )
        }
    }

    @Test
    fun countryPicker() {
        shot("r7-country-picker.png", dark = false) {
            com.almuslim.app.prayer.GovernorateDialogHost(
                show = mutableStateOf(true),
                current = "الغربية",
                onSelect = {},
                onDetectLocation = {},
                onSelectPlace = { _, _ -> },
                currentIso = "EG",
                initialIso = ""
            )
        }
    }

    @Test
    fun cityPicker() {
        shot("r7-city-picker.png", dark = false) {
            com.almuslim.app.prayer.GovernorateDialogHost(
                show = mutableStateOf(true),
                current = "الغربية",
                onSelect = {},
                onDetectLocation = {},
                onSelectPlace = { _, _ -> },
                currentIso = "EG",
                initialIso = "EG"
            )
        }
    }

    @Test
    fun citiesArabic() {
        shot("r7-cities-sa.png", dark = false) {
            com.almuslim.app.prayer.GovernorateDialogHost(
                show = mutableStateOf(true),
                current = "مكة المكرمة",
                onSelect = {},
                onDetectLocation = {},
                onSelectPlace = { _, _ -> },
                currentIso = "SA",
                initialIso = "SA"
            )
        }
    }

    @Test
    fun homePlace() {
        zoneForShot = "Asia/Riyadh"
        val t = ZonedDateTime.now(ZoneId.of("Asia/Riyadh"))
        shot("r7-home-place.png", dark = false) {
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

    @Test
    fun makkah() = prayer("r7-times-makkah.png", Governorate("مكة المكرمة", 21.4225, 39.8262), "Asia/Riyadh", "umm_alqura", "مكة المكرمة · السعودية")

    @Test
    fun london() = prayer("r7-times-london.png", Governorate("London", 51.5074, -0.1278), "Europe/London", "mwl")

    @Test
    fun cairo() = prayer("r7-times-cairo.png", Governorate("القاهرة", 30.0444, 31.2357), "Africa/Cairo", "egypt")
}
