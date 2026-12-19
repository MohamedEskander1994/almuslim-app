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
import androidx.compose.runtime.produceState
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

private fun clockAr(h: Int, m: Int): String {
    val h12 = when { h == 0 -> 12; h > 12 -> h - 12; else -> h }
    val mm = if (m < 10) "\u0660" + ar2(m) else ar2(m)
    return ar2(h12) + ":" + mm + " " + (if (h < 12) "\u0635" else "\u0645")
}

private fun ar2(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

/** شريط المصحف السفلى: الرئيسية · الختمة · الفهرس · العلامات · المزيد. */
@Composable
internal fun MushafActionBar(
    bookmarked: Boolean,
    khatmaActive: Boolean = false,
    onHome: () -> Unit,
    onKhatma: () -> Unit,
    onIndex: () -> Unit,
    onMarks: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth()
            .background(AlColors.card)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarItem(com.almuslim.app.data.Strings.t("الرئيسية"), AlIcons.home, AlColors.ink2, onHome)
        BarItem(com.almuslim.app.data.Strings.t("الختمة"), AlIcons.quran, if (khatmaActive) AlColors.gold else AlColors.ink2, onKhatma)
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
    onOpenReciters: (() -> Unit)? = null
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
                Text(
                    com.almuslim.app.data.Strings.t("صفحات المصحف: مصحف المدينة النبوية — مجمع الملك فهد لطباعة المصحف الشريف"),
                    fontSize = 10.5.sp, color = AlColors.ink3
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(com.almuslim.app.data.Strings.t("خلفية الصفحة"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val paperIds = com.almuslim.app.data.AppConfig.papers(context).map { it.key }
                        com.almuslim.app.data.MushafPaper.options.filter { it.id in paperIds }.forEach { opt ->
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
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(com.almuslim.app.data.Strings.t("تذكير سورة الكهف"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                    Spacer(Modifier.height(6.dp))
                    val on = remember(revision) { settings.kahfOn }
                    val hm = remember(revision) { settings.kahfTime() }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (on) com.almuslim.app.data.Strings.t("كل جمعة · ") + clockAr(hm.first, hm.second)
                            else com.almuslim.app.data.Strings.t("مقفول — اختر وقتًا للتنبيه كل جمعة"),
                            fontSize = 11.5.sp,
                            color = if (on) AlColors.ink else AlColors.ink3,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (on) com.almuslim.app.data.Strings.t("تغيير") else com.almuslim.app.data.Strings.t("اختيار الوقت"),
                            fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.gold,
                            modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable {
                                val start = if (on) hm else (8 to 0)
                                android.app.TimePickerDialog(context, { _, hh, mm ->
                                    settings.setKahfTime(hh, mm)
                                    com.almuslim.app.notify.KahfReminder.reschedule(context, settings)
                                    revision++
                                }, start.first, start.second, false).show()
                            }.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        if (on) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                com.almuslim.app.data.Strings.t("إيقاف"), fontSize = 11.5.sp, color = AlColors.ink2,
                                modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable {
                                    settings.clearKahfTime()
                                    com.almuslim.app.notify.KahfReminder.reschedule(context, settings)
                                    revision++
                                }.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        com.almuslim.app.data.Strings.t("تذكير ورد الختمة"),
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink
                    )
                    Spacer(Modifier.height(6.dp))
                    val kOn = remember(revision) { settings.khatmaRemindOn }
                    val kHm = remember(revision) { settings.khatmaRemindTime() }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (kOn) com.almuslim.app.data.Strings.t("كل يوم · ") + clockAr(kHm.first, kHm.second)
                            else com.almuslim.app.data.Strings.t("مقفول — اختر وقتًا لتنبيه ورد الختمة"),
                            fontSize = 11.5.sp,
                            color = if (kOn) AlColors.ink else AlColors.ink3,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (kOn) com.almuslim.app.data.Strings.t("تغيير") else com.almuslim.app.data.Strings.t("اختيار الوقت"),
                            fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.gold,
                            modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable {
                                val start = if (kOn) kHm else (20 to 0)
                                android.app.TimePickerDialog(context, { _, hh, mm ->
                                    settings.setKhatmaRemindTime(hh, mm)
                                    com.almuslim.app.notify.KhatmaReminder.reschedule(context, settings)
                                    revision++
                                }, start.first, start.second, false).show()
                            }.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        if (kOn) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                com.almuslim.app.data.Strings.t("إيقاف"), fontSize = 11.5.sp, color = AlColors.ink2,
                                modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable {
                                    settings.clearKhatmaRemind()
                                    com.almuslim.app.notify.KhatmaReminder.reschedule(context, settings)
                                    revision++
                                }.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        com.almuslim.app.data.Strings.t("الضغط على الإشعار بيفتح المصحف على صفحة الختمة"),
                        fontSize = 10.5.sp, color = AlColors.ink3
                    )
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

/** محتوى «الختمة» لوحده (بيستخدمه الحوار، وبيترسم فى الاختبارات كمان). */
@Composable
internal fun KhatmaStopBody(
    settings: Settings,
    onStart: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    startConfirm: Boolean = false
) {
    var confirmClear by remember { mutableStateOf(startConfirm) }
    val context = LocalContext.current
    val stopPage = settings.khatmaPage
    val start = remember(stopPage) { if (stopPage in 1..604) Quran.pageStartAyah(context, stopPage) else null }
    val surahName = remember(start) { start?.let { p -> SURAHS.firstOrNull { it.n == p.first }?.name ?: "" } ?: "" }
    val daily = remember(stopPage) {
        settings.khatmaDaily.takeIf { it > 0 }
            ?: (if (settings.wirdMode == "juz")
                Khatma.pagesForJuzs(Khatma.juzStartPages(context), 1, settings.wirdAmount) else settings.wirdAmount)
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (stopPage in 1..604 && start != null) {
            Text(com.almuslim.app.data.Strings.t("وقفت عند"), fontSize = 12.sp, color = AlColors.ink3)
            Spacer(Modifier.height(6.dp))
            Text("سورة " + surahName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
            Spacer(Modifier.height(2.dp))
            Text("آية " + ar2(start.second), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = AlColors.gold)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.goldWash)
                    .border(1.dp, AlColors.line2, RoundedCornerShape(14.dp)).padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("صفحة " + ar2(stopPage) + " من " + ar2(Khatma.TOTAL), fontSize = 14.sp, color = AlColors.ink)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "فاضل " + ar2((Khatma.TOTAL - stopPage).coerceAtLeast(0)) + " صفحة",
                fontSize = 12.sp, color = AlColors.ink3
            )
            onClear?.let { clear ->
                Spacer(Modifier.height(14.dp))
                if (!confirmClear) {
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                            .clickable { confirmClear = true }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            com.almuslim.app.data.Strings.t("مسح الختمة"),
                            fontSize = 13.5.sp, color = AlColors.red, fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(AlColors.red)
                                .clickable { confirmClear = false; clear() }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                com.almuslim.app.data.Strings.t("تأكيد المسح"),
                                fontSize = 13.5.sp, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                                .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                                .clickable { confirmClear = false }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                com.almuslim.app.data.Strings.t("إلغاء"),
                                fontSize = 13.5.sp, color = AlColors.ink2
                            )
                        }
                    }
                }
            }
        } else {
            Text(com.almuslim.app.data.Strings.t("لسه ما بدأتش الختمة"), fontSize = 15.sp, color = AlColors.ink)
            onStart?.let { start ->
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.gold)
                        .clickable { start() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        com.almuslim.app.data.Strings.t("ابدأ من أول المصحف"),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk
                    )
                }
            }
        }
    }
}

/** حوار «الختمة»: بيقول وقفت فين فى الورد (سورة وآية) ويكمّل من هناك. */
@Composable
internal fun KhatmaStopDialog(
    settings: Settings,
    onContinue: () -> Unit,
    onSetup: () -> Unit,
    onClose: () -> Unit,
    onClear: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {
            TextButton(onClick = { onContinue(); onClose() }) {
                Text(
                    com.almuslim.app.data.Strings.t(if (settings.khatmaPage in 1..604) "أكمل من هنا" else "ابدأ الختمة"),
                    color = AlColors.gold, fontSize = 16.sp, fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onSetup(); onClose() }) {
                    Text(com.almuslim.app.data.Strings.t("إعداد الورد"), color = AlColors.ink2)
                }
                TextButton(onClick = onClose) {
                    Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.ink3)
                }
            }
        },
        title = { Text(com.almuslim.app.data.Strings.t("الختمة"), color = AlColors.ink) },
        text = { KhatmaStopBody(settings, onStart = { onContinue(); onClose() }, onClear = onClear) }
    )
}

@Composable
internal fun KhatmaDialog(settings: Settings, currentPage: Int, onGo: (Int) -> Unit, onAdvance: (Int) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(com.almuslim.app.data.Strings.t("الورد اليومي"), color = AlColors.ink) },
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
    val mode = remember(revision) { settings.wirdMode }
    val amount = remember(revision) { settings.wirdAmount }
    // عدد صفحات الأجزاء من المصحف نفسه: مش كل جزء ٢٠ صفحة (فيه ٢١ و٢٣)
    val context = LocalContext.current
    val juzStarts = remember { Khatma.juzStartPages(context) }
    val pages = if (mode == "juz") Khatma.pagesForJuzs(juzStarts, 1, amount) else amount
    val days = Khatma.daysFor(pages)

    Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState(scrollStart))) {
        // اختيار الطريقة
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.raised)
                .padding(4.dp)
        ) {
            listOf("juz" to "بالجزء", "pages" to "بالصفحات").forEach { (key, label) ->
                val on = mode == key
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                        .background(if (on) AlColors.gold else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable {
                            settings.wirdMode = key
                            settings.wirdAmount = if (key == "juz") 1 else 4
                            revision++
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        com.almuslim.app.data.Strings.t(label),
                        fontSize = 14.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                        color = if (on) AlColors.goldInk else AlColors.ink2
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // الورد
        Text(com.almuslim.app.data.Strings.t("وردك اليومي"), fontSize = 13.sp, color = AlColors.ink3)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val max = if (mode == "juz") 10 else 60
            StepButton("-") {
                settings.wirdAmount = (amount - 1).coerceAtLeast(1)
                revision++
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    ar2(amount) + " " + (if (mode == "juz") "جزء" else "صفحة"),
                    fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AlColors.ink
                )
                Text(
                    "في اليوم",
                    fontSize = 12.sp, color = AlColors.ink3
                )
            }
            StepButton("+") {
                settings.wirdAmount = (amount + 1).coerceAtMost(max)
                revision++
            }
        }
        Spacer(Modifier.height(14.dp))

        // عدد الأيام
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AlColors.goldWash)
                .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                com.almuslim.app.data.Strings.t("تختم المصحف في"),
                fontSize = 12.5.sp, color = AlColors.ink2
            )
            Spacer(Modifier.height(2.dp))
            Text(
                ar2(days) + " " + (if (days == 1) "يوم" else if (days == 2) "يومين" else if (days <= 10) "أيام" else "يوم"),
                fontSize = 30.sp, fontWeight = FontWeight.Bold, color = AlColors.gold
            )
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(AlColors.raised)
            .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
    }
}

@Composable
internal fun MushafBookmarksDialog(settings: Settings, currentPage: Int, onGo: (Int) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var revision by remember { mutableStateOf(0) }
    val marks = remember(revision) { settings.bookmarks.sorted() }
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
                // العلامة صفحة واحدة بس: الشاشة بتعرض المحفوظ، ومفيش زرار «حط علامة»
                val saved = marks.lastOrNull()
                if (saved == null) {
                    Text(com.almuslim.app.data.Strings.t("مفيش علامات لسه."), fontSize = 13.sp, color = AlColors.ink3)
                } else {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp))
                            .clickable { onGo(saved); onClose() }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AlIcons.mark, contentDescription = null, tint = AlColors.gold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "الصفحة " + ar2(saved) + " · " + surahName(saved),
                            fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = AlColors.ink, modifier = Modifier.weight(1f)
                        )
                        Text(
                            com.almuslim.app.data.Strings.t("حذف"), fontSize = 12.sp, color = AlColors.red,
                            modifier = Modifier.clickable { settings.bookmarks = emptySet(); revision++ }.padding(6.dp)
                        )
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
