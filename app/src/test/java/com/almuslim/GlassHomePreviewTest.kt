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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import com.almuslim.app.ui.AlIcons
import com.almuslim.app.ui.AlMuslimTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * معاينة شكل «الزجاج» للرئيسية — رندر بس، مش مستخدمة في التطبيق.
 * بتترسم بنفس محتوى الرئيسية الحقيقية عشان يبان الفرق في الخامات.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class GlassHomePreviewTest {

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

    private fun render(name: String, dark: Boolean, style: Int = 0) {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    GlassHome(dark, style)
                }
            }
        }
        shot(activity, name)
    }

    @Test fun glassDay() = render("glass-home-day.png", false)

    @Test fun glassNight() = render("glass-home-night.png", true)

    @Test fun luxDay() = render("glass-lux-day.png", false, 1)

    @Test fun luxNight() = render("glass-lux-night.png", true, 1)

    @Test fun crystalDay() = render("glass-crystal-day.png", false, 2)

    @Test fun crystalNight() = render("glass-crystal-night.png", true, 2)
}

private data class GlassPal(
    val top: Color, val bottom: Color,
    val blob1: Color, val blob2: Color,
    val ink: Color, val ink2: Color,
    val gold: Color,
    val fill: Color, val fill2: Color,
    val border: Color, val highlight: Color,
    val dark: Boolean
)

private val dayPal = GlassPal(
    top = Color(0xFFFBF3E1), bottom = Color(0xFFDCC59B),
    blob1 = Color(0x99C89A2E), blob2 = Color(0x8C5E9E7C),
    ink = Color(0xFF2C2318), ink2 = Color(0xFF6B5A44),
    gold = Color(0xFF9A6E1E),
    fill = Color(0xA6FFFFFF), fill2 = Color(0x66FFFFFF),
    border = Color(0xCCFFFFFF), highlight = Color(0xFFFFFFFF),
    dark = false
)

private val nightPal = GlassPal(
    top = Color(0xFF0B1424), bottom = Color(0xFF050A14),
    blob1 = Color(0x66C8A24A), blob2 = Color(0x66407A62),
    ink = Color(0xFFF4EFE3), ink2 = Color(0xFFB9B3A6),
    gold = Color(0xFFE7C179),
    fill = Color(0x24FFFFFF), fill2 = Color(0x14FFFFFF),
    border = Color(0x3DFFFFFF), highlight = Color(0x66FFFFFF),
    dark = true
)

@Composable
private fun GlassHome(dark: Boolean, style: Int = 0) {
    fun g(v: Int) = if (style >= 1) (v * 0.55f).dp else v.dp
    val p = if (dark) nightPal else dayPal
    Box(Modifier.fillMaxSize()) {
        // خلفية متدرّجة فيها بقع لون بتشفّ من ورا الزجاج
        Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.top, p.bottom)))
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .align(Alignment.TopCenter)
                .background(Brush.radialGradient(listOf(p.blob1, Color.Transparent), radius = 700f))
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.radialGradient(listOf(p.blob2, Color.Transparent), radius = 800f))
        )

        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(top = 380.dp)
                .background(Brush.radialGradient(listOf(if (dark) Color(0x4DE7C179) else Color(0x66E0B75A), Color.Transparent), radius = 620f))
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(top = 900.dp)
                .background(Brush.radialGradient(listOf(if (dark) Color(0x33FFFFFF) else Color(0x59FFFFFF), Color.Transparent), radius = 560f))
        )
        if (style >= 1) {
            Box(
                Modifier.fillMaxWidth().height(520.dp).padding(top = 120.dp).background(
                    Brush.radialGradient(
                        listOf(if (dark) Color(0x66C8A24A) else Color(0x8CD8AE55), Color.Transparent),
                        radius = 700f
                    )
                )
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = g(18), bottom = g(18))
        ) {
            // الترويسة
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("المُسْلِم", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.weight(1f))
                GlassCircle(p, AlIcons.gear)
                Spacer(Modifier.width(8.dp))
                GlassCircle(p, if (dark) AlIcons.sun else AlIcons.moon)
            }

            Spacer(Modifier.height(g(16)))
            // آية + تاريخ هجري
            GlassCard(p, radius = 22, pad = 16, style = style) {
                val ctx0 = androidx.compose.ui.platform.LocalContext.current
                val naskh = androidx.compose.runtime.remember(ctx0) {
                    androidx.compose.ui.text.font.FontFamily(
                        androidx.compose.ui.text.font.Font("fonts/amiri-regular.ttf", assetManager = ctx0.assets)
                    )
                }
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
                        fontSize = 25.sp, lineHeight = 44.sp, color = p.gold, textAlign = TextAlign.Center,
                        fontFamily = naskh, modifier = Modifier.padding(top = 16.dp, bottom = 2.dp)
                    )
                    Spacer(Modifier.height(g(6)))
                    Text("٢٩ جمادى الآخرة ١٤٤٧ · السبت", fontSize = 12.sp, color = p.ink2)
                }
            }

            Spacer(Modifier.height(g(14)))
            // كارت الصلاة
            GlassCard(p, radius = 24, pad = 16, style = style) {
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("الصلاة القادمة", fontSize = 11.sp, color = p.ink2)
                            Spacer(Modifier.height(g(2)))
                            Text("العصر · ٣:٤٧ م", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(14.dp)).background(p.fill2)
                                .border(1.dp, p.border, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text("باقي ١ س ٢٣ د", fontSize = 12.sp, color = p.gold) }
                    }
                    Spacer(Modifier.height(g(14)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("الفجر ٥:١٢", "الظهر ١١:٥٨", "العصر ٣:٤٧", "المغرب ٦:٠٤", "العشاء ٧:٢٦").forEachIndexed { i, t ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(t.substringBefore(' '), fontSize = 11.sp, color = p.ink2)
                                Spacer(Modifier.height(g(2)))
                                Text(t.substringAfter(' '), fontSize = 13.sp, fontWeight = if (i == 2) FontWeight.Bold else FontWeight.Medium, color = if (i == 2) p.gold else p.ink)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(g(16)))
            // دواير الرئيسية — من نفس مصدر الرئيسية الحقيقية (ترتيب اللوحة/الكود)
            val ctxC = androidx.compose.ui.platform.LocalContext.current
            val circles = androidx.compose.runtime.remember(ctxC) { com.almuslim.app.data.AppConfig.circles(ctxC) }
            circles.chunked(4).forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) Spacer(Modifier.height(g(14)))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { e ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
                            Box(
                                Modifier.size(64.dp).clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                if (dark) Color(0x2EFFFFFF) else Color(0xD9FFFFFF),
                                                if (dark) Color(0x12FFFFFF) else Color(0x80FFFFFF)
                                            )
                                        )
                                    )
                                    .border(
                                        if (style >= 1) 2.dp else 1.4.dp,
                                        Brush.verticalGradient(
                                            listOf(
                                                if (dark) Color(0x8CFFFFFF) else Color(0xFFFFFFFF),
                                                if (dark) Color(0x1AFFFFFF) else Color(0x33FFFFFF)
                                            )
                                        ),
                                        CircleShape
                                    )
                                    .then(
                                        if (style >= 1) Modifier.padding(3.dp).border(
                                            1.dp,
                                            Brush.verticalGradient(listOf(Color(0x80C8A24A), Color(0x26C8A24A))),
                                            CircleShape
                                        ).padding(1.dp) else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(id = previewObjIcon(e.key)),
                                    contentDescription = e.label,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                            Spacer(Modifier.height(g(5)))
                            Text(
                                com.almuslim.app.data.Strings.t(e.label),
                                fontSize = 11.sp, color = p.ink, fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(g(16)))
            // الأذكار
            GlassCard(p, radius = 22, pad = 14, style = style) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("أذكار الصباح", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Spacer(Modifier.height(g(3)))
                        Text("١٧ ذكر · ابدأ", fontSize = 11.sp, color = p.ink2)
                    }
                    Icon(AlIcons.layers, null, tint = p.gold, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(g(10)))
            // القراءة
            GlassCard(p, radius = 22, pad = 14, style = style) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("اقرأ من المصحف", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Spacer(Modifier.height(g(3)))
                        Text("البقرة · صفحة ١٢", fontSize = 11.sp, color = p.ink2)
                    }
                    Icon(AlIcons.quran, null, tint = p.gold, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.weight(1f))
            // الشريط السفلي
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(p.fill, p.fill2)))
                    .border(1.dp, p.border, RoundedCornerShape(24.dp))
                    .padding(vertical = 12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("الرئيسية" to AlIcons.home, "الصلاة" to AlIcons.mosque, "القرآن" to AlIcons.quran, "الأذكار" to AlIcons.layers, "الإذاعة" to AlIcons.radio)
                        .forEachIndexed { i, (label, icon) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(icon, null, tint = if (i == 0) p.gold else p.ink2, modifier = Modifier.size(21.dp))
                                Spacer(Modifier.height(g(3)))
                                Text(label, fontSize = 10.sp, color = if (i == 0) p.gold else p.ink2)
                            }
                        }
                }
            }
        }
    }
}

private fun previewObjIcon(key: String): Int = when (key) {
    "prayer" -> com.almuslim.app.R.drawable.ic_obj_prayer
    "quran" -> com.almuslim.app.R.drawable.ic_obj_quran
    "hadith" -> com.almuslim.app.R.drawable.ic_obj_hadith
    "adhkar" -> com.almuslim.app.R.drawable.ic_obj_adhkar
    "podcast" -> com.almuslim.app.R.drawable.ic_obj_podcast
    "tasbeeh" -> com.almuslim.app.R.drawable.ic_obj_tasbeeh
    "tasmee" -> com.almuslim.app.R.drawable.ic_obj_tasmee
    "qibla" -> com.almuslim.app.R.drawable.ic_obj_qibla
    else -> com.almuslim.app.R.drawable.ic_obj_library
}

@Composable
private fun GlassCard(
    p: GlassPal,
    radius: Int,
    pad: Int,
    style: Int = 0,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(radius.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(if (style >= 1) 26.dp else 14.dp, shape, ambientColor = if (p.dark) Color.Black else Color(0x33A98A4E), spotColor = if (p.dark) Color.Black else Color(0x40A98A4E))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0f to p.highlight.copy(alpha = if (p.dark) 0.10f else 0.55f),
                    0.35f to p.fill,
                    1f to p.fill2
                )
            )
            .border(
                if (style >= 1) 2.dp else 1.4.dp,
                Brush.verticalGradient(
                    listOf(
                        if (p.dark) Color(0x80FFFFFF) else Color(0xFFFFFFFF),
                        if (p.dark) Color(0x1AFFFFFF) else Color(0x33FFFFFF)
                    )
                ),
                shape
            )
            .then(
                if (style >= 1) Modifier
                    .padding(3.dp)
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(Color(0x99C8A24A), Color(0x33C8A24A))),
                        RoundedCornerShape((radius - 3).dp)
                    )
                    .padding(3.dp)
                else Modifier
            )
            .padding(pad.dp)
    ) {
        if (style >= 2) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.radialGradient(
                        listOf(if (p.dark) Color(0x1FFFFFFF) else Color(0x40FFFFFF), Color.Transparent),
                        radius = 420f
                    )
                )
            )
        }
        content()
    }
}

@Composable
private fun GlassCircle(p: GlassPal, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        Modifier.size(38.dp).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(p.fill, p.fill2)))
            .border(1.dp, p.border, CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = p.ink, modifier = Modifier.size(17.dp)) }
}
