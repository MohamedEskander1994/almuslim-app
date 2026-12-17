package com.almuslim.app

import android.graphics.Paint
import android.graphics.Typeface
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * بيقيس أقصى ارتفاع حبر لسطر في المصحف كله (٦٠٤ صفحة) بنفس خط المجمع،
 * عشان مقاس الخط يبقى مرجع ثابت واحد على كل الصفحات.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafInkRefTest {

    @Test
    fun dumpInkRef() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val tf = Typeface.createFromAsset(ctx.assets, "fonts/kfgqpc_hafs_uthmanic_script.ttf")
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = 100f }
        val root = JSONObject(File("/tmp/native/quran-lines-new.json").readText())
        val pages = root.getJSONArray("pages")
        var globalMax = 0f
        var bestH = 0f
        var bestPage = 0
        var bestRow = ""
        val hist = HashMap<Int, Int>()
        val b = android.graphics.Rect()
        val perPage = ArrayList<Float>()
        for (i in 0 until pages.length()) {
            val rows = pages.getJSONObject(i).getJSONArray("l")
            var pageMax = 0f
            for (j in 0 until rows.length()) {
                val row = rows.getJSONArray(j)
                val sb = StringBuilder()
                for (k in 0 until row.length()) {
                    val item = row.getJSONArray(k)
                    if (item.get(0) is String) continue
                    val words = item.getJSONArray(2)
                    if (words.length() == 0) continue
                    for (w in 0 until words.length()) {
                        if (sb.isNotEmpty()) sb.append(' ')
                        sb.append(words.getString(w))
                    }
                }
                if (sb.isEmpty()) continue
                val s = sb.toString()
                p.getTextBounds(s, 0, s.length, b)
                val h = b.height().toFloat()
                if (h > pageMax) { pageMax = h; if (h > bestH) { bestH = h; bestPage = i + 1; bestRow = s } }
            }
            perPage.add(pageMax)
            if (pageMax > globalMax) globalMax = pageMax
            val bucket = (pageMax / 10f).toInt() * 10
            hist[bucket] = (hist[bucket] ?: 0) + 1
        }
        val sorted = perPage.sorted()
        println("INKREF globalMax=$globalMax median=${sorted[sorted.size / 2]} p90=${sorted[(sorted.size * 9) / 10]} p99=${sorted[(sorted.size * 99) / 100]}")
        println("INKREF hist=" + hist.toSortedMap())
        File("/tmp/native/inkref.txt").writeText("page=$bestPage h=$bestH\n" + bestRow)
        println("INKREF written")
    }
}
