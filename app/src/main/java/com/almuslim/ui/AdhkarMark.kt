package com.almuslim.app.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

/** علامة الأذكار: ﷲ بخط النسخ بتدرّج ذهبي — نفس العلامة في الشريط وفي كارت الأذكار. */
@Composable
fun AdhkarMark(size: Dp) {
    val ctx = LocalContext.current
    val naskh = remember(ctx) {
        FontFamily(androidx.compose.ui.text.font.Font("fonts/amiri-regular.ttf", assetManager = ctx.assets))
    }
    Text(
        "ﷲ",
        style = TextStyle(
            fontFamily = naskh,
            fontSize = (size.value * 0.95f).sp,
            brush = Brush.verticalGradient(listOf(Color(0xFFFFE9B8), Color(0xFFE0B457), Color(0xFFA9761F)))
        )
    )
}
