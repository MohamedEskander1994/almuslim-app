package com.almuslim.app

import android.content.Context
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Quran
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafTanweenProbeTest {
    private val marks = setOf('\u064B', '\u064C', '\u0657', '\u065E', '\u0658')

    @Test
    fun probe() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val font = FontFamily(Font(path = "fonts/kfgqpc_hafs_uthmanic_script.ttf", assetManager = ctx.assets))
        val density = Density(2.625f)
        val measurer = TextMeasurer(createFontFamilyResolver(ctx), density, LayoutDirection.Rtl, 8)
        val base = TextStyle(fontFamily = font, fontSize = 23.sp, textDirection = TextDirection.Rtl)
        val minGap = with(density) { 0.35.dp.toPx() }
        val maxLift = with(density) { 2.6.dp.toPx() }

        // تجربة: شكل الـbounds للحرف والعلامة والاتنين مع بعض
        run {
            val t = Quran.pageLines(ctx)[519][2]
            val lay = measurer.measure(AnnotatedString(t), base, maxLines = 1, softWrap = false)
            val sb = StringBuilder()
            sb.append("line=520/3 len=${t.length}\n")
            t.forEachIndexed { i, c ->
                if (c in marks) {
                    val one = runCatching { lay.getPathForRange(i, i + 1).getBounds() }.getOrNull()
                    val prev = runCatching { lay.getPathForRange(i - 1, i).getBounds() }.getOrNull()
                    val pair = runCatching { lay.getPathForRange(i - 1, i + 1).getBounds() }.getOrNull()
                    sb.append("ci=$i mark=${c.code.toString(16)} one=$one\n   prev=$prev\n   pair=$pair\n")
                }
            }
            File("/tmp/native/tanween-rects.txt").writeText(sb.toString())
        }
        var total = 0
        var touching = 0
        var capped = 0
        var minGapAfter = Float.MAX_VALUE
        var maxNeeded = 0f
        val cappedAt = StringBuilder()
        val perMark = HashMap<Char, Int>()
        val perMarkTouch = HashMap<Char, Int>()

        Quran.pageLines(ctx).forEachIndexed { pi, lines ->
            lines.forEachIndexed { li, raw ->
                val t = when {
                    raw.startsWith("@surah:") -> "سورة " + (com.almuslim.app.data.SURAHS.firstOrNull { it.n == raw.substringAfter(':').toIntOrNull() }?.name ?: "")
                    raw == "@basmala" -> "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                    else -> raw
                }
                if (t.isBlank()) return@forEachIndexed
                val lay = measurer.measure(AnnotatedString(t), base, maxLines = 1, softWrap = false)
                t.forEachIndexed { ci, c ->
                    if (c !in marks) return@forEachIndexed
                    total++
                    perMark[c] = (perMark[c] ?: 0) + 1
                    val mk = runCatching { lay.getPathForRange(ci, ci + 1).getBounds() }.getOrNull() ?: return@forEachIndexed
                    val pv = if (ci > 0) runCatching { lay.getPathForRange(ci - 1, ci).getBounds() }.getOrNull() ?: mk else mk
                    val gap = pv.top - mk.bottom
                    if (gap < minGap) {
                        touching++
                        perMarkTouch[c] = (perMarkTouch[c] ?: 0) + 1
                        val need = minGap - gap
                        if (need > maxNeeded) maxNeeded = need
                        if (need > maxLift) {
                            capped++
                            if (cappedAt.length < 900) cappedAt.append("p${pi + 1} l${li + 1} ci=$ci gap=${"%.2f".format(gap)} need=${"%.2f".format(need)}\n")
                        }
                        val after = gap + minOf(need, maxLift)
                        if (after < minGapAfter) minGapAfter = after
                    }
                }
            }
        }
        val out = StringBuilder()
        out.append("marks=$total touching=$touching capped=$capped\n")
        out.append("minGapPx=${"%.2f".format(minGap)} maxLiftPx=${"%.2f".format(maxLift)} maxNeededLiftPx=${"%.2f".format(maxNeeded)}\n")
        out.append("minGapAfterLift=${"%.2f".format(if (minGapAfter == Float.MAX_VALUE) minGap else minGapAfter)}\n")
        out.append("perMark=" + perMark.entries.joinToString { "${it.key.code.toString(16)}:${it.value}" } + "\n")
        out.append("perMarkTouch=" + perMarkTouch.entries.joinToString { "${it.key.code.toString(16)}:${it.value}" } + "\n")
        out.append(cappedAt)
        File("/tmp/native/tanween-probe.txt").writeText(out.toString())
    }
}
