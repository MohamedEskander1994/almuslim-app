package com.almuslim.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp

data class AlPalette(
    val bg: Color,
    val bg2: Color,
    val card: Color,
    val card2: Color,
    val raised: Color,
    val line: Color,
    val line2: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val gold: Color,
    val gold2: Color,
    val goldInk: Color,
    val goldWash: Color,
    val red: Color,
    val heroA: Color,
    val marker: Color,
    val ok: Color,
    val mushafInk: Color,
    val onHero: Color
)

/** The web app's light palette, so the native app looks like the same product. */
object AlColors {
    var dark by mutableStateOf(false)
    var palette: AlPalette? by mutableStateOf(null)
    private fun pick(light: Long, night: Long) = Color(if (dark) night else light)
    // خامات الزجاج: ألوان شبه شفافة عشان اللي وراها يبان منها
    val bg get() = palette?.bg ?: pick(0x66F7EFDD, 0x660B1424)
    val bg2 get() = palette?.bg2 ?: pick(0x4DEDE2CB, 0x4D162036)
    val card get() = palette?.card ?: pick(0xB3FFFFFF, 0x24FFFFFF)
    val card2 get() = palette?.card2 ?: pick(0x8CFFFFFF, 0x1AFFFFFF)
    val raised get() = palette?.raised ?: pick(0x59FFFFFF, 0x14FFFFFF)
    // خلفية شيتات المصحف: معتمة تقريبًا (ورق كريمى نهارًا، كحلى ليلًا) عشان نص المصحف
    // ما يبانش من ورا الكلام؛ الشفافية تبقى فى الحرف والحواف بس.
    val sheet get() = pick(0xFFFBF3E0, 0xFF0D1524)
    val sheetLine get() = pick(0x66C8A24A, 0x73E7C179)
    // كريستال: حبر ذهبي رفيع حوالين كل لوح
    val line get() = palette?.line ?: pick(0x80C8A24A, 0x73E7C179)
    val line2 get() = palette?.line2 ?: pick(0x99C8A24A, 0x8CE7C179)
    val ink get() = palette?.ink ?: pick(0xFF17332F, 0xFFF3EAD7)
    val ink2 get() = palette?.ink2 ?: pick(0xFF3E5A54, 0xFFD2C7B2)
    val ink3 get() = palette?.ink3 ?: pick(0xFF6E5F3E, 0xFFBFC8D8)
    val gold get() = palette?.gold ?: pick(0xFFC0882A, 0xFFE0B457)
    val gold2 get() = palette?.gold2 ?: pick(0xFFF2DCA6, 0xFFF3D491)
    val goldInk get() = palette?.goldInk ?: pick(0xFFFFFDF4, 0xFF241A06)
    val goldWash get() = palette?.goldWash ?: pick(0x1FC79A3E, 0x29E0B457)
    val red get() = palette?.red ?: pick(0xFFA4342A, 0xFFE0675C)
    val heroA get() = palette?.heroA ?: pick(0xFF1F6E6A, 0xFF17544F)
    val marker get() = palette?.marker ?: pick(0xFF1F6E6A, 0xFFE0B457)
    val ok get() = palette?.ok ?: pick(0xFF1F6E6A, 0xFFE0B457)
    val mushafInk get() = palette?.mushafInk ?: pick(0xFF14110C, 0xFFF6EEDC)
    val onHero get() = palette?.onHero ?: pick(0xFFF7EBD2, 0xFFF6EEDC)

    fun toggle(context: android.content.Context) {
        dark = !dark
        com.almuslim.app.data.Settings(context).darkMode = dark
    }
}

private val AlTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 20.sp)
)

private fun alScheme() = (if (AlColors.dark) darkColorScheme(
    primary = AlColors.gold, onPrimary = AlColors.goldInk, primaryContainer = AlColors.goldWash, onPrimaryContainer = AlColors.gold2,
    background = AlColors.bg, onBackground = AlColors.ink, surface = AlColors.card, onSurface = AlColors.ink,
    surfaceVariant = AlColors.card2, onSurfaceVariant = AlColors.ink2, outline = AlColors.line2, error = AlColors.red
) else lightColorScheme(
    primary = AlColors.gold, onPrimary = AlColors.goldInk, primaryContainer = AlColors.goldWash, onPrimaryContainer = AlColors.gold2,
    background = AlColors.bg, onBackground = AlColors.ink, surface = AlColors.card, onSurface = AlColors.ink,
    surfaceVariant = AlColors.card2, onSurfaceVariant = AlColors.ink2, outline = AlColors.line2, error = AlColors.red
))

@Composable
fun AlMuslimTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = alScheme(), typography = AlTypography, content = content)
}


/** خلفية الزجاج: تدرّج + بقع لون بتشف من ورا الألواح. */
@Composable
fun GlassBackdrop(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val dark = AlColors.dark
    androidx.compose.foundation.layout.Box(modifier) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF101B30), Color(0xFF04070F))
                    else listOf(Color(0xFFFDF6E6), Color(0xFFD3B985))
                )
            )
        )
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxWidth().height(360.dp).background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(if (dark) Color(0x73E7C179) else Color(0x99C89A2E), Color.Transparent),
                    radius = 820f
                )
            )
        )
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxWidth().height(420.dp).align(androidx.compose.ui.Alignment.BottomCenter).background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(if (dark) Color(0x66407A62) else Color(0x8C5E9E7C), Color.Transparent),
                    radius = 980f
                )
            )
        )
    }
}
