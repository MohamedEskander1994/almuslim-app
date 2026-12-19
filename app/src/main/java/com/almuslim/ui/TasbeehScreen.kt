package com.almuslim.app.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag

data class TasbeehPreset(val id: String, val text: String, val label: String, val target: Int)

/** المسبحة بتبدأ فاضية: مفيش أذكار جاهزة، المستخدم هو اللى بيضيفها. */
val TASBEEH_PRESETS: List<TasbeehPreset> = emptyList()
private val NO_PRESET = TasbeehPreset("", "", "", 0)

/** ذكر مخصص: النص والعنوان والعدد بيحفظهم المستخدم. */
private fun loadCustoms(prefs: android.content.SharedPreferences): List<TasbeehPreset> {
    val raw = prefs.getString("customs", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            TasbeehPreset(o.getString("id"), o.getString("text"), o.getString("label"), o.getInt("target"))
        }
    }.getOrDefault(emptyList())
}

private fun saveCustoms(prefs: android.content.SharedPreferences, list: List<TasbeehPreset>) {
    val arr = JSONArray()
    list.forEach { p ->
        arr.put(JSONObject().put("id", p.id).put("text", p.text).put("label", p.label).put("target", p.target))
    }
    prefs.edit().putString("customs", arr.toString()).apply()
}

private fun ar(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TasbeehScreen(onBack: () -> Unit, initialMore: Boolean = false, initialManage: Boolean = false, initialBlackout: Boolean = false) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tasbeeh", Context.MODE_PRIVATE) }
    var customs by remember { mutableStateOf(loadCustoms(prefs)) }
    // القائمة الأساسية بتيجي من لوحة التحكم (أذكار وأعداد)، والمستخدم بيضيف عليها
    val published = remember { com.almuslim.app.data.Defaults.tasbih(context).map { TasbeehPreset(it.id, it.text, it.label, it.target) } }
    val allPresets = remember(customs, published) { published + customs }
    var chosenId by remember { mutableStateOf(prefs.getString("chosen", "") ?: "") }
    val chosen = allPresets.firstOrNull { it.id == chosenId } ?: allPresets.firstOrNull() ?: NO_PRESET
    var adding by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TasbeehPreset?>(null) }
    var editing by remember { mutableStateOf<TasbeehPreset?>(null) }
    var target by remember(chosen.id) { mutableStateOf(prefs.getInt("target_" + chosen.id, chosen.target).coerceAtLeast(1)) }
    var count by remember(chosen.id) { mutableStateOf(prefs.getInt("count_" + chosen.id, 0)) }
    val complete = target > 0 && count >= target
    fun finished(item: TasbeehPreset): Boolean = if (item.id == chosen.id) complete else
        prefs.getInt("count_" + item.id, 0) >= prefs.getInt("target_" + item.id, item.target).coerceAtLeast(1)
    fun nextUnfinished(): TasbeehPreset? {
        val current = allPresets.indexOfFirst { it.id == chosen.id }
        val ordered = allPresets.drop(current + 1) + allPresets.take((current + 1).coerceAtLeast(0))
        return ordered.firstOrNull { it.id != chosen.id && !finished(it) }
    }
    val listComplete = allPresets.isNotEmpty() && allPresets.all(::finished)
    var statsRevision by remember { mutableStateOf(0) }
    // تابات المسبحة: التسبيح / المزيد
    // 0 = التسبيح، 1 = إضافة، 2 = المزيد
    var tab by remember { mutableStateOf(if (initialManage) 1 else if (initialMore) 2 else 0) }
    // وضع التعتيم: الشاشة تبقى سودا والعد شغال باللمس، والضغط المطوّل يرجّعها
    var blackout by remember { mutableStateOf(initialBlackout) }
    // في التعتيم الشاشة كلها تبقى سودا: نخفي أشرطة النظام والستارة تاخد الويندو كله
    val rootView = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.LaunchedEffect(blackout) {
        val window = (rootView.context as? android.app.Activity)?.window
        if (window != null) {
            val controller = androidx.core.view.WindowCompat.getInsetsController(window, rootView)
            if (blackout) {
                controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                window.statusBarColor = android.graphics.Color.BLACK
                window.navigationBarColor = android.graphics.Color.BLACK
            } else {
                controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    // زرارين منفصلين: الهزاز والتكة، كل واحد بيتفتح ويتقفل لوحده والاختيار محفوظ
    var haptic by remember { mutableStateOf(prefs.getBoolean("haptic", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    val vibrator = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= 31)
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        }.getOrNull()
    }
    val tick = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 40) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { runCatching { tick?.release() } } }
    fun tap() {
        if (count < target && allPresets.isNotEmpty() && (chosenId.isBlank() || chosenId == chosen.id)) {
            val nextCount = count + 1
            count = nextCount
            val dayKey = "day_" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            val editor = prefs.edit().putInt("count_" + chosen.id, nextCount)
                .putInt(dayKey, prefs.getInt(dayKey, 0) + 1)
            val next = if (nextCount == target) nextUnfinished() else null
            if (next != null) editor.putString("chosen", next.id)
            editor.apply()
            if (next != null) chosenId = next.id
            if (sound) runCatching { com.almuslim.app.data.ClickSound.play(context) }
            if (haptic && nextCount == target && com.almuslim.app.data.Settings(context).adhkarVibrate) {
                runCatching { com.almuslim.app.data.Haptics.strong(context) }
            }
        }
    }
    // Handle a completed selection left by an older app version, or picked from the list.
    LaunchedEffect(tab, chosen.id, complete, listComplete, allPresets) {
        if (tab == 0 && complete && !listComplete) {
            nextUnfinished()?.let {
                prefs.edit().putString("chosen", it.id).apply()
                chosenId = it.id
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            if (blackout) {
                // شاشة سودا: أي لمسة بتعدّ، والضغط المطوّل بيرجّع الشاشة.
                // حوار على قد الويندو كله (decorFitsSystemWindows=false) عشان السواد
                // يغطى شريط الحالة كمان، ما يفضلش شريط كريمى فوق.
                androidx.compose.ui.window.Dialog(
                    // زرار الرجوع بيخرج من التعتيم بدل ما يعلّق المستخدم جواه
                    onDismissRequest = { blackout = false },
                    properties = androidx.compose.ui.window.DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false
                    )
                ) {
                    Box(
                        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { tap() },
                                    onLongPress = { blackout = false }
                                )
                            }
                    )
                }
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = 92.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ScreenHead(title = com.almuslim.app.data.Strings.t("المسبحة"), iconRes = com.almuslim.app.R.drawable.ic_obj_tasbeeh, onBack = null)
                if (tab == 0 && allPresets.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.clip(RoundedCornerShape(999.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(999.dp))
                            .clickable { blackout = true }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◐", fontSize = 14.sp, color = AlColors.gold)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            com.almuslim.app.data.Strings.t("تعتيم الشاشة"),
                            fontSize = 12.5.sp, color = AlColors.ink2, fontWeight = FontWeight.SemiBold
                        )
                    }
                }


                if (tab == 0) {
                    Box(
                        Modifier.fillMaxWidth().weight(1f).testTag("tasbeeh-count-area").clickable { tap() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (allPresets.isEmpty()) com.almuslim.app.data.Strings.t("لسه مضفتش أذكار — دوس «إضافة»") else chosen.text,
                                fontSize = if (allPresets.isEmpty()) 18.sp else 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (allPresets.isEmpty()) AlColors.ink2 else AlColors.ink,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(22.dp))
                            Box(
                                Modifier
                                    .size(260.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(AlColors.card2, AlColors.card),
                                            center = androidx.compose.ui.geometry.Offset.Unspecified,
                                            radius = 600f
                                        )
                                    )
                                    .border(
                                        2.dp,
                                        Brush.sweepGradient(
                                            listOf(
                                                AlColors.gold2, AlColors.gold, AlColors.gold2,
                                                AlColors.gold.copy(alpha = 0.65f), AlColors.gold2
                                            )
                                        ),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (count == 0) {
                                        Box(
                                            Modifier.padding(vertical = 8.dp).size(width = 40.dp, height = 58.dp)
                                                .border(7.dp, AlColors.gold, RoundedCornerShape(50))
                                        )
                                    } else {
                                        Text(
                                            count.toString(), fontSize = 64.sp, fontWeight = FontWeight.Bold,
                                            color = AlColors.ink
                                        )
                                    }
                                    Text("من " + target, fontSize = 12.5.sp, color = AlColors.ink2)
                                    Spacer(Modifier.height(2.dp))
                                    if (!complete && allPresets.isNotEmpty()) {
                                        Text(com.almuslim.app.data.Strings.t("اضغط للعدّ"), fontSize = 11.5.sp, color = AlColors.ink3)
                                    }
                                }
                            }
                        }
                        Column(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)).background(AlColors.raised)
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(if (target <= 0) 0f else (count.toFloat() / target).coerceIn(0f, 1f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(AlColors.gold2, AlColors.gold, AlColors.gold2)
                                            )
                                        )
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            if (listComplete) {
                                Text("اكتمل", style = MaterialTheme.typography.labelLarge, color = AlColors.ink, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp))
                                        .background(AlColors.gold)
                                        .border(2.dp, AlColors.gold2, RoundedCornerShape(14.dp))
                                        .clickable {
                                            val first = allPresets.firstOrNull()
                                            if (first != null) {
                                                val editor = prefs.edit().putString("chosen", first.id)
                                                allPresets.forEach { editor.putInt("count_" + it.id, 0) }
                                                editor.apply()
                                                chosenId = first.id
                                                count = 0
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "بداية جديدة",
                                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk
                                    )
                                }
                            } else {
                                Text(
                                    "التقدم: " + count + " من " + target,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AlColors.ink2
                                )
                            }
                        }
                    }
                } else if (tab == 1) {
                    // إضافة: صفحة كاملة تبدأ من فوق
                    Column(
                        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            com.almuslim.app.data.Strings.t("أذكاري"),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AlColors.ink,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        )
                        AdhkarManageContent(
                            customs = customs,
                            onSelect = { item ->
                                prefs.edit().putString("chosen", item.id).apply()
                                chosenId = item.id
                                tab = 0
                            },
                            onEdit = { editing = it },
                            onDelete = { pendingDelete = it },
                            onAdd = { adding = true }
                        )
                    }
                } else {
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(6.dp))
                    listOf(
                        Triple(com.almuslim.app.data.Strings.t("الاهتزاز"), haptic, { v: Boolean -> haptic = v; prefs.edit().putBoolean("haptic", v).apply() }),
                        Triple(com.almuslim.app.data.Strings.t("الصوت"), sound, { v: Boolean -> sound = v; prefs.edit().putBoolean("sound", v).apply() })
                    ).forEach { (label, on, set) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(16.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink, modifier = Modifier.weight(1f))
                            GlossySwitch(checked = on, onCheckedChange = { set(it) })
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    // إشعار التسبيح: مفتاح تشغيل + ضبط الوقت
                    val appSettings = remember { com.almuslim.app.data.Settings(context) }
                    val tasbeehKind = remember { com.almuslim.app.notify.AdhkarReminder.kinds.first { it.key == "tasbeeh" } }
                    var notifOn by remember { mutableStateOf(appSettings.adhkarOn("tasbeeh")) }
                    var notifTime by remember { mutableStateOf(appSettings.adhkarTime("tasbeeh", 20, 0)) }
                    var timeDialog by remember { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            com.almuslim.app.data.Strings.t("إشعار التسبيح"),
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            arDigits(String.format(java.util.Locale.US, "%02d:%02d", notifTime.first, notifTime.second)),
                            fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            color = if (AlColors.dark) AlColors.gold2 else AlColors.gold,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp))
                                .clickable { timeDialog = true }.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        GlossySwitch(checked = notifOn, onCheckedChange = { v ->
                            notifOn = v
                            appSettings.setAdhkarOn("tasbeeh", v)
                            com.almuslim.app.notify.AdhkarReminder.schedule(context, appSettings, tasbeehKind)
                        })
                    }
                    if (timeDialog) {
                        TasbeehTimeDialog(
                            hour = notifTime.first, minute = notifTime.second,
                            onClose = { timeDialog = false },
                            onSave = { h, m ->
                                notifTime = h to m
                                appSettings.setAdhkarTime("tasbeeh", h, m)
                                com.almuslim.app.notify.AdhkarReminder.schedule(context, appSettings, tasbeehKind)
                                timeDialog = false
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    var confirmClear by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            com.almuslim.app.data.Strings.t("إحصائيات الأذكار"),
                            fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        // زرار مسح الإحصائيات جنب العنوان، وبيتأكد قبل المسح
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.card)
                                .border(1.dp, AlColors.red.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable { confirmClear = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "مسح الإحصائيات",
                                fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.red
                            )
                        }
                    }
                    if (confirmClear) {
                        AlertDialog(
                            onDismissRequest = { confirmClear = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    val ed = prefs.edit()
                                    prefs.all.keys.filter { it.startsWith("day_") }.forEach { ed.remove(it) }
                                    ed.apply()
                                    statsRevision++
                                    confirmClear = false
                                }) { Text("امسح", color = AlColors.red, fontWeight = FontWeight.Bold) }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmClear = false }) {
                                    Text(com.almuslim.app.data.Strings.t("إلغاء"), color = AlColors.gold)
                                }
                            },
                            title = { Text("مسح الإحصائيات؟", color = AlColors.ink) },
                            text = { Text("هترجع كل الإحصائيات صفر ومش هينفع ترجع.", color = AlColors.ink2, fontSize = 13.sp) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val days = remember(tab, count, statsRevision) {
                        prefs.all.filterKeys { it.startsWith("day_") }
                            .map { (k, v) -> k.removePrefix("day_") to ((v as? Int) ?: 0) }
                            .sortedByDescending { it.first }.take(14)
                    }
                    if (days.isEmpty()) {
                        Text(com.almuslim.app.data.Strings.t("لسه مفيش أذكار مسجلة"), fontSize = 13.sp, color = AlColors.ink3)
                    } else {
                        days.forEach { (d, n) ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(AlColors.card2).border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(d, fontSize = 13.5.sp, color = AlColors.ink2, modifier = Modifier.weight(1f))
                                Text(
                                    com.almuslim.app.data.Strings.t("عدد الأذكار: ") + n,
                                    fontSize = 13.5.sp, fontWeight = FontWeight.Bold,
                                    color = if (AlColors.dark) AlColors.gold2 else AlColors.gold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    }
                }
            }

            // شريط تحت بنفس شكل شريط الرئيسية: أيقونة + اسم
            androidx.compose.material3.Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                color = AlColors.card, shadowElevation = 12.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().background(AlColors.card).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple(com.almuslim.app.R.drawable.ic_bar_home, com.almuslim.app.data.Strings.t("الرئيسية"), false),
                        Triple(com.almuslim.app.R.drawable.ic_obj_tasbeeh, com.almuslim.app.data.Strings.t("التسبيح"), tab == 0),
                        Triple(0, com.almuslim.app.data.Strings.t("إضافة"), tab == 1),
                        Triple(0, com.almuslim.app.data.Strings.t("المزيد"), tab == 2)
                    ).forEachIndexed { i, item ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                when (i) {
                                    0 -> onBack()
                                    1 -> tab = 0
                                    2 -> tab = 1
                                    else -> tab = 2
                                }
                            }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            if (item.first != 0) {
                                androidx.compose.foundation.Image(
                                    painter = painterResource(item.first),
                                    contentDescription = item.second,
                                    modifier = Modifier.size(28.dp).alpha(if (item.third) 1f else 0.5f)
                                )
                            } else {
                                Text(
                                    if (i == 2) "+" else "⋯", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                                    color = if (item.third) AlColors.gold else AlColors.ink3
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                item.second, style = MaterialTheme.typography.labelMedium, fontSize = 12.sp,
                                color = if (item.third) AlColors.gold else AlColors.ink3
                            )
                        }
                    }
                }
            }

            if (adding) {
                AddDhikrDialog(
                    onClose = { adding = false },
                    onAdd = { text, label, countTarget ->
                        val id = "custom_" + System.currentTimeMillis()
                        val item = TasbeehPreset(id, text, label, countTarget)
                        val next = customs + item
                        customs = next
                        saveCustoms(prefs, next)
                        val editor = prefs.edit().putInt("target_" + id, countTarget).putInt("count_" + id, 0)
                        if (allPresets.isEmpty()) {
                            chosenId = id
                            editor.putString("chosen", id)
                        }
                        editor.apply()
                        adding = false
                    }
                )
            }
            editing?.let { item ->
                AddDhikrDialog(
                    onClose = { editing = null },
                    initialText = item.text,
                    initialCount = item.target,
                    onAdd = { text, label, countTarget ->
                        val next = customs.map { if (it.id == item.id) it.copy(text = text, label = label, target = countTarget) else it }
                        customs = next
                        saveCustoms(prefs, next)
                        prefs.edit().putInt("target_" + item.id, countTarget).apply()
                        if (chosenId == item.id) target = countTarget
                        editing = null
                    }
                )
            }

            pendingDelete?.let { victim ->
                AlertDialog(
                    onDismissRequest = { pendingDelete = null },
                    containerColor = AlColors.card,
                    confirmButton = {
                        TextButton(onClick = {
                            val next = customs.filterNot { it.id == victim.id }
                            customs = next
                            saveCustoms(prefs, next)
                            prefs.edit().remove("target_" + victim.id).remove("count_" + victim.id).apply()
                            if (chosenId == victim.id) {
                                val nextFirst = next.firstOrNull()
                                chosenId = nextFirst?.id ?: ""
                                prefs.edit().putString("chosen", chosenId).apply()
                                target = nextFirst?.target ?: 0
                                count = if (nextFirst == null) 0 else prefs.getInt("count_" + nextFirst.id, 0)
                            }
                            pendingDelete = null
                        }) { Text(com.almuslim.app.data.Strings.t("حذف"), color = AlColors.red) }
                    },
                    dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(com.almuslim.app.data.Strings.t("إلغاء"), color = AlColors.gold) } },
                    title = { Text("حذف «" + victim.label + "»؟", color = AlColors.ink, fontSize = 16.sp) }
                )
            }
        }
    }
}

/** نافذة إضافة ذكر مخصص: النص والعدد. */
@Composable
internal fun AddDhikrDialog(onClose: () -> Unit, onAdd: (String, String, Int) -> Unit, initialText: String = "", initialCount: Int = 33) {
    var text by remember { mutableStateOf(initialText) }
    var countText by remember { mutableStateOf(initialCount.toString()) }
    val ok = text.isNotBlank() && (countText.toIntOrNull() ?: 0) > 0
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {
            TextButton(
                onClick = {
                    if (ok) {
                        val n = countText.toInt()
                        val label = if (text.length > 18) text.take(18) + "…" else text
                        onAdd(text.trim(), label, n)
                    }
                },
                enabled = ok
            ) { Text(com.almuslim.app.data.Strings.t("أضف"), color = if (ok) AlColors.gold else AlColors.ink3) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إلغاء"), color = AlColors.ink3) } },
        title = { Text(com.almuslim.app.data.Strings.t("ذكر جديد"), color = AlColors.ink, fontSize = 16.sp) },
        text = {
            Column {
                Text(com.almuslim.app.data.Strings.t("الذكر"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card2)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (text.isEmpty()) Text(com.almuslim.app.data.Strings.t("اكتب الذكر هنا"), color = AlColors.ink3, fontSize = 14.sp)
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        textStyle = TextStyle(color = AlColors.ink, fontSize = 15.sp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(com.almuslim.app.data.Strings.t("العدد"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card2)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    BasicTextField(
                        value = countText,
                        onValueChange = { v -> countText = v.filter { it in '0'..'9' }.take(5) },
                        textStyle = TextStyle(color = AlColors.ink, fontSize = 15.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }
    )
}


/** أرقام عربية-هندية */
private fun arDigits(x: String): String =
    x.map { if (it in '0'..'9') ('\u0660' + (it - '0')) else it }.joinToString("")

@Composable
internal fun TasbeehTimeDialog(hour: Int, minute: Int, onClose: () -> Unit, onSave: (Int, Int) -> Unit) {
    fun two(v: Int) = String.format(java.util.Locale.US, "%02d", v)
    var hv by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(two(hour), androidx.compose.ui.text.TextRange(0, 2))) }
    var mv by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(two(minute), androidx.compose.ui.text.TextRange(0, 2))) }
    val hNum = hv.text.toIntOrNull()
    val mNum = mv.text.toIntOrNull()
    val ok = hNum != null && hNum in 0..23 && mNum != null && mNum in 0..59
    val ctx = androidx.compose.ui.platform.LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        title = { Text(com.almuslim.app.data.Strings.t("وقت إشعار التسبيح"), color = AlColors.ink, fontSize = 16.sp) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // الساعة
                    BasicTextField(
                        value = hv,
                        onValueChange = { v ->
                            val d = v.text.filter { it in '0'..'9' }
                            val t = if (d.length > 2) d.takeLast(2) else d
                            hv = v.copy(text = t, selection = androidx.compose.ui.text.TextRange(t.length))
                        },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 22.sp, color = AlColors.ink, textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(64.dp).clip(RoundedCornerShape(12.dp))
                            .background(AlColors.card2).border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                            .padding(vertical = 8.dp)
                    )
                    Text(" : ", fontSize = 22.sp, color = AlColors.ink2)
                    // الدقايق
                    BasicTextField(
                        value = mv,
                        onValueChange = { v ->
                            val d = v.text.filter { it in '0'..'9' }
                            val t = if (d.length > 2) d.takeLast(2) else d
                            mv = v.copy(text = t, selection = androidx.compose.ui.text.TextRange(t.length))
                        },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 22.sp, color = AlColors.ink, textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(64.dp).clip(RoundedCornerShape(12.dp))
                            .background(AlColors.card2).border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                            .padding(vertical = 8.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                // بديل مضمون: ساعة النظام
                TextButton(onClick = {
                    runCatching {
                        android.app.TimePickerDialog(
                            ctx,
                            { _, hSel, mSel ->
                                hv = androidx.compose.ui.text.input.TextFieldValue(two(hSel), androidx.compose.ui.text.TextRange(0, 2))
                                mv = androidx.compose.ui.text.input.TextFieldValue(two(mSel), androidx.compose.ui.text.TextRange(0, 2))
                            },
                            hNum ?: hour, mNum ?: minute, true
                        ).show()
                    }
                }) { Text(com.almuslim.app.data.Strings.t("اختيار من الساعة"), color = AlColors.gold, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val hh = (hNum ?: hour).coerceIn(0, 23)
                    val mm = (mNum ?: minute).coerceIn(0, 59)
                    onSave(hh, mm)
                },
                enabled = ok
            ) {
                Text(com.almuslim.app.data.Strings.t("حفظ"), color = if (ok) AlColors.gold else AlColors.ink3)
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إلغاء"), color = AlColors.ink3) } }
    )
}


@Composable
private fun AdhkarManageContent(
    customs: List<TasbeehPreset>,
    onSelect: (TasbeehPreset) -> Unit,
    onEdit: (TasbeehPreset) -> Unit,
    onDelete: (TasbeehPreset) -> Unit,
    onAdd: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        if (customs.isEmpty()) {
            Text(com.almuslim.app.data.Strings.t("لسه مضفتش أذكار"), fontSize = 13.sp, color = AlColors.ink3)
        } else {
            customs.forEach { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.text, fontSize = 14.sp, color = AlColors.ink, modifier = Modifier.weight(1f).clickable { onSelect(item) }.padding(vertical = 8.dp))
                    Text(item.target.toString(), fontSize = 12.sp, color = AlColors.ink3)
                    Spacer(Modifier.width(10.dp))
                    Text("✎", fontSize = 15.sp, color = AlColors.gold,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onEdit(item) }
                            .padding(horizontal = 8.dp, vertical = 4.dp))
                    Text("✕", fontSize = 15.sp, color = AlColors.red,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onDelete(item) }
                            .padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp))
                .background(AlColors.card2)
                .border(1.dp, AlColors.gold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                .clickable { onAdd() }
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(com.almuslim.app.data.Strings.t("+ ذكر جديد"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.gold)
        }
    }
}
