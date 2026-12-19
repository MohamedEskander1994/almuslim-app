package com.almuslim.app.ui

import android.graphics.BitmapFactory
import com.almuslim.app.data.DailyContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.almuslim.app.data.AdhkarState
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Governorate
import com.almuslim.app.data.Hijri
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.durationText
import com.almuslim.app.prayer.formatTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

private fun arabicDigits(value: String): String = buildString {
    for (ch in value) append(if (ch in '0'..'9') '٠' + (ch - '0') else ch)
}

private data class Circle(val key: String, val label: String, val icon: ImageVector)

private fun objIcon(key: String): Int = when (key) {
    "prayer" -> com.almuslim.app.R.drawable.ic_obj_prayer
    "quran" -> com.almuslim.app.R.drawable.ic_obj_quran
    "hadith" -> com.almuslim.app.R.drawable.ic_obj_hadith
    "adhkar" -> com.almuslim.app.R.drawable.ic_obj_adhkar
    "podcast" -> com.almuslim.app.R.drawable.ic_obj_podcast
    "tasbeeh" -> com.almuslim.app.R.drawable.ic_obj_tasbeeh
    "tasmee" -> com.almuslim.app.R.drawable.ic_obj_tasmee
    "qibla" -> com.almuslim.app.R.drawable.ic_obj_qibla
    else -> com.almuslim.app.R.drawable.ic_obj_library
}

private val OBJ_ICON_SIZE = 46.dp

/** الدواير بتيجي من لوحة التحكم (ظهور وترتيب واسم)، والافتراضي هو الثمانية المعتادين. */
private fun circlesFromConfig(context: android.content.Context): List<Circle> =
    com.almuslim.app.data.AppConfig.circles(context).map { e ->
        val icon = when (e.key) {
            "prayer" -> AlIcons.mosque
            "quran" -> AlIcons.quran
            "hadith" -> AlIcons.hadith
            "adhkar" -> AlIcons.bookopen
            "podcast" -> AlIcons.mic
            "tasbeeh" -> AlIcons.flag
            "tasmee" -> AlIcons.mark
            "qibla" -> AlIcons.qibla
            else -> AlIcons.layers
        }
        Circle(e.key, com.almuslim.app.data.Strings.t(e.label), icon)
    }

/** ارتفاع الشريط العايم + هوامشه، محجوز أسفل منطقة المحتوى. */
private val BAR_RESERVED = 94.dp

@Composable
fun HomeScreen(
    governorate: Governorate,
    now: ZonedDateTime,
    onOpenPrayer: () -> Unit,
    onSelectTab: (AlTab) -> Unit,
    onOpenSection: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    depth: DepthStyle = DepthStyle.Embossed,
    method: com.almuslim.app.prayer.CalcMethod = com.almuslim.app.prayer.CalcMethods.EGYPTIAN,
    asrHanafi: Boolean = false,
    placeLabel: String = ""
) {
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        val entries = remember(now.toLocalDate(), governorate, method, asrHanafi) {
            PrayerCalc.timesFor(now.toLocalDate(), governorate.lat, governorate.lng, method, asrHanafi)
        }
        val (current, next) = remember(now, governorate, method, asrHanafi) {
            PrayerCalc.currentAndNext(now, governorate.lat, governorate.lng, method, asrHanafi)
        }
        val hijri = remember(now.toLocalDate()) { Hijri.of(now.toLocalDate()) }

        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            // منطقة المحتوى بتقف فوق الشريط العايم: مساحة محجوزة + قص، فمفيش حاجة تترسم وراه
            Box(
                Modifier.fillMaxSize()
                    .padding(bottom = BAR_RESERVED)
                    .clipToBounds()
            ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        val ctxName = androidx.compose.ui.platform.LocalContext.current
                        Text(com.almuslim.app.data.Strings.t(com.almuslim.app.data.AppConfig.appName(ctxName)), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                    }
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    RoundIcon(AlIcons.gear, com.almuslim.app.data.Strings.t("الإعدادات"), onOpenSettings)
                    Spacer(Modifier.width(8.dp))
                    RoundIcon(if (AlColors.dark) AlIcons.sun else AlIcons.moon, com.almuslim.app.data.Strings.t("الوضع الليلي")) { AlColors.toggle(ctx) }
                }

                val ctxAnn = androidx.compose.ui.platform.LocalContext.current
                val anns = remember(ctxAnn) { com.almuslim.app.data.AppConfig.announcements(ctxAnn) }
                anns.forEach { ann ->
                    Spacer(Modifier.height(12.dp))
                    AnnounceBar(ann)
                }

                Spacer(Modifier.height(14.dp))
                SimpleHero(hijri.third, hijri.second, hijri.first, Modifier)

                Spacer(Modifier.height(14.dp))
                PrayerTimesCard(
                    entries = entries,
                    nextKey = next.key,
                    nextLabel = next.label,
                    nextTime = formatTime(entries.firstOrNull { it.key == next.key }?.at ?: next.at),
                    nextIn = com.almuslim.app.data.Strings.remaining(durationText(ChronoUnit.MINUTES.between(now, next.at))),
                    place = placeLabel.ifBlank { governorate.name },
                    backdrop = backdropKeyFor(now, entries),
                    onClick = onOpenPrayer
                )

                Spacer(Modifier.height(18.dp))
                val ctxCircles = androidx.compose.ui.platform.LocalContext.current
                val circles = remember(ctxCircles) { circlesFromConfig(ctxCircles) }
                circles.chunked(4).forEachIndexed { rowIndex, row ->
                    if (rowIndex > 0) Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = if (row.size >= 4) Arrangement.SpaceBetween else Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        row.forEach { CircleItem(it, onOpenSection) }
                    }
                }

                Spacer(Modifier.height(18.dp))
                AdhkarCard(depth, now = now) { cat -> onOpenSection("adhkar:" + cat) }
                Spacer(Modifier.height(12.dp))
                ReadingCard(depth) { onOpenSection("quran") }

                Spacer(Modifier.height(20.dp))
                DailyCards(now)
            }
            }
            AlBottomBar(active = AlTab.Home, onSelect = onSelectTab, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** شريط إعلان من لوحة التحكم فوق الرئيسية. */
@Composable
private fun AnnounceBar(ann: com.almuslim.app.data.AppConfig.Announce) {
    val accent = when (ann.level) {
        "warn", "warning" -> androidx.compose.ui.graphics.Color(0xFFB58900)
        "error", "danger" -> AlColors.red
        "success" -> androidx.compose.ui.graphics.Color(0xFF2E7D4F)
        else -> AlColors.gold
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(AlColors.card)
            .border(1.dp, accent.copy(alpha = 0.55f), androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (ann.title.isNotBlank()) {
            Text(ann.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(Modifier.height(4.dp))
        }
        Text(ann.body, fontSize = 13.sp, color = AlColors.ink2, lineHeight = 20.sp)
    }
}

@Composable
private fun DailyCards(now: ZonedDateTime) {
    val context = LocalContext.current
    val hadith by produceState<DailyContent.Item?>(initialValue = null, now.toLocalDate()) {
        value = withContext(Dispatchers.IO) { DailyContent.hadith(context, now.toLocalDate()) }
    }
    val dua = remember(now.toLocalDate()) { DailyContent.dua(now.toLocalDate()) }
    Column {
        hadith?.let { DailyCard(it) }
        Spacer(Modifier.height(12.dp))
        DailyCard(dua)
    }
}

@Composable
private fun DailyCard(item: DailyContent.Item) {
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val full = if (item.source.isBlank()) item.text else item.text + "\n\n" + item.source
    Column(
        Modifier.fillMaxWidth().cardDepth(DepthStyle.Flat, RoundedCornerShape(20.dp), AlColors.card).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(item.title, fontWeight = FontWeight.Bold, color = AlColors.ink, modifier = Modifier.weight(1f))
            // نسخ
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.card2)
                    .border(1.dp, AlColors.line, RoundedCornerShape(10.dp))
                    .clickable { clipboard.setText(androidx.compose.ui.text.AnnotatedString(full)) },
                contentAlignment = Alignment.Center
            ) { Text("⧉", fontSize = 15.sp, color = AlColors.gold) }
            Spacer(Modifier.width(8.dp))
            // مشاركة
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.card2)
                    .border(1.dp, AlColors.line, RoundedCornerShape(10.dp))
                    .clickable {
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, full)
                        }
                        runCatching { context.startActivity(android.content.Intent.createChooser(send, item.title)) }
                    },
                contentAlignment = Alignment.Center
            ) { Text("↗", fontSize = 15.sp, color = AlColors.gold) }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            item.text,
            fontSize = 15.sp,
            lineHeight = 28.sp,
            color = AlColors.ink,
            maxLines = 8,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        if (item.source.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(item.source, style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = AlColors.gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        androidx.compose.foundation.Canvas(Modifier.weight(1f).height(8.dp)) {
            val y = size.height / 2f
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        AlColors.gold.copy(alpha = 0.55f),
                        AlColors.gold.copy(alpha = 0.10f)
                    )
                ),
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(size.width, y),
                strokeWidth = 1.4f
            )
            val d = 3.2f
            val cx = size.width - 8f
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx, y - d); lineTo(cx + d, y); lineTo(cx, y + d); lineTo(cx - d, y); close()
            }
            drawPath(path, AlColors.gold.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(AlColors.card)
            .border(1.dp, AlColors.line, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = AlColors.ink, modifier = Modifier.size(20.dp))
    }
}

/** يخرّج العنصر بره الـpadding الأفقي بتاع العمود عشان ياخد عرض الشاشة بالكامل. */
private fun Modifier.fullBleed(inset: androidx.compose.ui.unit.Dp) = this.layout { measurable, constraints ->
    val extra = (inset * 2).roundToPx()
    val w = constraints.maxWidth + extra
    val placeable = measurable.measure(
        androidx.compose.ui.unit.Constraints(
            minWidth = w, maxWidth = w,
            minHeight = constraints.minHeight, maxHeight = constraints.maxHeight
        )
    )
    layout(placeable.width, placeable.height) { placeable.place(-extra / 2, 0) }
}

/** هيدر بسيط بلغة التطبيق: آية بارزة، وتحتـها سطر هادى بالتاريخ والمكان. */
@Composable
private fun SimpleHero(day: Int, month: String, year: Int, modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val naskh = remember(ctx) {
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font("fonts/amiri-regular.ttf", assetManager = ctx.assets)
        )
    }
    // ذهبي غامق على الكريم للتباين، وذهبي فاتح في الليلي
    val ayahInk = if (AlColors.dark) androidx.compose.ui.graphics.Color(0xFFF7DFA6) else androidx.compose.ui.graphics.Color(0xFF94631A)
    val dateInk = if (AlColors.dark) androidx.compose.ui.graphics.Color(0xFFE0B457) else androidx.compose.ui.graphics.Color(0xFF9A6B1C)
    Column(
        modifier
            .fillMaxWidth()
            .crystalPanel(RoundedCornerShape(26.dp), AlColors.card)
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            fontFamily = naskh,
            fontSize = 22.sp,
            lineHeight = 33.sp,
            fontWeight = FontWeight.Bold,
            color = ayahInk,
            textAlign = TextAlign.Center,
            style = TextStyle(textDirection = TextDirection.Rtl),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            arabicDigits("$day") + " " + month + " " + arabicDigits("$year") + " هـ",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = dateInk,
            textAlign = TextAlign.Center,
            style = TextStyle(textDirection = TextDirection.Rtl),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SmallPrayerCard(
    label: String,
    name: String,
    time: String,
    note: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    depth: DepthStyle = DepthStyle.Embossed
) {
    Column(
        modifier
            .cardDepth(depth, RoundedCornerShape(20.dp), if (highlighted) AlColors.card else AlColors.card2, 20.dp)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AlColors.raised).padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = AlColors.ink2)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Text(
                time,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) AlColors.gold else AlColors.ink,
                fontSize = 14.sp,
                style = TextStyle(textDirection = TextDirection.Ltr)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(note, style = MaterialTheme.typography.bodyMedium, color = AlColors.ink3)
    }
}

@Composable
private fun CircleItem(item: Circle, onOpenSection: (String) -> Unit) {
    val dark = AlColors.dark
    val faceTop = if (dark) androidx.compose.ui.graphics.Color(0x3DFFFFFF) else androidx.compose.ui.graphics.Color(0xCCFFFFFF)
    val faceBottom = if (dark) androidx.compose.ui.graphics.Color(0x14FFFFFF) else androidx.compose.ui.graphics.Color(0x8CEDDCB6)
    val rim = androidx.compose.ui.graphics.Brush.verticalGradient(
        listOf(
            if (dark) androidx.compose.ui.graphics.Color(0xB3F3E3BC) else androidx.compose.ui.graphics.Color(0xFFFFFFFF),
            if (dark) androidx.compose.ui.graphics.Color(0x3DE7C179) else androidx.compose.ui.graphics.Color(0x3DC8A24A),
            if (dark) androidx.compose.ui.graphics.Color(0x8CE7C179) else androidx.compose.ui.graphics.Color(0x99B98F3E)
        )
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
        Box(
            Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(faceTop, faceBottom)))
                .border(1.4.dp, rim, CircleShape)
                .clickable { onOpenSection(item.key) },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color(0xCCFFFFFF),
                            androidx.compose.ui.graphics.Color(0x33FFFFFF),
                            androidx.compose.ui.graphics.Color(0x00FFFFFF)
                        ),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.34f, size.height * 0.24f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.34f, size.height * 0.24f)
                )
            }
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = objIcon(item.key)),
                contentDescription = item.label,
                modifier = Modifier.size(OBJ_ICON_SIZE)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            item.label,
            style = MaterialTheme.typography.labelMedium,
            color = AlColors.ink2,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp
        )
    }
}

/** للتجارب فقط: أيقونة كارت الأذكار البديلة وقت اختيار الشكل الجديد. */
internal var adhkarCardIconOverride: Int? = null

@Composable
private fun AdhkarCard(depth: DepthStyle = DepthStyle.Flat, now: ZonedDateTime, onClick: (String) -> Unit) {
    val context = LocalContext.current
    val state = remember(now) { AdhkarState.of(context, now) }
    val evening = state.period == AdhkarState.Period.EVENING
    Row(
        Modifier.fillMaxWidth().crystalPanel(RoundedCornerShape(24.dp), AlColors.card)
            .clickable { onClick(if (evening) "evening" else "morning") }
            .padding(horizontal = 16.dp, vertical = 19.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // الأيقونة على حرف اليمين، والعنوان جنبها على الشمال
        Box(
            Modifier.size(46.dp).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0x3DFFFFFF), Color(0x14FFFFFF))))
                .border(1.2.dp, AlColors.line2, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = adhkarCardIconOverride ?: com.almuslim.app.R.drawable.ic_obj_adhkar_hands),
                contentDescription = null,
                // نفس المعايرة: الأيدي مليانة الفريم، فبتتصغر عن أيقونة الكتاب اللي كانت هنا
                modifier = Modifier.size(31.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (evening) com.almuslim.app.data.Strings.t("أذكار المساء") else com.almuslim.app.data.Strings.t("أذكار الصباح"),
                fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AlColors.ink, textAlign = TextAlign.End
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (state.done) "تم · " + arCount(state.total) + " ذكرًا"
                else if (state.started) arCount(state.index) + " من " + arCount(state.total)
                else arCount(state.total) + " ذكرًا",
                style = MaterialTheme.typography.bodyMedium, color = AlColors.ink3, textAlign = TextAlign.End
            )
        }
        Spacer(Modifier.weight(1f))
        // دايرة فى آخر الكارت على الشمال: فاضية، ولما يخلص الذكر تتعلم صح
        Box(
            Modifier.size(26.dp).clip(CircleShape)
                .background(
                    // نفس أخضر التطبيق (لون الهيرو) مش أخضر مزرقّ، والعلامة البيضا تفضل باينة
                    if (state.done) Brush.verticalGradient(
                        listOf(
                            AlColors.heroA,
                            androidx.compose.ui.graphics.lerp(AlColors.heroA, Color.Black, 0.16f)
                        )
                    )
                    else Brush.verticalGradient(listOf(Color(0x1FFFFFFF), Color(0x0DFFFFFF)))
                )
                .border(1.2.dp, if (state.done) Color(0x66FFFFFF) else AlColors.line2, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (state.done) {
                androidx.compose.foundation.Canvas(Modifier.size(15.dp)) {
                    val w = size.width
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.10f, w * 0.55f)
                        lineTo(w * 0.40f, w * 0.84f)
                        lineTo(w * 0.92f, w * 0.18f)
                    }
                    drawPath(
                        p,
                        color = Color(0xFFFFF7E6),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = w * 0.18f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

private fun arCount(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

@Composable
private fun ReadingCard(depth: DepthStyle = DepthStyle.Flat, onClick: () -> Unit) {
    val rctx = LocalContext.current
    val rprefs = remember(rctx) { com.almuslim.app.data.Settings(rctx) }
    val lastPage = rprefs.lastPage
    val started = lastPage > 1
    val surahName = remember(lastPage) {
        val n = runCatching { com.almuslim.app.data.Quran.pageMeta(rctx)[lastPage]?.surah }.getOrNull()
        com.almuslim.app.data.SURAHS.firstOrNull { it.n == n }?.name
    }
    Row(
        Modifier.fillMaxWidth().crystalPanel(RoundedCornerShape(24.dp), AlColors.card)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 19.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.almuslim.app.R.drawable.ic_obj_quran),
            contentDescription = null,
            modifier = Modifier.size(42.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (started) com.almuslim.app.data.Strings.t("أكمل القراءة من المصحف")
                else com.almuslim.app.data.Strings.t("أقرأ من المصحف"),
                fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AlColors.ink, textAlign = TextAlign.End
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (started) (surahName ?: com.almuslim.app.data.Strings.t("المصحف")) + " · " +
                    com.almuslim.app.data.Strings.t("صفحة ") + arCount(lastPage)
                else com.almuslim.app.data.Strings.t("ابدأ من أول المصحف"),
                style = MaterialTheme.typography.bodyMedium, color = AlColors.ink3, textAlign = TextAlign.End
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

/** خلفية الكارت حسب الصلاة الجاية: صورة تعكس تعاقب الليل والنهار. */
private val BACKDROP_KEYS = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")

/** مفتاح الخلفية: أقرب وقت جاي من الستة (فجر، شروق، ظهر، عصر، مغرب، عشاء). */
private fun backdropKeyFor(now: ZonedDateTime, entries: List<com.almuslim.app.prayer.PrayerEntry>): String {
    val upcoming = entries.filter { it.key in BACKDROP_KEYS && it.at.isAfter(now) }.minByOrNull { it.at }
    return upcoming?.key ?: entries.lastOrNull { it.key in BACKDROP_KEYS }?.key ?: "dhuhr"
}


/** كارت مواقيت الصلاة: خلفية صورة حسب الصلاة الجاية، والصلوات الخمس جوه أزرار 3D. */
@Composable
private fun PrayerTimesCard(
    entries: List<com.almuslim.app.prayer.PrayerEntry>,
    nextKey: String,
    nextLabel: String,
    nextTime: String,
    nextIn: String,
    place: String,
    backdrop: String,
    onClick: () -> Unit
) {
    val five = remember(entries) {
        entries.filter { it.key in setOf("fajr", "dhuhr", "asr", "maghrib", "isha") }
    }
    val ctx = LocalContext.current
    val dark = AlColors.dark
    val shape = RoundedCornerShape(26.dp)
    // سماء الصلاة الجاية: صورة السما نفسها جوه اللوح، من غير صبغة تغطيها
    val sky = remember(backdrop) {
        runCatching {
            ctx.assets.open("prayer-bg/$backdrop.png").use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    // إضاءة السما: على السماوى الفاتح نكتب غامق، وعلى الغامق نكتب فاتح
    val skyLum = remember(sky) {
        sky?.let { bmp ->
            var sum = 0.0
            var n = 0
            var y = 0
            while (y < bmp.height) {
                var x = 0
                while (x < bmp.width) {
                    val c = bmp.getPixel(x, y)
                    sum += (0.299 * ((c shr 16) and 0xFF) + 0.587 * ((c shr 8) and 0xFF) + 0.114 * (c and 0xFF)) / 255.0
                    n++
                    x += 8
                }
                y += 8
            }
            if (n == 0) 1.0 else sum / n
        }
    }
    val brightSky = (skyLum ?: 1.0) > 0.62
    val skyInk = if (brightSky) Color(0xFF17202E) else Color(0xFFF8F1DF)
    val skyInkDim = if (brightSky) Color(0xDD17202E) else Color(0xDDF8F1DF)
    val skyAccent = if (brightSky) Color(0xFF8A5E12) else Color(0xFFF3D491)
    Box(
        Modifier.fillMaxWidth()
            .crystalPanel(shape, AlColors.card)
            .clickable { onClick() }
    ) {
        if (sky != null) {
            Image(
                sky.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                alpha = 1f
            )
            // ظل خفيف تحت بس، عشان صف المواقيت يبان فوق السما من غير ما يغطيها
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to (if (brightSky) Color(0x1A000000) else Color(0x33000000))
                    )
                )
            )
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        com.almuslim.app.data.Strings.t("الصلاة القادمة") + " · " + place,
                        fontSize = 10.5.sp, lineHeight = 14.sp, color = skyInkDim, maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        nextLabel + " · " + nextTime,
                        fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold,
                        color = skyAccent, maxLines = 1
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(50))
                        .background(if (dark) Color(0x1FFFFFFF) else Color(0x1FC8A24A))
                        .border(1.dp, AlColors.line2, RoundedCornerShape(50))
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(nextIn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = skyInk, maxLines = 1)
                }
            }
            Spacer(Modifier.height(11.dp))
            Row(Modifier.fillMaxWidth()) {
                five.forEach { e ->
                    val on = e.key == nextKey
                    Column(
                        Modifier.weight(1f)
                            .padding(horizontal = 1.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (on) Brush.verticalGradient(
                                    listOf(Color(0x33FFFFFF), Color(0x14FFFFFF))
                                ) else Brush.verticalGradient(listOf(Color(0x00000000), Color(0x00000000)))
                            )
                            .border(
                                if (on) 1.dp else 0.dp,
                                if (on) (if (dark) Color(0x99F3E3BC) else Color(0x99FFFFFF)) else Color(0x00000000),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onClick() }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            e.label, fontSize = 11.sp, lineHeight = 14.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) skyAccent else skyInkDim,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            formatTime(e.at), fontSize = 13.sp, lineHeight = 17.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (on) skyAccent else skyInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
