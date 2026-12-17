package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** لون الحدود الواضح للزر — حافة معدنية مقروءة في الثيمين. */
private fun edgeColor(primary: Boolean, enabled: Boolean): Color = when {
    !enabled -> AlColors.line2
    primary -> if (AlColors.dark) Color(0xFFB0812C) else Color(0xFF8A5F1C)
    else -> if (AlColors.dark) Color(0xFFC4A667) else Color(0xFFA9834A)
}

/**
 * زر لامع موحّد: تدرّج ذهبى رأسى + خط لمعة من فوق + ظل داخلى غامق من تحت.
 * [primary] = false يعطى النسخة الكريمية الثانوية. [selected] للشرائح المختارة.
 */
@Composable
fun GlossyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    radius: Int = 16,
    fontSize: Int = 15,
    trailing: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(radius.dp)
    val face = when {
        !enabled -> Brush.verticalGradient(listOf(AlColors.raised, AlColors.card))
        primary -> Brush.verticalGradient(listOf(AlColors.gold2, AlColors.gold, AlColors.gold2))
        else -> Brush.verticalGradient(
            listOf(
                AlColors.raised,
                if (AlColors.dark) AlColors.card2 else Color(0xFFE6D6B2)
            )
        )
    }
    val label = when {
        !enabled -> AlColors.ink3
        primary -> Color(0xFF241A06)
        else -> if (AlColors.dark) AlColors.gold2 else AlColors.gold
    }
    Box(
        modifier
            .clip(shape)
            .background(face)
            .border(1.5.dp, edgeColor(primary, enabled), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // لمعة علوية
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x66FFFFFF),
                        0.45f to Color(0x14FFFFFF),
                        0.46f to Color.Transparent,
                        1f to Color(0x1F000000)
                    )
                )
        )
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text, color = label, fontSize = fontSize.sp, fontWeight = FontWeight.Bold)
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/** شريحة لامعة (chip) بنفس لغة الأزرار. */
@Composable
fun GlossyChip(
    text: String,
    count: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(AlColors.gold2, AlColors.gold))
                else Brush.verticalGradient(listOf(AlColors.card2, AlColors.card))
            )
            .border(1.5.dp, edgeColor(selected, true), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to if (selected) Color(0x59FFFFFF) else Color(0x2EFFFFFF),
                        0.5f to Color.Transparent,
                        1f to Color(0x14000000)
                    )
                )
        )
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text,
                fontSize = 13.5.sp,
                color = if (selected) Color(0xFF241A06) else AlColors.ink,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
            if (count != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    count,
                    fontSize = 11.sp,
                    color = if (selected) Color(0xFF241A06) else AlColors.ink3
                )
            }
        }
    }
}

/** خط فاصل رفيع بلون ذهبى باهت. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(AlColors.line))
}

/** مفتاح تشغيل لامع: تراك ذهبى واضح عند التشغيل، وتراك محايد غامق عند الإيقاف. */
@Composable
fun GlossySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val t by animateFloatAsState(if (checked) 1f else 0f, label = "switch")
    val shape = RoundedCornerShape(999.dp)
    val offTrackTop = if (AlColors.dark) Color(0xFF0A1120) else Color(0xFFE7E2D6)
    val offTrackBottom = if (AlColors.dark) Color(0xFF121B2C) else Color(0xFFCFC9BA)
    val knobTop = if (checked) Color(0xFFFFFFFF) else if (AlColors.dark) Color(0xFF6E7A93) else Color(0xFFF7F4EC)
    val knobBottom = if (checked) Color(0xFFEDE2CC) else if (AlColors.dark) Color(0xFF44506A) else Color(0xFFDAD4C6)
    Box(
        modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(shape)
            .background(
                if (checked) Brush.verticalGradient(listOf(AlColors.gold2, AlColors.gold))
                else Brush.verticalGradient(listOf(offTrackTop, offTrackBottom))
            )
            .border(1.5.dp, edgeColor(checked, true), shape)
            .clickable { onCheckedChange(!checked) }
    ) {
        // لمعة داخلية
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x40FFFFFF),
                        0.5f to Color.Transparent,
                        1f to Color(0x2E000000)
                    )
                )
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 3.dp)
                .offset(x = 22.dp * t)
                .size(24.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(knobTop, knobBottom)))
                .border(1.dp, if (checked) Color(0x66A98A4E) else Color(0x40FFFFFF), CircleShape)
        )
    }
}
