package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Library
import com.almuslim.app.data.LibraryBook
import com.almuslim.app.data.LibraryPage
import com.almuslim.app.data.LibrarySection
import com.almuslim.app.data.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** خط القراءة: أميري (Naskh، رخصة OFL) — تشكيله واضح ومريح للعين. */
@Composable
private fun readingFont(context: android.content.Context): androidx.compose.ui.text.font.FontFamily =
    androidx.compose.ui.text.font.FontFamily(
        androidx.compose.ui.text.font.Font("fonts/amiri-regular.ttf", assetManager = context.assets)
    )

/** لون ورقة الكتاب: عاجي هادي بدل الأبيض الصريح (وبيتحول لغامق دافي فى الوضع الليلى). */
private fun pageColor(): androidx.compose.ui.graphics.Color =
    if (AlColors.dark) androidx.compose.ui.graphics.Color(0xFF1B1F24) else androidx.compose.ui.graphics.Color(0xFFFBF6EC)

private fun ar(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

/** صفحة على الشاشة، ومربوطة بصفحة الكتاب اللى جاية منها. */
private data class ScreenPage(val bookPage: Int, val text: String)

@Composable
fun LibraryScreen(onBack: () -> Unit, initialBookId: Int? = null) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val sections = remember { Library.sections(context) }
    var open by remember { mutableStateOf(initialBookId?.let { id -> Library.book(context, id) }) }
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }
    var tafsirOpen by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            val book = open
            if (tafsirOpen) {
                TafsirLibraryScreen(onBack = { tafsirOpen = false })
            } else if (book == null) {
                LibraryList(
                    sections = sections,
                    query = query,
                    onQuery = { query = it },
                    refresh = refresh,
                    position = { id -> settings.libraryPosition(id) },
                    marks = { id -> settings.libraryBookmarks(id).size },
                    onOpen = { book ->
                        val url = book.officialUrl
                        if (url == null) open = book
                        else runCatching { uriHandler.openUri(url) }.onFailure {
                            android.widget.Toast.makeText(context, "مش قادر أفتح المصدر الرسمي", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    onTafsir = { tafsirOpen = true },
                    onBack = onBack
                )
            } else {
                BookReader(book = book, onBack = {
                    refresh++
                    open = null
                })
            }
        }
    }
}

@Composable
private fun LibraryList(
    sections: List<LibrarySection>,
    query: String,
    onQuery: (String) -> Unit,
    refresh: Int,
    position: (Int) -> Int,
    marks: (Int) -> Int,
    onOpen: (LibraryBook) -> Unit,
    onTafsir: () -> Unit,
    onBack: () -> Unit
) {
    val filtered = remember(query, refresh, sections) {
        if (query.isBlank()) sections
        else sections.mapNotNull { s ->
            val books = s.books.filter { it.name.contains(query, true) || it.author.contains(query, true) }
            if (books.isEmpty()) null else s.copy(books = books)
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 32.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        ScreenHead(title = com.almuslim.app.data.Strings.t("المكتبة"), iconRes = com.almuslim.app.R.drawable.ic_obj_library, onBack = onBack)
                    }
        Spacer(Modifier.height(4.dp))
        Text(
            ar(sections.sumOf { section -> section.books.count { it.officialUrl == null } }) + " كتاب أوفلاين في " + ar(sections.size) + " أقسام",
            style = MaterialTheme.typography.labelMedium,
            color = AlColors.ink3
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(AlColors.card)
                .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(AlIcons.search, contentDescription = null, tint = AlColors.ink3, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(com.almuslim.app.data.Strings.t("دوّر على كتاب أو مؤلف"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = AlColors.ink, fontSize = 14.sp, textDirection = TextDirection.Rtl),
                    cursorBrush = SolidColor(AlColors.gold),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Text("✕", color = AlColors.ink3, modifier = Modifier.clickable { onQuery("") })
            }
        }
        Spacer(Modifier.height(14.dp))
        // قسم التفسير
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AlColors.card)
                .border(1.dp, AlColors.gold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .clickable { onTafsir() }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(AlColors.goldWash),
                contentAlignment = Alignment.Center
            ) { Text("ت", color = AlColors.gold, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(com.almuslim.app.data.Strings.t("التفسير"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Text(
                    com.almuslim.app.data.Strings.t("سبعة تفاسير — نزّل واقرأ بلا إنترنت"),
                    fontSize = 11.5.sp, color = AlColors.ink3
                )
            }
            Text("‹", fontSize = 20.sp, color = AlColors.gold)
        }
        filtered.forEach { section ->
            Text(
                section.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AlColors.gold,
                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
            )
            section.books.forEach { b ->
                val pos = position(b.id)
                val markCount = marks(b.id)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                        .clickable { onOpen(b) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(AlColors.goldWash),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_obj_library),
                            contentDescription = null,
                            modifier = Modifier.size(29.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.name, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                        Text(
                            b.author + " · " + if (b.officialUrl == null) ar(b.pages) + " صفحة" else "المصدر الرسمي ↗",
                            style = MaterialTheme.typography.labelMedium,
                            color = AlColors.ink3
                        )
                        val line = buildString {
                            if (pos > 1) append("واصل من صفحة " + ar(pos))
                            if (markCount > 0) {
                                if (isNotEmpty()) append(" · ")
                                append(ar(markCount) + " علامة")
                            }
                        }
                        if (line.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(line, style = MaterialTheme.typography.labelMedium, color = AlColors.gold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        if (filtered.isEmpty()) {
            Text(com.almuslim.app.data.Strings.t("مفيش كتاب بالاسم ده."), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
        }
    }
}

@Composable
internal fun BookReader(
    book: LibraryBook,
    onBack: () -> Unit,
    /** لما تكون موجودة، بنقسّم النصوص دى لصفحات بدل ما نقرا ملفات المكتبة (التفسير مثلًا). */
    customTexts: List<String>? = null
) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var fontSize by remember { mutableStateOf(settings.libraryFontSize) }
    var marks by remember { mutableStateOf(settings.libraryBookmarks(book.id)) }
    var showMarks by remember { mutableStateOf(false) }
    var startPage by remember { mutableStateOf(settings.libraryPosition(book.id)) }
    var bookPages by remember { mutableStateOf<List<LibraryPage>>(emptyList()) }
    var screenPages by remember { mutableStateOf<List<ScreenPage>>(emptyList()) }
    var ready by remember { mutableStateOf(false) }
    var jumpTo by remember { mutableStateOf<Int?>(null) }
    val measurer = rememberTextMeasurer()
    val dens = LocalDensity.current

    val family = readingFont(context)
    val style = remember(fontSize, family) {
        TextStyle(
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 2.15f).sp,
            fontFamily = family,
            textAlign = androidx.compose.ui.text.style.TextAlign.Justify,
            textDirection = TextDirection.Rtl
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(AlColors.bg)) {
        val textWidth = with(dens) { (maxWidth - 68.dp).toPx() }.toInt().coerceAtLeast(200)
        val textHeight = with(dens) { (maxHeight - 280.dp).toPx() }.toInt().coerceAtLeast(200)

        // تحميل ملف الصفحات اللى فيها الموضع، وتقسيمه لصفحات شاشة
        LaunchedEffect(startPage, fontSize, textWidth, textHeight, customTexts) {
            ready = false
            if (customTexts != null) {
                // نصوص جاهزة (زى التفسير): كل عنصر = صفحة منطقية، وبنقسّمها لصفحات شاشة
                bookPages = customTexts.mapIndexed { i, t -> LibraryPage(i + 1, t) }
                val pages = customTexts.flatMapIndexed { i, t ->
                    paginate(t, measurer, style, textWidth, textHeight).map { ScreenPage(i + 1, it) }
                }
                screenPages = pages
                ready = true
                return@LaunchedEffect
            }
            val loaded = withContext(Dispatchers.IO) { Library.pagesFrom(context, book, startPage) }
            bookPages = loaded
            val pages = withContext(Dispatchers.Default) {
                loaded.flatMap { p ->
                    paginate(p.text, measurer, style, textWidth, textHeight).map { ScreenPage(p.page, it) }
                }
            }
            screenPages = pages
            ready = true
        }

        if (!ready) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(com.almuslim.app.data.Strings.t("بيتجهّز…"), color = AlColors.ink3)
            }
        } else {
            val initialIndex = remember(screenPages, startPage) {
                screenPages.indexOfFirst { it.bookPage >= startPage }.coerceAtLeast(0)
            }
            val pager = rememberPagerState(initialPage = initialIndex) { screenPages.size }
            val current = screenPages.getOrNull(pager.currentPage)

            LaunchedEffect(pager.currentPage, screenPages) {
                current?.let { settings.setLibraryPosition(book.id, it.bookPage) }
                // تحميل الملف اللى بعده قبل ما نوصله
                if (customTexts == null && pager.currentPage >= screenPages.size - 4) {
                    val lastBookPage = bookPages.lastOrNull()?.page ?: return@LaunchedEffect
                    val next = book.files.firstOrNull { it.from > lastBookPage }
                    if (next != null) {
                        val more = withContext(Dispatchers.IO) { Library.chunk(context, book.id, next.name) }
                        if (more.isNotEmpty()) {
                            val added = withContext(Dispatchers.Default) {
                                more.flatMap { p ->
                                    paginate(p.text, measurer, style, textWidth, textHeight).map { ScreenPage(p.page, it) }
                                }
                            }
                            bookPages = bookPages + more
                            screenPages = screenPages + added
                        }
                    }
                }
            }

            LaunchedEffect(jumpTo, screenPages) {
                val target = jumpTo ?: return@LaunchedEffect
                val idx = screenPages.indexOfFirst { it.bookPage >= target }
                if (idx >= 0) pager.scrollToPage(idx)
                jumpTo = null
            }

            Column(Modifier.fillMaxSize()) {
                // الشريط العلوى
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BackArrowButton(onBack)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(book.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                        Text(
                            book.author + " · صفحة " + ar(current?.bookPage ?: startPage),
                            style = MaterialTheme.typography.labelMedium,
                            color = AlColors.ink3
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val marked = marks.contains(current?.bookPage ?: startPage)
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (marked) AlColors.goldWash else AlColors.card)
                            .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                            .clickable {
                                val page = current?.bookPage ?: startPage
                                settings.toggleLibraryBookmark(book.id, page)
                                marks = settings.libraryBookmarks(book.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AlIcons.mark,
                            contentDescription = com.almuslim.app.data.Strings.t("علامة"),
                            tint = if (marked) AlColors.gold else AlColors.ink3,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                if (marks.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "علامات: " + marks.sorted().joinToString("، ") { ar(it) },
                            style = MaterialTheme.typography.labelMedium,
                            color = AlColors.gold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            com.almuslim.app.data.Strings.t("امسح"),
                            style = MaterialTheme.typography.labelMedium,
                            color = AlColors.ink3,
                            modifier = Modifier.clickable { showMarks = true }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                // حجم نص القراءة: صغير / متوسط / كبير / كبير جدا
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(14.dp)).padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(14 to com.almuslim.app.data.Strings.t("صغير"), 18 to com.almuslim.app.data.Strings.t("متوسط"), 22 to com.almuslim.app.data.Strings.t("كبير"), 26 to com.almuslim.app.data.Strings.t("كبير جدا")).forEach { (sz, label) ->
                        val sel = fontSize == sz
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (sel) AlColors.goldWash else AlColors.card)
                                .border(1.dp, if (sel) AlColors.line2 else AlColors.line, RoundedCornerShape(10.dp))
                                .clickable { fontSize = sz; settings.libraryFontSize = sz }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label, fontSize = 12.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (sel) AlColors.gold else AlColors.ink
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    pageSpacing = 0.dp
                ) { index ->
                    val page = screenPages.getOrNull(index)
                    val isLast = index == screenPages.lastIndex && page?.bookPage == book.pages
                    val offset = ((pager.currentPage - index) + pager.currentPageOffsetFraction)
                    // صفحة ورق: بتميل مع السحب وتتظلّل من عند الكعب زى الورق الحقيقى
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationY = offset * 26f
                                cameraDistance = 18f * density
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (offset > 0) 0f else 1f, 0.5f)
                                shadowElevation = 14f * density
                                shape = RoundedCornerShape(6.dp)
                                clip = true
                            }
                    ) {
                        PaperPage(
                            text = page?.text.orEmpty(),
                            style = style,
                            fontSize = fontSize,
                            pageNumber = page?.bookPage ?: 0,
                            totalPages = book.pages,
                            marked = marks.contains(page?.bookPage ?: 0),
                            onToggleMark = {
                                val pg = page?.bookPage ?: return@PaperPage
                                settings.toggleLibraryBookmark(book.id, pg)
                                marks = settings.libraryBookmarks(book.id)
                            },
                            licence = if (isLast) Library.licenceLine(book) else null
                        )
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "صفحة " + ar(current?.bookPage ?: 0) + " من " + ar(book.pages),
                        style = MaterialTheme.typography.labelMedium,
                        color = AlColors.ink3,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        com.almuslim.app.data.Strings.t("اسحب من اليمين للشمال"),
                        style = MaterialTheme.typography.labelMedium,
                        color = AlColors.ink3
                    )
                }
            }
        }

        if (showMarks) {
            AlertDialog(
                onDismissRequest = { showMarks = false },
                title = { Text(com.almuslim.app.data.Strings.t("العلامات"), fontWeight = FontWeight.Bold) },
                text = {
                    LazyColumn(Modifier.height(320.dp)) {
                        items(marks.sorted()) { page ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable {
                                        jumpTo = page
                                        showMarks = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("صفحة " + ar(page), color = AlColors.ink, modifier = Modifier.weight(1f))
                                Text(
                                    com.almuslim.app.data.Strings.t("روح"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AlColors.gold
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        marks.forEach { settings.toggleLibraryBookmark(book.id, it) }
                        marks = emptySet()
                        showMarks = false
                    }) { Text(com.almuslim.app.data.Strings.t("امسح الكل")) }
                },
                dismissButton = { TextButton(onClick = { showMarks = false }) { Text(com.almuslim.app.data.Strings.t("إغلاق")) } },
                containerColor = AlColors.card
            )
        }
    }
}

/** تقسيم نص صفحة الكتاب لصفحات على مقاس الشاشة (بحث ثنائى على عدد الحروف). */
private fun paginate(text: String, measurer: androidx.compose.ui.text.TextMeasurer, style: TextStyle, width: Int, height: Int): List<String> {
    val clean = text.trim()
    if (clean.isEmpty()) return listOf("")
    val out = ArrayList<String>()
    var rest = clean
    var guard = 0
    while (rest.isNotEmpty() && guard < 40) {
        guard++
        val full = measurer.measure(AnnotatedString(rest), style, constraints = Constraints(maxWidth = width))
        if (full.size.height <= height) {
            out.add(rest)
            break
        }
        var lo = 1
        var hi = rest.length
        var best = 1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            val h = measurer.measure(AnnotatedString(rest.substring(0, mid)), style, constraints = Constraints(maxWidth = width)).size.height
            if (h <= height) {
                best = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        var cut = best
        while (cut < rest.length && !rest[cut].isWhitespace()) cut++
        if (cut >= rest.length) cut = best
        out.add(rest.substring(0, cut).trim())
        rest = rest.substring(cut).trim()
    }
    return out
}

/** صفحة كتاب: ورق دافى، حافة، ظل كعب، رقم صفحة، وشريط علامة. */
@Composable
private fun PaperPage(
    text: String,
    style: TextStyle,
    fontSize: Int,
    pageNumber: Int,
    totalPages: Int,
    marked: Boolean,
    onToggleMark: () -> Unit,
    licence: String?
) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(6.dp))
                .background(pageColor())
                .border(1.dp, if (AlColors.dark) androidx.compose.ui.graphics.Color(0x33FFFFFF) else androidx.compose.ui.graphics.Color(0x1A000000), RoundedCornerShape(6.dp))
        ) {
            // نسيج الورق الخفيف
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val line = if (AlColors.dark) androidx.compose.ui.graphics.Color(0x0AFFFFFF) else androidx.compose.ui.graphics.Color(0x08000000)
                var y = 6f
                while (y < size.height) {
                    drawLine(line, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1f)
                    y += 7f
                }
            }
            // ظل الكعب على حرف الصفحة
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        0f to androidx.compose.ui.graphics.Color(0x14000000),
                        0.10f to androidx.compose.ui.graphics.Color(0x00000000),
                        0.90f to androidx.compose.ui.graphics.Color(0x00000000),
                        1f to androidx.compose.ui.graphics.Color(0x1F000000)
                    ),
                    size = size
                )
                // حافة الورق
                drawLine(
                    color = if (AlColors.dark) androidx.compose.ui.graphics.Color(0x33FFFFFF) else androidx.compose.ui.graphics.Color(0x22000000),
                    start = androidx.compose.ui.geometry.Offset(w - 1f, 0f),
                    end = androidx.compose.ui.geometry.Offset(w - 1f, size.height),
                    strokeWidth = 2f
                )
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(start = 24.dp, end = 26.dp, top = 44.dp, bottom = 14.dp)
            ) {
                Text(
                    text,
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize * 2.15f).sp,
                    color = if (AlColors.dark) AlColors.ink else androidx.compose.ui.graphics.Color(0xFF2A2622),
                    style = style
                )
                Spacer(Modifier.weight(1f))
                if (licence != null) {
                    Text(
                        licence,
                        style = MaterialTheme.typography.labelMedium,
                        color = AlColors.ink3
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text(
                        "صفحة " + ar(pageNumber) + " من " + ar(totalPages),
                        style = MaterialTheme.typography.labelMedium,
                        color = AlColors.ink3
                    )
                }
            }
            // شريط العلامة
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 26.dp, top = 6.dp)
                    .clickable { onToggleMark() }
            ) {
                androidx.compose.foundation.Canvas(Modifier.width(26.dp).height(38.dp)) {
                    val c = if (marked) AlColors.gold else if (AlColors.dark) androidx.compose.ui.graphics.Color(0x33FFFFFF) else androidx.compose.ui.graphics.Color(0x22000000)
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width, size.height)
                        lineTo(size.width / 2f, size.height - 10f)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path, color = c)
                }
            }
        }
    }
}
