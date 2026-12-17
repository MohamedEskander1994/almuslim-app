package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.almuslim.app.data.Governorates
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.durationText
import com.almuslim.app.prayer.formatTime
import com.almuslim.app.ui.AlIcons
import com.almuslim.app.ui.Text
import java.io.File
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun c(hex: Long) = Color(hex)

private data class MockStyle(
    val bg: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val accent: Color,
    val accentInk: Color,
    val heroA: Color,
    val heroB: Color,
    val onHero: Color,
    val radius: Dp,
    val nowSurface: Color,
    val nowBorder: Color?,
    val elev: Dp,
    val shadowTint: Color,
    val clay: Boolean,
    val glass: Boolean,
    val neu: Boolean
)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class Mock3DShotsTest {

    // ١) كلاي: أسطح مطفية سميكة، راديوس كبير، ظل محيط ناعم، أكسنت واحد
    private val clay = MockStyle(
        bg = c(0xFFEDE7DE), bgTop = c(0xFFF1ECE4), bgBottom = c(0xFFE4DCD1),
        surface = c(0xFFF7F2EA), ink = c(0xFF3B3128), ink2 = c(0xFF6B5B4B), ink3 = c(0xFF9C8B79),
        accent = c(0xFFB08968), accentInk = c(0xFFFFFFFF),
        heroA = c(0xFFF0E7D9), heroB = c(0xFFE3D6C3), onHero = c(0xFF3B3128),
        radius = 30.dp, nowSurface = c(0xFFF7F2EA), nowBorder = null,
        elev = 18.dp, shadowTint = c(0x4DA08C74), clay = true, glass = false, neu = false
    )

    // ٢) جلاس: ألواح شفافة ضبابية فوق تدرّج، حواف فاتحة، عمق خلف الهيرو
    private val glass = MockStyle(
        bg = c(0xFF2A3550), bgTop = c(0xFF41548A), bgBottom = c(0xFF0E1322),
        surface = c(0x3DFFFFFF), ink = c(0xFFF6F8FF), ink2 = c(0xFFD3DAEC), ink3 = c(0xFFAEB9D2),
        accent = c(0xFF7FE3FF), accentInk = c(0xFF06222B),
        heroA = c(0x52FFFFFF), heroB = c(0x14FFFFFF), onHero = c(0xFFF6F8FF),
        radius = 26.dp, nowSurface = c(0x40FFFFFF), nowBorder = c(0x59FFFFFF),
        elev = 12.dp, shadowTint = c(0x66040A18), clay = false, glass = true, neu = false
    )

    // ٣) نيومورفيك: نفس لون الخلفية، ظل فاتح وظل غامق، أكسنت واحد للحالة النشطة
    private val neu = MockStyle(
        bg = c(0xFFE8EDF3), bgTop = c(0xFFEDF1F6), bgBottom = c(0xFFE1E7EF),
        surface = c(0xFFE8EDF3), ink = c(0xFF2B3542), ink2 = c(0xFF5B6B80), ink3 = c(0xFF8C9AAC),
        accent = c(0xFF3B6FF6), accentInk = c(0xFFFFFFFF),
        heroA = c(0xFFE8EDF3), heroB = c(0xFFE8EDF3), onHero = c(0xFF2B3542),
        radius = 26.dp, nowSurface = c(0xFFE8EDF3), nowBorder = null,
        elev = 0.dp, shadowTint = c(0x00000000), clay = false, glass = false, neu = true
    )

    private fun shot(name: String, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { content() }
        shadowOf(Looper.getMainLooper()).idle()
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
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun clayMock() = shot("mock3d-clay.png") { MockHome(clay) }

    @Test
    fun glassMock() = shot("mock3d-glass.png") { MockHome(glass) }

    @Test
    fun neuMock() = shot("mock3d-neu.png") { MockHome(neu) }
}

/** سطح ثلاثي الأبعاد: ظل ناعم للكلاي/الجلاس، وظلّين متقابلين للنيومورفيك. */
@Composable
private fun Mock3DSurface(
    s: MockStyle,
    shape: Shape,
    fill: Color,
    border: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        if (s.neu) {
            Box(
                Modifier.matchParentSize().offset(x = 7.dp, y = 7.dp).clip(shape).background(c(0xFFC4CFDC))
            )
            Box(
                Modifier.matchParentSize().offset(x = (-7).dp, y = (-7).dp).clip(shape).background(c(0xFFFFFFFF))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (s.neu) Modifier
                    else Modifier.shadow(s.elev, shape, clip = false, ambientColor = s.shadowTint, spotColor = s.shadowTint)
                )
                .clip(shape)
                .background(fill)
                .then(
                    if (s.glass) Modifier.background(
                        Brush.linearGradient(listOf(c(0x2EFFFFFF), c(0x05FFFFFF)))
                    ) else Modifier
                )
                .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
        ) { content() }
    }
}

@Composable
private fun MockHome(s: MockStyle) {
    val gharbia = Governorates.all.first { it.name == "الغربية" }
    val now = remember { ZonedDateTime.now(PrayerCalc.ZONE) }
    val (current, next) = remember { PrayerCalc.currentAndNext(now, gharbia.lat, gharbia.lng) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(s.bgTop, s.bgBottom)))
                .padding(horizontal = 18.dp)
                .padding(top = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "المُسْلِم", color = s.ink, fontWeight = FontWeight.Bold,
                        fontSize = androidx.compose.ui.unit.TextUnit(23f, androidx.compose.ui.unit.TextUnitType.Sp)
                    )
                    Text(
                        "الصلاة والقرآن والأذكار", color = s.ink3,
                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MockIconButton(s, AlIcons.moon)
                    MockIconButton(s, AlIcons.gear)
                }
            }
            Spacer(Modifier.height(14.dp))

            // الهيرو
            Mock3DSurface(
                s = s,
                shape = RoundedCornerShape(s.radius + 6.dp),
                fill = if (s.neu) s.surface else s.heroA,
                border = if (s.glass) c(0x4DFFFFFF) else null,
                modifier = Modifier.fillMaxWidth().height(108.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(s.heroA, s.heroB)))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Mock3DSurface(
                                s = s,
                                shape = RoundedCornerShape(s.radius - 4.dp),
                                fill = if (s.glass) c(0x33FFFFFF) else if (s.neu) c(0xFFE8EDF3) else c(0xFFFFFFFF),
                                border = if (s.glass) c(0x40FFFFFF) else null,
                                modifier = Modifier.width(150.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text("٥ رجب ١٤٤٨ هـ", color = s.ink, fontWeight = FontWeight.Bold)
                                    Text(
                                        "الغربية", color = if (s.glass) s.ink2 else s.ink3,
                                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
                                color = s.onHero, fontWeight = FontWeight.Bold,
                                fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MockPrayerCard(
                    s, "الصلاة الآن", current.label, formatTime(current.at),
                    "منذ " + durationText(ChronoUnit.MINUTES.between(current.at, now)),
                    highlighted = false, modifier = Modifier.weight(1f)
                )
                MockPrayerCard(
                    s, "الصلاة القادمة", next.label, formatTime(next.at),
                    "تبقى " + durationText(ChronoUnit.MINUTES.between(now, next.at)),
                    highlighted = true, modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))

            val circles = listOf(
                "الصلاة" to AlIcons.mosque, "القرآن" to AlIcons.quran, "الحديث" to AlIcons.hadith,
                "الأذكار" to AlIcons.bookopen, "المسبحة" to AlIcons.flag, "التسميع" to AlIcons.mark,
                "القبلة" to AlIcons.qibla, "المكتبة" to AlIcons.layers
            )
            circles.chunked(4).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    rowItems.forEach { (label, icon) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Mock3DSurface(
                                s = s,
                                shape = if (s.glass) CircleShape else RoundedCornerShape(s.radius - 2.dp),
                                fill = if (s.glass) c(0x2EFFFFFF) else s.surface,
                                border = if (s.glass) c(0x40FFFFFF) else null,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, tint = s.accent, modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                label, color = s.ink2,
                                style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Mock3DSurface(
                s = s,
                shape = RoundedCornerShape(s.radius),
                fill = if (s.glass) c(0x33FFFFFF) else s.surface,
                border = if (s.glass) c(0x40FFFFFF) else null,
                modifier = Modifier.fillMaxWidth().height(154.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ابدأ رحلتك مع القرآن", color = s.ink, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "واقف عند صفحة ١ من ٦٠٤ · سورة الفاتحة", color = s.ink3,
                                style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                            )
                        }
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(s.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(AlIcons.quran, contentDescription = null, tint = s.accent, modifier = Modifier.size(20.dp)) }
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(10.dp, RoundedCornerShape(s.radius - 6.dp), clip = false, ambientColor = s.accent.copy(alpha = 0.5f), spotColor = s.accent.copy(alpha = 0.5f))
                            .clip(RoundedCornerShape(s.radius - 6.dp))
                            .background(Brush.verticalGradient(listOf(s.accent, s.accent.copy(alpha = 0.82f))))
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("ابدأ الآن", color = s.accentInk, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Mock3DSurface(
                s = s,
                shape = RoundedCornerShape(topStart = s.radius, topEnd = s.radius),
                fill = if (s.glass) c(0x2EFFFFFF) else s.surface,
                border = if (s.glass) c(0x33FFFFFF) else null,
                modifier = Modifier.fillMaxWidth().height(72.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(
                        "الرئيسية" to AlIcons.home, "الصلاة" to AlIcons.mosque, "القرآن" to AlIcons.quran,
                        "الأذكار" to AlIcons.bookopen, "الإذاعة" to AlIcons.radio
                    ).forEachIndexed { index, (label, icon) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                icon, contentDescription = null,
                                tint = if (index == 0) s.accent else s.ink3, modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                label, color = if (index == 0) s.accent else s.ink3,
                                style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MockIconButton(s: MockStyle, icon: ImageVector) {
    Mock3DSurface(
        s = s,
        shape = CircleShape,
        fill = if (s.glass) c(0x2EFFFFFF) else s.surface,
        border = if (s.glass) c(0x40FFFFFF) else null,
        modifier = Modifier.size(44.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = s.ink2, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun MockPrayerCard(
    s: MockStyle,
    label: String,
    name: String,
    time: String,
    note: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(s.radius)
    Mock3DSurface(
        s = s,
        shape = shape,
        fill = if (highlighted) s.surface else s.nowSurface,
        border = if (highlighted) (if (s.glass) c(0x33FFFFFF) else null) else s.nowBorder,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(
                label, color = s.ink3,
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                name, color = s.ink, fontWeight = FontWeight.Bold,
                fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                time, color = s.accent, fontWeight = FontWeight.Bold,
                fontSize = androidx.compose.ui.unit.TextUnit(19f, androidx.compose.ui.unit.TextUnitType.Sp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                note, color = s.ink3,
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium
            )
        }
    }
}
