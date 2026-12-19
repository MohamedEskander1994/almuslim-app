package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.almuslim.app.ui.AlMuslimTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/** معاينة كارت الصلاة بخمس سماوات (فجر/ظهر/عصر/مغرب/عشاء) — رندر بس. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SkyCardPreviewTest {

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

    private fun render(name: String, sky: Sky) {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize().background(Color(0xFFF7EFDD))) {
                        Column(Modifier.padding(16.dp)) {
                            Spacer(Modifier.height(20.dp))
                            SkyPrayerCard(sky)
                        }
                    }
                }
            }
        }
        shot(activity, name)
    }

    @Test fun fajr() = render("sky-fajr.png", fajrSky)
    @Test fun dhuhr() = render("sky-dhuhr.png", dhuhrSky)
    @Test fun asr() = render("sky-asr.png", asrSky)
    @Test fun maghrib() = render("sky-maghrib.png", maghribSky)
    @Test fun isha() = render("sky-isha.png", ishaSky)
}

private data class Sky(
    val label: String,
    val next: String,
    val left: String,
    val top: Color, val mid: Color, val bottom: Color,
    val sun: Color, val sunY: Float, val sunX: Float, val sunAlpha: Float,
    val stars: Boolean,
    val highlight: Int
)

private val fajrSky = Sky("الفجر · ٥:١٢", "الفجر", "باقي ١ س ٢٣ د", Color(0xFF1B2450), Color(0xFF6E5A8C), Color(0xFFE8A97E), Color(0xFFFFD9A8), 0.86f, 0.5f, 0.55f, false, 0)
private val dhuhrSky = Sky("الظهر · ١١:٥٨", "الظهر", "باقي ٣ س ٤ د", Color(0xFF2E7BC4), Color(0xFF6FAEDC), Color(0xFFD9ECF7), Color(0xFFFFFFFF), 0.12f, 0.72f, 0.75f, false, 1)
private val asrSky = Sky("العصر · ٣:٤٧", "العصر", "باقي ٢ س ١٧ د", Color(0xFF3E6E9E), Color(0xFFB98A5A), Color(0xFFF0C98A), Color(0xFFFFE1A6), 0.30f, 0.28f, 0.7f, false, 2)
private val maghribSky = Sky("المغرب · ٦:٠٤", "المغرب", "باقي ٣٦ د", Color(0xFF3A2352), Color(0xFFB4532F), Color(0xFFF3A15A), Color(0xFFFFC46B), 0.74f, 0.5f, 0.85f, false, 3)
private val ishaSky = Sky("العشاء · ٧:٢٦", "العشاء", "باقي ١ س ٢٢ د", Color(0xFF070B1C), Color(0xFF122040), Color(0xFF22315C), Color(0xFFDCE6FF), 0.22f, 0.8f, 0.35f, true, 4)

@Composable
private fun SkyPrayerCard(sky: Sky) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(shape)
            .border(1.4.dp, Color(0x66FFFFFF), shape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(sky.top, sky.mid, sky.bottom)))
            // شمس/قمر
            val cx = size.width * 0.14f
            val cy = size.height * 0.54f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(sky.sun.copy(alpha = sky.sunAlpha * 0.55f), sky.sun.copy(alpha = sky.sunAlpha * 0.18f), Color.Transparent),
                    center = Offset(cx, cy), radius = size.width * 0.30f
                ),
                radius = size.width * 0.30f, center = Offset(cx, cy)
            )
            drawCircle(color = sky.sun.copy(alpha = sky.sunAlpha * 0.8f), radius = size.width * 0.038f, center = Offset(cx, cy))
            if (sky.stars) {
                val pts = listOf(0.12f to 0.22f, 0.26f to 0.5f, 0.42f to 0.16f, 0.6f to 0.38f, 0.74f to 0.14f, 0.88f to 0.44f, 0.5f to 0.62f, 0.18f to 0.7f)
                pts.forEach { (fx, fy) ->
                    drawCircle(Color(0xCCFFFFFF), radius = size.width * 0.004f, center = Offset(size.width * fx, size.height * fy))
                }
            }
            // ستارة خفيفة تحت عشان النص يبان
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0x4D000000))),
                size = size.copy(height = size.height)
            )
        }
        // لمعة زجاج فوق
        Box(
            Modifier.fillMaxWidth().height(46.dp).background(
                Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color.Transparent))
            )
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("الصلاة القادمة", fontSize = 11.sp, color = Color(0xCCFFFFFF))
                    Spacer(Modifier.height(2.dp))
                    Text(sky.label, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFE9B8))
                }
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp))
                        .background(Color(0x33FFFFFF))
                        .border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        sky.left, fontSize = 12.sp, color = Color(0xFFFFE9B8),
                        maxLines = 1, softWrap = false
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("الفجر ٥:١٢", "الظهر ١١:٥٨", "العصر ٣:٤٧", "المغرب ٦:٠٤", "العشاء ٧:٢٦")
                    .forEachIndexed { i, t ->
                        val on = i == sky.highlight
                        val selShape = RoundedCornerShape(12.dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = if (on) {
                                Modifier
                                    .clip(selShape)
                                    .background(Color(0x2EFFFFFF))
                                    .border(1.2.dp, Color(0x8CFFFFFF), selShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            } else Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(t.substringBefore(' '), fontSize = 11.sp, color = if (on) Color(0xFFFFE9B8) else Color(0xB3FFFFFF))
                            Spacer(Modifier.height(2.dp))
                            Text(
                                t.substringAfter(' '), fontSize = 13.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                color = if (on) Color(0xFFFFE9B8) else Color(0xF2FFFFFF)
                            )
                        }
                    }
            }
        }
    }
}
