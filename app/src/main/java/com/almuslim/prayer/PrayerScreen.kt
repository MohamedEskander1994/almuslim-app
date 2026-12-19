package com.almuslim.app.prayer

import com.almuslim.app.ui.GlossySwitch
import com.almuslim.app.ui.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.almuslim.app.data.ArCollation
import com.almuslim.app.data.Governorate
import com.almuslim.app.data.Governorates
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlBottomBar
import com.almuslim.app.ui.AlIcons
import com.almuslim.app.ui.AlTab
import com.almuslim.app.ui.GoldRule
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class PrayerUiState(
    val governorate: Governorate = Governorates.default,
    val enabled: Set<String> = setOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
    val remindBefore: Boolean = true,
    val remindMinutes: Int = 10,
    val dstOn: Boolean = false,
    val adhanOn: Boolean = true,
    val calcMethodId: String = "egypt",
    val asrHanafi: Boolean = false,
    val locating: Boolean = false,
    val nextAlarmLabel: String = "",
    val nextAlarmAt: Long = 0L,
    val nextAlarmIsReminder: Boolean = false,
    val notificationsOff: Boolean = false,
    val exactAlarmsOff: Boolean = false
)


/**
 * الأذان/التنبيه الجاي محسوب من نفس مواقيت الشاشة (نفس المحافظة والطريقة والمذهب والصلوات المفعّلة)،
 * مش من قيمة مخزّنة، عشان السطر ما يتناقضش أبدًا مع الجدول اللي فوقه.
 */
fun nextAlarmOf(state: PrayerUiState, now: ZonedDateTime): Triple<String, Long, Boolean>? {
    val method = CalcMethods.byId(state.calcMethodId)
    val entries = PrayerCalc.window(now, state.governorate.lat, state.governorate.lng, method, state.asrHanafi)
        .filter { it.key != "sunrise" && it.key in state.enabled }
    var best: Triple<String, Long, Boolean>? = null
    fun consider(label: String, at: ZonedDateTime, reminder: Boolean) {
        if (!at.isAfter(now)) return
        val ms = at.toInstant().toEpochMilli()
        val current = best
        if (current == null || ms < current.second) best = Triple(label, ms, reminder)
    }
    entries.forEach { entry ->
        if (state.adhanOn) consider(entry.label, entry.at, false)
        if (state.remindBefore) consider(entry.label, entry.at.minusMinutes(state.remindMinutes.toLong()), true)
    }
    return best
}

private val PRAYER_ART = mapOf(
    "fajr" to com.almuslim.app.R.drawable.ic_adhkar_sabah,
    "sunrise" to com.almuslim.app.R.drawable.ic_p_sunrise,
    "dhuhr" to com.almuslim.app.R.drawable.ic_p_dhuhr,
    "asr" to com.almuslim.app.R.drawable.ic_p_asr,
    "maghrib" to com.almuslim.app.R.drawable.ic_p_maghrib,
    "isha" to com.almuslim.app.R.drawable.ic_p_isha
)

private val PRAYER_ICONS = mapOf(
    "fajr" to { AlIcons.sunrise },
    "sunrise" to { AlIcons.sun },
    "dhuhr" to { AlIcons.sun },
    "asr" to { AlIcons.sun },
    "maghrib" to { AlIcons.moon },
    "isha" to { AlIcons.moon }
)

private fun arabicDigits(value: String): String = buildString {
    for (ch in value) {
        append(if (ch in '0'..'9') '٠' + (ch - '0') else ch)
    }
}

private fun arabicNumber(value: Int): String = arabicDigits(value.toString())

fun formatTime(at: ZonedDateTime): String {
    val hour24 = at.hour
    val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
    val minute = at.minute.toString().padStart(2, '0')
    if (!com.almuslim.app.data.Strings.rtl) {
        val suffix = if (hour24 < 12) "AM" else "PM"
        return "$hour12:$minute $suffix"
    }
    return "${arabicNumber(hour12)}:${arabicDigits(minute)} " + (if (hour24 < 12) "ص" else "م")
}

private fun plural(count: Int, one: String, two: String, few: String, many: String): String = when {
    count == 1 -> one
    count == 2 -> two
    count in 3..10 -> "${arabicNumber(count)} $few"
    else -> "${arabicNumber(count)} $many"
}

fun durationText(minutes: Long): String {
    if (!com.almuslim.app.data.Strings.rtl) return com.almuslim.app.data.Strings.duration(minutes)
    val total = minutes.coerceAtLeast(0)
    val hours = total / 60
    val mins = total % 60
    val hoursPart = if (hours > 0) plural(hours.toInt(), com.almuslim.app.data.Strings.t("ساعة"), com.almuslim.app.data.Strings.t("ساعتين"), com.almuslim.app.data.Strings.t("ساعات"), com.almuslim.app.data.Strings.t("ساعة")) else ""
    val minsPart = if (mins > 0) plural(mins.toInt(), com.almuslim.app.data.Strings.t("دقيقة"), com.almuslim.app.data.Strings.t("دقيقتين"), com.almuslim.app.data.Strings.t("دقايق"), com.almuslim.app.data.Strings.t("دقيقة")) else ""
    return when {
        hoursPart.isNotEmpty() && minsPart.isNotEmpty() -> "$hoursPart و$minsPart"
        hoursPart.isNotEmpty() -> hoursPart
        minsPart.isNotEmpty() -> minsPart
        else -> com.almuslim.app.data.Strings.t("أقل من دقيقة")
    }
}

@Composable
fun PrayerScreen(
    state: PrayerUiState,
    now: ZonedDateTime,
    onTogglePrayer: (String) -> Unit,
    onToggleRemindBefore: () -> Unit,
    onSelectGovernorate: (Governorate) -> Unit,
    onSelectTab: (AlTab) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onSelectMethod: (String) -> Unit = {},
    onToggleAsrMadhab: () -> Unit = {},
    onToggleDst: () -> Unit = {},
    onDetectLocation: () -> Unit = {},
    onSelectPlace: ((String, String) -> Unit)? = null,
    currentIso: String = "EG",
    placeLabel: String = "",
    openGovernorates: Int = 0
) {
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        val showGovernorates = remember { mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(openGovernorates) {
            if (openGovernorates > 0) showGovernorates.value = true
        }
        val showMethods = remember { mutableStateOf(false) }
        val adhanContext = androidx.compose.ui.platform.LocalContext.current
        val method = remember(state.calcMethodId) { CalcMethods.byId(state.calcMethodId) }
        val lat = state.governorate.lat
        val lng = state.governorate.lng
        val entries = remember(now.toLocalDate(), lat, lng, method, state.asrHanafi, PrayerCalc.ZONE, state.dstOn) {
            PrayerCalc.timesFor(now.toLocalDate(), lat, lng, method, state.asrHanafi)
        }
        val (current, next) = remember(now, lat, lng, method, state.asrHanafi, PrayerCalc.ZONE, state.dstOn) {
            PrayerCalc.currentAndNext(now, lat, lng, method, state.asrHanafi)
        }
        val minutesSinceCurrent = ChronoUnit.MINUTES.between(current.at, now)
        val minutesToNext = ChronoUnit.MINUTES.between(now, next.at)
        val nextIsTomorrow = next.at.toLocalDate() != now.toLocalDate()

        Box(modifier = modifier.fillMaxSize().background(AlColors.bg)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 18.dp, bottom = 96.dp)
            ) {
                HeaderBar()
                Spacer(Modifier.height(14.dp))
                // زرار واحد بس لاختيار المكان: بيفتح القايمة، وجواها خيار «حدد من موقعي»
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GovernorateChip(placeLabel.ifBlank { state.governorate.name }) { showGovernorates.value = true }
                }
                Spacer(Modifier.height(8.dp))
                NextAlarmLine(state)
                if (state.notificationsOff || state.exactAlarmsOff) {
                    Spacer(Modifier.height(8.dp))
                    WarningCard(state)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrayerCard(
                        label = com.almuslim.app.data.Strings.t("الصلاة الآن"),
                        name = current.label,
                        time = formatTime(current.at),
                        note = com.almuslim.app.data.Strings.since(durationText(minutesSinceCurrent)),
                        highlighted = false,
                        modifier = Modifier.weight(1f)
                    )
                    PrayerCard(
                        label = com.almuslim.app.data.Strings.t("الصلاة القادمة"),
                        name = next.label,
                        time = formatTime(next.at),
                        note = (if (nextIsTomorrow) com.almuslim.app.data.Strings.tomorrow() else "") + com.almuslim.app.data.Strings.remaining(durationText(minutesToNext)),
                        highlighted = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(22.dp))
                SectionLabel(com.almuslim.app.data.Strings.t("تنبيه الصلوات"))
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(20.dp))
                ) {
                    entries.forEachIndexed { index, entry ->
                        PrayerToggleRow(
                            entry = entry,
                            checked = entry.key in state.enabled,
                            onCheckedChange = { onTogglePrayer(entry.key) }
                        )
                        if (index < entries.lastIndex) {
                            HorizontalDivider(color = AlColors.line, thickness = 1.dp)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                SectionLabel(com.almuslim.app.data.Strings.t("صوت الأذان"))
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(20.dp))
                ) {
                    // «اسمع الأذان» اتشال بطلب المستخدم؛ المعاينة موجودة جوه «أصوات الأذان».
                    RemindRow(state.remindBefore, state.remindMinutes, onToggleRemindBefore)
                }
                Spacer(Modifier.height(22.dp))
                AdhanTestBlock(adhanContext, now)
                Spacer(Modifier.height(22.dp))
                AdhanSoundBlock(adhanContext)
                Spacer(Modifier.height(22.dp))
                SectionLabel(com.almuslim.app.data.Strings.t("طريقة الحساب"))
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(20.dp))
                ) {
                    ValueRow(com.almuslim.app.data.Strings.t("طريقة الحساب"), method.name) { showMethods.value = true }
                    HorizontalDivider(color = AlColors.line, thickness = 1.dp)
                    ValueRow(com.almuslim.app.data.Strings.t("مذهب العصر"), if (state.asrHanafi) com.almuslim.app.data.Strings.t("حنفي") else com.almuslim.app.data.Strings.t("شافعي")) { onToggleAsrMadhab() }
                    HorizontalDivider(color = AlColors.line, thickness = 1.dp)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(com.almuslim.app.data.Strings.t("التوقيت الصيفي"), fontSize = 15.sp, color = AlColors.ink)
                            Text(
                                if (state.dstOn) com.almuslim.app.data.Strings.t("مطبّق — المواقيت متقدّمة ساعة")
                                else com.almuslim.app.data.Strings.t("مقفول — المواقيت على التوقيت الشتوي"),
                                style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = AlColors.ink3
                            )
                        }
                        GlossySwitch(checked = state.dstOn, onCheckedChange = { onToggleDst() })
                    }

                }
            }
            AlBottomBar(active = AlTab.Prayer, onSelect = onSelectTab, modifier = Modifier.align(Alignment.BottomCenter))
        }

        GovernorateDialogHost(showGovernorates, state.governorate.name, onSelectGovernorate, onDetectLocation, onSelectPlace, currentIso)
        MethodDialogHost(showMethods, state.calcMethodId, onSelectMethod)
    }
}

@Composable
private fun NextAlarmLine(state: PrayerUiState) {
    if (state.nextAlarmLabel.isEmpty() || state.nextAlarmAt <= 0L) return
    val at = java.time.Instant.ofEpochMilli(state.nextAlarmAt).atZone(PrayerCalc.ZONE)
    val prefix = if (state.nextAlarmIsReminder) com.almuslim.app.data.Strings.t("التنبيه الجاي") else com.almuslim.app.data.Strings.t("الأذان الجاي")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AlColors.card2)
            .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(AlIcons.clock, contentDescription = null, tint = AlColors.gold, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            prefix + ": " + state.nextAlarmLabel + " — " + formatTime(at),
            color = AlColors.ink,
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun WarningCard(state: PrayerUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AlColors.card2)
            .border(1.dp, AlColors.gold, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        if (state.notificationsOff) {
            Text(com.almuslim.app.data.Strings.t("إشعارات التطبيق مقفولة — الأذان مش هيبان"), color = AlColors.gold, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.goldWash)
                    .border(1.dp, AlColors.gold, RoundedCornerShape(10.dp))
                    .clickable {
                        runCatching {
                            ctx.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(com.almuslim.app.data.Strings.t("افتح إعدادات الإشعارات"), color = AlColors.gold, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            }
        }
        if (state.exactAlarmsOff) {
            if (state.notificationsOff) Spacer(Modifier.height(8.dp))
            Text(com.almuslim.app.data.Strings.t("المنبّهات الدقيقة مرفوضة — المواقيت ممكن تتأخر"), color = AlColors.gold, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.goldWash)
                    .border(1.dp, AlColors.gold, RoundedCornerShape(10.dp))
                    .clickable {
                        runCatching {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                ctx.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        .setData(android.net.Uri.parse("package:" + ctx.packageName))
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(com.almuslim.app.data.Strings.t("اسمح بالمنبّهات الدقيقة"), color = AlColors.gold, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = AlColors.ink, modifier = Modifier.weight(1f))
        Text(value, color = AlColors.gold, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(6.dp))
        Text("▾", color = AlColors.ink3)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = AlColors.ink, modifier = Modifier.weight(1f))
        GlossySwitch(checked = checked, onCheckedChange = { onChange() })
    }
}

@Composable
private fun MethodDialogHost(
    show: androidx.compose.runtime.MutableState<Boolean>,
    current: String,
    onSelect: (String) -> Unit
) {
    if (!show.value) return
    AlertDialog(
        onDismissRequest = { show.value = false },
        title = { Text(com.almuslim.app.data.Strings.t("طريقة الحساب"), fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(CalcMethods.all, key = { it.id }) { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(m.id)
                                show.value = false
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = m.name,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (m.id == current) FontWeight.Bold else FontWeight.Normal,
                            color = if (m.id == current) AlColors.gold else AlColors.ink
                        )
                        if (m.id == current) {
                            Icon(AlIcons.mark, contentDescription = null, tint = AlColors.gold, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { show.value = false }) { Text(com.almuslim.app.data.Strings.t("إغلاق")) } },
        containerColor = AlColors.card
    )
}

@Composable
internal fun GovernorateDialogHost(
    show: androidx.compose.runtime.MutableState<Boolean>,
    current: String,
    onSelect: (com.almuslim.app.data.Governorate) -> Unit,
    onDetectLocation: () -> Unit = {},
    onSelectPlace: ((String, String) -> Unit)? = null,
    currentIso: String = "EG",
    initialIso: String = ""
) {
    if (!show.value) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val countries = androidx.compose.runtime.remember { com.almuslim.app.data.Places.all(ctx) }
    var iso by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(initialIso) }
    var query by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val country = countries.firstOrNull { it.iso2 == iso }
    // مفاتيح الترتيب العربى بتتحسب مرة واحدة لكل دولة، والفلترة بس مع كل حرف
    val collated = androidx.compose.runtime.remember(country) {
        country?.cities?.map { ArCollation.key(it.display) to it } ?: emptyList()
    }
    val sortedCities = androidx.compose.runtime.remember(query, collated) {
        val base = if (query.isBlank()) collated
        else collated.filter { it.second.display.contains(query, true) || it.second.nameEn.contains(query, true) }
        base.sortedBy { it.first }.map { it.second }
    }
    AlertDialog(
        onDismissRequest = { show.value = false },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (country != null) {
                    Text("‹", fontSize = androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = FontWeight.Bold, color = AlColors.gold,
                        modifier = Modifier.clickable { iso = "" ; query = "" }.padding(end = 10.dp))
                }
                Text(
                    if (country != null) country.display else "الدولة والمدينة",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                item(key = "detect") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AlColors.card2)
                            .border(1.dp, AlColors.gold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable {
                                show.value = false
                                onDetectLocation()
                            }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_pin),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            com.almuslim.app.data.Strings.t("حدد مدينتي من الموقع"),
                            fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp),
                            color = AlColors.gold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                item(key = "search") {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AlColors.bg)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "⌕",
                            color = AlColors.ink3,
                            fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    if (country == null) "ابحث عن دولة" else "ابحث عن مدينة",
                                    color = AlColors.ink3,
                                    fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp)
                                )
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = AlColors.ink,
                                    fontSize = androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (country == null) {
                    val base = (if (query.isBlank()) countries
                    else countries.filter { it.display.contains(query, true) || it.nameEn.contains(query, true) })
                        .sortedWith(compareBy { ArCollation.key(it.display) })
                    // الدولة المختارة حالياً بتظهر الأول عشان الشاشة تفتح عليها
                    val current = base.firstOrNull { it.iso2 == currentIso }
                    val list = if (current == null) base else listOf(current) + base.filter { it.iso2 != currentIso }
                    items(list, key = { it.iso2 }) { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { iso = c.iso2; query = "" }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = c.display,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (c.iso2 == currentIso) FontWeight.Bold else FontWeight.Normal,
                                color = if (c.iso2 == currentIso) AlColors.gold else AlColors.ink
                            )
                            if (c.iso2 == currentIso) {
                                Text(com.almuslim.app.data.Strings.t("الحالية"), fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp), color = AlColors.gold)
                            } else {
                                Text(c.iso2, fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp), color = AlColors.ink3)
                            }
                        }
                    }
                } else {
                    // توقيت الدولة الأساسى: لو كل المدن على نفس التوقيت منعرضش اللافتة خالص
                    val countryTz = country.cities.groupingBy { it.tz }.eachCount().maxByOrNull { it.value }?.key ?: ""
                    val deviceTz = java.time.ZoneId.systemDefault().id
                    val sorted = sortedCities
                    // المدينة الحالية بتظهر الأول عشان الشاشة تفتح عليها
                    val currentCity = sorted.firstOrNull { it.display == current }
                    val list = if (currentCity == null) sorted else listOf(currentCity) + sorted.filter { it.display != current }
                    items(list, key = { it.nameEn + it.tz }) { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    onSelect(com.almuslim.app.data.Governorate(c.display, c.lat, c.lng))
                                    onSelectPlace?.invoke(country.iso2, c.nameAr.ifBlank { c.nameEn })
                                    show.value = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = c.display,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (c.display == current) FontWeight.Bold else FontWeight.Normal,
                                color = if (c.display == current) AlColors.gold else AlColors.ink
                            )
                            if (c.display == current) {
                                Text(com.almuslim.app.data.Strings.t("الحالية"), fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp), color = AlColors.gold)
                            } else {
                                val tzLabel = if (c.tz == countryTz || c.tz == deviceTz) "" else com.almuslim.app.data.Places.tzLabelAr(c.tz)
                                if (tzLabel.isNotBlank()) {
                                    Text(tzLabel, fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp), color = AlColors.ink3)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { show.value = false }) { Text(com.almuslim.app.data.Strings.t("إغلاق")) } },
        containerColor = AlColors.card
    )
}

@Composable
private fun HeaderBar() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(com.almuslim.app.data.Strings.t("المُسْلِم"), fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = FontWeight.Bold, color = AlColors.ink)
            Text(com.almuslim.app.data.Strings.t("أوقات الصلاة"), style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = AlColors.ink3)
        }
        // الترس والهلال اتشالوا من هنا بقرار المستخدم — الإعدادات وتبديل الوضع الليلي من الرئيسية/الإعدادات بس
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(AlColors.card)
            .border(1.dp, AlColors.line, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = AlColors.ink, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun LocateChip(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AlColors.card)
            .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_pin),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            com.almuslim.app.data.Strings.t("حدد مدينتي"),
            color = AlColors.gold,
            fontWeight = FontWeight.SemiBold,
            fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp)
        )
    }
}

@Composable
private fun GovernorateChip(name: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AlColors.card)
            .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_pin),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(name, color = AlColors.ink, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(6.dp))
        Text("▾", color = AlColors.ink3)
    }
}

@Composable
private fun PrayerCard(
    label: String,
    name: String,
    time: String,
    note: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (highlighted) AlColors.card else AlColors.card2)
            .border(1.dp, if (highlighted) AlColors.line2 else AlColors.line, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(AlColors.raised)
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = AlColors.ink2)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, fontWeight = FontWeight.Bold, color = AlColors.ink, fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp))
            Spacer(Modifier.weight(1f))
            Text(time, fontWeight = FontWeight.Bold, color = if (highlighted) AlColors.gold else AlColors.ink, fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp), style = TextStyle(textDirection = TextDirection.Ltr))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(AlIcons.clock, contentDescription = null, tint = AlColors.ink3, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(note, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = AlColors.ink3, textAlign = TextAlign.Start)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
        color = AlColors.gold,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start
    )
}

@Composable
private fun PrayerToggleRow(entry: PrayerEntry, checked: Boolean, onCheckedChange: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlossySwitch(checked = checked, onCheckedChange = { onCheckedChange() })
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(entry.label, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
            Text(formatTime(entry.at), style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.merge(TextStyle(textDirection = TextDirection.Ltr)), color = AlColors.ink2)
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AlColors.goldWash),
            contentAlignment = Alignment.Center
        ) {
            val art = PRAYER_ART[entry.key]
            if (art != null) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(art),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
            } else {
                Icon(
                    (PRAYER_ICONS[entry.key] ?: { AlIcons.clock })(),
                    contentDescription = null,
                    tint = AlColors.gold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AdhanRow(playing: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AlColors.goldWash)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (playing) AlIcons.pause else AlIcons.play, contentDescription = com.almuslim.app.data.Strings.t("اسمع الأذان"), tint = AlColors.gold, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(if (playing) com.almuslim.app.data.Strings.t("إيقاف الأذان") else com.almuslim.app.data.Strings.t("اسمع الأذان"), fontWeight = FontWeight.SemiBold, color = AlColors.ink)
            Text(com.almuslim.app.data.Strings.t("الشيخ ناصر القطامي · دقيقتين و١٢ ثانية"), style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = AlColors.ink2)
        }
    }
}

private fun arNum(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

@Composable
private fun RemindRow(checked: Boolean, minutes: Int, onCheckedChange: () -> Unit) {
    val mins = arNum(minutes)
    val title = if (minutes == 10) "تنبيه قبل الأذان بعشر دقايق" else "تنبيه قبل الأذان بـ $mins دقيقة"
    val sub = if (minutes == 10) "يقولك اقتربت صلاة … قبل الأذان بعشر دقايق" else "يقولك اقتربت صلاة … قبل الأذان بـ $mins دقيقة"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlossySwitch(checked = checked, onCheckedChange = { onCheckedChange() })
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(com.almuslim.app.data.Strings.t(title), fontWeight = FontWeight.SemiBold, color = AlColors.ink)
            Text(com.almuslim.app.data.Strings.t(sub), style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = AlColors.ink2)
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val blocked = !androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()
            if (blocked) {
                Text(
                    com.almuslim.app.data.Strings.t("الإشعارات مقفولة للتطبيق — افتح الإعدادات وفعّلها"),
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = AlColors.red,
                    modifier = Modifier.clickable {
                        runCatching {
                            ctx.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AlColors.goldWash),
            contentAlignment = Alignment.Center
        ) {
            Icon(AlIcons.clock, contentDescription = null, tint = AlColors.gold, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * اختيار صوت الأذان: أذان كامل / تكبير فقط / صامت، واختيار الصوت نفسه مع معاينة.
 * اتنقل هنا من الإعدادات بطلب المستخدم إنه يبقى جوه صفحة الصلاة.
 */
@Composable
private fun AdhanSoundBlock(adhanContext: android.content.Context) {
    val settings = remember(adhanContext) { com.almuslim.app.data.Settings(adhanContext) }
    var adhanSound by remember { mutableStateOf(settings.adhanSound) }
    var adhanVoice by remember { mutableStateOf(settings.adhanVoice) }
    var customName by remember { mutableStateOf(settings.adhanCustomUri.substringAfterLast('/')) }

    val audioPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                adhanContext.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            settings.adhanCustomUri = uri.toString()
            settings.adhanVoice = "custom"
            adhanVoice = "custom"
            customName = runCatching {
                adhanContext.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (i >= 0 && c.moveToFirst()) c.getString(i) else null
                }
            }.getOrNull() ?: uri.lastPathSegment.orEmpty()
        }
    }
    SectionLabel(com.almuslim.app.data.Strings.t("نوع الأذان"))
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
            "full" to com.almuslim.app.data.Strings.t("أذان كامل"),
            "short" to com.almuslim.app.data.Strings.t("تكبير فقط"),
            "silent" to com.almuslim.app.data.Strings.t("صامت")
        ).forEach { (key, label) ->
            val on = adhanSound == key
            Box(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (on) AlColors.gold else AlColors.card)
                    .border(if (on) 2.dp else 1.dp, if (on) AlColors.gold2 else AlColors.line, RoundedCornerShape(14.dp))
                    .clickable {
                        adhanSound = key
                        settings.adhanSound = key
                        com.almuslim.app.notify.AdhanScheduler.rescheduleAsync(adhanContext, settings)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (on) AlColors.goldInk else AlColors.ink2)
            }
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel(com.almuslim.app.data.Strings.t("أصوات الأذان"))
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(20.dp)).padding(8.dp)
    ) {
        com.almuslim.app.notify.adhanVoices.forEach { voice ->
            val on = adhanVoice == voice.id
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(if (on) AlColors.goldWash else AlColors.card)
                    .border(1.dp, if (on) AlColors.line2 else AlColors.line, RoundedCornerShape(14.dp))
                    .clickable { adhanVoice = voice.id; settings.adhanVoice = voice.id }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(voice.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                    Text(
                        if (voice.id == "custom" && settings.adhanCustomUri.isNotBlank()) customName else voice.credit,
                        fontSize = 11.sp, color = AlColors.ink3, maxLines = 1
                    )
                }
                if (on) Text("✓", fontSize = 14.sp, color = AlColors.gold)
                Spacer(Modifier.width(10.dp))
                // بنقرا الحالة من المشغّل نفسه (Compose state) عشان الأيقونة تتغيّر فورًا
                val thisPlaying = com.almuslim.app.notify.AdhanPlayer.playing &&
                    com.almuslim.app.notify.AdhanPlayer.playingVoice == voice.id
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.goldWash)
                        .clickable {
                            if (voice.id == "custom") {
                                audioPicker.launch(arrayOf("audio/*"))
                            } else if (thisPlaying) {
                                com.almuslim.app.notify.AdhanPlayer.stop(adhanContext)
                            } else {
                                com.almuslim.app.notify.AdhanPlayer.start(
                                    adhanContext, com.almuslim.app.data.Strings.t("معاينة"), true,
                                    preview = true, voice = voice.id
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (thisPlaying) AlIcons.pause else AlIcons.play,
                        contentDescription = "معاينة " + voice.name,
                        tint = AlColors.gold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * سطر تشخيصى + زرار تجربة. بيعرض أقرب منبّه مسجّل فعليًا فى نظام أندرويد
 * (مش المحسوب على الشاشة)، والزرار بيطلق نفس مسار التنبيه الحقيقى بعد ٥ ثوانى
 * عشان لو فيه حاجة مكسورة تبان فورًا.
 */
@Composable
private fun AdhanTestBlock(adhanContext: android.content.Context, now: ZonedDateTime) {
    val registered = remember(now) { com.almuslim.app.notify.AdhanScheduler.nextAlarm(adhanContext) }
    val fmt = remember { java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale("ar")) }
    val line = if (registered == null) {
        com.almuslim.app.data.Strings.t("مفيش منبّه مسجّل فى النظام — افتح التطبيق تانى أو دوس تجربة.")
    } else {
        val at = java.time.Instant.ofEpochMilli(registered.second).atZone(com.almuslim.app.prayer.PrayerCalc.ZONE)
        val kind = if (registered.third) com.almuslim.app.data.Strings.t("تنبيه قبل الأذان") else com.almuslim.app.data.Strings.t("أذان")
        com.almuslim.app.data.Strings.t("المنبّه المسجّل: ") + registered.first + " · " + fmt.format(at) + " · " + kind
    }
    SectionLabel(com.almuslim.app.data.Strings.t("حالة التنبيه"))
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(20.dp)).padding(12.dp)
    ) {
        Text(line, fontSize = 12.sp, color = AlColors.ink2)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp))
                .background(AlColors.gold).border(2.dp, AlColors.gold2, RoundedCornerShape(14.dp))
                .clickable {
                    runCatching {
                        val am = adhanContext.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
                        val i = android.content.Intent(adhanContext, com.almuslim.app.notify.AdhanReceiver::class.java).apply {
                            putExtra(com.almuslim.app.notify.AdhanScheduler.EXTRA_KEY, "test")
                            putExtra(com.almuslim.app.notify.AdhanScheduler.EXTRA_LABEL, com.almuslim.app.data.Strings.t("تجربة"))
                            putExtra(com.almuslim.app.notify.AdhanScheduler.EXTRA_REMINDER, true)
                        }
                        val pi = android.app.PendingIntent.getBroadcast(
                            adhanContext, 9090, i,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                        )
                        val at = System.currentTimeMillis() + 5000
                        if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                            am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
                        } else {
                            am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
                        }
                        android.widget.Toast.makeText(
                            adhanContext,
                            com.almuslim.app.data.Strings.t("التنبيه هيوصل بعد ٥ ثوانى"),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                com.almuslim.app.data.Strings.t("جرّب التنبيه دلوقتي"),
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk
            )
        }
    }
}
