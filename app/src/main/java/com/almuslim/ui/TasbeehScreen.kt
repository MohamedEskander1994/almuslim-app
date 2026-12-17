package com.almuslim.app.ui

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TasbeehPreset(val id: String, val text: String, val label: String, val target: Int)

val TASBEEH_PRESETS = listOf(
    TasbeehPreset("subhanallah", "سُبْحَانَ الله", "سبحان الله", 33),
    TasbeehPreset("alhamdulillah", "الْحَمْدُ لِلَّه", "الحمد لله", 33),
    TasbeehPreset("allahuakbar", "اللهُ أَكْبَر", "الله أكبر", 34),
    TasbeehPreset("free", com.almuslim.app.data.Strings.t("ذِكر حر"), com.almuslim.app.data.Strings.t("عداد حر"), 100)
)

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
fun TasbeehScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tasbeeh", Context.MODE_PRIVATE) }
    var customs by remember { mutableStateOf(loadCustoms(prefs)) }
    val allPresets = remember(customs) { TASBEEH_PRESETS + customs }
    var chosenId by remember { mutableStateOf(prefs.getString("chosen", TASBEEH_PRESETS[0].id) ?: TASBEEH_PRESETS[0].id) }
    val chosen = allPresets.firstOrNull { it.id == chosenId } ?: TASBEEH_PRESETS[0]
    var adding by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TasbeehPreset?>(null) }
    var target by remember(chosen.id) { mutableStateOf(prefs.getInt("target_" + chosen.id, chosen.target)) }
    var count by remember(chosen.id) { mutableStateOf(prefs.getInt("count_" + chosen.id, 0)) }
    val complete = count >= target
    var showMine by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        if (showMine) {
            MyAdhkarScreen(onClose = { showMine = false })
            return@CompositionLocalProvider
        }
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ScreenHead(title = com.almuslim.app.data.Strings.t("المسبحة"), iconRes = com.almuslim.app.R.drawable.ic_obj_tasbeeh, onBack = onBack)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line2, RoundedCornerShape(14.dp))
                        .clickable { showMine = true }.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(com.almuslim.app.data.Strings.t("أذكاري"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink, modifier = Modifier.weight(1f))
                        Text("‹", fontSize = 18.sp, color = AlColors.ink3)
                    }
                }


                Spacer(Modifier.height(18.dp))
                Text(
                    chosen.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = AlColors.ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                Box(
                    Modifier
                        .size(260.dp)
                        .drawBehind {
                            val r = size.minDimension / 2
                            // هالة ذهبية خارجية
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        AlColors.gold.copy(alpha = 0.20f),
                                        AlColors.gold.copy(alpha = 0.04f),
                                        androidx.compose.ui.graphics.Color.Transparent
                                    ),
                                    center = center,
                                    radius = r
                                ),
                                radius = r
                            )
                        }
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
                        )
                        .clickable {
                            if (!complete) {
                                count += 1
                                prefs.edit().putInt("count_" + chosen.id, count).apply()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (count == 0) {
                            // الصفر العربى (٠) نقطة صغيرة بطبيعته، فنرسمه بيضاوى واضح بدل ما يختفى
                            Box(
                                Modifier.padding(vertical = 8.dp).size(width = 40.dp, height = 58.dp)
                                    .border(7.dp, AlColors.gold, RoundedCornerShape(50))
                            )
                        } else {
                            Text(
                                count.toString(),
                                fontSize = 64.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (complete) AlColors.gold2 else AlColors.gold
                            )
                        }
                        Text("من " + target, fontSize = 12.5.sp, color = AlColors.ink2)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (complete) com.almuslim.app.data.Strings.t("اكتمل الورد") else com.almuslim.app.data.Strings.t("اضغط للعدّ"),
                            fontSize = 11.5.sp,
                            color = AlColors.ink3
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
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
                Text(
                    if (complete) com.almuslim.app.data.Strings.t("وصلت للعدد المحدد: ") + target + "، تقبّل الله." else "التقدم: " + count + " من " + target,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (complete) AlColors.gold2 else AlColors.ink2
                )

                Spacer(Modifier.height(18.dp))
                allPresets.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { preset ->
                            val selected = preset.id == chosen.id
                            val isCustom = customs.any { it.id == preset.id }
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) Brush.verticalGradient(listOf(AlColors.gold2, AlColors.gold))
                                        else Brush.verticalGradient(listOf(AlColors.card, AlColors.card))
                                    )
                                    .border(1.dp, if (selected) AlColors.gold2 else AlColors.line, RoundedCornerShape(999.dp))
                                    .combinedClickable(
                                        onClick = {
                                            chosenId = preset.id
                                            prefs.edit().putString("chosen", preset.id).apply()
                                            target = prefs.getInt("target_" + preset.id, preset.target)
                                            count = prefs.getInt("count_" + preset.id, 0)
                                        },
                                        onLongClick = { if (isCustom) pendingDelete = preset }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    preset.label,
                                    fontSize = 13.5.sp,
                                    color = if (selected) androidx.compose.ui.graphics.Color(0xFF241A06) else AlColors.ink,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    prefs.getInt("target_" + preset.id, preset.target).toString(),
                                    fontSize = 11.sp,
                                    color = if (selected) androidx.compose.ui.graphics.Color(0xFF241A06) else AlColors.ink3
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(AlColors.card2)
                        .border(1.dp, AlColors.gold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .clickable { adding = true }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(com.almuslim.app.data.Strings.t("+ أضف ذكر"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.gold)
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                        .clickable {
                            count = 0
                            prefs.edit().putInt("count_" + chosen.id, 0).apply()
                        }
                        .padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(com.almuslim.app.data.Strings.t("إعادة من الأول"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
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
                        chosenId = id
                        prefs.edit().putString("chosen", id).putInt("target_" + id, countTarget).putInt("count_" + id, 0).apply()
                        target = countTarget
                        count = 0
                        adding = false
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
                                chosenId = TASBEEH_PRESETS[0].id
                                prefs.edit().putString("chosen", chosenId).apply()
                                target = prefs.getInt("target_" + chosenId, TASBEEH_PRESETS[0].target)
                                count = prefs.getInt("count_" + chosenId, 0)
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
internal fun AddDhikrDialog(onClose: () -> Unit, onAdd: (String, String, Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    var countText by remember { mutableStateOf("33") }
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
