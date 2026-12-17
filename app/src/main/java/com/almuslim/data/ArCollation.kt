package com.almuslim.app.data

/**
 * ترتيب أبجدي عربي: بيتجاهل التشكيل والتطويل، ويوحّد الهمزات (أ إ آ ٱ → ا)،
 * وبيتجاهل «ال» التعريف في أول الكلمة، عشان القوايم تطلع زي أي قايمة عربية.
 */
object ArCollation {
    private val diacritics = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    fun key(s: String): String {
        var t = diacritics.replace(s, "").trim()
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
            .replace('ة', 'ه').replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي')
        if (t.startsWith("ال") && t.length > 3) t = t.substring(2)
        return t
    }
}
