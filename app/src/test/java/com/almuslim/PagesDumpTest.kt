package com.almuslim.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Quran
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PagesDumpTest {
    @Test
    fun dump() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val pages = Quran.pageLines(ctx)
        val sb = StringBuilder()
        pages.forEachIndexed { pi, lines ->
            lines.forEachIndexed { li, t ->
                if (t.isBlank()) return@forEachIndexed
                sb.append(pi + 1).append('\t').append(li + 1).append('\t').append(t.replace("\t", " ")).append('\n')
            }
        }
        File("/tmp/native/pages-runtime.tsv").writeText(sb.toString())
    }
}
