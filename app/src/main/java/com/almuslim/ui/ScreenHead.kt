package com.almuslim.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** زر الرجوع الموحّد في التطبيق كله: مربع 36dp بسهم مرسوم في نصه بالظبط. */
@Composable
fun BackArrowButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (AlColors.dark) AlColors.raised else AlColors.card2)
            .border(
                1.8.dp,
                if (AlColors.dark) AlColors.gold.copy(alpha = 0.9f) else AlColors.ink2.copy(alpha = 0.75f),
                RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val cy = h / 2f
            val stroke = 2.6.dp.toPx()
            val gold = if (AlColors.dark) AlColors.gold2 else AlColors.ink
            drawLine(gold, androidx.compose.ui.geometry.Offset(0.06f * w, cy), androidx.compose.ui.geometry.Offset(0.92f * w, cy), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(gold, androidx.compose.ui.geometry.Offset(0.52f * w, cy - 0.30f * h), androidx.compose.ui.geometry.Offset(0.94f * w, cy), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(gold, androidx.compose.ui.geometry.Offset(0.52f * w, cy + 0.30f * h), androidx.compose.ui.geometry.Offset(0.94f * w, cy), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/**
 * شريط عنوان موحّد لكل الشاشات: أيقونة 3D + العنوان + زر رجوع بإطار ذهبي.
 * [iconRes] = 0 يعنى من غير أيقونة.
 */
@Composable
fun ScreenHead(
    title: String,
    iconRes: Int = 0,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        // زر الرجوع في أول الهيدر (يمين الشاشة في العربي) زي باقي التطبيق
        if (onBack != null) {
            BackArrowButton(onBack)
            Spacer(Modifier.width(9.dp))
        }
        if (iconRes != 0) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.verticalGradient(listOf(AlColors.card2, AlColors.raised))
                    )
                    .border(1.dp, AlColors.line2, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(9.dp))
        }
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = AlColors.ink,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
    }
}

/** خط ذهبي رفيع تحت العنوان الفرعي. */
@Composable
fun GoldRule(width: Int = 96) {
    Spacer(Modifier.height(6.dp))
    Box(
        Modifier
            .width(width.dp)
            .height(2.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(AlColors.gold.copy(alpha = 0.85f), AlColors.gold.copy(alpha = 0.05f))
                )
            )
    )
}

/** عنوان قسم بخط ذهبي وماسة على اليمين. */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = AlColors.gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        androidx.compose.foundation.Canvas(Modifier.weight(1f).height(8.dp)) {
            val y = size.height / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(AlColors.gold.copy(alpha = 0.55f), AlColors.gold.copy(alpha = 0.10f))
                ),
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(size.width, y),
                strokeWidth = 1.4f
            )
            val d = 3.2f
            val cx = size.width - 8f
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx, y - d); lineTo(cx + d, y); lineTo(cx, y + d); lineTo(cx - d, y); close()
            }
            drawPath(path, AlColors.gold.copy(alpha = 0.75f))
        }
    }
}
