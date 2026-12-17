package com.almuslim

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.quran.Tajweed
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** تقرير حكم-بحكم للفاتحة والبقرة ١-٢٠ من نفس مسار الرسم اللي التطبيق بيستخدمه. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TajweedReportTest {

    @Test
    fun reportFatihaAndBaqarah1to20() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Tajweed.prime(ctx)
        val a = JSONObject(ctx.assets.open("quran-lines.json").bufferedReader().use { it.readText() })
        val pages = a.getJSONArray("pages")
        val counter = HashMap<String, Int>()
        val words = ArrayList<Tajweed.WordRef>()
        for (pi in 0 until pages.length()) {
            val page = pages.getJSONObject(pi)
            val lines = page.getJSONArray("l")
            for (li in 0 until lines.length()) {
                val line = lines.getJSONArray(li)
                for (si in 0 until line.length()) {
                    val seg = line.getJSONArray(si)
                    val s = (seg.opt(0) as? Int) ?: continue
                    val ay = (seg.opt(1) as? Int) ?: continue
                    val inScope = (s == 1) || (s == 2 && ay <= 20)
                    if (!inScope) continue
                    val ws = seg.optJSONArray(2) ?: continue
                    for (wi in 0 until ws.length()) {
                        val k = "$s:$ay"
                        val n = (counter[k] ?: 0) + 1
                        counter[k] = n
                        words.add(Tajweed.WordRef(s, ay, n, ws.getString(wi)))
                    }
                }
            }
            if (page.optInt("s", 0) > 2) break
        }
        val plan = Tajweed.plan(words)
        println("REPORT_START words=${words.size} spans=${plan.size}")
        val counts = LinkedHashMap<String, Int>()
        plan.forEach { ps ->
            val w = words[ps.wordIndex]
            val letters = w.text.substring(ps.span.first, ps.span.last + 1)
            counts[ps.rule] = (counts[ps.rule] ?: 0) + 1
            println("${w.surah}:${w.ayah}  w${w.word}  ${w.text}  [${ps.rule}]  -> $letters")
        }
        println("--- counts ---")
        counts.forEach { (k, v) -> println("$k = $v") }
        println("--- uncoloured rule words ---")
        words.forEachIndexed { i, w ->
            val r = runCatching { Tajweed.javaClass.getDeclaredMethod("ruleForAny", Tajweed.WordRef::class.java).apply { isAccessible = true }.invoke(Tajweed, w) as String? }.getOrNull()
            if (r != null && r in Tajweed.shownRules && plan.none { it.wordIndex == i }) println("${w.surah}:${w.ayah} w${w.word} ${w.text} [$r] -> SKIPPED")
        }
        println("REPORT_END")
    }
}
