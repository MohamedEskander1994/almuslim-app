package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.almuslim.app.quran.QuranAudio
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Quran
import com.almuslim.app.data.SURAHS
import com.almuslim.app.data.Surah

/** الصفحه بتتعرض من صورة المطبوع نفسها، مش رسم خط. */
private const val MUSHAF_IMAGE_PAGES = true

private fun quranFont(context: android.content.Context): FontFamily =
    FontFamily(Font(path = "fonts/kfgqpc_hafs_uthmanic_script.ttf", assetManager = context.assets))

private fun ar(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

@Composable
fun QuranScreen(
    onSelectTab: (AlTab) -> Unit,
    initialSurah: Surah? = null,
    initialPage: Int = 1,
    previewSelect: Pair<Int, Int>? = null,
    previewSheet: String? = null,
    showSurahBand: Boolean = true,
    demoHighlight: String? = null,
    demoWord: Triple<Int, Int, Int>? = null
) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(initialSurah) }
    var showList by remember { mutableStateOf(initialSurah != null) }
    val prefs = remember(context) { com.almuslim.app.data.Settings(context) }
    androidx.compose.runtime.LaunchedEffect(Unit) { com.almuslim.app.data.MushafPaper.load(context) }
    var page by remember { mutableStateOf(if (initialPage > 1) initialPage else prefs.lastPage) }
    // اختيار شكل المصحف: نص مرسوم (زي الويب) أو صفحات مصورة — محفوظ في الإعدادات
    // أصل المصحف: صفحة مطبوعة كصورة، ومفيش أى رسم فوقها. الإعداد القديم بيتجاهل.
    val imagePages = MUSHAF_IMAGE_PAGES
    val playingAyah = com.almuslim.app.quran.QuranAudio.playingAyah
    androidx.compose.runtime.LaunchedEffect(playingAyah) {
        val cur = playingAyah ?: return@LaunchedEffect
        val target = com.almuslim.app.data.Quran.pageOfAyah(context, cur.first, cur.second)
        if (target != null && target != page) page = target
    }
    var query by remember { mutableStateOf("") }
    var sheet by remember { mutableStateOf(previewSheet) }
    val bookmarked = remember(page, sheet) { page in prefs.bookmarks }
    androidx.compose.runtime.LaunchedEffect(page) { prefs.lastPage = page }
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            val surah = open
            if (surah != null) {
                SurahReader(surah = surah, onBack = { open = null; showList = true })
            } else if (showList) {
                QuranList(
                    query = query,
                    onQuery = { query = it },
                    onOpen = { surah ->
                        val startPage = Quran.surahStartPage(context)[surah.n]
                        if (startPage != null) {
                            page = startPage
                            showList = false
                        } else {
                            open = surah
                            showList = false
                        }
                    }
                )
            } else {
                if (true) {
                    MushafImagePage(
                        page = page,
                        bottomPad = 78.dp,
                        showBand = false,
                        demo = demoHighlight,
                        onPrev = { if (page > 1) page -= 1 },
                        onNext = { if (page < 604) page += 1 }
                    )
                } else {
                    MushafPage(
                        page = page,
                        previewSelect = previewSelect,
                        onPrev = { if (page > 1) page -= 1 },
                        onNext = { if (page < 604) page += 1 },
                        bottomPad = 78.dp,
                        demoWord = demoWord
                    )
                }
                MushafActionBar(
                    bookmarked = bookmarked,
                    onHome = { onSelectTab(AlTab.Home) },
                    onKhatma = { sheet = "khatma" },
                    onIndex = { sheet = "index" },
                    onMarks = { sheet = "marks" },
                    onMore = { sheet = "more" },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                )
            }
            if (open != null || showList) {
                AlBottomBar(active = AlTab.Quran, onSelect = onSelectTab, modifier = Modifier.align(Alignment.BottomCenter), compact = true, paperColor = com.almuslim.app.data.MushafPaper.color())
            }
            when (sheet) {
                "index" -> MushafIndexDialog(onClose = { sheet = null }, onGo = { page = it })
                "khatma" -> KhatmaDialog(
                    prefs, page,
                    onGo = { page = it },
                    onAdvance = { reached -> prefs.lastPage = reached; page = reached },
                    onClose = { sheet = null }
                )
                "marks" -> MushafBookmarksDialog(prefs, page, onGo = { page = it }, onClose = { sheet = null })
                "more" -> MushafMoreSheet(prefs, onClose = { sheet = null }, onOpenReciters = { sheet = "reciters" }, onOpenDownloads = { sheet = "downloads" }, onOpenTafsir = { sheet = "tafsir" })
                "tafsir" -> TafsirPickerDialog(prefs, onClose = { sheet = null })
                "downloads" -> QuranDownloadsDialog(onClose = { sheet = null })
                "reciters" -> ReciterDialog(onClose = { sheet = null })
            }
        }
    }
}

@Composable
private fun QuranList(query: String, onQuery: (String) -> Unit, onOpen: (Surah) -> Unit) {
    val filtered = remember(query) {
        if (query.isBlank()) SURAHS else SURAHS.filter { it.name.contains(query.trim()) || it.n.toString() == query.trim() }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 18.dp, bottom = 96.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_obj_quran),
                contentDescription = null,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(com.almuslim.app.data.Strings.t("القرآن الكريم"), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Spacer(Modifier.height(2.dp))
                Text(com.almuslim.app.data.Strings.t("١١٤ سورة · مصحف المدينة"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(AlColors.card)
                .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(AlIcons.quran, contentDescription = null, tint = AlColors.ink3, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(com.almuslim.app.data.Strings.t("ابحث باسم السورة أو رقمها"), fontSize = 14.sp, color = AlColors.ink3)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = AlColors.ink, textDirection = TextDirection.Rtl)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        filtered.forEach { surah ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AlColors.card)
                    .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                    .clickable { onOpen(surah) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(AlColors.goldWash),
                    contentAlignment = Alignment.Center
                ) {
                    Text(ar(surah.n), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(surah.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                    Text(
                        surah.place + " · " + ar(surah.ayahs) + " آية",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlColors.ink3
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SurahReader(surah: Surah, onBack: () -> Unit) {
    val context = LocalContext.current
    val ayahs by produceState(initialValue = emptyList<Pair<Int, String>>(), surah.n) {
        value = Quran.surahAyahs(context, surah.n)
    }
    val mushaf = remember(context) { quranFont(context) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 32.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(surah.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                    .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Text("\u2192", fontSize = 18.sp, color = AlColors.ink)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            surah.place + " · " + ar(surah.ayahs) + " آية",
            style = MaterialTheme.typography.labelMedium,
            color = AlColors.ink3
        )
        Spacer(Modifier.height(14.dp))
        if (surah.n != 1 && surah.n != 9) {
            Text(
                "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                fontFamily = mushaf,
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 23.sp,
                    lineHeight = 50.sp,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = true),
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                        androidx.compose.ui.text.style.LineHeightStyle.Trim.None
                    )
                ),
                color = AlColors.gold2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
        }
        ayahs.forEach { (number, text) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(
                    text,
                    fontFamily = mushaf,
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 22.sp,
                        lineHeight = 58.sp,
                        textDirection = TextDirection.Rtl,
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = true),
                        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                            androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                            androidx.compose.ui.text.style.LineHeightStyle.Trim.None
                        )
                    ),
                    color = AlColors.ink,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(AlColors.goldWash),
                    contentAlignment = Alignment.Center
                ) {
                    Text(ar(number), fontSize = 10.sp, color = AlColors.gold)
                }
            }
        }
    }
}

/** الحجم الثابت الوحيد لنص المصحف (sp) — مقاس لقراءة مريحة على طول الذراع. */
const val MUSHAF_TEXT_SP = 32
// مقياس واحد ثابت لكل صفحات المصحف (مضبوط على مقاس 2.4.21)
const val MUSHAF_SCALE = 0.93f
// سمك تسميك الحروف (0 = بدون تسميك)
var MUSHAF_THICKEN_DP = 0.25f
// إزاحة تجريبية لعلامات التنوين (بالـsp، سالب = لفوق)
var MUSHAF_TANWEEN_SHIFT_SP = 0f
// تجربة: رسم علامة التنوين منفصلة ومرفوعة فوق آخر حرف
var MUSHAF_TANWEEN_DETACH = false
// وضع قياس: العلامات بتترسم أحمر عشان نقيس حبرها من البكسل
var MUSHAF_TANWEEN_MEASURE = false
// معاينة: بسملة جوه برواز السورة للصفحات اللي بتبدأ سورة ومفيهاش سطر بسملة
var MUSHAF_BASMALA_IN_FRAME = false
// وضع توليد إحداثيات الكلمات: بيسجّل مستطيل كل كلمة من نفس الـlayout اللي بيترسم
var MUSHAF_DUMP_WORDS = false
var MUSHAF_TANWEEN_LIFT_DP = 1.2f
// جدول الرفع المقيس من البكسل: مفتاح = (كود الحرف قبل العلامة * 1000 + كود العلامة)، القيمة = رفع بوحدات الـlayout
var MUSHAF_TANWEEN_LIFT: Map<Int, Float> = emptyMap()
fun tanweenKey(letter: Char, mark: Char): Int = letter.code * 1000 + mark.code
fun isAboveTanween(c: Char): Boolean = c == '\u0657' || c == '\u065E' || c == '\u0658' || c == '\u064B' || c == '\u064C'

data class TasmeeMask(val pos: Int, val wrong: Set<Int>, val correct: Set<Int> = emptySet(), val reveal: Boolean = false)

@Composable
internal fun MushafPage(
    page: Int, previewSelect: Pair<Int, Int>?, onPrev: () -> Unit, onNext: () -> Unit,
    tasmee: TasmeeMask? = null, bottomPad: androidx.compose.ui.unit.Dp = 66.dp, onHome: (() -> Unit)? = null,
    demoWord: Triple<Int, Int, Int>? = null, onToggleMode: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val pages by produceState(initialValue = emptyList<List<String>>(), Unit) {
        value = Quran.pageLines(context)
    }
    val meta by produceState(initialValue = emptyMap<Int, Quran.PageMeta>(), Unit) {
        value = Quran.pageMeta(context)
    }
    val mushaf = remember(context) { quranFont(context) }
    val prefs = remember(context) { com.almuslim.app.data.Settings(context) }
    // حجم واحد ثابت لنص المصحف — مفيش إعداد حجم فى أى شاشة، والقيم القديمة المحفوظة بتتجاهل.
    val density = LocalDensity.current
    val refPages by produceState(initialValue = emptyList<List<List<Quran.WordRef>>>(), Unit) {
        value = Quran.pageRefs(context)
    }
    val pageRefs = refPages.getOrNull(page - 1) ?: emptyList()
    var selected by remember(page) { mutableStateOf<Pair<Int, Int>?>(demoWord?.let { it.first to it.second } ?: previewSelect) }
    var tappedWord by remember(page) { mutableStateOf<Triple<Int, Int, Int>?>(demoWord) }
    var tafsirFor by remember(page) { mutableStateOf<Pair<Int, Int>?>(null) }
    var reciterPick by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { QuranAudio.loadReciter(context) }
    DisposableEffect(page) { onDispose { QuranAudio.stop() } }
    val lines = pages.getOrNull(page - 1) ?: emptyList()
    val pageMeta = meta[page]
    val surah = SURAHS.firstOrNull { it.n == (pageMeta?.surah ?: 1) }
    var drag by remember(page) { mutableStateOf(0f) }
    var boxTopPx by remember(page) { mutableStateOf(0f) }
    var pageHPx by remember(page) { mutableStateOf(0f) }
    val order = remember(pageRefs) {
        val m = HashMap<Pair<Int, Int>, Int>()
        var n = 0
        pageRefs.forEachIndexed { li, refs -> refs.forEach { r -> if (r.word > 0) { m[li to r.start] = n; n++ } } }
        m
    }
    val measurer = rememberTextMeasurer()
    // قياس منفصل لنسخ العلامات المرفوعة، عشان مايغيّرش قياسات السطر نفسه
    val markMeasurer = rememberTextMeasurer(cacheSize = 2)

    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        if (reciterPick) {
            AlertDialog(
                onDismissRequest = { reciterPick = false },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { reciterPick = false }) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
                title = { Text(com.almuslim.app.data.Strings.t("القارئ"), color = AlColors.ink, fontSize = 17.sp) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        com.almuslim.app.quran.quranReciters.forEach { r ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .clickable { QuranAudio.selectReciter(context, r.id); reciterPick = false }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(r.name, fontSize = 15.sp, color = if (r.id == QuranAudio.reciterId) AlColors.gold2 else AlColors.ink, modifier = Modifier.weight(1f))
                                if (r.id == QuranAudio.reciterId) Text("✓", color = AlColors.gold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            )
        }
        tafsirFor?.let { t ->
            val slug = remember(t) { prefs.tafsirSlug }
            val body = remember(t, slug) { com.almuslim.app.data.Tafsir.text(context, page, t.first, t.second) }
            val sName = SURAHS.firstOrNull { it.n == t.first }?.name.orEmpty()
            AlertDialog(
                onDismissRequest = { tafsirFor = null },
                confirmButton = { TextButton(onClick = { tafsirFor = null }) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
                title = { Text("سورة $sName · آية ${t.second}", color = AlColors.ink, fontSize = 16.sp) },
                text = {
                    Column(Modifier.height(440.dp).verticalScroll(rememberScrollState())) {
                        Text(
                            com.almuslim.app.data.Tafsir.bySlug(slug).name,
                            fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.ink
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            body ?: com.almuslim.app.data.Strings.t("التفسير ده لسه مش منزّل — نزّله من «المزيد» ← «التفسير»."),
                            color = AlColors.ink, fontSize = 19.sp, lineHeight = 36.sp
                        )
                    }
                }
            )
        }
        Column(
            Modifier.fillMaxSize().background(com.almuslim.app.data.MushafPaper.color())
                .onGloballyPositioned { pageHPx = it.size.height.toFloat() }
                .padding(horizontal = 4.dp).padding(bottom = bottomPad)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    (surah?.let { ar(it.n) + " " + it.name + " (" + ar(it.ayahs) + ")" }) ?: "",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AlColors.marker,
                    maxLines = 1
                )
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(ar(page), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.marker)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    pageMeta?.let { "الجزء " + ar(it.juz) + " (" + ar(it.juzRub) + "/٨)" } ?: "",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AlColors.marker,
                    maxLines = 1
                )
                if (onToggleMode != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(AlColors.goldWash)
                            .border(1.dp, AlColors.gold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable { onToggleMode() }
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            com.almuslim.app.data.Strings.t("صفحات"),
                            fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AlColors.gold
                        )
                    }
                }
                if (onHome != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.line, RoundedCornerShape(10.dp)).clickable(onClick = onHome),
                        contentAlignment = Alignment.Center
                    ) { Icon(AlIcons.home, contentDescription = com.almuslim.app.data.Strings.t("الرئيسية"), tint = AlColors.ink, modifier = Modifier.size(15.dp)) }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(AlColors.line))
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { boxTopPx = it.positionInRoot().y }
                    .pointerInput(page, tasmee == null) {
                        if (tasmee == null) detectHorizontalDragGestures(
                            onDragEnd = {
                                if (drag > 90f) onNext() else if (drag < -90f) onPrev()
                                drag = 0f
                            },
                            onHorizontalDrag = { _, amount -> drag += amount }
                        )
                    }
            ) {
                // نسب المطبوع (مقيسة من صورة صفحة ١١٢ من مصحف المدينة):
                // عرض النص ٧١.٥٪ من عرض الصفحة، وارتفاع كتلة النص = ١٥ × ٠.٠٧٥١ × العرض
                val wPx0 = constraints.maxWidth.toFloat()
                val sidePadPx = with(density) { 15.dp.toPx() }
                // كتلة النص تملّي مساحة النص كاملة (من تحت الهيدر لفوق الشريط)
                val blockHPx = constraints.maxHeight.toFloat()
                // 2.4.21: أول سطر عند ٠.١٠١ من ارتفاع الصفحة، وخطوة السطر ٠.٠٥٤٢
                val stdRowPx = pageHPx * 0.0542f
                var rowHeight = with(density) { stdRowPx.toDp() }
                val wPx = constraints.maxWidth.toFloat()
                var hPx = stdRowPx
                val insetPx = with(density) { 2.dp.toPx() }
                val requested = MUSHAF_TEXT_SP
                val base = TextStyle(fontFamily = mushaf, fontSize = requested.sp, textDirection = TextDirection.Rtl, textAlign = TextAlign.Start)
                val tajweedOn = false // المستخدم مش عايز أى خطوط أو تلوين فوق الكلام
                val playingAyah = com.almuslim.app.quran.QuranAudio.playingAyah
                val ink = AlColors.mushafInk
                val slots = 15
                val shown = ArrayList<String>(slots)
                lines.forEach { line ->
                    shown.add(when {
                        line.startsWith("@surah:") -> SURAHS.firstOrNull { it.n == line.substringAfter(':').toIntOrNull() }?.let { "سورة " + it.name }.orEmpty()
                        line == "@basmala" -> "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                        else -> line
                    })
                }
                while (shown.size < slots) shown.add("")
                // خريطة التلوين: بنحسبها مرة واحدة للصفحة قبل الرسم، عشان نقدر نلوّن حكم بين كلمتين
                val tjSpans = HashMap<Int, ArrayList<Pair<IntRange, androidx.compose.ui.graphics.Color>>>()
                if (tajweedOn && tasmee == null) {
                    val tj = com.almuslim.app.quran.Tajweed
                    tj.prime(androidx.compose.ui.platform.LocalContext.current)
                    class W(val line: Int, val start: Int)
                    val refs = ArrayList<W>()
                    val wrefs = ArrayList<com.almuslim.app.quran.Tajweed.WordRef>()
                    shown.forEachIndexed { li, ln ->
                        val raw = lines.getOrElse(li) { "" }
                        if (ln.isBlank() || raw.startsWith("@")) return@forEachIndexed
                        pageRefs.getOrElse(li) { emptyList() }.forEach { r ->
                            if (r.word > 0 && r.end <= ln.length) {
                                refs.add(W(li, r.start))
                                wrefs.add(com.almuslim.app.quran.Tajweed.WordRef(r.surah, r.ayah, r.word, ln.substring(r.start, r.end)))
                            }
                        }
                    }
                    tj.plan(wrefs).forEach { ps ->
                        val rule = ps.rule
                        val col = if (AlColors.dark) tj.colorDark(rule) else tj.color(rule)
                        if (col != null) {
                            val w = refs[ps.wordIndex]
                            tjSpans.getOrPut(w.line) { ArrayList() }
                                .add(((w.start + ps.span.first)..(w.start + ps.span.last)) to col)
                        }
                    }
                }
                // السطور الفاضية في الصفحة (بين السور وفي آخر الصفحة) بتاخد نص ارتفاع السطر
                // بدل ارتفاع كامل، عشان الفراغات ما تبقاش ضخمة زي ما كانت في آخر المصحف
                val lastInk = shown.indexOfLast { it.isNotBlank() }
                // الصفحات اللي المصدر بيقطعها قبل ١٥ سطر (زي صفحتي ١ و٢) بنوزّع أسطرها على ارتفاع الصفحة
                val srcRows = lines.size
                val usedRows = if (srcRows < 12) srcRows.coerceIn(1, 15) else 15
                // الصفحات القصيرة (زي صفحة ٢) بتسيب فراغ تحت زي المطبوع — مش بنمدد السطور على الصفحة
                // هل الصفحة بتبدأ سورة ومفيهاش سطر بسملة؟ (غير الفاتحة والتوبة)
                val firstRaw = lines.firstOrNull { it.isNotBlank() }.orEmpty()
                val firstSurahN = if (firstRaw.startsWith("@surah:")) firstRaw.substringAfter(':').toIntOrNull() else null
                val pageNeedsBasmala = MUSHAF_BASMALA_IN_FRAME && firstSurahN != null &&
                    firstSurahN != 1 && firstSurahN != 9 && lines.none { it.trim() == "@basmala" }
                val hazbPos = HashMap<Int, Int>()
                val tanweenIdx = HashMap<Int, ArrayList<Int>>()
                fun styledFor(index: Int, line: String, rawRefs: List<com.almuslim.app.data.Quran.WordRef> = pageRefs.getOrElse(index) { emptyList() }): androidx.compose.ui.text.AnnotatedString {
                    val isTitleLine = lines.getOrElse(index) { "" }.startsWith("@")
                    return androidx.compose.ui.text.buildAnnotatedString {
                        if (isTitleLine && line.startsWith("سورة")) {
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = ink))
                            append(line)
                            pop()
                        } else if (line.contains('\u06DE')) {
                            // علامة ربع الحزب بتترسم شكل (مش جليف خط): بنحجز لها مسافة ونسجّل موضعها
                            line.forEach { ch ->
                                if (ch == '\u06DE') { hazbPos[index] = length; append(' ') } else append(ch)
                            }
                        } else {
                            // أرقام الآيات وعلامة نهايتها أصغر (٠.٦×) زي المطبوع
                            var i0 = 0
                            while (i0 < line.length) {
                                val ch = line[i0]
                                if (MUSHAF_TANWEEN_SHIFT_SP != 0f && (ch == '\u064B' || ch == '\u064C' || ch == '\u064D' || ch == '\u0657' || ch == '\u065E' || ch == '\u0658')) {
                                    pushStyle(androidx.compose.ui.text.SpanStyle(
                                        baselineShift = androidx.compose.ui.text.style.BaselineShift(MUSHAF_TANWEEN_SHIFT_SP)
                                    ))
                                    append(ch)
                                    pop()
                                    i0++
                                    continue
                                }
                                val isNum = ch in '\u0660'..'\u0669' || ch == '\u06DD'
                                if (isNum) {
                                    var j0 = i0
                                    while (j0 < line.length && (line[j0] in '\u0660'..'\u0669' || line[j0] == '\u06DD')) j0++
                                    // مسافة رقيقة حوالين رقم الآية عشان ما يبقاش لازق فى الكلمة
                                    append('\u2009')
                                    pushStyle(androidx.compose.ui.text.SpanStyle(fontSize = (requested * 0.6f).sp))
                                    append(line.substring(i0, j0))
                                    pop()
                                    append('\u2009')
                                    i0 = j0
                                } else {
                                    var j0 = i0
                                    while (j0 < line.length && !(line[j0] in '\u0660'..'\u0669' || line[j0] == '\u06DD')) j0++
                                    append(line.substring(i0, j0))
                                    i0 = j0
                                }
                            }
                        }
                        if (!isTitleLine && line.isNotBlank()) {
                            var last = -1
                            var bandStart = -1
                            var bandEnd = -1
                            rawRefs.forEach { r ->
                                if (playingAyah != null && r.surah == playingAyah.first && r.ayah == playingAyah.second) {
                                    if (bandStart < 0 || r.start < bandStart) bandStart = r.start
                                    if (r.end > bandEnd) bandEnd = r.end
                                }
                                val g = if (r.word > 0) order[index to r.start] else null
                                if (g != null) last = g
                                val hidden = tasmee != null && !tasmee.reveal && (if (g != null) g >= tasmee.pos else last >= tasmee.pos)
                                if (hidden) {
                                    // مش بنشيل الكلمة من النص (ده كان بيكسر تشكيل السطر) — بنرسمها عادى
                                    // وبعدين نغطيها بلون الورق، فالسطر بيفضل زى المطبوع
                                } else if (tasmee != null && g != null && g in tasmee.wrong) addStyle(androidx.compose.ui.text.SpanStyle(color = AlColors.red), r.start, r.end)
                                else if (tasmee != null && g != null && g in tasmee.correct) addStyle(androidx.compose.ui.text.SpanStyle(color = AlColors.ok), r.start, r.end)
                                else if (r.word == 0) addStyle(androidx.compose.ui.text.SpanStyle(color = AlColors.marker), r.start, r.end)
                            }
                            tjSpans[index]?.forEach { (rg, c) ->
                                if (rg.first >= 0 && rg.last < line.length) {
                                    addStyle(androidx.compose.ui.text.SpanStyle(color = c), rg.first, rg.last + 1)
                                }
                            }
                            if (bandStart >= 0 && bandEnd > bandStart) {
                                addStyle(
                                    androidx.compose.ui.text.SpanStyle(background = AlColors.gold.copy(alpha = if (AlColors.dark) 0.22f else 0.16f)),
                                    bandStart, bandEnd
                                )
                            }
                        }
                        // لازم بعد ستايلات الكلمات، وإلا بيتلغى
                        // تنوين فوق الحرف بس (الفتح والضم والقلب) — الكسرة تحت الحرف وبتتساب زي ما هي
                        if (MUSHAF_TANWEEN_MEASURE) {
                            line.forEachIndexed { ci, c ->
                                if (c == '\u0657' || c == '\u065E' || c == '\u0658' || c == '\u064B' || c == '\u064C') {
                                    addStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFFFF0000)), ci, ci + 1)
                                }
                            }
                        }
                    }
                }
                // قياس تمهيدي: (١) مقاس الخط الموحّد من ارتفاع السطر، (٢) ضبط كل سطر ليملّي العرض
                val sidePad0 = sidePadPx
                val preStyled = arrayOfNulls<androidx.compose.ui.text.AnnotatedString>(slots)
                val preText = arrayOfNulls<String>(slots)
                val preCenter = BooleanArray(slots)
                val preLayout = arrayOfNulls<androidx.compose.ui.text.TextLayoutResult>(slots)
                val preRefs = arrayOfNulls<List<com.almuslim.app.data.Quran.WordRef>>(slots)
                val preInkLeft = FloatArray(slots)
                val preInkTop = FloatArray(slots)
                val preInkW = FloatArray(slots)
                val preInkH = FloatArray(slots)
                val preSqueeze = FloatArray(slots) { 1f }
                val preMarkVariants = arrayOfNulls<List<Pair<Float, androidx.compose.ui.text.TextLayoutResult>>>(slots)
                val preBaseHidden = arrayOfNulls<androidx.compose.ui.text.TextLayoutResult>(slots)
                var preBasmala: androidx.compose.ui.text.TextLayoutResult? = null
                val preLs = FloatArray(slots)
                val availW = wPx - 2 * sidePad0
                val spaceW = measurer.measure(androidx.compose.ui.text.AnnotatedString(" "), base, maxLines = 1, softWrap = false).size.width.toFloat().coerceAtLeast(1f)
                // (١) قياس أولي: ارتفاع الحبر لكل سطر عشان نحدد مقاس الخط الموحّد
                val inkHeights = ArrayList<Float>()
                var maxInkW0 = 1f
                shown.forEachIndexed { i, ln ->
                    if (ln.isBlank()) return@forEachIndexed
                    val isT = lines.getOrElse(i) { "" }.startsWith("@")
                    val st0 = styledFor(i, ln)
                    val lay0 = measurer.measure(st0, base, maxLines = 1, softWrap = false)
                    val box0 = runCatching { lay0.getPathForRange(0, ln.length).getBounds() }.getOrNull()
                    val h0 = (box0?.height ?: lay0.size.height.toFloat()).coerceAtLeast(1f)
                    // العرض بالمسافة الكاملة (advance) مش حدود الحبر، عشان الأسطر ما تطلعش بره الصفحة
                    val w0 = lay0.size.width.toFloat().coerceAtLeast(1f)
                    // عرض الحبر الفعلي (مش عرض التقدّم) هو اللي بيحدّد حدود الصفحة
                    val wi = (box0?.width ?: w0).coerceAtLeast(1f)
                    if (!isT) {
                        inkHeights.add(h0)
                        if (wi > maxInkW0) maxInkW0 = wi
                    }
                }
                // مقاس واحد للصفحة كلها: أطول سطر يحدّد الارتفاع، وأعرض سطر يحدّد العرض
                // (مافيش تصغير لسطر بعينه، عشان مايبقاش في سطر أصغر من التاني)
                val maxInkH = if (inkHeights.isEmpty()) 1f else inkHeights.max()
                // مرجع ثابت لارتفاع الحبر: عيّنة من أطول الكلمات، عشان مقاس الخط يبقى
                // واحد على كل صفحات المصحف (مش بيتغيّر مع كل صفحة)
                // أطول سطر في المصحف كله (صفحة ٤٠٧) — مرجع ثابت لكل الصفحات
                val refSample = "شِيَعٗاۖ كُلُّ حِزۡبِۭ بِمَا لَدَيۡهِمۡ فَرِحُونَ"
                val refInkH = runCatching {
                    measurer.measure(androidx.compose.ui.text.AnnotatedString(refSample), base, maxLines = 1, softWrap = false).size.height.toFloat()
                }.getOrNull()?.coerceAtLeast(1f) ?: maxInkH
                // مقاس خط ثابت لكل صفحات المصحف: نسبة ثابتة من ارتفاع السطر
                // (اتعايرت على أطول سطر في المصحف — صفحة ٤٠٧ — عشان مايبقاش في تراكب)
                // أكبر مقاس يخلّي أطول سطر في الصفحة يملا عرض النص بالظبط
                // 2.4.21: مقاس 23sp ثابت، ومقياس واحد موحّد للمحورين بيخلّي أعرض سطر جوه حدود الصفحة
                // (الحبر من ٠.٠٣٥ لـ٠.٩٦٣ من عرض الصفحة، ومفيش أي شد للحروف)
                val padPx = with(density) { 4.dp.toPx() }
                val pageW = wPx + 2 * padPx
                val targetW = pageW * 0.928f
                // مقاس واحد ثابت لكل المصحف — مفيش أي تحجيم حسب الصفحة
                val gSy = MUSHAF_SCALE
                val gSx = gSy
                // (٢) ضبط الأسطر: المسافة بين الكلمات ثابتة، والزيادة بتتوزّع على الحروف (تطويل)
                shown.forEachIndexed { i, ln ->
                    if (ln.isBlank()) return@forEachIndexed
                    val isT = lines.getOrElse(i) { "" }.startsWith("@")
                    val baseRefs = if (isT) emptyList() else pageRefs.getOrElse(i) { emptyList() }
                    val text = ln
                    val refs = baseRefs
                    var st = styledFor(i, text, refs)
                    val lay0 = measurer.measure(st, base, maxLines = 1, softWrap = false)
                    val w0 = lay0.size.width.toFloat().coerceAtLeast(1f)
                    // (٢) عدل السطر لعرض الصفحة بتوزيع الفرق على المسافات بين الكلمات فقط — مفيش شد حروف
                    val inkW0 = runCatching { lay0.getPathForRange(0, text.length).getBounds().width }
                        .getOrNull()?.coerceAtLeast(1f) ?: w0
                    val nSp = text.count { it == ' ' }
                    val targetInkPre = (pageW * 0.928f) / gSy
                    var lsPx = 0f
                    // السطر الأعرض من الحد بيتضغط أفقيًا (زي 2.4.21) — الضغط ما بيعملش تصادم
                    if (!isT && inkW0 > targetInkPre) preSqueeze[i] = targetInkPre / inkW0
                    // آخر آية في السورة بتتوسّط بمسافاتها الطبيعية — مش بتتمدّ للهامش
                    val lastWordRef = refs.lastOrNull { it.word > 0 }
                    val endsSurah = lastWordRef != null &&
                        lastWordRef.ayah >= (com.almuslim.app.data.SURAHS.firstOrNull { it.n == lastWordRef.surah }?.ayahs ?: -1)
                    if (endsSurah) preCenter[i] = true
                    if (!isT && nSp > 0 && !endsSurah && inkW0 > targetInkPre * 0.80f && inkW0 < targetInkPre) {
                        lsPx = ((targetInkPre - inkW0) / nSp)
                        val lsSp = with(density) { lsPx.toSp() }
                        val b = androidx.compose.ui.text.AnnotatedString.Builder(st)
                        text.forEachIndexed { idx, c ->
                            if (c == ' ') b.addStyle(androidx.compose.ui.text.SpanStyle(letterSpacing = lsSp), idx, idx + 1)
                        }
                        st = b.toAnnotatedString()
                    } else if (!preCenter[i] && inkW0 < targetInkPre * 0.80f) {
                        preCenter[i] = true
                    }
                    var lay = if (lsPx != 0f) measurer.measure(st, base, maxLines = 1, softWrap = false) else lay0
                    val box = runCatching { lay.getPathForRange(0, text.length).getBounds() }.getOrNull()
                    preLs[i] = lsPx
                    preText[i] = text
                    preStyled[i] = st
                    preLayout[i] = lay
                    preRefs[i] = refs
                    preInkLeft[i] = box?.left ?: 0f
                    preInkTop[i] = box?.top ?: 0f
                    preInkW[i] = (box?.width ?: lay.size.width.toFloat()).coerceAtLeast(1f)
                    preInkH[i] = (box?.height ?: lay.size.height.toFloat()).coerceAtLeast(1f)
                    if (pageNeedsBasmala && lines.getOrElse(i) { "" }.startsWith("@surah:")) {
                        preBasmala = markMeasurer.measure(
                            androidx.compose.ui.text.AnnotatedString("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"),
                            base.copy(fontSize = base.fontSize * 0.50f, color = ink),
                            maxLines = 1, softWrap = false
                        )
                    }
                    // نسخة لكل قيمة رفع: كل حاجة شفافة إلا علامات المجموعة — العلامة بتترسم مكانها بالظبط ومرفوعة
                    if (MUSHAF_TANWEEN_DETACH) {
                        val groups = LinkedHashMap<Float, MutableList<Int>>()
                        val pageLineKey = page * 100000 + i * 1000
                        text.forEachIndexed { ci, c ->
                            if (ci > 0 && isAboveTanween(c)) {
                                val l = MUSHAF_TANWEEN_WORD_LIFT[pageLineKey + ci] ?: 0f
                                if (l > 0f) groups.getOrPut(l) { ArrayList() }.add(ci)
                            }
                        }
                        if (groups.isNotEmpty()) {
                            // السطر العادي: العلامات المرفوعة بتتشال منه (شفافة) وبتترسم في نسخة مرفوعة
                            val hidden = androidx.compose.ui.text.AnnotatedString.Builder(st)
                            groups.values.flatten().forEach {
                                hidden.addStyle(androidx.compose.ui.text.SpanStyle(color = Color.Transparent), it, it + 1)
                            }
                            preBaseHidden[i] = markMeasurer.measure(hidden.toAnnotatedString(), base, maxLines = 1, softWrap = false)
                            if (page == 520 && i == 9) java.io.File("/tmp/native/line9.txt").appendText("base=${lay.size.width} hidden=${preBaseHidden[i]!!.size.width} ink=${preInkW[i]} squeeze=${preSqueeze[i]} center=${preCenter[i]} ls=${preLs[i]}\n")
                            preMarkVariants[i] = groups.map { (lift, cs) ->
                                // كل حاجة شفافة إلا العلامات نفسها، وبنفس لونها الأصلي (لون التجويد مش الحبر)
                                val b = androidx.compose.ui.text.AnnotatedString.Builder(st)
                                val keep = cs.sorted()
                                var prev = 0
                                keep.forEach { m ->
                                    if (m > prev) b.addStyle(androidx.compose.ui.text.SpanStyle(color = Color.Transparent), prev, m)
                                    prev = m + 1
                                }
                                if (prev < st.length) b.addStyle(androidx.compose.ui.text.SpanStyle(color = Color.Transparent), prev, st.length)
                                lift to markMeasurer.measure(b.toAnnotatedString(), base, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
                val colTopPad = (pageHPx * 0.101f - boxTopPx - stdRowPx * 0.19f).coerceAtLeast(0f)
                val lineAbsTop = remember { FloatArray(slots) }
                // الصفحة اللي السورة بتبدأ فيها من أولها: المصدر مفيهوش سطر اسم سورة،
                // فالبرواز بيترسم في الهامش العلوي فوق البسملة من غير ما ياكل سطر
                val firstLineRaw = lines.firstOrNull { it.isNotBlank() }.orEmpty()
                val topFrameSurah: Int? = if (firstLineRaw == "@basmala")
                    pageRefs.flatten().firstOrNull { it.word > 0 }?.surah else null
                val topFrameName = topFrameSurah?.let { n -> SURAHS.firstOrNull { it.n == n }?.name }
                if (topFrameSurah != null && topFrameName != null) {
                    val frameTitle = "سورة " + topFrameName
                    val nameLay = markMeasurer.measure(
                        androidx.compose.ui.text.AnnotatedString(frameTitle),
                        base.copy(fontSize = (requested * 0.80f).sp, color = ink),
                        maxLines = 1, softWrap = false
                    )
                    Canvas(
                        Modifier.fillMaxWidth()
                            .height(with(density) { (colTopPad * 0.94f).toDp() })
                            .align(Alignment.TopCenter)
                    ) {
                        val bw = size.width - 2 * insetPx
                        val bh = size.height - 6f
                        val marker = AlColors.marker
                        val crOuter = androidx.compose.ui.geometry.CornerRadius(14f)
                        drawRoundRect(marker.copy(alpha = 0.1f), Offset(insetPx, 3f), androidx.compose.ui.geometry.Size(bw, bh), crOuter)
                        drawRoundRect(marker, Offset(insetPx, 3f), androidx.compose.ui.geometry.Size(bw, bh), crOuter, style = Stroke(3f))
                        val cy = size.height / 2f
                        for (cx in listOf(insetPx + 40f, size.width - insetPx - 40f)) {
                            drawCircle(marker, size.height * 0.22f, Offset(cx, cy), style = Stroke(3f))
                            drawCircle(AlColors.gold, size.height * 0.10f, Offset(cx, cy))
                        }
                        drawText(nameLay, topLeft = Offset((size.width - nameLay.size.width) / 2f, (size.height - nameLay.size.height) / 2f))
                    }
                }
                Column(
                    Modifier.fillMaxWidth()
                        .padding(top = with(density) { colTopPad.toDp() })
                        .align(Alignment.TopCenter)
                ) {
                    shown.forEachIndexed { index, line ->
                        if (line.isBlank() && index > lastInk) return@forEachIndexed
                        val styled = preStyled[index] ?: androidx.compose.ui.text.AnnotatedString("")
                        if (line.isBlank()) {
                            Spacer(Modifier.height(rowHeight))
                        } else {
                            val isTitle = lines.getOrElse(index) { "" }.startsWith("@")
                            val layout = preLayout[index] ?: measurer.measure(styled, base, maxLines = 1, softWrap = false)
                            val refs: List<com.almuslim.app.data.Quran.WordRef> =
                                preRefs[index] ?: if (isTitle) emptyList<com.almuslim.app.data.Quran.WordRef>() else pageRefs.getOrElse(index) { emptyList() }
                            val inkLeft = preInkLeft[index]
                            val inkTop = preInkTop[index]
                            val inkW = preInkW[index]
                            val inkH = preInkH[index]
                            // مقاس الحرف موحّد لكل الصفحة؛ العرض بيتظبط بالسطر نفسه بعد الضبط
                            val sy = gSy
                            // الأسطر المتوسّطة (قصيرة/عنوان) بمقاسها الطبيعي، والمسطّرة تتشدّ لحد ٦٪ بس
                            // ممنوع نمدّ السطر أكتر من عرضه الطبيعي: الزيادة بتيجي من المسافات بس
                            // العرض المضمون: من نفس الـlayout اللي بنرسمه، مش من قياس سابق
                            val drawW = layout.size.width.toFloat().coerceAtLeast(1f)
                            // السطر المتوسّط بمقاس الصفحة نفسه (gSy) مش بمقاس الخط الخام
                            // مقاس واحد للصفحة؛ السطر بيتصغّر أفقيًا بس لو هو أطول من عرض الصفحة
                            // مد الحروف أفقيًا لحد ما السطر يملّي العرض (بحد أقصى ١٢٪) — مفيش شد بالمسافات
                            val sx = gSy * preSqueeze[index]
                            val ox = if (preCenter[index]) kotlin.math.round((wPx - drawW * sx) / 2)
                                     else kotlin.math.round(0.963f * pageW - padPx - (inkLeft + inkW) * sx)
                            val oy = kotlin.math.round((hPx - inkH * sy) / 2 - inkTop * sy)
                            Canvas(
                                Modifier.fillMaxWidth().height(rowHeight)
                                    .onGloballyPositioned { lineAbsTop[index] = it.positionInRoot().y }
                                    .semantics { text = styled }
                                    .pointerInput(line, refs, sx, sy, ox, oy, tasmee == null) {
                                        detectTapGestures { pos ->
                                            if (refs.isEmpty() || tasmee != null) return@detectTapGestures
                                            val offset = layout.getOffsetForPosition(Offset((pos.x - ox) / sx, (pos.y - oy) / sy))
                                            val hit = refs.firstOrNull { offset >= it.start && offset < it.end }
                                                ?: refs.minByOrNull { minOf(kotlin.math.abs(offset - it.start), kotlin.math.abs(offset - it.end)) }
                                                ?: return@detectTapGestures
                                            selected = hit.surah to hit.ayah
                                            if (hit.word > 0) {
                                                tappedWord = Triple(hit.surah, hit.ayah, hit.word)
                                                QuranAudio.playWord(context, hit.surah, hit.ayah, hit.word)
                                            } else {
                                                tappedWord = null
                                            }
                                        }
                                    }
                            ) {
                                if (isTitle && line.startsWith("سورة")) {
                                    // برواز رأس السورة — نفس أرقام 2.4.21 من الـdex:
                                    // تعبئة marker بشفافية 0.1، إطار marker 3px، إطار دهبي 1.5px جواه، ووردتين
                                    val bw = size.width - 2 * insetPx
                                    val bh = size.height - 6f
                                    val marker = AlColors.marker
                                    val crOuter = androidx.compose.ui.geometry.CornerRadius(14f)
                                    drawRoundRect(marker.copy(alpha = 0.1f), Offset(insetPx, 3f), androidx.compose.ui.geometry.Size(bw, bh), crOuter)
                                    drawRoundRect(marker, Offset(insetPx, 3f), androidx.compose.ui.geometry.Size(bw, bh), crOuter, style = Stroke(3f))
                                    val cy = size.height / 2f
                                    for (cx in listOf(insetPx + 40f, size.width - insetPx - 40f)) {
                                        drawCircle(marker, size.height * 0.22f, Offset(cx, cy), style = Stroke(3f))
                                        drawCircle(AlColors.gold, size.height * 0.10f, Offset(cx, cy))
                                    }
                                }
                                if (MUSHAF_DUMP_WORDS && !isTitle) {
                                    var wIn = 0
                                    refs.forEach { r ->
                                        if (r.word > 0) {
                                            wIn += 1
                                            runCatching {
                                                val bb = layout.getPathForRange(r.start, r.end).getBounds()
                                                val X = ox + bb.left * sx
                                                val Y = lineAbsTop[index] + oy + bb.top * sy
                                                val W = bb.width * sx
                                                val H = bb.height * sy
                                                java.io.File("/tmp/native/wordboxes.tsv").appendText(
                                                    "$page\t${r.surah}\t${r.ayah}\t${r.word}\t${index + 1}\t$wIn\t$X\t$Y\t$W\t$H\n"
                                                )
                                            }
                                        }
                                    }
                                }
                                if (MUSHAF_TANWEEN_MEASURE) {
                                    line.forEachIndexed { ci, c ->
                                        if (ci > 0 && isAboveTanween(c)) runCatching {
                                            val r = layout.getPathForRange(ci, ci + 1).getBounds()
                                            java.io.File("/tmp/native/tanween-marks.tsv")
                                                .appendText("$page\t$index\t$ci\t${line[ci - 1].code}\t${c.code}\t${(ox + r.left * sx).toInt()}\t$sy\t${(lineAbsTop[index] + oy + inkTop * sy).toInt()}\t${(inkH * sy).toInt()}\n")
                                        }
                                    }
                                }
                                translate(left = ox, top = oy) {
                                    scale(sx, sy, Offset.Zero) {
                                        if (tasmee != null) refs.forEach { r ->
                                            val g = if (r.word > 0) order[index to r.start] else null
                                            if (g != null) {
                                                val box = layout.getPathForRange(r.start, r.end).getBounds()
                                                if (g == tasmee.pos) {
                                                    val hh = box.height * 0.78f
                                                    val tl = Offset(box.left - 3f, box.top + (box.height - hh) / 2f)
                                                    val sz = androidx.compose.ui.geometry.Size(box.width + 6f, hh)
                                                    val cr = androidx.compose.ui.geometry.CornerRadius(hh * 0.26f)
                                                    drawRoundRect(AlColors.gold.copy(alpha = 0.13f), tl, sz, cr)
                                                    drawRoundRect(AlColors.gold.copy(alpha = 0.9f), tl, sz, cr, style = Stroke(2.5f))
                                                } else if (g > tasmee.pos) {
                                                    drawRect(AlColors.ink3.copy(alpha = 0.35f), Offset(box.left + 2f, box.bottom - 10f), androidx.compose.ui.geometry.Size(box.width - 4f, 3f))
                                                }
                                            }
                                        }
                                        refs.forEach { r ->
                                            val sel = selected
                                            if (sel != null && sel.first == r.surah && sel.second == r.ayah && r.end > r.start) {
                                                val box = layout.getPathForRange(r.start, r.end).getBounds()
                                                val tw = tappedWord
                                                val strong = tw != null && tw.first == r.surah && tw.second == r.ayah && tw.third == r.word
                                                drawRect(
                                                    color = AlColors.gold.copy(alpha = if (strong) 0.42f else 0.16f),
                                                    topLeft = Offset(box.left - 1f, box.top),
                                                    size = androidx.compose.ui.geometry.Size(box.width + 2f, box.height)
                                                )
                                            }
                                        }
                                        val baseDraw = preBaseHidden[index] ?: layout
                                        val titleShift = if (pageNeedsBasmala && isTitle && line.startsWith("سورة")) -rowHeight.toPx() * 0.17f else 0f
                                        translate(top = titleShift) {
                                            drawText(baseDraw, color = ink, drawStyle = Stroke(width = with(density) { MUSHAF_THICKEN_DP.dp.toPx() }))
                                            drawText(baseDraw, color = ink, drawStyle = Fill)
                                        }
                                        // تغطية الكلمات اللى لسه ماتقالتش بلون الورق، بعد رسم النص
                                        val tm = tasmee
                                        if (tm != null && !tm.reveal) {
                                            val paperC = com.almuslim.app.data.MushafPaper.color()
                                            // نغطى من أول كلمة مخفية لآخر كلمة مخفية فى السطر، بارتفاع السطر كله،
                                            // عشان التشكيل والعلامات الصغيرة ماتفضلش باينة
                                            var minL = Float.MAX_VALUE
                                            var maxR = -Float.MAX_VALUE
                                            refs.forEach { r ->
                                                val g = if (r.word > 0) order[index to r.start] else null
                                                if (g != null && g >= tm.pos) {
                                                    val b = layout.getPathForRange(r.start, r.end).getBounds()
                                                    if (b.left < minL) minL = b.left
                                                    if (b.right > maxR) maxR = b.right
                                                }
                                            }
                                            if (maxR > minL) {
                                                drawRect(
                                                    paperC,
                                                    Offset(minL - 4f, -layout.size.height * 0.35f),
                                                    androidx.compose.ui.geometry.Size(
                                                        (maxR - minL) + 8f,
                                                        layout.size.height * 1.75f
                                                    )
                                                )
                                            }
                                        }
                                        if (titleShift != 0f) preBasmala?.let { bl ->
                                            drawText(
                                                bl,
                                                topLeft = Offset(
                                                    (size.width - bl.size.width) / 2f,
                                                    size.height - bl.size.height - 10f
                                                )
                                            )
                                        }
                                        // العلامات اللي محتاجة رفع: نسخة شفافة إلا العلامة، مرسومة مكانها ومرفوعة
                                        preMarkVariants[index]?.forEach { (lift, vlay) ->
                                            translate(top = -lift) {
                                                drawText(vlay, drawStyle = Stroke(width = with(density) { MUSHAF_THICKEN_DP.dp.toPx() }))
                                                drawText(vlay, drawStyle = Fill)
                                            }
                                        }
                                        // علامة ربع الحزب ۞ كشكل: وردة ثمانية بنفس حجم المطبوع
                                        hazbPos[index]?.let { hi ->
                                            runCatching {
                                                // العلامة أول السطر (يمين في RTL): بنرسمها عند حد اليمين
                                                val rr = (layout.size.height * 0.30f).coerceAtLeast(5f)
                                                val cx = layout.size.width - rr * 1.1f
                                                val cy = layout.size.height * 0.52f
                                                val petal = Color(0xFF7A5B1E)
                                                for (k in 0 until 8) {
                                                    val ang = k * 0.7853982f
                                                    drawCircle(
                                                        petal,
                                                        rr * 0.30f,
                                                        Offset(cx + kotlin.math.cos(ang) * rr * 0.58f, cy + kotlin.math.sin(ang) * rr * 0.58f)
                                                    )
                                                }
                                                drawCircle(ink, rr * 0.42f, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = rr * 0.12f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // أصل المصحف: صورة الصفحة المطبوعة زى ما هى، مفيش أى حاجة بتترسم فوقها
                if (MUSHAF_IMAGE_PAGES) {
                    val pageBmp = remember(page) { mushafPageBitmap(context, page) }
                    if (pageBmp != null) {
                        androidx.compose.foundation.Image(
                            bitmap = pageBmp,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                // في وضع العرض التجريبي للكلمة مانفتحش شيت الآية، عشان الكلمة تبان على الصفحة
                if (demoWord == null) selected?.let { sel ->
                    val sName = SURAHS.firstOrNull { it.n == sel.first }?.name.orEmpty()
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(16.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("سورة $sName · آية ${sel.second}", fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(
                                com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.ink3, fontSize = 13.sp,
                                modifier = Modifier.clickable { selected = null; tappedWord = null; QuranAudio.stop() }.padding(6.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val busy = QuranAudio.playingAyah == sel || QuranAudio.loading
                            GlossyButton(
                                text = if (QuranAudio.playingAyah == sel) "إيقاف" else if (busy) "بيحمّل…" else "قراءة",
                                onClick = { if (QuranAudio.playingAyah == sel) QuranAudio.stop() else QuranAudio.playAyah(sel.first, sel.second) },
                                modifier = Modifier.weight(1f),
                                radius = 12,
                                fontSize = 13
                            )
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(AlColors.goldWash)
                                    .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                                    .clickable { tafsirFor = sel }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(com.almuslim.app.data.Strings.t("التفسير"), color = AlColors.gold2, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        Text(
                            "القارئ: " + QuranAudio.reciterName() + " ▾",
                            fontSize = 12.sp, color = AlColors.gold2,
                            modifier = Modifier.clickable { reciterPick = true }.padding(vertical = 6.dp)
                        )
                        QuranAudio.error?.let { message ->
                            Spacer(Modifier.height(6.dp))
                            Text(message, fontSize = 11.sp, color = AlColors.red)
                        }
                    }
                }
            }
        }
    }
}


/**
 * صفحة مصحف كصورة من المطبوع + طبقة نص مخفية فوقها (شفافية صفر) عشان البحث والتسميع.
 * الطبقة على مستوى الصفحة/الآية لحد ما توفر مواضع الكلمات.
 */
@Composable
internal fun MushafImagePage(
    page: Int,
    modifier: Modifier = Modifier,
    bottomPad: androidx.compose.ui.unit.Dp = 58.dp,
    showBand: Boolean = false,
    demo: String? = null,
    tasmee: TasmeeMask? = null,
    onPrev: () -> Unit = {},
    onNext: () -> Unit = {},
    onToggleMode: (() -> Unit)? = null
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { QuranAudio.loadReciter(context) }
    val prefs = remember(context) { com.almuslim.app.data.Settings(context) }
    var tafsirFor by remember(page) { mutableStateOf<Pair<Int, Int>?>(null) }
    var sheetAyah by remember(page) { mutableStateOf<Pair<Int, Int>?>(null) }
    var menuAt by remember(page) { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var reciterPick by remember { mutableStateOf(false) }
    // نقص الهوامش البيضا من الصفحة نفسها، وبعدها نكبّرها على أعرض ما يمكن من غير ما نقص أي حرف
    val crop = remember(page) {
        runCatching {
            val raw = context.assets.open("mushaf/p" + page.toString().padStart(3, '0') + ".png").use {
                android.graphics.BitmapFactory.decodeStream(it)
            }
            val w = raw.width; val h = raw.height
            val px = IntArray(w * h)
            raw.getPixels(px, 0, w, 0, 0, w, h)
            var x0 = w; var y0 = h; var x1 = -1; var y1 = -1
            for (y in 0 until h) {
                val base = y * w
                for (x in 0 until w) {
                    val c = px[base + x]
                    val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                    if (r < 205 || g < 205 || b < 205) {
                        if (x < x0) x0 = x
                        if (x > x1) x1 = x
                        if (y < y0) y0 = y
                        if (y > y1) y1 = y
                    }
                }
            }
            if (x1 < x0 || y1 < y0) {
                Triple(raw, 0, 0)
            } else {
                val pad = 4
                val cx0 = maxOf(0, x0 - pad); val cy0 = maxOf(0, y0 - pad)
                val cx1 = minOf(w - 1, x1 + pad); val cy1 = minOf(h - 1, y1 + pad)
                Triple(android.graphics.Bitmap.createBitmap(raw, cx0, cy0, cx1 - cx0 + 1, cy1 - cy0 + 1), cx0, cy0)
            }
        }.getOrNull()
    }
    val bmp = crop?.first
    val frame = remember {
        runCatching {
            context.assets.open("mushaf/surah-frame.png").use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull()?.asImageBitmap()
    }
    val cropX0 = crop?.second ?: 0
    val cropY0 = crop?.third ?: 0
    val lines by produceState(initialValue = emptyList<String>(), page) { value = Quran.pageLines(context).getOrNull(page - 1) ?: emptyList() }
    val meta = remember(page) { Quran.pageMeta(context)[page] }
    val heads = remember(page) { com.almuslim.app.data.MushafHeads.list(context, page) }
    val words = remember(page) { com.almuslim.app.data.MushafWords.list(context, page) }
    // تشغيل السورة كاملة: لو الآية اللي بتتقرا مش على الصفحة دي، ننقل للصفحة اللي بعدها
    androidx.compose.runtime.LaunchedEffect(
        com.almuslim.app.quran.QuranAudio.playingAyah,
        com.almuslim.app.quran.QuranAudio.continuous
    ) {
        val pl = com.almuslim.app.quran.QuranAudio.playingAyah
        if (com.almuslim.app.quran.QuranAudio.continuous && pl != null) {
            if (words.none { it.surah == pl.first && it.ayah == pl.second }) onNext()
        }
    }
    var selWord by remember(page, demo) {
        val parts = demo?.split(":") ?: emptyList()
        mutableStateOf(if (parts.size >= 4 && parts[0] == "word") words.firstOrNull {
            it.surah == parts[1].toIntOrNull() && it.ayah == parts[2].toIntOrNull() && it.wordIndex == parts[3].toIntOrNull()
        } else null)
    }
    var selAyah by remember(page, demo) {
        val parts = demo?.split(":") ?: emptyList()
        mutableStateOf(if (parts.size >= 3 && parts[0] == "ayah")
            (parts[1].toIntOrNull() to parts[2].toIntOrNull()) as Pair<Int, Int>? else null)
    }
    val head = heads.firstOrNull()
    val surahNum = head?.surah ?: (meta?.surah ?: 0)
    val surahName = remember(surahNum) { com.almuslim.app.data.SURAHS.firstOrNull { it.n == surahNum }?.name ?: "" }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val mushafFont = remember { quranFont(context) }
    val inkGreen = Color(0xFF45715B)
    // فى الوضع الليلى الكلام على الصفحة بيبان أبيض، فالسطور المكتوبة فوق الصفحة تبقى فاتحة
    val headInk = if (com.almuslim.app.data.MushafPaper.color() == androidx.compose.ui.graphics.Color.Black)
        androidx.compose.ui.graphics.Color(0xFFE9E9E9) else inkGreen
    val goldDeep = Color(0xFF9C7B22)
    val paper = com.almuslim.app.data.MushafPaper.color()
    val paperDark = (paper.red + paper.green + paper.blue) / 3f < 0.45f
    // خلفية الصفحة كلها بلون الورق المختار (مش حوالين النص بس)
    Column(modifier.fillMaxSize().background(paper).padding(horizontal = 2.dp).padding(bottom = bottomPad)) {
        // الترويسة: يمين اسم السورة وعدد آياتها، وسط رقم الصفحة، شمال الجزء
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                (if (surahNum > 0) ar(surahNum) + " " + surahName + " (" + ar(com.almuslim.app.data.MushafHeads.ayahCount(context, surahNum)) + ")" else ""),
                color = headInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold
            )
            Text("صفحة " + ar(page), color = headInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (meta?.let { "الجزء " + ar(it.juz) + " (" + ar(it.juzRub) + "/٨)" } ?: ""),
                    color = headInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val boxW = constraints.maxWidth.toFloat()
            val boxH = constraints.maxHeight.toFloat()
        if (bmp != null) {
            val bw = bmp.width.toFloat(); val bh = bmp.height.toFloat()
            val imgAspect = bw / bh
            val boxAspect = boxW / boxH
            val dw: Float; val dh: Float
            if (boxAspect > imgAspect) { dh = boxH; dw = dh * imgAspect } else { dw = boxW; dh = dw / imgAspect }
            val ox = (boxW - dw) / 2f; val oy = 0f
            val sy = dh / bh
            val align = remember(page) { com.almuslim.app.data.MushafWords.align(context, page) }
            val kx = if (bw > 0f) dw / bw else 1f
            val ky = if (bh > 0f) dh / bh else 1f
            // رقم سطر الكلمة مش دايمًا نفس رقم صف المحاذاة: صفحة فيها اسم سورة أو بسملة
            // بيكون فيها صفوف زيادة فوق النص، فبنربط كل سطر كلمات بأقرب صف محاذاة بالهندسة.
            val lineRow = remember(page, align, words) {
                val rows = align ?: return@remember emptyMap<Int, Int>()
                val out = HashMap<Int, Int>()
                for ((ln, ws) in words.groupBy { it.line }) {
                    val y = ws.minOf { it.y }
                    var best = -1
                    var bd = Float.MAX_VALUE
                    rows.forEachIndexed { i, r ->
                        if (r != null) {
                            val d = when {
                                y < r[0] -> r[0] - y
                                y > r[1] -> y - r[1]
                                else -> 0f
                            }
                            if (d < bd) { bd = d; best = i }
                        }
                    }
                    if (best >= 0) out[ln] = best
                }
                out
            }
            fun wordRect(bx: com.almuslim.app.data.WordBox): FloatArray {
                val row = lineRow[bx.line]?.let { align?.getOrNull(it) } ?: return floatArrayOf(bx.x, bx.y, bx.w, bx.h)
                val sx0 = row[4]; val sx1 = row[5]; val sy0 = row[0]; val sy1 = row[1]
                val dx0 = row[6]; val dy0 = row[2]; val dy1 = row[3]
                val xs = if (sx1 - sx0 > 1f) (row[7] - dx0) / (sx1 - sx0) else 1f
                val ys = if (sy1 - sy0 > 1f) (dy1 - dy0) / (sy1 - sy0) else 1f
                return floatArrayOf(dx0 + (bx.x - sx0) * xs, dy0 + (bx.y - sy0) * ys, bx.w * xs, bx.h * ys)
            }
            val inset = dw * 0.030f
            val bw2 = dw - inset * 2f
            val h = if (frame != null) bw2 * (frame.height.toFloat() / frame.width.toFloat()) else 0f
            val headTop = heads.firstOrNull()?.takeIf { it.y0 < 140 }
            // ننزّل الصفحة لتحت قد ما نحتاج عشان البرواز ياخد مكانه فوق أول سطر من غير ما يلمسه
            val shift = if (headTop != null && h > 0f) maxOf(0f, h - (headTop.y1 - cropY0 + 6) * sy) else 0f
            val pageBmp = remember(page, paperDark) {
                if (!paperDark) bmp else runCatching {
                    val src = bmp
                    val w = src.width; val h = src.height
                    val px = IntArray(w * h)
                    src.getPixels(px, 0, w, 0, 0, w, h)
                    for (i in px.indices) {
                        val c = px[i]
                        val r = 255 - (c shr 16 and 0xFF)
                        val g = 255 - (c shr 8 and 0xFF)
                        val b = 255 - (c and 0xFF)
                        px[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                    android.graphics.Bitmap.createBitmap(px, w, h, android.graphics.Bitmap.Config.ARGB_8888)
                }.getOrNull() ?: bmp
            }
            androidx.compose.foundation.Image(
                bitmap = pageBmp.asImageBitmap(),
                contentDescription = null,
                // الخلفية المختارة بتتطبق على الصفحة المصورة: ضرب لون الورق مع الصورة
                // الورق المختار بيصبغ الصفحة نفسها كمان، مش بس اللي حواليها:
                // ورق فاتح: «Multiply» بيحوّل الورق الأبيض للون المختار ويسيب الحبر غامق.
                // ورق غامق (ليل): الصورة بتتقلب فيبقى الحبر أبيض، و«Screen» بيحوّل الخلفية للون الغامق.
                // الأبيض الناصع: مفيش صبغ خالص، الصفحة تفضل زي الطبعة.
                colorFilter = when {
                    paperDark -> androidx.compose.ui.graphics.ColorFilter.tint(
                        paper, androidx.compose.ui.graphics.BlendMode.Screen
                    )
                    paper == androidx.compose.ui.graphics.Color.White -> null
                    else -> androidx.compose.ui.graphics.ColorFilter.tint(
                        paper, androidx.compose.ui.graphics.BlendMode.Multiply
                    )
                },
                modifier = Modifier.fillMaxSize().offset(y = with(density) { shift.toDp() }),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                alignment = Alignment.TopCenter
            )
            Canvas(Modifier.fillMaxSize()) {
                if (showBand && heads.isNotEmpty() && frame != null) {
                for (hd in heads) {
                    val top = if (shift > 0f && hd === headTop) oy + (hd.y1 - cropY0 + 6) * sy + shift - h
                              else oy + (hd.y0 - cropY0) * sy - h * 0.06f
                    drawImage(
                        image = frame,
                        srcOffset = androidx.compose.ui.unit.IntOffset.Zero,
                        srcSize = androidx.compose.ui.unit.IntSize(frame.width, frame.height),
                        dstOffset = androidx.compose.ui.unit.IntOffset((ox + inset).toInt(), top.toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(bw2.toInt(), h.toInt())
                    )
                    val nm = com.almuslim.app.data.SURAHS.firstOrNull { it.n == hd.surah }?.name ?: ""
                    val style = androidx.compose.ui.text.TextStyle(
                        color = inkGreen, fontFamily = mushafFont,
                        fontSize = with(density) { (h * 0.40f).toSp() }
                    )
                    val txt = androidx.compose.ui.text.AnnotatedString("سُورَةُ " + nm)
                    val laid = measurer.measure(txt, style = style, maxLines = 1, softWrap = false)
                    val boldStyle = style.copy(drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = h * 0.022f,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    ))
                    val laidBold = measurer.measure(txt, style = boldStyle, maxLines = 1, softWrap = false)
                    val tx = ox + dw / 2f - laid.size.width / 2f
                    val ty = top + h * 0.5f - laid.size.height / 2f
                    drawText(laid, topLeft = Offset(tx, ty))
                    drawText(laidBold, topLeft = Offset(tx, ty))
                }
                }
                // تظليل الكلمة أو الآية المختارة
                val sxx = dw / com.almuslim.app.data.MushafWords.SRC_W
                val syy = dh / com.almuslim.app.data.MushafWords.SRC_H
                // التسميع على الصفحة المصورة: اللى لسه ماتقالش بيتغطى بلون الورق،
                // واللى اتقال صح/غلط بياخد خط تحت الكلمة.
                tasmee?.let { m ->
                    if (!m.reveal) {
                        // التغطية على شبكة السطور المطبوعة نفسها (مش على قائمة الكلمات)،
                        // فالصفحات اللى بيانات كلماتها ناقصة مابيسيبش فيها سطر مكشوف.
                        val rows = align
                        if (rows != null) {
                            val byLine = words.groupBy { it.line }
                            val firstWordRow = lineRow.values.minOrNull() ?: 0
                            val lastWordRow = lineRow.values.maxOrNull() ?: (rows.size - 1)
                            // آخر سطر فيه كلام مخفى
                            var lastHiddenRow = -1
                            for ((ln, ws) in byLine) {
                                val startIdx = words.indexOf(ws.first())
                                if (startIdx >= 0 && startIdx >= m.pos) {
                                    val r = lineRow[ln] ?: continue
                                    if (r > lastHiddenRow) lastHiddenRow = r
                                }
                            }
                            // سطور من أول سطر مخفى لآخر سطر فى الصفحة (عشان الذيل الناقص كمان)
                            val from = (lineRow.filter { (ln, _) ->
                                val idx = words.indexOfFirst { it.line == ln }
                                idx >= 0 && idx >= m.pos
                            }.values.minOrNull()) ?: return@let
                            for (i in from..rows.lastIndex) {
                                val row = rows[i] ?: continue
                                // بنسيب سطر اسم السورة والبسملة باينين
                                if (i < firstWordRow) continue
                                // سطر فيه اسم سورة أو بسملة مابنغطيهوش
                                val rowTopImg = row[2]
                                val rowBotImg = row[3]
                                val overlapsBand = heads.any { hd -> rowBotImg > hd.y0 - 6 && rowTopImg < hd.y1 + 6 }
                                if (overlapsBand) continue
                                if (i > lastWordRow && i > lastHiddenRow && lastHiddenRow >= 0 && i > lastHiddenRow) { /* الذيل بيتغطى */ }
                                val top = oy + shift + row[2] * ky
                                val hgt = (row[3] - row[2]) * ky
                                val left = ox + row[6] * kx
                                val right = ox + row[7] * kx
                                drawRect(
                                    color = paper,
                                    topLeft = Offset(minOf(left, right) - 2f, top - hgt * 0.04f),
                                    size = androidx.compose.ui.geometry.Size(
                                        kotlin.math.abs(right - left) + 4f,
                                        hgt * 1.08f
                                    )
                                )
                            }
                            // شرطات رمادية مكان كل كلمة مخفية (شكل المرجع)
                            val dashCol = androidx.compose.ui.graphics.Color(0xFFB9B4A6)
                            words.forEachIndexed { wi, wb ->
                                if (wi < m.pos) return@forEachIndexed
                                val r = wordRect(wb)
                                if (heads.any { hd -> r[1] + r[3] > hd.y0 - 6 && r[1] < hd.y1 + 6 }) return@forEachIndexed
                                val l = ox + r[0] * kx
                                val t = oy + shift + r[1] * ky
                                val ww = r[2] * kx
                                val hh = r[3] * ky
                                val dh = (hh * 0.13f).coerceAtLeast(2.5f)
                                drawRoundRect(
                                    color = dashCol,
                                    topLeft = Offset(l + ww * 0.08f, t + hh * 0.52f - dh / 2f),
                                    size = androidx.compose.ui.geometry.Size(ww * 0.84f, dh),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(dh / 2f)
                                )
                            }
                            // أرقام الآيات فوق الغطا: دايرة ورقية صغيرة ورقمها جواها
                            val byAyah = words.groupBy { it.surah to it.ayah }
                            byAyah.forEach { (sa, ws) ->
                                val idxFirst = words.indexOf(ws.first())
                                if (idxFirst < 0 || idxFirst < m.pos) return@forEach
                                val boxes = ws.map { wordRect(it) }
                                if (boxes.isEmpty()) return@forEach
                                val leftMost = boxes.minByOrNull { it[0] }!!
                                val lineH = leftMost[3] * ky
                                val rr = (lineH * 0.30f).coerceIn(4f, 14f)
                                val cx = (ox + leftMost[0] * kx - rr - 2f).coerceIn(ox + rr + 1f, ox + dw - rr - 1f)
                                val cy = oy + shift + (leftMost[1] + leftMost[3] / 2f) * ky
                                if (rr > 2f) {
                                    drawCircle(paper, rr, Offset(cx, cy))
                                    drawCircle(inkGreen.copy(alpha = 0.85f), rr, Offset(cx, cy), style = Stroke(1.6f))
                                    val txt = ar(sa.second)
                                    val lay = measurer.measure(
                                        androidx.compose.ui.text.AnnotatedString(txt),
                                        style = androidx.compose.ui.text.TextStyle(
                                            color = inkGreen,
                                            fontSize = with(density) { (rr * 1.25f).toSp() }
                                        )
                                    )
                                    drawText(lay, topLeft = Offset(cx - lay.size.width / 2f, cy - lay.size.height / 2f))
                                }
                            }
                        }
                    } else {
                        words.forEachIndexed { i, wb ->
                            val col = when {
                                i in m.wrong -> androidx.compose.ui.graphics.Color(0xFFD64545)
                                i in m.correct -> androidx.compose.ui.graphics.Color(0xFF2E9E6B)
                                else -> return@forEachIndexed
                            }
                            val r = wordRect(wb)
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(ox + r[0] * kx, oy + shift + r[1] * ky + r[3] * ky - 3f),
                                size = androidx.compose.ui.geometry.Size(r[2] * kx, 3f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f)
                            )
                        }
                    }
                }
                // المستخدم طلب ما يظهرش أى مربع تظليل على الصفحة
            }
            // الضغط على كلمة أو آية في الصورة
            var drag by remember(page) { mutableStateOf(0f) }
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(page, words, dw, dh, ox, oy, shift) {
                        fun hitAt(off: androidx.compose.ui.geometry.Offset): com.almuslim.app.data.WordBox? {
                            val ix = (off.x - ox) / kx
                            val iy = (off.y - oy - shift) / ky
                            return if (align == null) {
                                val px = (off.x - ox) / (dw / com.almuslim.app.data.MushafWords.SRC_W)
                                val py = (off.y - oy - shift) / (dh / com.almuslim.app.data.MushafWords.SRC_H)
                                words.firstOrNull { px >= it.x && px <= it.x + it.w && py >= it.y && py <= it.y + it.h }
                            } else {
                                // الأول: السطر من الـy (أقرب شريط)، وبعدين الكلمة من الـx جوه السطر.
                                // كده مايحصلش إزاحة سطر كامل، ومفيش ضغطة بترجع فاضي.
                                val rows = align ?: return null
                                var bestRow = -1
                                var bestDy = Float.MAX_VALUE
                                for (i in rows.indices) {
                                    val r = rows[i] ?: continue
                                    val d = when {
                                        iy < r[0] -> r[0] - iy
                                        iy > r[1] -> iy - r[1]
                                        else -> 0f
                                    }
                                    if (d < bestDy) { bestDy = d; bestRow = i }
                                }
                                // كلمات الصف ده (بالمحاذاة الهندسية)، ولو مفيش نرجع لكل كلمات الصفحة
                                val rowWords = words.filter { lineRow[it.line] == bestRow }
                                val pool = if (rowWords.isNotEmpty()) rowWords else words
                                pool.minByOrNull { wb ->
                                    val r = wordRect(wb)
                                    kotlin.math.abs(ix - (r[0] + r[2] / 2f))
                                }
                            }
                        }
                        detectTapGestures(
                            onLongPress = { off ->
                                val hit = hitAt(off)
                                if (hit != null) {
                                    // الضغطه المطوله بتفتح الكارت تحت بس — مفيش تظليل على الصفحه
                                    selWord = null; selAyah = null
                                    menuAt = off
                                    sheetAyah = hit.surah to hit.ayah
                                }
                            },
                            onTap = { _ ->
                            // ضغطة عادية مابتحددش حاجة ومبترسمش أى حاجة على الصفحه
                            selWord = null; selAyah = null; sheetAyah = null; menuAt = null
                        }
                        )
                    }
                    .pointerInput(page) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (drag > 90f) onNext() else if (drag < -90f) onPrev()
                                drag = 0f
                            },
                            onHorizontalDrag = { _, amount -> drag += amount }
                        )
                    }
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(com.almuslim.app.data.Strings.t("صورة الصفحة مش موجودة"), color = AlColors.ink3, fontSize = 14.sp)
            }
        }
        // طبقة النص المخفية: نفس نص الصفحة بشفافية كاملة، بتخلي البحث والتسميع شغالين
        Text(
            text = lines.joinToString("\n"),
            color = androidx.compose.ui.graphics.Color.Transparent,
            fontSize = 6.sp,
            lineHeight = 8.sp,
            modifier = Modifier.fillMaxSize().padding(4.dp)
                .semantics { contentDescription = com.almuslim.app.data.Strings.t("نص صفحة المصحف") }
        )
        // قائمة الضغط المطوّل: صغيرة، بتظهر مكان الضغط، والصفحة تفضل نضيفة
        sheetAyah?.let { ay ->
            AyahMenu(
                surah = ay.first,
                ayah = ay.second,
                page = page,
                at = menuAt ?: androidx.compose.ui.geometry.Offset.Zero,
                onDismiss = { sheetAyah = null; menuAt = null },
                onTafsir = { tafsirFor = ay; sheetAyah = null; menuAt = null }
            )
        }
        tafsirFor?.let { tf ->
            val slug = prefs.tafsirSlug
            val body = remember(tf, slug) { com.almuslim.app.data.Tafsir.text(context, page, tf.first, tf.second) }
            val sName = com.almuslim.app.data.SURAHS.firstOrNull { it.n == tf.first }?.name.orEmpty()
            AlertDialog(
                onDismissRequest = { tafsirFor = null },
                confirmButton = {
                    TextButton(onClick = { tafsirFor = null }) {
                        Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold)
                    }
                },
                title = { Text("سورة " + sName + " · آية " + ar(tf.second), color = AlColors.ink, fontSize = 16.sp) },
                text = {
                    Column(Modifier.height(360.dp).verticalScroll(rememberScrollState())) {
                        Text(com.almuslim.app.data.Tafsir.bySlug(slug).name, fontSize = 12.sp, color = AlColors.gold2)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            body ?: com.almuslim.app.data.Strings.t("التفسير ده لسه مش منزّل — نزّله من «المزيد» ← «التفسير»."),
                            color = AlColors.ink, fontSize = 16.sp, lineHeight = 28.sp
                        )
                    }
                }
            )
        }
        if (reciterPick) {
            AlertDialog(
                onDismissRequest = { reciterPick = false },
                confirmButton = {
                    TextButton(onClick = { reciterPick = false }) {
                        Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold)
                    }
                },
                title = { Text(com.almuslim.app.data.Strings.t("القارئ"), color = AlColors.ink, fontSize = 16.sp) },
                text = {
                    Column(Modifier.height(360.dp).verticalScroll(rememberScrollState())) {
                        com.almuslim.app.quran.quranReciters.forEach { r ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    QuranAudio.selectReciter(context, r.id); reciterPick = false
                                }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(r.name, fontSize = 15.sp, color = AlColors.ink, modifier = Modifier.weight(1f))
                                if (r.id == QuranAudio.reciterId) Text("✓", color = AlColors.gold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            )
        }
    }
    }

}

@Composable
internal fun AyahSheetContent(
    surah: Int,
    ayah: Int,
    page: Int,
    onClose: () -> Unit,
    onTafsir: () -> Unit,
    onReciter: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val naskh = remember(context) {
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font("fonts/amiri-regular.ttf", assetManager = context.assets)
        )
    }
    val ay = surah to ayah
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = naskh)
    ) {
    Box(Modifier.fillMaxWidth()) {
    val sName = com.almuslim.app.data.SURAHS.firstOrNull { it.n == ay.first }?.name.orEmpty()
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp)).background(AlColors.card)
            .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "سورة " + sName + " · آية " + ar(ay.second),
                fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.ink3, fontSize = 13.sp,
                modifier = Modifier.clickable { onClose() }.padding(6.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val playing = QuranAudio.playingAyah == ay
            val busy = playing || QuranAudio.loading
            Box(
                Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(14.dp))
                    .background(AlColors.gold).border(2.dp, AlColors.gold2, RoundedCornerShape(14.dp))
                    .clickable {
                        if (playing) QuranAudio.stop() else QuranAudio.playAyah(ay.first, ay.second)
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (playing) AlIcons.pause else AlIcons.play,
                        contentDescription = null, tint = AlColors.goldInk, modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (playing) com.almuslim.app.data.Strings.t("إيقاف الآية")
                        else if (busy) com.almuslim.app.data.Strings.t("بيحمّل…")
                        else com.almuslim.app.data.Strings.t("تشغيل الآية"),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk
                    )
                }
            }
            Box(
                Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(14.dp))
                    .background(AlColors.gold).border(2.dp, AlColors.gold2, RoundedCornerShape(14.dp))
                    .clickable { onTafsir() },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        AlIcons.bookopen, contentDescription = null,
                        tint = AlColors.goldInk, modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        com.almuslim.app.data.Strings.t("التفسير"),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // إضافة علامة على الآية المختارة
        val ctxMark = androidx.compose.ui.platform.LocalContext.current
        Box(
            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp))
                .background(AlColors.goldWash).border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                .clickable {
                    com.almuslim.app.data.Settings(ctxMark).toggleAyahMark(ay.first, ay.second, page)
                    onClose()
                },
            contentAlignment = Alignment.Center
        ) { Text(com.almuslim.app.data.Strings.t("إضافة علامة"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlColors.gold2) }
        Spacer(Modifier.height(8.dp))
        // تشغيل السورة كاملة من الآية دي لحد آخر السورة، وبينقل الصفحات لوحده
        val surahPlaying = com.almuslim.app.quran.QuranAudio.continuous &&
            com.almuslim.app.quran.QuranAudio.queueSurah == ay.first
        Row(
            Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp))
                .background(AlColors.raised).border(1.dp, AlColors.line2, RoundedCornerShape(14.dp))
                .clickable {
                    if (surahPlaying) com.almuslim.app.quran.QuranAudio.stopSurah()
                    else {
                        onClose()
                        com.almuslim.app.quran.QuranAudio.startSurah(
                            context, ay.first, ay.second,
                            com.almuslim.app.data.MushafHeads.ayahCount(context, ay.first)
                        )
                    }
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (surahPlaying) AlIcons.pause else AlIcons.play,
                contentDescription = null, tint = AlColors.gold, modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (surahPlaying) com.almuslim.app.data.Strings.t("إيقاف السورة")
                else com.almuslim.app.data.Strings.t("تشغيل السورة كاملة من هنا"),
                fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.ink
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp))
                .background(AlColors.raised).border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                .clickable { onReciter() }.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                com.almuslim.app.data.Strings.t("القارئ"), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                color = AlColors.ink2
            )
            Spacer(Modifier.weight(1f))
            Text(
                QuranAudio.reciterName() + "  ▾", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = AlColors.ink
            )
        }
        QuranAudio.error?.let { message ->
            Spacer(Modifier.height(4.dp))
            Text(message, fontSize = 11.sp, color = AlColors.red)
        }
    }
    }
    }
}

/** قائمة الضغط المطوّل على صفحة المصحف: صغيرة، مكان الضغط، ومفيش حاجة تفضل فوق الصفحة بعدها. */
@Composable
internal fun AyahMenu(
    surah: Int,
    ayah: Int,
    page: Int,
    at: androidx.compose.ui.geometry.Offset,
    onDismiss: () -> Unit,
    onTafsir: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sName = com.almuslim.app.data.SURAHS.firstOrNull { it.n == surah }?.name.orEmpty()
    Box(
        Modifier.fillMaxSize().clickable(
            indication = null,
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        ) { onDismiss() }
    ) {
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().wrapContentHeight().padding(12.dp)
                .clip(RoundedCornerShape(16.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "سورة " + sName + " · آية " + ar(ayah),
                    fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.ink3, fontSize = 13.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(AlColors.gold.copy(alpha = 0.16f))
                        .border(1.dp, AlColors.gold, RoundedCornerShape(12.dp))
                        .clickable { QuranAudio.playAyah(surah, ayah); onDismiss() }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        com.almuslim.app.data.Strings.t("تشغيل الآية"),
                        color = AlColors.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(AlColors.goldWash)
                        .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                        .clickable { onTafsir() }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        com.almuslim.app.data.Strings.t("التفسير"),
                        color = AlColors.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(AlColors.goldWash)
                        .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                        .clickable {
                            com.almuslim.app.data.Settings(ctx).toggleAyahMark(surah, ayah, page)
                            onDismiss()
                        }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        com.almuslim.app.data.Strings.t("علامة الحفظ"),
                        color = AlColors.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink) }
}

/** صور صفحات المصحف المطبوعة — كاش صغير عشان تقليب الصفحات يبقى سريع. */
private val mushafBitmapCache = object : LinkedHashMap<Int, androidx.compose.ui.graphics.ImageBitmap>(4, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, androidx.compose.ui.graphics.ImageBitmap>?): Boolean = size > 3
}

internal fun mushafPageBitmap(context: android.content.Context, page: Int): androidx.compose.ui.graphics.ImageBitmap? =
    synchronized(mushafBitmapCache) {
        mushafBitmapCache[page] ?: runCatching {
            context.assets.open("mushaf/p%03d.png".format(page)).use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()?.also { mushafBitmapCache[page] = it }
    }
