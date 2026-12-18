package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Khatma
import com.almuslim.app.data.Quran
import com.almuslim.app.data.SURAHS
import com.almuslim.app.data.Settings
import com.almuslim.app.quran.QuranAudio

private fun ar2(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

/** شريط المصحف السفلى: الرئيسية · الختمة · الفهرس · العلامات · المزيد. */
@Composable
internal fun MushafActionBar(
    bookmarked: Boolean,
    onHome: () -> Unit,
    onKhatma: () -> Unit,
    onIndex: () -> Unit,
    onMarks: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth()
            .cardDepth(DepthStyle.Embossed, RoundedCornerShape(18.dp), AlColors.card)
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarItem(com.almuslim.app.data.Strings.t("الرئيسية"), AlIcons.home, AlColors.ink2, onHome)
        BarItem(com.almuslim.app.data.Strings.t("الختمة"), AlIcons.quran, AlColors.ink2, onKhatma)
        BarItem(com.almuslim.app.data.Strings.t("الفهرس"), AlIcons.bookopen, AlColors.ink2, onIndex)
        BarItem(if (bookmarked) com.almuslim.app.data.Strings.t("علامة ✓") else com.almuslim.app.data.Strings.t("العلامات"), AlIcons.mark, if (bookmarked) AlColors.gold else AlColors.ink2, onMarks)
        BarItem(com.almuslim.app.data.Strings.t("المزيد"), AlIcons.layers, AlColors.ink2, onMore)
    }
}

@Composable
private fun BarItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = tint)
    }
}

/** قائمة «المزيد»: إعدادات المصحف. */
@Composable
internal fun MushafMoreSheet(
    settings: Settings,
    onClose: () -> Unit,
    onOpenReciters: () -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenTafsir: () -> Unit = {}
) {
    var revision by remember { mutableStateOf(0) }
    val dark = remember(revision) { AlColors.dark }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(com.almuslim.app.data.Strings.t("إعدادات المصحف"), color = AlColors.ink, fontSize = 17.sp) },
        text = {
            Column {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                        .clickable { onOpenReciters() }.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(com.almuslim.app.data.Strings.t("القارئ"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink, modifier = Modifier.weight(1f))
                    Text(com.almuslim.app.quran.QuranAudio.reciterName(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (AlColors.dark) AlColors.gold2 else AlColors.gold)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                        .clickable { onOpenTafsir() }.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(com.almuslim.app.data.Strings.t("التفسير"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink, modifier = Modifier.weight(1f))
                    Text(com.almuslim.app.data.Tafsir.bySlug(settings.tafsirSlug).name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (AlColors.dark) AlColors.gold2 else AlColors.gold)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    com.almuslim.app.data.Strings.t("صفحات المصحف: مصحف المدينة النبوية — مجمع الملك فهد لطباعة المصحف الشريف"),
                    fontSize = 10.5.sp, color = AlColors.ink3
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                        .clickable { onOpenDownloads() }.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(com.almuslim.app.data.Strings.t("التنزيل والاستماع بدون نت"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink, modifier = Modifier.weight(1f))
                    Text("▾", fontSize = 13.sp, color = AlColors.gold2)
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(com.almuslim.app.data.Strings.t("خلفية الصفحة"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.almuslim.app.data.MushafPaper.options.forEach { opt ->
                            val on = com.almuslim.app.data.MushafPaper.selected == opt.id
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(9.dp))
                                        .background(androidx.compose.ui.graphics.Color(if (dark) opt.dark else opt.light))
                                        .border(if (on) 2.dp else 1.dp, if (on) AlColors.gold else AlColors.line2, RoundedCornerShape(9.dp))
                                        .clickable { com.almuslim.app.data.MushafPaper.select(context, opt.id); revision++ },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("ﷲ", fontSize = 14.sp, color = androidx.compose.ui.graphics.Color(if (dark) 0xFFF6EEDC else 0xFF14110C))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(opt.label, fontSize = 9.sp, color = AlColors.ink2, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    )

}


@Composable
internal fun MushafIndexDialog(onClose: () -> Unit, onGo: (Int) -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    val starts = remember { Quran.surahStartPage(context) }
    val juzStarts = remember {
        val meta = Quran.pageMeta(context)
        val out = LinkedHashMap<Int, Int>()
        meta.toSortedMap().forEach { (page, m) -> if (!out.containsKey(m.juz)) out[m.juz] = page }
        out
    }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = {
            Row(Modifier.fillMaxWidth()) {
                listOf(com.almuslim.app.data.Strings.t("السور"), com.almuslim.app.data.Strings.t("الأجزاء")).forEachIndexed { i, label ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (tab == i) AlColors.goldWash else AlColors.bg)
                            .border(1.dp, if (tab == i) AlColors.line2 else AlColors.line, RoundedCornerShape(10.dp))
                            .clickable { tab = i }.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (tab == i) AlColors.gold2 else AlColors.ink2) }
                    Spacer(Modifier.width(8.dp))
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 600.dp).verticalScroll(rememberScrollState())) {
                if (tab == 0) {
                    SURAHS.forEach { s ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .clickable { onGo(starts[s.n] ?: 1); onClose() }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ar2(s.n), fontSize = 12.sp, color = AlColors.gold, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                            Text(s.name, fontSize = 15.sp, color = AlColors.ink, modifier = Modifier.weight(1f))
                            Text(ar2(starts[s.n] ?: 1), fontSize = 12.sp, color = AlColors.ink3)
                        }
                    }
                } else {
                    juzStarts.forEach { (juz, page) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .clickable { onGo(page); onClose() }
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الجزء " + ar2(juz), fontSize = 15.sp, color = AlColors.ink, modifier = Modifier.weight(1f))
                            Text("صفحة " + ar2(page), fontSize = 12.sp, color = AlColors.ink3)
                        }
                    }
                }
            }
        }
    )
}

@Composable
internal fun KhatmaDialog(settings: Settings, currentPage: Int, onGo: (Int) -> Unit, onAdvance: (Int) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(com.almuslim.app.data.Strings.t("الختمة"), color = AlColors.ink) },
        text = { KhatmaBody(settings, currentPage, onGo, onAdvance, onClose) }
    )
}

/** محتوى الختمة لوحده (بيستخدمه الحوار، وبيترسم فى الاختبارات كمان). */
@Composable
internal fun KhatmaBody(
    settings: Settings,
    currentPage: Int,
    onGo: (Int) -> Unit,
    onAdvance: (Int) -> Unit,
    onClose: () -> Unit,
    scrollStart: Int = 0
) {
    var revision by remember { mutableStateOf(0) }
    val daily = remember(revision) { settings.khatmaDaily }
    val running = remember(revision) { Khatma.started(settings) }
    val khatmaCtx = androidx.compose.ui.platform.LocalContext.current
    val juzStarts = remember(khatmaCtx) { Khatma.juzStartPages(khatmaCtx) }
    val firstJuz = Khatma.juzOfPage(juzStarts, currentPage)
    fun juzText(pages: Int): String {
        if (pages <= 0) return "٠"
        val jv = Khatma.juzValue(juzStarts, firstJuz, pages)
        val whole = jv.toInt()
        val tenths = ((jv - whole) * 10.0 + 0.5).toInt()
        return when {
            tenths == 0 -> ar2(whole)
            tenths >= 10 -> ar2(whole + 1)
            else -> ar2(whole) + "٫" + ar2(tenths)
        }
    }
    val percent = Khatma.percent(currentPage)
    val left = Khatma.remaining(currentPage)
    val daysLeft = Khatma.daysLeft(daily, currentPage)
    val wirdKey = remember(revision) {
        Khatma.currentWirdKey(java.time.ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE), settings)
    }
    val wirdLabel = Khatma.PRAYERS.firstOrNull { it.first == wirdKey }?.second ?: ""
    val todayRange = remember(revision, currentPage, wirdKey) { Khatma.currentWirdRange(settings, currentPage, wirdKey) }

            Column(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState(scrollStart))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("الصفحة " + ar2(currentPage) + " من " + ar2(Khatma.TOTAL), fontSize = 14.sp, color = AlColors.ink, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(com.almuslim.app.data.Strings.t("الإنجاز ٪") + ar2(percent), fontSize = 13.5.sp, color = AlColors.ink, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { currentPage.toFloat() / Khatma.TOTAL },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                    color = AlColors.gold,
                    trackColor = AlColors.raised
                )
                Spacer(Modifier.height(6.dp))
                Text("باقى " + ar2(left) + " صفحة", fontSize = 12.5.sp, color = AlColors.ink2)
                Spacer(Modifier.height(16.dp))
                Text(com.almuslim.app.data.Strings.t("ورد بعد كل صلاة"), fontSize = 13.sp, color = AlColors.ink3)
                Spacer(Modifier.height(8.dp))
                Khatma.PRAYERS.forEach { (key, label) ->
                    val n = settings.khatmaWird(key)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ورد " + label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink, modifier = Modifier.weight(1f))
                        // نقص
                        Box(
                            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(AlColors.raised)
                                .border(1.dp, AlColors.line2, RoundedCornerShape(9.dp))
                                .clickable { settings.setKhatmaWird(key, (n - 1).coerceAtLeast(0)); revision++ },
                            contentAlignment = Alignment.Center
                        ) { Text("−", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AlColors.ink) }
                        Text(
                            ar2(n),
                            fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AlColors.ink,
                            modifier = Modifier.width(40.dp), textAlign = TextAlign.Center
                        )
                        // زود
                        Box(
                            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(AlColors.gold)
                                .clickable { settings.setKhatmaWird(key, n + 1); revision++ },
                            contentAlignment = Alignment.Center
                        ) { Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val prayerSum = settings.khatmaDailyTotal
                Text(
                    "إجمالى الصلوات " + ar2(prayerSum) + " صفحة = " + juzText(prayerSum) + " جزء",
                    fontSize = 12.sp, color = AlColors.ink2
                )
                Spacer(Modifier.height(16.dp))
                Spacer(Modifier.height(4.dp))
                if (todayRange == null && Khatma.started(settings)) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.gold2, RoundedCornerShape(14.dp)).padding(14.dp)
                    ) {
                        Column {
                            Text(
                                com.almuslim.app.data.Strings.t("تمت الختمة — تقبّل الله"),
                                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.gold2
                            )
                            val doneAt = settings.khatmaDoneAt
                            if (doneAt > 0L) {
                                val d = java.time.Instant.ofEpochMilli(doneAt)
                                    .atZone(com.almuslim.app.prayer.PrayerCalc.ZONE).toLocalDate()
                                Text(
                                    "خلصتها فى " + ar2(d.dayOfMonth) + "/" + ar2(d.monthValue) + "/" + ar2(d.year),
                                    fontSize = 12.sp, color = AlColors.ink2
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.gold)
                                    .clickable {
                                        settings.khatmaDoneAt = 0L
                                        Khatma.start(settings, daily.coerceAtLeast(1), 1)
                                        revision++
                                    }.padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(com.almuslim.app.data.Strings.t("ابدأ ختمة جديدة"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk) }
                        }
                    }
                }
            }
                // الورد اليومى بالأجزاء + خطة الأيام
                val dailyPages = settings.khatmaDaily
                val fullJuzs = Khatma.fullJuzs(juzStarts, firstJuz, dailyPages)
                val dailyJuzLabel = juzText(dailyPages)
                val setDaily: (Int) -> Unit = { pages ->
                    val n = pages.coerceIn(0, Khatma.TOTAL)
                    settings.khatmaDaily = n
                    if (n > 0 && settings.khatmaStartDay == 0L) {
                        settings.khatmaStartDay = java.time.LocalDate.now().toEpochDay()
                        settings.khatmaStartPage = currentPage.coerceIn(1, Khatma.TOTAL)
                    }
                    revision++
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.goldWash)
                        .border(1.dp, AlColors.gold2, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("الورد اليومى", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                            Text(
                                if (dailyPages <= 0) "حدده بالأجزاء أو بالأيام"
                                else "= " + ar2(dailyPages) + " صفحة",
                                fontSize = 11.5.sp, color = AlColors.ink3
                            )
                        }
                        Box(
                            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(AlColors.raised)
                                .border(1.dp, AlColors.line2, RoundedCornerShape(9.dp))
                                .clickable {
                                    setDaily(Khatma.pagesForJuzs(juzStarts, firstJuz, (fullJuzs - 1).coerceAtLeast(0)))
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("−", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AlColors.ink) }
                        Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(dailyJuzLabel, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                            Text("جزء · " + ar2(Khatma.pagesInJuz(juzStarts, firstJuz + fullJuzs)) + " ص", fontSize = 9.5.sp, color = AlColors.ink2)
                        }
                        Box(
                            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(AlColors.gold)
                                .clickable {
                                    setDaily(Khatma.pagesForJuzs(juzStarts, firstJuz, fullJuzs + 1))
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("أو أكملها فى", fontSize = 11.5.sp, color = AlColors.ink3)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60, 90).forEach { days ->
                            val pagesPerDay = ((Khatma.remaining(currentPage) + days - 1) / days).coerceAtLeast(1)
                            val on = dailyPages == pagesPerDay
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                    .background(if (on) AlColors.gold else AlColors.card)
                                    .border(1.dp, if (on) AlColors.gold2 else AlColors.line2, RoundedCornerShape(11.dp))
                                    .clickable { setDaily(pagesPerDay) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(ar2(days) + " يوم", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (on) AlColors.goldInk else AlColors.ink)
                                    Text(ar2(pagesPerDay) + " صفحة/يوم", fontSize = 10.sp, color = if (on) AlColors.goldInk else AlColors.ink3)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (dailyPages <= 0) "الصلوات: " + ar2(settings.khatmaDailyTotal) + " صفحة · حدد الورد اليومى"
                            else if (settings.khatmaDailyTotal == dailyPages) "متوزّع على الصلوات ✓"
                            else "الصلوات: " + ar2(settings.khatmaDailyTotal) + " من " + ar2(dailyPages) + " صفحة",
                            fontSize = 11.sp, color = AlColors.ink3, modifier = Modifier.weight(1f)
                        )
                        if (dailyPages > 0) {
                            Text(
                                "وزّع على الصلوات",
                                fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AlColors.ink,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val base = dailyPages / Khatma.PRAYERS.size
                                        val rem = dailyPages % Khatma.PRAYERS.size
                                        Khatma.PRAYERS.forEachIndexed { i, (key, _) ->
                                            settings.setKhatmaWird(key, base + if (i < rem) 1 else 0)
                                        }
                                        revision++
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (running) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(14.dp)).padding(14.dp)
                    ) {
                        Column {
                            Text(
                                todayRange?.let { "ورد " + wirdLabel + ": صفحة " + ar2(it.first) + " – " + ar2(it.last) }
                                    ?: com.almuslim.app.data.Strings.t("خلصت الختمة"),
                                fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = AlColors.ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (todayRange != null) "الختمة فى " + ar2(daysLeft) + " يوم" else "تمت الختمة",
                                fontSize = 12.sp, color = AlColors.ink2
                            )
                        }
                    }
                    todayRange?.let { range ->
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(14.dp))
                                    .background(AlColors.gold)
                                    .border(2.dp, AlColors.gold2, RoundedCornerShape(14.dp))
                                    .clickable { onGo(range.first); onClose() },
                                contentAlignment = Alignment.Center
                            ) { Text("إذهب للوِرد", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk) }
                            Box(
                                Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(14.dp))
                                    .background(AlColors.ink)
                                    .clickable {
                                        onAdvance(range.last)
                                        if (range.last >= Khatma.TOTAL) settings.khatmaDoneAt = System.currentTimeMillis()
                                        revision++
                                    },
                                contentAlignment = Alignment.Center
                            ) { Text("أنتهيت من الوِرد", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.bg) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.red.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable { Khatma.reset(settings); revision++ }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(com.almuslim.app.data.Strings.t("إلغاء الختمة"), fontSize = 13.sp, color = AlColors.red) }
                }
            }
}

@Composable
internal fun MushafBookmarksDialog(settings: Settings, currentPage: Int, onGo: (Int) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var revision by remember { mutableStateOf(0) }
    val marks = remember(revision) { settings.bookmarks.sorted() }
    val has = currentPage in marks
    val meta = remember { Quran.pageMeta(context) }
    fun surahName(page: Int): String {
        val n = meta[page]?.surah ?: 1
        return SURAHS.firstOrNull { it.n == n }?.name ?: ""
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(com.almuslim.app.data.Strings.t("العلامات المرجعية"), color = AlColors.ink, fontSize = 17.sp) },
        text = {
            Column(Modifier.height(400.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.goldWash)
                        .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الصفحة " + ar2(currentPage) + " · " + surahName(currentPage), fontSize = 14.sp, color = AlColors.ink, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(if (has) AlColors.card else AlColors.gold)
                            .border(1.dp, if (has) AlColors.line else AlColors.gold, RoundedCornerShape(10.dp))
                            .clickable { settings.toggleBookmark(currentPage); revision++ }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(if (has) com.almuslim.app.data.Strings.t("شيل العلامة") else com.almuslim.app.data.Strings.t("حط علامة"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (has) AlColors.ink2 else AlColors.goldInk)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (marks.isEmpty()) {
                    Text(com.almuslim.app.data.Strings.t("مفيش علامات لسه."), fontSize = 13.sp, color = AlColors.ink3)
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        marks.forEach { page ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .clickable { onGo(page); onClose() }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(AlIcons.mark, contentDescription = null, tint = AlColors.gold, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("صفحة " + ar2(page) + " · " + surahName(page), fontSize = 14.sp, color = AlColors.ink, modifier = Modifier.weight(1f))
                                Text(
                                    com.almuslim.app.data.Strings.t("حذف"), fontSize = 12.sp, color = AlColors.red,
                                    modifier = Modifier.clickable { settings.bookmarks = settings.bookmarks - page; revision++ }.padding(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

/** اختيار القارئ لتشغيل الآية والكلمة. */
@Composable
internal fun ReciterDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    val current = remember(tick) { QuranAudio.reciterId }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(com.almuslim.app.data.Strings.t("القارئ"), color = AlColors.ink, fontSize = 17.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                com.almuslim.app.quran.quranReciters.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable { QuranAudio.selectReciter(context, r.id); tick++ }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            r.name, fontSize = 15.sp,
                            color = if (r.id == current) AlColors.gold2 else AlColors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        if (r.id == current) Text("✓", color = AlColors.gold, fontSize = 14.sp)
                    }
                }
            }
        }
    )
}
