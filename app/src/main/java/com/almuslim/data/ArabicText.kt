package com.almuslim.app.data

/**
 * تطبيع النص العربى قبل المقارنة: شيل التشكيل والعلامات والتطويل،
 * وتوحيد الألف/الهمزة/الياء/التاء المربوطة، وضغط الحروف المكرّرة (المدّات).
 */
object ArabicText {

    private val MARKS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u08D3-\\u08FF]")
    private val SPLIT = Regex("[^\\p{L}\\p{M}]+")

    fun normalizeWord(raw: String): String {
        val clean = MARKS.replace(raw, "")
        val sb = StringBuilder(clean.length)
        for (ch in clean) {
            if (ch == '\u0640') continue
            val c = when (ch) {
                '\u0623', '\u0625', '\u0622', '\u0671' -> '\u0627'
                '\u0649', '\u0626' -> '\u064A'
                '\u0624' -> '\u0648'
                '\u0629' -> '\u0647'
                else -> ch
            }
            if (c in '\u0621'..'\u064A') {
                if (sb.isEmpty() || sb[sb.length - 1] != c) sb.append(c)
            }
        }
        return sb.toString()
    }

    fun words(text: String): List<String> =
        text.split(SPLIT).map { normalizeWord(it) }.filter { it.isNotEmpty() }

    /** مسافة ليفنشتاين بين كلمتين. */
    fun distance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }
}
