package com.almuslim.app

import com.almuslim.app.data.ArabicText
import com.almuslim.app.data.TasmeeMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TasmeeVoiceTest {

    @Test
    fun normalizationStripsDiacriticsAndUnifiesLetters() {
        assertEquals("الحج", ArabicText.normalizeWord("ٱلۡحَجُّ"))
        assertEquals("الحي", ArabicText.normalizeWord("الحى"))
        assertEquals("صلاه", ArabicText.normalizeWord("صلاة"))
        assertEquals("امن", ArabicText.normalizeWord("آمن"))
        assertEquals("", ArabicText.normalizeWord("،؛"))
    }

    @Test
    fun wordsSplitsAndDropsPunctuation() {
        val w = ArabicText.words("وَلَا فُسُوقَ، وَلَا جِدَالَ ۖ")
        assertEquals(listOf("ولا", "فسوق", "ولا", "جدال"), w)
    }

    @Test
    fun tolerantMatchAcceptsSmallTyposButNotShortWords() {
        assertTrue(TasmeeMatch.same("معلومات", "معلومت"))
        assertTrue(TasmeeMatch.same("فرض", "فرص"))
        assertFalse(TasmeeMatch.same("في", "فيه"))
        assertFalse(TasmeeMatch.same("الحج", "الصبر"))
    }

    @Test
    fun alignmentMarksMatchedWrongAndPending() {
        val ref = listOf("الحج", "اشهر", "معلومات", "فمن", "فرض", "فيهن", "الحج")
        val said = listOf("الحج", "اشهر", "معلومات", "فمن", "فرض", "الحج")
        val r = TasmeeMatch.align(ref, said)
        assertEquals(TasmeeMatch.Status.OK, r.status[0])
        assertEquals(TasmeeMatch.Status.MISSING, r.status[5])
        assertEquals(TasmeeMatch.Status.OK, r.status[6])
        assertEquals(7, r.cursor)
        assertEquals(setOf(5), r.wrong)
    }

    @Test
    fun alignmentStopsAtLastSpokenWord() {
        val ref = listOf("الحج", "اشهر", "معلومات", "فمن", "فرض")
        val said = listOf("الحج", "اشهر")
        val r = TasmeeMatch.align(ref, said)
        assertEquals(2, r.cursor)
        assertEquals(listOf(TasmeeMatch.Status.OK, TasmeeMatch.Status.OK, TasmeeMatch.Status.PENDING, TasmeeMatch.Status.PENDING, TasmeeMatch.Status.PENDING), r.status)
        assertTrue(r.wrong.isEmpty())
    }

    @Test
    fun wrongWordIsMarkedAndCursorAdvances() {
        val ref = listOf("الحج", "اشهر", "معلومات")
        val said = listOf("الحج", "الصبر", "معلومات")
        val r = TasmeeMatch.align(ref, said)
        assertEquals(TasmeeMatch.Status.WRONG, r.status[1])
        assertEquals(3, r.cursor)
        assertEquals(setOf(1), r.wrong)
    }

    @Test
    fun emptySpeechLeavesEverythingPending() {
        val r = TasmeeMatch.align(listOf("الحج", "اشهر"), emptyList())
        assertEquals(0, r.cursor)
        assertTrue(r.status.all { it == TasmeeMatch.Status.PENDING })
    }
}
