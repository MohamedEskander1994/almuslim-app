package com.almuslim.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** أيقونات مرسومة كمجسّمات ذهبية (مش رسومات خطية). */
@Composable
fun GlossyIcon(key: String, box: Dp = 42.dp, dark: Boolean = false) {
    Canvas(Modifier.size(box)) {
        scale(1.18f, 1.18f, pivot = center) { drawObject(key, dark) }
    }
}

private fun DrawScope.goldBrush(dark: Boolean) = Brush.linearGradient(
    0f to Color(if (dark) 0xFFFFF0C4 else 0xFFFFF9E2),
    0.22f to Color(if (dark) 0xFFF6D391 else 0xFFEDC77A),
    0.55f to Color(if (dark) 0xFFD6A043 else 0xFFC9922F),
    0.82f to Color(if (dark) 0xFFA9751F else 0xFF9A6A18),
    1f to Color(if (dark) 0xFF6E4A0E else 0xFF5E3B06),
    start = Offset(size.width * 0.16f, size.height * 0.06f),
    end = Offset(size.width * 0.86f, size.height * 0.96f)
)

private fun DrawScope.shade(dark: Boolean) = Color(if (dark) 0xFF5E400D else 0xFF5E3B06)
private fun DrawScope.cream(dark: Boolean) = Color(if (dark) 0xFFFFF2D2 else 0xFFFFFAEA)
private fun DrawScope.hi(dark: Boolean) = Color(if (dark) 0x99FFFFFF else 0xCCFFFFFF)

private fun DrawScope.drawObject(key: String, dark: Boolean) {
    val u = size.width / 100f
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun rect(x: Float, y: Float, w: Float, h: Float, r: Float = 0f) = androidx.compose.ui.geometry.Rect(p(x, y), Size(w * u, h * u))
    val gold = goldBrush(dark)
    val edge = shade(dark)

    when (key) {
        "prayer" -> { // مسجد: قاعدة + قبة + مأذنة + محراب
            drawRoundRect(edge, p(18f, 64f), Size(64 * u, 18 * u), CornerRadius(3 * u))
            drawRoundRect(gold, p(19f, 63f), Size(62 * u, 16 * u), CornerRadius(3 * u))
            // مأذنة
            drawRoundRect(gold, p(25f, 40f), Size(8 * u, 22 * u), CornerRadius(3 * u))
            drawCircle(gold, 4.4f * u, p(29f, 39f))
            drawRect(edge, p(28.6f, 30f), Size(1.4f * u, 7 * u))
            // القبة
            val dome = Path().apply {
                moveTo(36f * u, 63f * u)
                cubicTo(37f * u, 42f * u, 63f * u, 42f * u, 64f * u, 63f * u)
                close()
            }
            drawPath(dome, gold)
            drawRect(edge, p(49.3f, 30f), Size(1.4f * u, 8 * u))
            // المحراب (فتحة غامقة)
            val arch = Path().apply {
                moveTo(45f * u, 79f * u)
                lineTo(45f * u, 71f * u)
                cubicTo(45f * u, 64.5f * u, 55f * u, 64.5f * u, 55f * u, 71f * u)
                lineTo(55f * u, 79f * u)
                close()
            }
            drawPath(arch, edge)
            drawCircle(hi(dark), 1.6f * u, p(43f, 44f))
        }

        "quran" -> { // مصحف مفتوح بصفحات منحنية
            val left = Path().apply {
                moveTo(50f * u, 74f * u)
                cubicTo(38f * u, 66f * u, 26f * u, 64f * u, 16f * u, 66f * u)
                lineTo(16f * u, 40f * u)
                cubicTo(27f * u, 38f * u, 39f * u, 41f * u, 50f * u, 50f * u)
                close()
            }
            val right = Path().apply {
                moveTo(50f * u, 74f * u)
                cubicTo(62f * u, 66f * u, 74f * u, 64f * u, 84f * u, 66f * u)
                lineTo(84f * u, 40f * u)
                cubicTo(73f * u, 38f * u, 61f * u, 41f * u, 50f * u, 50f * u)
                close()
            }
            drawPath(left, gold)
            drawPath(right, gold)
            // كعب الكتاب
            drawRect(edge, p(48.4f, 48f), Size(3.2f * u, 26 * u))
            // خطوط الصفحات
            val line = Stroke(width = 1.1f * u)
            val ink = Color(0x66FFFFFF)
            for (i in 0..2) {
                val y = (52f + i * 6f)
                drawPath(Path().apply {
                    moveTo(23f * u, (y + 6f) * u); cubicTo(32f * u, (y + 4f) * u, 42f * u, (y + 6f) * u, 47f * u, (y + 11f) * u)
                }, ink, style = line)
                drawPath(Path().apply {
                    moveTo(77f * u, (y + 6f) * u); cubicTo(68f * u, (y + 4f) * u, 58f * u, (y + 6f) * u, 53f * u, (y + 11f) * u)
                }, ink, style = line)
            }
            // حروف الورق تحت الصفحتين
            for (i in 0..2) {
                drawPath(Path().apply {
                    moveTo(20f * u, (72f + i * 1.8f) * u); lineTo(48f * u, (78f + i * 1.8f) * u)
                }, Color(if (dark) 0x66FFE9BE else 0x88E8CE9C), style = Stroke(width = 1f * u))
                drawPath(Path().apply {
                    moveTo(80f * u, (72f + i * 1.8f) * u); lineTo(52f * u, (78f + i * 1.8f) * u)
                }, Color(if (dark) 0x66FFE9BE else 0x88E8CE9C), style = Stroke(width = 1f * u))
            }
            drawCircle(hi(dark), 2f * u, p(30f, 45f))
        }

        "hadith" -> { // صحيفة ملفوفة من الطرفين
            drawRoundRect(gold, p(32f, 30f), Size(36 * u, 42 * u), CornerRadius(2 * u))
            drawRoundRect(gold, p(26f, 22f), Size(48 * u, 11 * u), CornerRadius(5.5f * u))
            drawRoundRect(gold, p(26f, 69f), Size(48 * u, 11 * u), CornerRadius(5.5f * u))
            drawCircle(edge, 4.2f * u, p(30f, 27.5f))
            drawCircle(edge, 4.2f * u, p(70f, 74.5f))
            drawCircle(cream(dark), 2.2f * u, p(30f, 27.5f))
            drawCircle(cream(dark), 2.2f * u, p(70f, 74.5f))
            val ink = Color(0x55FFFFFF)
            for (i in 0..2) drawRect(ink, p(38f, (40f + i * 8f)), Size(24 * u, 1.6f * u))
            drawRect(hi(dark), p(34f, 32f), Size(2 * u, 36 * u))
        }

        "adhkar" -> { // كتاب مغلق بشريط علامة
            drawRoundRect(edge, p(31f, 22f), Size(40 * u, 58 * u), CornerRadius(3 * u))
            drawRoundRect(gold, p(30f, 21f), Size(38 * u, 56 * u), CornerRadius(3 * u))
            drawRect(edge, p(33f, 21f), Size(4 * u, 56 * u))
            drawRect(cream(dark), p(40f, 21f), Size(1.6f * u, 56 * u))
            val tail = Path().apply {
                moveTo(56f * u, 21f * u); lineTo(66f * u, 21f * u); lineTo(66f * u, 46f * u)
                lineTo(61f * u, 41f * u); lineTo(56f * u, 46f * u); close()
            }
            drawPath(tail, Color(if (dark) 0xFFE7BE6E else 0xFFD9A64A))
            drawCircle(hi(dark), 1.8f * u, p(44f, 28f))
        }

        "tasbeeh" -> { // مسبحة: حبات على خيط + شرابة
            val cx = 50f; val cy = 44f; val rx = 26f; val ry = 22f
            val beads = 12
            // الخيط
            val loop = Path().apply {
                moveTo(24f * u, 44f * u)
                cubicTo(24f * u, 20f * u, 76f * u, 20f * u, 76f * u, 44f * u)
            }
            drawPath(loop, Color(if (dark) 0xFF7A5A20 else 0xFF8A6524), style = Stroke(width = 2.4f * u))
            for (i in 0 until beads) {
                val t = Math.PI * (i.toDouble() / (beads - 1))   // نصف دايرة من اليمين للشمال
                val x = (cx + rx * Math.cos(Math.PI - t)).toFloat()
                val y = (cy - ry * Math.sin(t)).toFloat()
                drawCircle(edge, 6.2f * u, p(x, y + 0.9f))
                drawCircle(gold, 6.2f * u, p(x, y))
                drawCircle(hi(dark), 1.9f * u, p(x - 1.8f, y - 2.1f))
            }
            // حبتين نازلين للشرابة
            drawCircle(gold, 5.6f * u, p(50f, 70f))
            drawCircle(hi(dark), 1.7f * u, p(48.4f, 68.2f))
            drawCircle(gold, 4.6f * u, p(50f, 79f))
            // الشرابة
            drawPath(Path().apply {
                moveTo(50f * u, 83f * u); lineTo(55f * u, 94f * u); lineTo(50f * u, 91f * u)
                lineTo(45f * u, 94f * u); close()
            }, gold)
            drawRect(hi(dark), p(48.6f, 84f), Size(1.6f * u, 6 * u))
        }

        "tasmee" -> { // علامة كتاب بطيّة
            val ribbon = Path().apply {
                moveTo(36f * u, 20f * u); lineTo(64f * u, 20f * u); lineTo(64f * u, 80f * u)
                lineTo(50f * u, 66f * u); lineTo(36f * u, 80f * u); close()
            }
            drawPath(ribbon, gold)
            val fold = Path().apply {
                moveTo(36f * u, 20f * u); lineTo(64f * u, 20f * u); lineTo(64f * u, 30f * u); lineTo(36f * u, 30f * u); close()
            }
            drawPath(fold, Color(if (dark) 0x33FFFFFF else 0x40FFFFFF))
            drawRect(edge, p(50f, 66f), Size(0f, 0f))
            drawRect(hi(dark), p(39f, 24f), Size(2.2f * u, 40 * u))
            drawRect(Color(0x336B4409), p(60f, 22f), Size(3f * u, 50 * u))
        }

        "qibla" -> { // بوصلة بقرص بارز وإبرة
            drawCircle(edge, 30f * u, p(50f, 51f))
            drawCircle(gold, 29f * u, p(50f, 50f))
            drawCircle(Color(if (dark) 0xFF3A2C10 else 0xFFF7E7C4), 20f * u, p(50f, 50f))
            drawCircle(Color(if (dark) 0xFF241A08 else 0xFFEAD7AE), 16f * u, p(50f, 50f))
            val needle = Path().apply {
                moveTo(50f * u, 34f * u); lineTo(58f * u, 52f * u); lineTo(50f * u, 48f * u); lineTo(42f * u, 52f * u); close()
            }
            drawPath(needle, Color(if (dark) 0xFFE05A4A else 0xFFB23A2A))
            val needle2 = Path().apply {
                moveTo(50f * u, 66f * u); lineTo(58f * u, 52f * u); lineTo(50f * u, 48f * u); lineTo(42f * u, 52f * u); close()
            }
            drawPath(needle2, Color(if (dark) 0xFF8FA0B8 else 0xFF8A8578))
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0)
                val x1 = (50 + 21 * Math.cos(a)).toFloat(); val y1 = (50 + 21 * Math.sin(a)).toFloat()
                val x2 = (50 + 18.5 * Math.cos(a)).toFloat(); val y2 = (50 + 18.5 * Math.sin(a)).toFloat()
                drawLine(Color(if (dark) 0xFF7A5A20 else 0xFF8A6524), p(x1, y1), p(x2, y2), strokeWidth = 1.2f * u)
            }
            drawCircle(gold, 3f * u, p(50f, 50f))
            drawCircle(hi(dark), 2f * u, p(43f, 38f))
        }

        "library" -> { // كتب مرصوصة ببلوكات ورق
            fun slab(y: Float, x0: Float, x1: Float) {
                drawRoundRect(edge, p(x0 + 1f, y + 2f), Size((x1 - x0) * u, 9 * u), CornerRadius(2 * u))
                drawRoundRect(gold, p(x0, y), Size((x1 - x0) * u, 9 * u), CornerRadius(2 * u))
                drawRect(cream(dark), p(x0 + 2f, y + 6.4f), Size((x1 - x0 - 4f) * u, 1.6f * u))
            }
            slab(62f, 22f, 78f)
            slab(48f, 26f, 74f)
            slab(34f, 30f, 70f)
            drawRect(hi(dark), p(24f, 63.5f), Size(52 * u, 1.6f * u))
        }
    }
}
