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
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 96.dp)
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
                SimpleHero(hijri.third, hijri.second, hijri.first, Modifier.fullBleed(16.dp))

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
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(top = 18.dp, bottom = 14.dp),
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
            color = AlColors.ink2,
            textAlign = TextAlign.Center,
            style = TextStyle(textDirection = TextDirection.Rtl),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().height(1.dp).background(
                Brush.horizontalGradient(
                    listOf(
                        AlColors.gold.copy(alpha = 0f),
                        AlColors.gold.copy(alpha = 0.55f),
                        AlColors.gold.copy(alpha = 0f)
                    )
                )
            )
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
    val rimTop = if (dark) androidx.compose.ui.graphics.Color(0xFF7A6636) else androidx.compose.ui.graphics.Color(0xFFFFFDF6)
    val rimBottom = if (dark) androidx.compose.ui.graphics.Color(0xFF0B1220) else androidx.compose.ui.graphics.Color(0xFFC9B183)
    val faceTop = if (dark) androidx.compose.ui.graphics.Color(0xFF2E3A56) else androidx.compose.ui.graphics.Color(0xFFFFFDF4)
    val faceBottom = if (dark) androidx.compose.ui.graphics.Color(0xFF141D30) else androidx.compose.ui.graphics.Color(0xFFEDDCB6)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(rimTop, rimBottom)))
                    .clickable { onOpenSection(item.key) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(2.4.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(faceTop, faceBottom)))
                )
                // حافة داخلية غامقة تحت (عمق) + لمعة فوق
                androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                androidx.compose.ui.graphics.Color(0x00FFFFFF),
                                androidx.compose.ui.graphics.Color(0x00FFFFFF),
                                androidx.compose.ui.graphics.Color(0x33A07C3C)
                            )
                        ),
                        radius = size.width * 0.47f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                androidx.compose.ui.graphics.Color(0xCCFFFFFF),
                                androidx.compose.ui.graphics.Color(0x4DFFFFFF),
                                androidx.compose.ui.graphics.Color(0x00FFFFFF)
                            ),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.33f, size.height * 0.24f),
                            radius = size.width * 0.5f
                        ),
                        radius = size.width * 0.5f,
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.33f, size.height * 0.24f)
                    )
                }
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = objIcon(item.key)),
                    contentDescription = item.label,
                    modifier = Modifier.size(OBJ_ICON_SIZE)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            item.label,
            style = MaterialTheme.typography.labelMedium,
            color = AlColors.ink2,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp
        )
    }
}

@Composable
private fun AdhkarCard(depth: DepthStyle = DepthStyle.Flat, now: ZonedDateTime, onClick: (String) -> Unit) {
    val context = LocalContext.current
    val state = remember(now) { AdhkarState.of(context, now) }
    val evening = state.period == AdhkarState.Period.EVENING
    Column(
        Modifier.fillMaxWidth().cardDepth(depth, RoundedCornerShape(22.dp), AlColors.card)
            .clickable { onClick(if (evening) "evening" else "morning") }.padding(16.dp)
    ) {
        Text(if (evening) com.almuslim.app.data.Strings.t("أذكار المساء") else com.almuslim.app.data.Strings.t("أذكار الصباح"), fontWeight = FontWeight.Bold, color = AlColors.ink)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // دايرة زجاج فيها أيقونة الأذكار، وعلامة صح لما يخلص أذكار النهارده
            Box(
                Modifier.size(46.dp).clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x1FFFFFFF))))
                    .border(1.4.dp, Color(0x99FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.almuslim.app.R.drawable.ic_obj_adhkar),
                    contentDescription = null,
                    modifier = Modifier.size(38.dp)
                )
                if (state.done) {
                    Box(
                        Modifier.matchParentSize().clip(CircleShape)
                            .background(Color(0xB31F6E6A)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                            val w = size.width
                            val p = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.12f, w * 0.55f)
                                lineTo(w * 0.40f, w * 0.82f)
                                lineTo(w * 0.90f, w * 0.20f)
                            }
                            drawPath(
                                p,
                                color = Color(0xFFFFF7E6),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = w * 0.14f,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        state.done -> if (evening) com.almuslim.app.data.Strings.t("خلصت أذكار المساء") else com.almuslim.app.data.Strings.t("خلصت أذكار الصباح")
                        state.started -> if (evening) com.almuslim.app.data.Strings.t("كمّل أذكار المساء") else com.almuslim.app.data.Strings.t("كمّل أذكار الصباح")
                        else -> if (evening) com.almuslim.app.data.Strings.t("ابدأ أذكار المساء") else com.almuslim.app.data.Strings.t("ابدأ أذكار الصباح")
                    },
                    fontWeight = FontWeight.SemiBold, color = AlColors.ink
                )
                Text(
                    if (state.done) "تم · " + arCount(state.total) + " ذكرًا"
                    else if (state.started) arCount(state.index) + " من " + arCount(state.total)
                    else arCount(state.total) + " ذكرًا",
                    style = MaterialTheme.typography.bodyMedium, color = AlColors.ink3
                )
            }
            // قوس تقدم لحد ما يخلص — بعد كده علامة الصح بتبقى جوه دايرة الأيقونة نفسها
            if (!state.done) Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                when {
                    state.started && state.total > 0 -> {
                        Canvas(Modifier.size(26.dp)) {
                            val w = 2.6.dp.toPx()
                            drawArc(AlColors.raised, -90f, 360f, false, style = Stroke(w))
                            drawArc(
                                AlColors.gold, -90f,
                                360f * (state.index.toFloat() / state.total).coerceIn(0f, 1f), false,
                                style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                        }
                    }
                    else -> Box(Modifier.size(24.dp).clip(CircleShape).border(1.4.dp, AlColors.gold.copy(alpha = 0.55f), CircleShape))
                }
            }
        }
    }
}

private fun arCount(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

@Composable
private fun ReadingCard(depth: DepthStyle = DepthStyle.Flat, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().cardDepth(depth, RoundedCornerShape(22.dp), AlColors.card)
            .clickable { onClick() }.padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = com.almuslim.app.R.drawable.ic_obj_quran),
                contentDescription = null,
                modifier = Modifier.size(46.dp)
            )
            Spacer(Modifier.width(8.dp))
            val rctx = LocalContext.current
            val rprefs = remember(rctx) { com.almuslim.app.data.Settings(rctx) }
            val lastPage = rprefs.lastPage
            val started = lastPage > 1
            val surahName = remember(lastPage) {
                val n = runCatching { com.almuslim.app.data.Quran.pageMeta(rctx)[lastPage]?.surah }.getOrNull()
                com.almuslim.app.data.SURAHS.firstOrNull { it.n == n }?.name
            }
            Column {
                Text(
                    if (started) com.almuslim.app.data.Strings.t("أكمل القراءة من المصحف")
                    else com.almuslim.app.data.Strings.t("أقرأ من المصحف"),
                    fontWeight = FontWeight.Bold, color = AlColors.ink
                )
                Text(
                    if (started) (surahName ?: com.almuslim.app.data.Strings.t("المصحف")) + " · " +
                        com.almuslim.app.data.Strings.t("صفحة ") + arCount(lastPage)
                    else com.almuslim.app.data.Strings.t("ابدأ من أول المصحف"),
                    style = MaterialTheme.typography.bodyMedium, color = AlColors.ink3
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(AlColors.raised))
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth()
                .shadow(7.dp, RoundedCornerShape(14.dp), clip = false, ambientColor = androidx.compose.ui.graphics.Color(0x554A3A22), spotColor = androidx.compose.ui.graphics.Color(0x664A3A22))
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        0f to androidx.compose.ui.graphics.Color(if (AlColors.dark) 0xFFF6DFA6 else 0xFFF8E6B8),
                        0.42f to androidx.compose.ui.graphics.Color(if (AlColors.dark) 0xFFE0B457 else 0xFFDCA84E),
                        1f to androidx.compose.ui.graphics.Color(if (AlColors.dark) 0xFFB0822F else 0xFFB47C22)
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            androidx.compose.ui.graphics.Color(0xCCFFFFFF),
                            androidx.compose.ui.graphics.Color(0x33FFFFFF),
                            androidx.compose.ui.graphics.Color(0x66855A14)
                        )
                    ),
                    RoundedCornerShape(14.dp)
                )
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(com.almuslim.app.data.Strings.t("متابعة القراءة"), color = AlColors.goldInk, fontWeight = FontWeight.Bold)
        }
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
    val bgKey = backdrop
    val backdrop = remember(bgKey) {
        runCatching {
            ctx.assets.open("prayer-bg/$bgKey.png").use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    val onImage = Color(0xFFFFF7E6)
    val onImageSoft = Color(0xFFE6DAC2)
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x1FFFFFFF))),
                RoundedCornerShape(22.dp)
            )
            .clickable { onClick() }
    ) {
        if (backdrop != null) {
            Image(
                backdrop.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.BottomCenter
            )
        } else {
            Box(Modifier.matchParentSize().background(AlColors.bg))
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(Color(0x12000000), Color(0x47000000)))
            )
        )
        // لمعة زجاج أعلى الكارت
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(Color(0x33FFFFFF), Color(0x00FFFFFF)),
                    startY = 0f, endY = 260f
                )
            )
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    com.almuslim.app.data.Strings.t("مواقيت الصلاة"),
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onImage,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_pin),
                        contentDescription = null,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(place, fontSize = 11.5.sp, color = onImageSoft, maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        com.almuslim.app.data.Strings.t("الصلاة القادمة"),
                        fontSize = 10.5.sp, lineHeight = 14.sp, color = onImageSoft
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            nextLabel, fontSize = 19.sp, lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold, color = Color(0xFFFFD98A)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(nextIn, fontSize = 10.5.sp, lineHeight = 14.sp, color = onImageSoft)
                    }
                }
                Text(
                    nextTime, fontSize = 26.sp, lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold, color = Color(0xFFFFFFFF)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                five.forEach { e ->
                    val on = e.key == nextKey
                    Column(
                        Modifier.weight(1f)
                            .shadow(if (on) 9.dp else 4.dp, RoundedCornerShape(15.dp), clip = false,
                                ambientColor = Color(0x66000000), spotColor = Color(0x88000000))
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                // الصلاة الحالية: مربع زجاج شفاف، مش ذهبي مصمت
                                if (on) Brush.verticalGradient(listOf(Color(0x4DFFFFFF), Color(0x1FFFFFFF)))
                                else Brush.verticalGradient(listOf(Color(0x2E14120E), Color(0x1F14120E)))
                            )
                            .border(
                                if (on) 1.4.dp else 1.dp,
                                if (on) Color(0xCCFFFFFF) else Color(0x38FFFFFF),
                                RoundedCornerShape(15.dp)
                            )
                            .clickable { onClick() }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            e.label, fontSize = 11.sp, lineHeight = 14.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) Color(0xFFFFE9B8) else onImageSoft,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            formatTime(e.at), fontSize = 12.5.sp, lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (on) Color(0xFFFFE9B8) else onImage,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
