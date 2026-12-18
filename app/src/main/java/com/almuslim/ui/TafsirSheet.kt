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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Settings
import com.almuslim.app.data.Strings
import com.almuslim.app.data.Tafsir

private fun mb(bytes: Long): String {
    val m = bytes / (1024.0 * 1024.0)
    return String.format(java.util.Locale.US, "%.1f", m) + " م.ب"
}

/** اختيار التفسير وتنزيله: المستخدم يختار اللى يعجبه وينزّله مرة واحدة ويشتغل بلا إنترنت. */
@Composable
internal fun TafsirPickerDialog(settings: Settings, onClose: () -> Unit) {
    val context = LocalContext.current
    var revision by remember { mutableStateOf(0) }
    val selected = remember(revision) { settings.tafsirSlug }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(Strings.t("التفسير"), color = AlColors.ink, fontSize = 17.sp) },
        text = {
            Column(Modifier.height(420.dp).verticalScroll(rememberScrollState())) {
                val allowed = remember { com.almuslim.app.data.AppConfig.tafsirEditions(context).map { it.key }.toSet() }
                Tafsir.editions.filter { it.slug in allowed }.forEach { ed ->
                    val on = selected == ed.slug
                    val state = Tafsir.states[ed.slug]
                    val done = remember(revision, state) { Tafsir.downloaded(context, ed.slug) }
                    val running = state?.second == true
                    Column(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (on) AlColors.goldWash else AlColors.card)
                            .border(1.dp, if (on) AlColors.line2 else AlColors.line, RoundedCornerShape(14.dp))
                            .clickable { settings.tafsirSlug = ed.slug; revision++ }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ed.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                                Text(
                                    if (ed.bundled) ed.author else ed.author + " · " + (if (done >= 114) Strings.t("منزّل") else Strings.t("مش منزّل")),
                                    fontSize = 11.sp, color = AlColors.ink3
                                )
                            }
                            if (on) Text("✓", fontSize = 14.sp, color = AlColors.gold)
                        }
                        if (!ed.bundled) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp))
                                        .background(if (running) AlColors.raised else AlColors.goldWash)
                                        .border(1.dp, AlColors.line2, RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (running) return@clickable
                                            if (done >= 114) { Tafsir.delete(context, ed.slug); revision++ }
                                            else Tafsir.download(context, ed.slug) { revision++ }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        when {
                                            running -> Strings.t("بينزّل ") + done + "/114"
                                            done >= 114 -> Strings.t("حذف التنزيل · ") + mb(Tafsir.bytesOnDisk(context, ed.slug))
                                            done > 0 -> Strings.t("كمّل التنزيل ") + done + "/114"
                                            else -> Strings.t("تنزيل")
                                        },
                                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.gold2
                                    )
                                }
                            }
                            if (running) {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { done / 114f },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                    color = AlColors.gold,
                                    trackColor = AlColors.raised
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    Strings.t("التفسير بيظهر لما تدوس مطوّل على آية وتختار «التفسير»."),
                    fontSize = 11.sp, color = AlColors.ink3
                )
                Spacer(Modifier.width(1.dp))
            }
        }
    )
}
