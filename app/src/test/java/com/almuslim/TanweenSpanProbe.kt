package com.almuslim.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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
class TanweenSpanProbe {
    @Test
    fun probe() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val font = FontFamily(Font(path = "fonts/kfgqpc_hafs_uthmanic_script.ttf", assetManager = ctx.assets))
        val d = Density(2.625f)
        val m = TextMeasurer(createFontFamilyResolver(ctx), d, LayoutDirection.Rtl, 8)
        val base = TextStyle(fontFamily = font, fontSize = 23.sp, textDirection = TextDirection.Rtl)
        val pages = Quran.pageLines(ctx)
        val out = StringBuilder()
        pages[519].forEachIndexed { i, t ->
            if (t.isBlank() || t.startsWith("@")) return@forEachIndexed
            val plain = m.measure(AnnotatedString(t), base, maxLines = 1, softWrap = false)
            val idx = t.indexOfFirst { it == '\u064B' || it == '\u064C' || it == '\u0657' || it == '\u065E' || it == '\u0658' }
            if (idx < 0) return@forEachIndexed
            val b = AnnotatedString.Builder(t)
            b.addStyle(SpanStyle(color = Color.Transparent), idx, idx + 1)
            val sp = m.measure(b.toAnnotatedString(), base, maxLines = 1, softWrap = false)
            val pb = plain.getPathForRange(0, t.length).getBounds()
            val sb = sp.getPathForRange(0, t.length).getBounds()
            out.append("line $i plainW=${plain.size.width} spanW=${sp.size.width} plainInk=${pb.width} spanInk=${sb.width}\n")
        }
        File("/tmp/native/span-probe.txt").writeText(out.toString())
    }
}
