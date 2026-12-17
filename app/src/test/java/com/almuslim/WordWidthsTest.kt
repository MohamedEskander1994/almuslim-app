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
 * بيقيس عرض كل كلمة من كلمات المصحف بخط KFGQPC نفسه، وبيكتب النتيجة JSON
 * عشان سكريبت بناء التخطيط يوزّع الكلمات على الأسطر بحد عرض حقيقي.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class WordWidthsTest {

    @Test
    fun dumpWordWidths() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val tf = Typeface.createFromAsset(ctx.assets, "fonts/kfgqpc_hafs_uthmanic_script.ttf")
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 100f
        }
        val space = p.measureText(" ")
        val src = File("/tmp/native/words.txt")
        val out = JSONObject()
        out.put("space", space.toDouble())
        val words = JSONObject()
        val seen = HashSet<String>()
        src.forEachLine { w ->
            val t = w.trim()
            if (t.isNotEmpty() && seen.add(t)) words.put(t, p.measureText(t).toDouble())
        }
        out.put("words", words)
        File("/tmp/native/word-widths.json").writeText(out.toString())
        println("WIDTHS words=" + seen.size + " space=" + space)
    }
}
