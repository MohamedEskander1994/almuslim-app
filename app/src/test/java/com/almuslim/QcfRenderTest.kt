package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** ريندر صفحة المصحف بخط الصفحة نفسه (QCF) + رأس السورة والبسملة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class QcfRenderTest {

    private val layoutDir = "/tmp/mushaf-layout-main/mushaf"

    private fun pageMeta(page: Int): Triple<Map<Int, String>, Map<Int, String>, Map<Int, String>> {
        val f = File("$layoutDir/page-%03d.json".format(page))
        val heads = HashMap<Int, String>()
        val basm = HashMap<Int, String>()
        val types = HashMap<Int, String>()
        if (f.exists()) {
            val o = JSONObject(f.readText())
            val arr = o.getJSONArray("lines")
            for (i in 0 until arr.length()) {
                val l = arr.getJSONObject(i)
                val n = l.getInt("line")
                types[n] = l.getString("type")
                when (l.getString("type")) {
                    "surah-header" -> heads[n] = l.optString("text")
                    "basmala" -> basm.put(n, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ")
                }
            }
        }
        return Triple(heads, basm, types)
    }

    @Test
    fun renderPages() {
        val data = JSONObject(File("/tmp/native/qcf-pages.json").readText())
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val hafs = Typeface.createFromAsset(ctx.assets, "fonts/kfgqpc_hafs_uthmanic_script.ttf")
        val W = 1080
        val H = 2400
        for (page in listOf(112, 599, 604)) {
            val tf = Typeface.createFromFile("/tmp/native/qcf-p$page.ttf")
            val obj = data.getJSONObject(page.toString())
            val (heads, basms, types) = pageMeta(page)
            val nums = (1..15).filter { obj.has(it.toString()) }
            val words = nums.associateWith { ln ->
                val a = obj.getJSONArray(ln.toString())
                (0 until a.length()).map { a.getString(it) }
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf; color = Color.BLACK; textSize = 100f; isSubpixelText = true; textAlign = Paint.Align.RIGHT
            }
            val sidePad = W * 0.045f
            val avail = W - 2 * sidePad
            // قياس: مسافة بين الكلمات مقابل بدون مسافة
            for (pg in listOf(112)) {
                val spaced = nums.map { ln -> paint.measureText(words[ln]!!.joinToString(" ")) }
                val glued = nums.map { ln -> paint.measureText(words[ln]!!.joinToString("")) }
                println("MEAS p" + pg + " spaced=" + spaced.minOrNull()?.toInt() + ".." + spaced.maxOrNull()?.toInt() + " glued=" + glued.minOrNull()?.toInt() + ".." + glued.maxOrNull()?.toInt())
            }
            val widest = nums.maxOf { ln -> paint.measureText(words[ln]!!.joinToString(" ")) }
            paint.textSize = 100f * avail / widest
            val topPad = 60f
            val rowH = (H - 2 * topPad) / 15f
            for (variant in listOf("plain", "frame")) {
                val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                c.drawColor(Color.WHITE)
                if (variant == "frame") {
                    val inset = sidePad * 0.30f
                    val r = RectF(inset, topPad * 0.35f, W - inset, H - topPad * 0.35f)
                    val deep = Color.parseColor("#14603C")
                    val leaf = Color.parseColor("#2F8B57")
                    val gold = Color.parseColor("#C9A227")
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
                    // إطار أخضر عريض + خط ذهبي مزدوج جوّاه
                    p.strokeWidth = 18f
                    p.shader = android.graphics.LinearGradient(r.left, 0f, r.right, 0f, intArrayOf(deep, leaf, deep), floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP)
                    c.drawRoundRect(r, 30f, 30f, p)
                    p.shader = null
                    p.strokeWidth = 5f; p.color = gold
                    c.drawRoundRect(RectF(r.left + 13f, r.top + 13f, r.right - 13f, r.bottom - 13f), 22f, 22f, p)
                    p.strokeWidth = 2f; p.color = Color.parseColor("#FFE9A8")
                    c.drawRoundRect(RectF(r.left + 21f, r.top + 21f, r.right - 21f, r.bottom - 21f), 18f, 18f, p)
                }
                val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = hafs; color = Color.parseColor("#FFF6DC"); textSize = rowH * 0.42f
                    textAlign = Paint.Align.CENTER
                }
                val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E6B45") }
                val basmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = hafs; color = Color.BLACK; textSize = rowH * 0.34f
                    textAlign = Paint.Align.CENTER
                }
                for (ln in 1..15) {
                    val cy = topPad + rowH * (ln - 1)
                    when {
                        types[ln] == "surah-header" -> {
                            val fx = sidePad * 0.45f + 34f
                            val band = RectF(fx, cy + rowH * 0.10f, W - fx, cy + rowH * 0.90f)
                            val deep = Color.parseColor("#14603C")
                            val leaf = Color.parseColor("#2F8B57")
                            val gold = Color.parseColor("#C9A227")
                            bandPaint.shader = android.graphics.LinearGradient(
                                band.left, 0f, band.right, 0f, intArrayOf(deep, leaf, deep),
                                floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP
                            )
                            c.drawRoundRect(band, 16f, 16f, bandPaint)
                            bandPaint.shader = null
                            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
                            bp.strokeWidth = 3f; bp.color = gold
                            c.drawRoundRect(band, 16f, 16f, bp)
                            bp.strokeWidth = 1.2f; bp.color = Color.parseColor("#FFE9A8")
                            c.drawRoundRect(RectF(band.left + 7f, band.top + 7f, band.right - 7f, band.bottom - 7f), 11f, 11f, bp)
                            // وردات على الطرفين
                            val petal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF3D0") }
                            val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold }
                            fun rosette(cx: Float, cy2: Float, r0: Float) {
                                for (k in 0 until 8) {
                                    val a = k * 0.7853982f
                                    c.drawCircle(cx + kotlin.math.cos(a) * r0 * 0.66f, cy2 + kotlin.math.sin(a) * r0 * 0.66f, r0 * 0.30f, petal)
                                }
                                c.drawCircle(cx, cy2, r0 * 0.34f, disc)
                            }
                            rosette(band.left + band.height() * 0.58f, cy + rowH * 0.5f, band.height() * 0.34f)
                            rosette(band.right - band.height() * 0.58f, cy + rowH * 0.5f, band.height() * 0.34f)
                            c.drawText(heads[ln] ?: "", W / 2f, cy + rowH * 0.62f, headPaint)
                        }
                        types[ln] == "basmala" -> {
                            c.drawText(basms[ln] ?: "", W / 2f, cy + rowH * 0.70f, basmPaint)
                        }
                        words.containsKey(ln) -> {
                            c.drawText(words[ln]!!.joinToString(" "), W - sidePad, cy + rowH * 0.78f, paint)
                        }
                    }
                }
                val name = if (variant == "plain") "qcf-$page.png" else "qcf-$page-frame.png"
                File("/tmp/native/shots/$name").let { f ->
                    f.parentFile?.mkdirs()
                    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
            println("QCF page=$page size=${paint.textSize} textLines=${nums.size} heads=${heads.keys} basm=${basms.keys}")
        }
    }
}
