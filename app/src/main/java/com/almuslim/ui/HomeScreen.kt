package com.almuslim.app.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import com.almuslim.app.data.DailyContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.almuslim.app.data.AdhkarState
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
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
    "tasbeeh" -> com.almuslim.app.R.drawable.ic_obj_tasbeeh
    "tasmee" -> com.almuslim.app.R.drawable.ic_obj_tasmee
    "qibla" -> com.almuslim.app.R.drawable.ic_obj_qibla
    else -> com.almuslim.app.R.drawable.ic_obj_library
}

private val OBJ_ICON_SIZE = 46.dp

private val CIRCLES = listOf(
    Circle("prayer", com.almuslim.app.data.Strings.t("الصلاة"), AlIcons.mosque),
    Circle("quran", com.almuslim.app.data.Strings.t("القرآن"), AlIcons.quran),
    Circle("hadith", com.almuslim.app.data.Strings.t("الحديث"), AlIcons.hadith),
    Circle("adhkar", com.almuslim.app.data.Strings.t("الأذكار"), AlIcons.bookopen),
    Circle("tasbeeh", com.almuslim.app.data.Strings.t("المسبحة"), AlIcons.flag),
    Circle("tasmee", com.almuslim.app.data.Strings.t("التسميع"), AlIcons.mark),
    Circle("qibla", com.almuslim.app.data.Strings.t("القبلة"), AlIcons.qibla),
    Circle("library", com.almuslim.app.data.Strings.t("المكتبة"), AlIcons.layers)
)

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
                        Text(com.almuslim.app.data.Strings.t("المُسْلِم"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                    }
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    RoundIcon(AlIcons.gear, com.almuslim.app.data.Strings.t("الإعدادات"), onOpenSettings)
                    Spacer(Modifier.width(8.dp))
                    RoundIcon(if (AlColors.dark) AlIcons.sun else AlIcons.moon, com.almuslim.app.data.Strings.t("الوضع الليلي")) { AlColors.toggle(ctx) }
                }

                Spacer(Modifier.height(14.dp))
                HeroCard(hijri.third, hijri.second, hijri.first, placeLabel.ifBlank { governorate.name }, depth)

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallPrayerCard(
                        label = com.almuslim.app.data.Strings.t("الصلاة الآن"),
                        name = current.label,
                        time = formatTime(current.at),
                        note = com.almuslim.app.data.Strings.since(durationText(ChronoUnit.MINUTES.between(current.at, now))),
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPrayer,
                        depth = depth
                    )
                    SmallPrayerCard(
                        label = com.almuslim.app.data.Strings.t("الصلاة القادمة"),
                        name = next.label,
                        time = formatTime(next.at),
                        note = com.almuslim.app.data.Strings.remaining(durationText(ChronoUnit.MINUTES.between(now, next.at))),
                        highlighted = true,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPrayer,
                        depth = depth
                    )
                }

                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    CIRCLES.take(4).forEach { CircleItem(it, onOpenSection) }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    CIRCLES.drop(4).forEach { CircleItem(it, onOpenSection) }
                }

                Spacer(Modifier.height(18.dp))
                AdhkarCard(depth, now = now) { onOpenSection("adhkar") }
                Spacer(Modifier.height(12.dp))
                ReadingCard(depth) { onOpenSection("quran") }

                Spacer(Modifier.height(20.dp))
                DailyCards(now)
                Spacer(Modifier.height(10.dp))
                Text(
                    com.almuslim.app.data.Strings.t("الهيئة المصرية العامة للمساحة"),
                    style = MaterialTheme.typography.labelMedium,
                    color = AlColors.ink3,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
            }
            AlBottomBar(active = AlTab.Home, onSelect = onSelectTab, modifier = Modifier.align(Alignment.BottomCenter))
        }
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

@Composable
private fun HeroCard(day: Int, month: String, year: Int, city: String, depth: DepthStyle = DepthStyle.Flat) {
    val shape = RoundedCornerShape(24.dp)
    val heroCtx = androidx.compose.ui.platform.LocalContext.current
    val texTile = androidx.compose.runtime.remember(heroCtx) {
        BitmapFactory.decodeStream(heroCtx.assets.open("hero-texture-faint.png")).asImageBitmap()
    }
    val goldTile = androidx.compose.runtime.remember(heroCtx) {
        BitmapFactory.decodeStream(heroCtx.assets.open("hero-gold-accent.png")).asImageBitmap()
    }
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(11.dp, shape, clip = false, ambientColor = androidx.compose.ui.graphics.Color(0x554A3A22), spotColor = androidx.compose.ui.graphics.Color(0x6B4A3A22))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0f to androidx.compose.ui.graphics.Color(if (AlColors.dark) 0xFF1C625C else 0xFF2A8076),
                    0.45f to androidx.compose.ui.graphics.Color(if (AlColors.dark) 0xFF134C48 else 0xFF1B6259),
                    1f to androidx.compose.ui.graphics.Color(if (AlColors.dark) 0xFF082E33 else 0xFF0F464C)
                )
            )
    ) {
        // نقش هندسي إسلامي خفيف + أقواس ذهبية في الأركان
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            // إطار معدني: لمعة فوق شمال وغامق تحت يمين
            drawRoundRect(
                brush = Brush.linearGradient(
                    0f to androidx.compose.ui.graphics.Color(0xFFFFF3CF),
                    0.3f to androidx.compose.ui.graphics.Color(0xFFEBC97E),
                    0.65f to androidx.compose.ui.graphics.Color(0xFFC08E33),
                    1f to androidx.compose.ui.graphics.Color(0xFF855A14),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height)
                ),
                topLeft = androidx.compose.ui.geometry.Offset(1.7f, 1.7f),
                size = androidx.compose.ui.geometry.Size(size.width - 3.4f, size.height - 3.4f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx() - 1.7f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.4f)
            )
            // نسيج الزخرفة (بلاط 1080×540) + شبكة ذهبية رفيعة فوقه
            var yy = 0f
            while (yy < size.height) {
                var xx = 0f
                while (xx < size.width) {
                    drawImage(texTile, topLeft = androidx.compose.ui.geometry.Offset(xx, yy), alpha = 0.9f)
                    drawImage(goldTile, topLeft = androidx.compose.ui.geometry.Offset(xx, yy), alpha = 0.22f)
                    xx += texTile.width
                }
                yy += texTile.height
            }
            // ضوء ناعم من أعلى الشمال + ظل داخلى عند الحافة العلوية (عمق حقيقي)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(androidx.compose.ui.graphics.Color(0x33FFFFFF), androidx.compose.ui.graphics.Color(0x00000000)),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.18f, size.height * 0.10f),
                    radius = size.width * 0.85f
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(androidx.compose.ui.graphics.Color(0x66101818), androidx.compose.ui.graphics.Color(0x00000000)),
                    startY = 0f,
                    endY = size.height * 0.42f
                )
            )
            // خط ذهبى رفيع جوّه السطح
            drawRoundRect(
                color = AlColors.gold2.copy(alpha = 0.55f),
                topLeft = androidx.compose.ui.geometry.Offset(10f, 10f),
                size = androidx.compose.ui.geometry.Size(size.width - 20f, size.height - 20f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f)
            )
            val gold = AlColors.gold2.copy(alpha = 0.11f)
            val step = 28f
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(gold, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x + size.height, size.height), strokeWidth = 1.2f)
                drawLine(gold, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x - size.height, size.height), strokeWidth = 1.2f)
                x += step
            }
            // أركان ذهبية
            val c = AlColors.gold2.copy(alpha = 0.9f)
            val len = 46f
            val t = 3.4f
            val inset = 26f
            val w = size.width - inset
            val h = size.height - inset
            val x0 = inset
            val y0 = inset
            drawLine(c, androidx.compose.ui.geometry.Offset(x0, y0), androidx.compose.ui.geometry.Offset(x0 + len, y0), t)
            drawLine(c, androidx.compose.ui.geometry.Offset(x0, y0), androidx.compose.ui.geometry.Offset(x0, y0 + len), t)
            drawLine(c, androidx.compose.ui.geometry.Offset(w, y0), androidx.compose.ui.geometry.Offset(w - len, y0), t)
            drawLine(c, androidx.compose.ui.geometry.Offset(w, y0), androidx.compose.ui.geometry.Offset(w, y0 + len), t)
            drawLine(c, androidx.compose.ui.geometry.Offset(x0, h), androidx.compose.ui.geometry.Offset(x0 + len, h), t)
            drawLine(c, androidx.compose.ui.geometry.Offset(x0, h), androidx.compose.ui.geometry.Offset(x0, h - len), t)
            drawLine(c, androidx.compose.ui.geometry.Offset(w, h), androidx.compose.ui.geometry.Offset(w - len, h), t)
            drawLine(c, androidx.compose.ui.geometry.Offset(w, h), androidx.compose.ui.geometry.Offset(w, h - len), t)
        }
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                // الآية نص حقيقى (مش صورة) بذهب بارز: ظل غامق تحت + لمعة فوق + حبر ذهبى
                val ayah = "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾"
                // آية ذهبية صلبة، بولد، من غير أي ظل أو بروز
                Text(
                    ayah,
                    fontSize = 15.5.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.Bold,
                    color = androidx.compose.ui.graphics.Color(0xFFFFD98A)
                )
            }
            Column(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(AlColors.card)
                    .border(1.dp, AlColors.gold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (com.almuslim.app.data.Strings.rtl) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("هـ", fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp)
                            Text(arabicDigits("$year"), fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp)
                            Text(month, fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp)
                            Text(arabicDigits("$day"), fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp)
                        }
                    } else {
                        // بره العربي: 6 Rajab 1448 AH — أرقام لاتينية والشهر بلغة الواجهة
                        Text(
                            "$day " + com.almuslim.app.data.Strings.t(month) + " $year AH",
                            fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = 13.sp
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(city, style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
            }
        }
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
    val glyphGold = if (dark) androidx.compose.ui.graphics.Color(0xFFF0D08C) else androidx.compose.ui.graphics.Color(0xFFC48B2B)
    val glyphShadow = if (dark) androidx.compose.ui.graphics.Color(0xB3000000) else androidx.compose.ui.graphics.Color(0x80855010)
    val glyphLight = if (dark) androidx.compose.ui.graphics.Color(0xE6FFF7DE) else androidx.compose.ui.graphics.Color(0xE6FFF9E6)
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
        Text(item.label, style = MaterialTheme.typography.labelMedium, color = AlColors.ink2, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AdhkarCard(depth: DepthStyle = DepthStyle.Flat, now: ZonedDateTime, onClick: () -> Unit) {
    val context = LocalContext.current
    val state = remember(now) { AdhkarState.of(context, now) }
    val evening = state.period == AdhkarState.Period.EVENING
    Column(
        Modifier.fillMaxWidth().cardDepth(depth, RoundedCornerShape(22.dp), AlColors.card)
            .clickable { onClick() }.padding(16.dp)
    ) {
        Text(if (evening) com.almuslim.app.data.Strings.t("أذكار المساء") else com.almuslim.app.data.Strings.t("أذكار الصباح"), fontWeight = FontWeight.Bold, color = AlColors.ink)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(AlColors.card2, AlColors.raised)))
                    .border(1.dp, AlColors.line2, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.almuslim.app.R.drawable.ic_obj_adhkar),
                    contentDescription = null,
                    modifier = Modifier.size(46.dp)
                )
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
            // دايرة فاضية / قوس تقدم / علامة صح
            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                when {
                    state.done -> Box(
                        Modifier.size(26.dp).clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color(0xFFE8BE63), AlColors.gold)))
                            .border(1.2.dp, AlColors.gold2.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text("\u2713", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color(0xFFFFFDF4)) }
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
            Column {
                Text(com.almuslim.app.data.Strings.t("أكمل القراءة"), fontWeight = FontWeight.Bold, color = AlColors.ink)
                Text(com.almuslim.app.data.Strings.t("سورة الفاتحة · صفحة ١"), style = MaterialTheme.typography.bodyMedium, color = AlColors.ink3)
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
