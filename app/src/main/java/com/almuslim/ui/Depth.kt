package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** أشكال العمق الثلاثة للكروت (مقاسات مبدئية للمعاينة). */
enum class DepthStyle { Flat, Soft, Embossed, Stacked }

private fun tint(c: Color, to: Color, f: Float) = Color(
    red = c.red + (to.red - c.red) * f,
    green = c.green + (to.green - c.green) * f,
    blue = c.blue + (to.blue - c.blue) * f,
    alpha = c.alpha
)

fun Modifier.cardDepth(
    style: DepthStyle,
    shape: RoundedCornerShape,
    base: Color,
    radiusDp: Dp = 22.dp
): Modifier {
    val dark = AlColors.dark
    val shade = if (dark) Color.Black else Color(0xFF6B5A38)
    return when (style) {
        DepthStyle.Flat -> this.clip(shape).background(base).border(1.dp, AlColors.line, shape)

        DepthStyle.Soft -> this
            .shadow(14.dp, shape, clip = false, ambientColor = shade.copy(alpha = 0.35f), spotColor = shade.copy(alpha = 0.5f))
            .clip(shape).background(base).border(1.dp, AlColors.line.copy(alpha = 0.7f), shape)

        DepthStyle.Embossed -> if (dark) {
            // ليل: كروت مسطّحة بلون واحد وظل ناعم، من غير تدرّج يطلع رمادي
            this
                .shadow(10.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.5f))
                .clip(shape)
                .background(base)
                .border(1.dp, Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x12FFFFFF), Color(0x47E3C98F))), shape)
        } else {
            this
                .shadow(12.dp, shape, clip = false, ambientColor = Color(0x554A3A22), spotColor = Color(0x6B4A3A22))
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            tint(base, Color(0xFFFFFDF4), 0.62f),
                            base,
                            tint(base, Color(0xFFC9AE7C), 0.22f)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(tint(base, Color(0xFFFFFDF5), 0.95f), Color.Transparent, tint(base, Color(0xFF9A7B45), 0.55f))),
                    shape
                )
        }

        DepthStyle.Stacked -> this
            .shadow(8.dp, shape, clip = false, ambientColor = shade.copy(alpha = 0.28f), spotColor = shade.copy(alpha = 0.34f))
            .drawBehind {
                val off = 7.dp.toPx()
                drawRoundRect(
                    color = tint(base, Color.Black, if (dark) 0.40f else 0.09f),
                    topLeft = Offset(0f, off),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(radiusDp.toPx())
                )
            }
            .clip(shape).background(base).border(1.dp, AlColors.line, shape)
    }
}

/** لوح كريستال: تعبئة زجاجية + حافة ضوء رفيعة + توهج داخلي من فوق. */
fun Modifier.crystalPanel(
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    fill: Color = AlColors.card,
    radiusDp: Dp = 26.dp
): Modifier {
    val dark = AlColors.dark
    val shade = if (dark) Color.Black else Color(0xFF6B5A38)
    val top = if (dark) tint(fill, Color.White, 0.10f) else tint(fill, Color(0xFFFFFDF4), 0.45f)
    val bottom = if (dark) tint(fill, Color.Black, 0.18f) else tint(fill, Color(0xFFC9AE7C), 0.10f)
    val rim = if (dark)
        Brush.verticalGradient(listOf(Color(0xB3F3E3BC), Color(0x3DE7C179), Color(0x8CE7C179)))
    else
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x3DC8A24A), Color(0x99B98F3E)))
    return this
        .shadow(
            12.dp, shape, clip = false,
            ambientColor = shade.copy(alpha = if (dark) 0.50f else 0.32f),
            spotColor = shade.copy(alpha = if (dark) 0.55f else 0.42f)
        )
        .clip(shape)
        .background(Brush.verticalGradient(listOf(top, fill, bottom)))
        .border(1.dp, rim, shape)
        .drawBehind {
            val inset = 2.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = if (dark) 0.055f else 0.20f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height * 0.42f),
                cornerRadius = CornerRadius(radiusDp.toPx() - inset)
            )
        }
}
