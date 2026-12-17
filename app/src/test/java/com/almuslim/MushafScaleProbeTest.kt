package com.almuslim.app

import android.content.Context
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextDirection
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Quran
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafScaleProbeTest {
    @Test
    fun probe() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val font = FontFamily(Font(path = "fonts/kfgqpc_hafs_uthmanic_script.ttf", assetManager = ctx.assets))
        val density = Density(2.625f)
        val resolver = androidx.compose.ui.text.font.createFontFamilyResolver(ctx)
        val measurer = TextMeasurer(resolver, density, LayoutDirection.Rtl, 8)
        val base = TextStyle(fontFamily = font, fontSize = 23.sp, textDirection = TextDirection.Rtl)
        val pages = Quran.pageLines(ctx)
        var maxRatio = 0f; var maxPage = 0; var maxLine = 0
        val pageW = 411f * density.density // px
        pages.forEachIndexed { pi, lines ->
            lines.forEachIndexed { li, raw ->
                val t = when {
                    raw.startsWith("@surah:") -> "سورة " + (com.almuslim.app.data.SURAHS.firstOrNull { it.n == raw.substringAfter(':').toIntOrNull() }?.name ?: "")
                    raw == "@basmala" -> "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                    else -> raw
                }
                if (t.isBlank()) return@forEachIndexed
                val lay = measurer.measure(AnnotatedString(t), base, maxLines = 1, softWrap = false)
                val w = runCatching { lay.getPathForRange(0, t.length).getBounds().width }.getOrNull() ?: lay.size.width.toFloat()
                val r = w / pageW
                if (r > maxRatio) { maxRatio = r; maxPage = pi + 1; maxLine = li + 1 }
            }
        }
        File("/tmp/native/shots").mkdirs()
        // sanity: known lines
        val probe = StringBuilder()
        listOf(519 to 0, 519 to 4, 596 to 12, 596 to 3).forEach { (pi, li) ->
            val t = pages[pi][li]
            val lay = measurer.measure(AnnotatedString(t), base, maxLines = 1, softWrap = false)
            val w = runCatching { lay.getPathForRange(0, t.length).getBounds().width }.getOrNull() ?: lay.size.width.toFloat()
            probe.append("p${pi+1} l${li+1} ratio=${w/pageW} len=${t.length}\n")
        }
        val ratios = pages.flatMapIndexed { pi, ls -> ls.mapIndexed { li, t -> Triple(pi+1, li+1, t) } }
            .filter { it.third.isNotBlank() && !it.third.startsWith("@") }
            .map { (pi, li, t) ->
                val lay = measurer.measure(AnnotatedString(t), base, maxLines = 1, softWrap = false)
                val w = runCatching { lay.getPathForRange(0, t.length).getBounds().width }.getOrNull() ?: lay.size.width.toFloat()
                Triple(pi, li, w / pageW)
            }.sortedByDescending { it.third }
        probe.append("top10: " + ratios.take(10).joinToString { "p${it.first}l${it.second}=${"%.3f".format(it.third)}" } + "\n")
        probe.append("count>0.928: " + ratios.count { it.third > 0.928f } + " of " + ratios.size + "\n")
        File("/tmp/native/shots/scale-probe.txt").writeText("maxRatio=$maxRatio page=$maxPage line=$maxLine pageW=$pageW\nscaleFor0928=${0.928f / maxRatio}\n$probe")
    }
}
