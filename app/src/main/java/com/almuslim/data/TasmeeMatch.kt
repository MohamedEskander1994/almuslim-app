package com.almuslim.app.data

/**
 * محاذاة كلمات الآية مع الكلام المتعرَّف عليه، كلمة بكلمة، مع تسامح فى
 * الحروف القريبة والمدّات. النتيجة: حالة كل كلمة + مؤشر التقدّم.
 */
object TasmeeMatch {

    enum class Status { OK, WRONG, MISSING, PENDING }

    data class Result(val status: List<Status>, val cursor: Int) {
        val ok: Set<Int> get() = status.indices.filter { status[it] == Status.OK }.toSet()
        val wrong: Set<Int>
            get() = status.indices.filter { status[it] == Status.WRONG || status[it] == Status.MISSING }.toSet()
    }

    /** هل الكلمتان تعتبران نفس الكلمة مع التسامح؟ */
    fun same(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        val minLen = minOf(a.length, b.length)
        val maxLen = maxOf(a.length, b.length)
        if (minLen <= 2) return false
        if (maxLen - minLen > 2) return false
        val d = ArabicText.distance(a, b)
        return if (minLen >= 6) d <= 2 else d <= 1
    }


    /**
     * محاذاة مقيَّدة بنافذة صغيرة تبدأ من موضع المؤشر الحالى، بدل محاذاة الصفحة كلها.
     * الهدف: النص ما يتكشفيش غير بكلام المتكلم فعلاً — التقدّم ما يسبقش عدد الكلمات اللى اتقالت.
     */
    fun alignFrom(ref: List<String>, said: List<String>, start: Int, lookahead: Int = 2): Result {
        val n = ref.size
        if (n == 0) return Result(emptyList(), 0)
        var cur = start.coerceIn(0, n)
        val status = MutableList(n) { Status.PENDING }
        for (w in said) {
            if (cur >= n) break
            var matched = -1
            var k = 0
            while (k <= lookahead && cur + k < n) {
                if (same(ref[cur + k], w)) { matched = cur + k; break }
                k++
            }
            if (matched < 0) continue
            for (m in cur until matched) status[m] = Status.WRONG
            status[matched] = Status.OK
            cur = matched + 1
        }
        return Result(status, cur)
    }

    fun align(ref: List<String>, said: List<String>): Result {
        val n = ref.size
        val m = said.size
        if (n == 0) return Result(emptyList(), 0)
        if (m == 0) return Result(List(n) { Status.PENDING }, 0)

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 1..n) dp[i][0] = i
        for (j in 1..m) dp[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val cost = if (same(ref[i - 1], said[j - 1])) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j - 1] + cost, dp[i - 1][j] + 1, dp[i][j - 1] + 1)
            }
        }

        val status = Array(n) { Status.PENDING }
        var i = n
        var j = m
        while (i > 0 && j > 0) {
            val cost = if (same(ref[i - 1], said[j - 1])) 0 else 1
            when {
                dp[i][j] == dp[i - 1][j - 1] + cost -> {
                    status[i - 1] = if (cost == 0) Status.OK else Status.WRONG
                    i--
                    j--
                }
                dp[i][j] == dp[i - 1][j] + 1 -> {
                    status[i - 1] = Status.MISSING
                    i--
                }
                else -> j--
            }
        }
        while (i > 0) {
            status[i - 1] = Status.MISSING
            i--
        }

        // الكلمات اللى بعد آخر كلمة اتقالت (صح أو غلط) لسه ماوصلناهاش → معلّقة مش أخطاء
        var lastEvaluated = -1
        for (k in status.indices) if (status[k] == Status.OK || status[k] == Status.WRONG) lastEvaluated = k
        if (lastEvaluated >= 0) {
            for (k in lastEvaluated + 1 until n) status[k] = Status.PENDING
        } else {
            return Result(List(n) { Status.PENDING }, 0)
        }
        return Result(status.toList(), lastEvaluated + 1)
    }
}
