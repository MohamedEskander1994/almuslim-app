package com.almuslim.app.quran

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONObject

/**
 * تلوين أحكام التجويد على مستوى الكلمة.
 *
 * البيانات من cpfair/quran-tajweed (رخصة CC BY 4.0) بعد مطابقة كلمات نصنا (QPC Hafs) مع نص تنزيل.
 * الآيات اللي عدد كلماتها مش متطابق (١١٣ آية) مسيبناها من غير لون بدل ما نلوّن غلط.
 */
object Tajweed {

    private var table: JSONObject? = null
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        table = runCatching {
            JSONObject(context.assets.open("tajweed-words.json").bufferedReader().use { it.readText() })
        }.getOrNull()
    }

    /** اسم الحكم لكلمة معيّنة (١-based) أو null لو مش متأكدين. */
    fun ruleFor(context: Context, surah: Int, ayah: Int, word: Int): String? {
        load(context)
        val arr = runCatching { table?.optJSONArray("$surah:$ayah") }.getOrNull() ?: return null
        if (word < 1 || word > arr.length()) return null
        return arr.optString(word - 1, "").takeIf { it.isNotEmpty() }
    }

    /** الأحكام اللي بتتلوّن — الباقي (همزة وصل/ساكن/لام شمسية) بيظهر عادي. */
    val shownRules = listOf(
        "ghunnah", "idghaam_ghunnah", "idghaam_no_ghunnah", "idghaam_mutajanisayn",
        "idghaam_mutaqaribayn", "idghaam_shafawi", "ikhfa", "ikhfa_shafawi", "iqlab",
        "qalqalah", "izhar", "madd_246", "madd_muttasil", "madd_munfasil", "madd_6"
    )

    fun color(rule: String): Color? = when (rule) {
        "ghunnah" -> Color(0xFF3E7A55)
        "idghaam", "idghaam_ghunnah", "idghaam_no_ghunnah", "idghaam_mutajanisayn", "idghaam_mutaqaribayn", "idghaam_shafawi" -> Color(0xFF6A4E8C)
        "ikhfa", "ikhfa_shafawi" -> Color(0xFF2E6F72)
        "iqlab" -> Color(0xFF9C3F5F)
        "qalqalah" -> Color(0xFF3D5F8F)
        "izhar" -> Color(0xFF5B6770)
        "madd_2" -> Color(0xFFA8443C)
        "madd", "madd_246", "madd_muttasil", "madd_munfasil", "madd_6" -> Color(0xFF9B6A22)
        else -> null
    }

    /** ألوان الوضع الليلي — نفس الدرجات بس أفتح شوية عشان تبان على الخلفية الغامقة. */
    fun colorDark(rule: String): Color? = when (rule) {
        "ghunnah" -> Color(0xFF8FC49B)
        "idghaam", "idghaam_ghunnah", "idghaam_no_ghunnah", "idghaam_mutajanisayn", "idghaam_mutaqaribayn", "idghaam_shafawi" -> Color(0xFFB7A0D6)
        "ikhfa", "ikhfa_shafawi" -> Color(0xFF7FC0C2)
        "iqlab" -> Color(0xFFD79AAD)
        "qalqalah" -> Color(0xFF9BB6E0)
        "izhar" -> Color(0xFF9AA7B0)
        "madd_2" -> Color(0xFFE0928A)
        "madd", "madd_246", "madd_muttasil", "madd_munfasil", "madd_6" -> Color(0xFFD9B072)
        else -> null
    }

    // ===== تحديد الحروف اللي عليها الحكم جوّه الكلمة =====
    private fun isMark(c: Char): Boolean =
        c in '\u064B'..'\u065F' || c == '\u0670' || c in '\u06D6'..'\u06ED' || c == '\u0653' ||
            c == '\u06E2' || c == '\u06E5' || c == '\u06E6' || c == '\u06E7' || c == '\u06E8' || c == '\u06EA' || c == '\u06EB' || c == '\u06EC'

    private val QALQALAH = "قطبجد"
    private val IDGHAAM_LETTERS = "يرملون"
    private val IKHFA_LETTERS = "تثجدذزسشصضطظفقك"
    private val IZHAR_LETTERS = "ءأإؤئهعحغخ"
    private val HAMZA = "ءأإؤئ"
    private val MADD_LETTERS = "اوىيٱ"

    /** يقسّم الكلمة ل clusters: حرف أساسي + العلامات اللي بعده. */
    private fun clusters(text: String): List<IntRange> {
        val out = ArrayList<IntRange>()
        var i = 0
        while (i < text.length) {
            if (isMark(text[i])) { i++; continue }
            var j = i + 1
            while (j < text.length && isMark(text[j])) j++
            out.add(i until j)
            i = j
        }
        return out
    }

    /**
     * الحروف اللي بيقع عليها الحكم (مواضع داخل الكلمة). القائمة فاضية = منلوّنش حاجة
     * (أحسن من إننا نلوّن غلط).
     */
    fun isJunctionRule(rule: String): Boolean = rule in setOf(
        "izhar", "ikhfa", "ikhfa_shafawi", "iqlab",
        "idghaam_ghunnah", "idghaam_no_ghunnah", "idghaam_mutajanisayn",
        "idghaam_mutaqaribayn", "idghaam_shafawi"
    )

    /** هل الكلمة بتخلص بنون ساكنة أو تنوين؟ */
    fun endsWithNoonOrTanween(text: String): Boolean {
        val cs = clusters(text)
        val last = cs.lastOrNull() ?: return false
        val marks = text.substring(last.first + 1, last.last + 1)
        val tanween = marks.any { it == '\u064B' || it == '\u064C' || it == '\u064D' }
        val hasVowel = marks.any { it == '\u064E' || it == '\u064F' || it == '\u0650' || it == '\u064B' || it == '\u064C' || it == '\u064D' }
        val sukun = marks.any { it == '\u0652' || it == '\u06E1' || it == '\u06DF' || it == '\u06E0' }
        val noonSakin = text[last.first] == 'ن' && (sukun || !hasVowel)
        return tanween || noonSakin
    }

    /** موضع علامات التجويد بس (من غير الحرف الأساسي) — للتنوين. */
    private fun marksRange(r: IntRange): IntRange? = if (r.last > r.first) (r.first + 1)..r.last else null

    /** أول حرف في الكلمة (بعد تخطي العلامات والرموز). */
    fun firstBase(text: String): Char? = text.firstOrNull { !isMark(it) }

    /**
     * لما الحكم متسجّل على الكلمة اللي بعدها: بيرجّع موضع النون الساكنة أو التنوين في آخر
     * الكلمة دي، بشرط إن أول حرف في الكلمة اللي بعدها يكون من حروف الحكم. غير كده null.
     */
    fun trailingTarget(text: String, rule: String, nextWordFirst: Char?): IntRange? {
        val cs = clusters(text)
        val last = cs.lastOrNull() ?: return null
        val nb = nextWordFirst ?: return null
        val b = text[last.first]
        val marks = text.substring(last.first + 1, last.last + 1)
        fun hasMark(c: Char) = marks.contains(c)
        fun hasVowel() = marks.any { it == '\u064E' || it == '\u064F' || it == '\u0650' || it == '\u064B' || it == '\u064C' || it == '\u064D' }
        val isSakin = marks.any { it == '\u0652' || it == '\u06E1' || it == '\u06DF' || it == '\u06E0' } || !hasVowel()
        val tanween = marks.any { it == '\u064B' || it == '\u064C' || it == '\u064D' }
        val noonSakin = b == 'ن' && isSakin
        val meemSakin = b == 'م' && isSakin
        val ok = when (rule) {
            "ikhfa" -> (noonSakin || tanween) && nb in IKHFA_LETTERS
            "izhar" -> (noonSakin || tanween) && nb in IZHAR_LETTERS
            "iqlab" -> (noonSakin || tanween) && nb == 'ب'
            "ikhfa_shafawi" -> meemSakin && nb == 'ب'
            "idghaam_shafawi" -> meemSakin && nb == 'م'
            else -> false
        }
        if (!ok) return null
        if (hasMark('\u0640')) return null
        return last
    }

    fun spansFor(text: String, rule: String, nextWordFirst: Char? = null, prevWordEndsWithNoonOrTanween: Boolean = false): List<IntRange> {
        val cs = clusters(text)
        if (cs.isEmpty()) return emptyList()
        fun base(r: IntRange) = text[r.first]
        fun marks(r: IntRange) = text.substring(r.first + 1, r.last + 1)
        fun hasShadda(r: IntRange) = marks(r).contains('\u0651')
        // السكون في نص QPC مكتوب ۡ (U+06E1) وأحيانًا U+0652؛ والنون الساكنة قبل حرف الإخفاء
        // بتتكتب عارية من غير علامة — كل دي بتتحسب ساكنة
        fun hasSukun(r: IntRange) = marks(r).any { it == '\u0652' || it == '\u06E1' || it == '\u06DF' || it == '\u06E0' }
        fun hasVowel(r: IntRange) = marks(r).any { it == '\u064E' || it == '\u064F' || it == '\u0650' || it == '\u064B' || it == '\u064C' || it == '\u064D' }
        fun isSaakin(r: IntRange) = hasSukun(r) || !hasVowel(r)
        fun hasTanween(r: IntRange) = marks(r).any { it == '\u064B' || it == '\u064C' || it == '\u064D' }
        fun hasFatha(r: IntRange) = marks(r).contains('\u064E')
        fun hasKasra(r: IntRange) = marks(r).contains('\u0650')
        fun hasDamma(r: IntRange) = marks(r).contains('\u064F')
        // الحرف اللي بعد الحرف ده جوّه نفس الكلمة (null لو الحرف في آخر الكلمة — مش بنخمّن)
        fun nextBase(i: Int): Char? = cs.getOrNull(i + 1)?.let { base(it) }

        return when (rule) {
            // غنة: النون أو الميم المشدّدة — الشدّة دليل قاطع
            "ghunnah" -> cs.filter { (base(it) == 'ن' || base(it) == 'م') && hasShadda(it) }.take(1)

            // قلقلة: حرف القلقلة الساكن
            "qalqalah" -> cs.filter { base(it) in QALQALAH && isSaakin(it) }

            // إدغام: أول حرف في الكلمة لو عليه شدّة، أو لو الكلمة اللي قبلها منتهية بنون ساكنة/تنوين
            // وأول حرف هنا من حروف الإدغام (ده وصل مؤكد)
            "idghaam_ghunnah", "idghaam_no_ghunnah", "idghaam_mutajanisayn", "idghaam_mutaqaribayn" -> {
                val first = cs.firstOrNull()
                val merged = first?.takeIf { hasShadda(it) && base(it) in IDGHAAM_LETTERS }
                val joined = first?.takeIf {
                    base(it) in IDGHAAM_LETTERS && prevWordEndsWithNoonOrTanween
                }
                when {
                    merged != null -> listOf(merged)
                    joined != null -> listOf(joined)
                    else -> emptyList()
                }
            }

            // إدغام شفوي: ميم ساكنة بعدها ميم
            "idghaam_shafawi" -> {
                val i = cs.indexOfFirst { base(it) == 'م' && isSaakin(it) }
                if (i >= 0 && nextBase(i) == 'م') listOf(cs[i]) else emptyList()
            }

            // إخفاء شفوي: ميم ساكنة بعدها باء
            "ikhfa_shafawi" -> {
                val i = cs.indexOfFirst { base(it) == 'م' && isSaakin(it) }
                if (i >= 0 && nextBase(i) == 'ب') listOf(cs[i]) else emptyList()
            }

            // إخفاء: نون ساكنة بعدها حرف من حروف الإخفاء
            "ikhfa" -> {
                val i = cs.indexOfFirst { base(it) == 'ن' && isSaakin(it) }
                val nb = if (i >= 0) nextBase(i) else null
                val atEnd = i == cs.size - 1 && nextWordFirst != null && nextWordFirst in IKHFA_LETTERS
                if (i >= 0 && ((nb != null && nb in IKHFA_LETTERS) || atEnd)) listOf(cs[i]) else emptyList()
            }

            // إظهار: نون ساكنة بعدها حرف حلقي
            "izhar" -> {
                val i = cs.indexOfFirst { base(it) == 'ن' && isSaakin(it) }
                val nb = if (i >= 0) nextBase(i) else null
                val atEnd = i == cs.size - 1 && nextWordFirst != null && nextWordFirst in IZHAR_LETTERS
                if (i >= 0 && ((nb != null && nb in IZHAR_LETTERS) || atEnd)) listOf(cs[i]) else emptyList()
            }

            // إقلاب: نون ساكنة بعدها باء
            "iqlab" -> {
                val i = cs.indexOfFirst { base(it) == 'ن' && isSaakin(it) }
                val nb = if (i >= 0) nextBase(i) else null
                val atEnd = i >= 0 && i == cs.size - 1 && nextWordFirst == 'ب'
                val tanEnd = cs.lastOrNull()?.takeIf {
                    (hasTanween(it) || marks(it).any { m -> m == '\u06E2' || m == '\u06E0' }) && nextWordFirst == 'ب'
                }
                when {
                    i >= 0 && ((nb != null && nb == 'ب') || atEnd) -> listOf(cs[i])
                    tanEnd != null -> listOfNotNull(marksRange(tanEnd))
                    else -> emptyList()
                }
            }

            // مد: حرف المد لازم يكون عاري، وقبله الحركة المناسبة، ويكون آخر حرف في الكلمة
            // (أو بعده همزة في المد المتصل/المنفصل) — غير كده يبقى حرف عادي مش مد
            else -> if (rule.startsWith("madd")) {
                val madd = ArrayList<Int>()
                cs.forEachIndexed { idx, r ->
                    val b = base(r)
                    val prev = cs.getOrNull(idx - 1)
                    val isMaddLetter = !hasVowel(r) && when (b) {
                        'ا' -> prev != null && hasFatha(prev)
                        'ى' -> prev != null && (hasFatha(prev) || hasKasra(prev))
                        'و' -> prev != null && hasDamma(prev)
                        'ي' -> prev != null && hasKasra(prev)
                        else -> false
                    }
                    if (isMaddLetter) madd.add(idx)
                }
                val last = madd.lastOrNull()
                if (last == null) emptyList()
                else {
                    val isWordEnd = last == cs.size - 1
                    val nextIsHamza = cs.getOrNull(last + 1)?.let { base(it) in HAMZA } == true
                    when {
                        rule == "madd_muttasil" && nextIsHamza -> listOf(cs[last], cs[last + 1])
                        isWordEnd -> listOf(cs[last])
                        nextIsHamza && rule == "madd_munfasil" -> listOf(cs[last])
                        else -> emptyList()
                    }
                }
            } else emptyList()
        }
    }



    /**
     * مد لازم: حرف مد عاري بعده حرف مشدّد في نفس الكلمة (زي ٱلضَّآلِّينَ).
     * حكم قطعي مش محتاج بيانات.
     */
    fun maddLazim(text: String): List<IntRange> {
        val cs = clusters(text)
        if (cs.size < 2) return emptyList()
        fun marks(r: IntRange) = text.substring(r.first + 1, r.last + 1)
        fun hasVowel(r: IntRange) = marks(r).any { it == '\u064E' || it == '\u064F' || it == '\u0650' || it == '\u064B' || it == '\u064C' || it == '\u064D' }
        val out = ArrayList<IntRange>()
        for (i in 0 until cs.size - 1) {
            val r = cs[i]
            val nxt = cs[i + 1]
            if (hasVowel(r)) continue
            val b = text[r.first]
            // همزة الوصل في أول الكلمة مش حرف مد
            if (i == 0 && b == '\u0671') continue
            val prev = cs.getOrNull(i - 1) ?: continue
            val pm = marks(prev)
            val isMadd = when (b) {
                'ا', 'آ' -> pm.contains('\u064E')
                'ى' -> pm.contains('\u064E') || pm.contains('\u0650')
                'و' -> pm.contains('\u064F')
                'ي' -> pm.contains('\u0650')
                else -> false
            }
            if (isMadd && marks(nxt).contains('\u0651')) out.add(r)
        }
        return out
    }


    /**
     * إظهار: نون ساكنة أو تنوين بعدها حرف حلقي (ء ه ع ح غ خ) — جوّه الكلمة أو في أول الكلمة اللي بعدها.
     * بيانات المصدر مش دايمًا بتعلّم الإظهار، فبنحسبه هنا.
     */
    fun izharSpans(text: String, nextWordFirst: Char?): List<IntRange> {
        val cs = clusters(text)
        if (cs.isEmpty()) return emptyList()
        fun marks(r: IntRange) = text.substring(r.first + 1, r.last + 1)
        fun hasVowel(r: IntRange) = marks(r).any { it == '\u064E' || it == '\u064F' || it == '\u0650' || it == '\u064B' || it == '\u064C' || it == '\u064D' }
        fun isSaakin(r: IntRange) = marks(r).any { it == '\u0652' || it == '\u06E1' || it == '\u06DF' || it == '\u06E0' } || !hasVowel(r)
        fun hasTanween(r: IntRange) = marks(r).any { it == '\u064B' || it == '\u064C' || it == '\u064D' }
        val out = ArrayList<IntRange>()
        cs.forEachIndexed { i, r ->
            val b = text[r.first]
            val next = cs.getOrNull(i + 1)?.let { text[it.first] } ?: nextWordFirst
            if (next == null || next !in IZHAR_LETTERS) return@forEachIndexed
            if (b == 'ن' && isSaakin(r)) out.add(r)
            else if (i == cs.size - 1 && hasTanween(r)) marksRange(r)?.let { out.add(it) }
        }
        return out
    }

    /** كلمة في ترتيب القراءة. */
    data class WordRef(val surah: Int, val ayah: Int, val word: Int, val text: String)

    /** موضع ملوّن: رقم الكلمة في القائمة + مواضع الحروف جوّاها + الحكم. */
    data class PlannedSpan(val wordIndex: Int, val span: IntRange, val rule: String)

    /**
     * خطة التلوين لصفحة كاملة: بتحسب مواضع الأحكام لكل كلمة، وبتحوّل حكم الوصل
     * (إخفاء/إقلاب/إظهار/إدغام) على النون أو التنوين اللي في آخر الكلمة اللي قبلها
     * لما يكون متسجّل على الكلمة اللي بعدها.
     */
    fun plan(words: List<WordRef>): List<PlannedSpan> {
        val out = ArrayList<PlannedSpan>()
        // مد لازم: بنحسبه بنفسنا لأنه مش موجود في بيانات المصدر
        words.forEachIndexed { i, w ->
            maddLazim(w.text).forEach { out.add(PlannedSpan(i, it, "madd_6")) }
            val nextFirst = words.getOrNull(i + 1)?.let { firstBase(it.text) }
            izharSpans(w.text, nextFirst).forEach { out.add(PlannedSpan(i, it, "izhar")) }
        }
        words.forEachIndexed { i, w ->
            val rule = ruleForAny(w) ?: return@forEachIndexed
            if (rule !in shownRules) return@forEachIndexed
            val nextFirst = words.getOrNull(i + 1)?.let { firstBase(it.text) }
            val prevEndsNoon = words.getOrNull(i - 1)?.let { endsWithNoonOrTanween(it.text) } == true
            val own = spansFor(w.text, rule, nextFirst, prevEndsNoon)
            if (own.isNotEmpty()) {
                own.forEach { out.add(PlannedSpan(i, it, rule)) }
                return@forEachIndexed
            }
            if (isJunctionRule(rule) && i > 0) {
                val prev = words[i - 1]
                val t = trailingTarget(prev.text, rule, firstBase(w.text))
                if (t != null) out.add(PlannedSpan(i - 1, t, rule))
            }
        }
        return out
    }

    // ruleFor محتاج Context لتحميل الملف؛ بنخزّن الجدول بعد أول تحميل عشان plan() تشتغل من غير Context
    private var ctxRef: android.content.Context? = null
    fun prime(context: android.content.Context) { ctxRef = context.applicationContext; load(context) }
    private fun ruleForAny(w: WordRef): String? {
        val c = ctxRef ?: return null
        return ruleFor(c, w.surah, w.ayah, w.word)
    }

    fun arabicName(rule: String): String = when (rule) {
        "ghunnah" -> "غنة"
        "idghaam_ghunnah" -> "إدغام بغنة"
        "idghaam_no_ghunnah" -> "إدغام بغير غنة"
        "idghaam_mutajanisayn" -> "إدغام متجانسين"
        "idghaam_mutaqaribayn" -> "إدغام متقاربين"
        "idghaam_shafawi" -> "إدغام شفوي"
        "ikhfa" -> "إخفاء"
        "ikhfa_shafawi" -> "إخفاء شفوي"
        "iqlab" -> "إقلاب"
        "qalqalah" -> "قلقلة"
        "izhar" -> "إظهار"
        "madd_2" -> "مد طبيعي"
        "madd_246" -> "مد عارض/لين"
        "madd_muttasil" -> "مد متصل"
        "madd_munfasil" -> "مد منفصل"
        "madd_6" -> "مد لازم"
        else -> rule
    }
}
