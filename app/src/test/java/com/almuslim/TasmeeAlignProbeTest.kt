package com.almuslim.app

import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.ArabicText
import com.almuslim.app.data.Quran
import com.almuslim.app.data.TasmeeMatch
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TasmeeAlignProbeTest {
    @Test
    fun probePage1() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val lines = Quran.pageLines(ctx)[0]
        val refs = Quran.pageRefs(ctx)[0]
        val ref = refs.flatMapIndexed { li, rs ->
            val line = lines.getOrNull(li).orEmpty()
            rs.filter { it.word > 0 }.mapNotNull { r ->
                if (r.end <= line.length) ArabicText.normalizeWord(line.substring(r.start, r.end)) else null
            }
        }
        println("PROBE refWords=" + ref.size)
        for (take in listOf(2, 4, 7, 10)) {
            val said = ArabicText.words(ref.take(take).joinToString(" "))
            val r = TasmeeMatch.align(ref, said)
            val firstPending = r.status.indexOfFirst { it == TasmeeMatch.Status.PENDING }
            println("PROBE said=$take cursor=" + r.cursor + " ok=" + r.ok.size + " wrong=" + r.wrong.size + " firstPending=" + firstPending)
        }
        // بعد الإصلاح: المحاذاة المقيَّدة
        for (take in listOf(2, 4, 7, 10)) {
            val said = ArabicText.words(ref.take(take).joinToString(" "))
            val r = TasmeeMatch.alignFrom(ref, said, 0)
            println("FIXED said=$take cursor=" + r.cursor + " ok=" + r.ok.size + " wrong=" + r.wrong.size)
        }
        val rz = TasmeeMatch.alignFrom(ref, ArabicText.words("الله الرحمن الرحيم"), 0)
        println("FIXED unrelated cursor=" + rz.cursor + " ok=" + rz.ok.size + " wrong=" + rz.wrong.size)
        val rMid = TasmeeMatch.alignFrom(ref, ArabicText.words(ref.drop(5).take(3).joinToString(" ")), 5)
        println("FIXED fromMid cursor=" + rMid.cursor + " ok=" + rMid.ok.size)
        // كلام فيه كلمة متكررة بعيدة (زي «الله») بدل التسميع الحقيقي
        val said2 = ArabicText.words("الله الرحمن الرحيم")
        val r2 = TasmeeMatch.align(ref, said2)
        println("PROBE commonWords cursor=" + r2.cursor + " ok=" + r2.ok.size + " wrong=" + r2.wrong.size)
        println("PROBE first12=" + ref.take(12).joinToString(","))
    }
}
