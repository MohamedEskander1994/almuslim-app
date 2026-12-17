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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.almuslim.app.quran.QuranAudio
import com.almuslim.app.quran.QuranDownloads
import com.almuslim.app.quran.surahNamesAr

/** أحجام المصحف الكامل لكل قارئ (مقيسة من المصدر) بالميجابايت. */
private val reciterFullMb = mapOf(
    "Alafasy_128kbps" to 1567,
    "Minshawy_Murattal_128kbps" to 1413,
    "Abdurrahmaan_As-Sudais_192kbps" to 1638,
    "Hudhaify_128kbps" to 1485,
    "Husary_128kbps" to 2140,
    "Husary_Mujawwad_64kbps" to 1536,
    "Abdul_Basit_Murattal_192kbps" to 2417,
    "Minshawy_Teacher_128kbps" to 2642,
    "Ghamadi_40kbps" to 440,
    "MaherAlMuaiqly128kbps" to 1096,
    "Yasser_Ad-Dussary_128kbps" to 1341,
    "Nasser_Alqatami_128kbps" to 1075
)

/** حجم الكلمة كلمة للمصحف كله (مقيس) بالميجابايت. */
private const val WORDS_FULL_MB = 4000

private fun arDigits(v: String): String = v.map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")

/** الأحجام الحقيقية لكل سورة (بايت) — مقيسة من المصدر بـHEAD على كل ملفات الآيات. */
private var ayahSizes: Map<Int, Long>? = null
private var ayahTotal: Long = 0L
private const val SIZES_RECITER = "Alafasy_128kbps"

private fun loadSizes(context: android.content.Context) {
    if (ayahSizes != null) return
    val m = HashMap<Int, Long>()
    var total = 0L
    runCatching {
        val j = org.json.JSONObject(context.assets.open("quran-sizes-alafasy.json").bufferedReader().use { it.readText() })
        val o = j.optJSONObject("surahs")
        if (o != null) {
            o.keys().forEach { k ->
                val v = o.optLong(k)
                k.toIntOrNull()?.let { m[it] = v }
                total += v
            }
        }
    }
    ayahSizes = m
    ayahTotal = total
}

private fun surahBytes(context: android.content.Context, reciter: String, s: Int): Long? {
    if (reciter != SIZES_RECITER) return null
    loadSizes(context)
    return ayahSizes?.get(s)
}

private fun kb(bytes: Long): String {
    val k = bytes / 1024.0
    return if (k >= 1024) arDigits(String.format("%.1f", k / 1024)) + " ميجا" else arDigits(String.format("%.0f", k)) + " ك.ب"
}

private fun sizeLabel(bytes: Long): String = if (bytes >= 1048576L) mb(bytes) else kb(bytes)

private fun mb(bytes: Long): String {
    val m = bytes / 1048576.0
    return if (m >= 1024) arDigits(String.format("%.1f", m / 1024)) + " جيجا" else arDigits(String.format("%.0f", m)) + " ميجا"
}

@Composable
internal fun QuranDownloadsDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var reciter by remember { mutableStateOf(QuranAudio.reciterId) }
    var reciterPick by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }

    LaunchedEffect(reciter) {
        for (s in 1..114) {
            QuranDownloads.refresh(context, reciter, s, QuranDownloads.Kind.AYAH)
            QuranDownloads.refresh(context, reciter, s, QuranDownloads.Kind.WORD)
        }
        tick++
    }

    val ayahOnDisk = remember(reciter, tick) { QuranDownloads.bytesOnDisk(context, reciter, QuranDownloads.Kind.AYAH) }
    val wordOnDisk = remember(reciter, tick) { QuranDownloads.bytesOnDisk(context, reciter, QuranDownloads.Kind.WORD) }
    val fullMb = reciterFullMb[reciter] ?: 1600

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(com.almuslim.app.data.Strings.t("التنزيل والاستماع بدون نت"), color = AlColors.ink, fontSize = 17.sp) },
        text = {
            Column(Modifier.heightIn(max = 460.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card2)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                        .clickable { reciterPick = true }.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(com.almuslim.app.data.Strings.t("القارئ"), fontSize = 14.sp, color = AlColors.ink, modifier = Modifier.weight(1f))
                    Text(QuranAudio.reciterName() + " ▾", fontSize = 13.sp, color = AlColors.gold, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                val ayahTotalBytes = remember(reciter) { if (reciter == SIZES_RECITER) { loadSizes(context); ayahTotal } else 0L }
                Text(
                    mb(if (ayahTotalBytes > 0) ayahTotalBytes else (fullMb.toLong() * 1048576L)) +
                        (if (ayahOnDisk > 0) "  ·  المنزّل " + sizeLabel(ayahOnDisk) else ""),
                    fontSize = 12.sp, color = AlColors.ink2
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlChipButton(
                        label = if (QuranDownloads.allRunning && QuranDownloads.allKind == QuranDownloads.Kind.AYAH) "بيتنزّل…" else "نزّل المصحف كله",
                        modifier = Modifier.weight(1f)
                    ) {
                        QuranDownloads.downloadAll(context, reciter, QuranDownloads.Kind.AYAH) { tick++ }
                    }
                    AlChipButton(label = com.almuslim.app.data.Strings.t("امسح"), modifier = Modifier.weight(0.45f)) {
                        QuranDownloads.cancel()
                        QuranDownloads.deleteAll(context, reciter, QuranDownloads.Kind.AYAH)
                        tick++
                    }
                }
                if (QuranDownloads.allRunning) {
                    Spacer(Modifier.height(6.dp))
                    val done = QuranDownloads.allDone
                    val total = QuranDownloads.allTotal.coerceAtLeast(1)
                    LinearProgressIndicator(
                        progress = { done.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = AlColors.gold
                    )
                    Text("$done / $total", fontSize = 11.sp, color = AlColors.ink3)
                }
                Spacer(Modifier.height(10.dp))
                if (wordOnDisk > 0) Text("كلمة كلمة · المنزّل " + sizeLabel(wordOnDisk), fontSize = 12.sp, color = AlColors.ink2)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlChipButton(
                        label = if (QuranDownloads.allRunning && QuranDownloads.allKind == QuranDownloads.Kind.WORD) "بيتنزّل…" else "نزّل قراءة الكلمة",
                        modifier = Modifier.weight(1f)
                    ) {
                        QuranDownloads.downloadAll(context, reciter, QuranDownloads.Kind.WORD) { tick++ }
                    }
                    AlChipButton(label = com.almuslim.app.data.Strings.t("امسح"), modifier = Modifier.weight(0.45f)) {
                        QuranDownloads.cancel()
                        QuranDownloads.deleteAll(context, reciter, QuranDownloads.Kind.WORD)
                        tick++
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("المتاح على الجهاز " + mb(QuranDownloads.freeSpace(context)), fontSize = 11.sp, color = AlColors.ink2)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    items((1..114).toList()) { s ->
                        SurahDownloadRow(
                            index = s,
                            reciter = reciter,
                            ayahState = QuranDownloads.state(reciter, s, QuranDownloads.Kind.AYAH),
                            wordState = QuranDownloads.state(reciter, s, QuranDownloads.Kind.WORD),
                            onAyah = {
                                QuranDownloads.downloadSurah(context, reciter, s, QuranDownloads.Kind.AYAH) { tick++ }
                            },
                            onWord = {
                                QuranDownloads.downloadSurah(context, reciter, s, QuranDownloads.Kind.WORD) { tick++ }
                            },
                            onClearAyah = {
                                QuranDownloads.deleteSurah(context, reciter, s, QuranDownloads.Kind.AYAH)
                                tick++
                            },
                            onClearWord = {
                                QuranDownloads.deleteSurah(context, reciter, s, QuranDownloads.Kind.WORD)
                                tick++
                            }
                        )
                    }
                }
            }
        }
    )

    if (reciterPick) {
        ReciterDialog(onClose = { reciterPick = false; reciter = QuranAudio.reciterId; tick++ })
    }
}

@Composable
private fun AlChipButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AlColors.raised)
            .border(1.dp, AlColors.gold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 13.sp, color = AlColors.gold, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SurahDownloadRow(
    index: Int,
    reciter: String,
    ayahState: QuranDownloads.State,
    wordState: QuranDownloads.State,
    onAyah: () -> Unit,
    onWord: () -> Unit,
    onClearAyah: () -> Unit,
    onClearWord: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "${index.toString().map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")}. " + surahNamesAr.getOrElse(index - 1) { "" },
                fontSize = 13.sp,
                color = AlColors.ink
            )
            surahBytes(androidx.compose.ui.platform.LocalContext.current, reciter, index)?.let { b ->
                Text(kb(b), fontSize = 10.sp, color = AlColors.ink3)
            }
        }
        StateChip(com.almuslim.app.data.Strings.t("آية"), ayahState, onAyah, onClearAyah)
        Spacer(Modifier.width(6.dp))
        StateChip(com.almuslim.app.data.Strings.t("كلمة"), wordState, onWord, onClearWord)
    }
}

@Composable
private fun StateChip(label: String, state: QuranDownloads.State, onDownload: () -> Unit, onClear: () -> Unit) {
    val text = when {
        state.running -> arDigits((state.ratio * 100).toInt().toString()) + "٪"
        state.finished -> "✓ " + label
        state.done > 0 -> arDigits((state.ratio * 100).toInt().toString()) + "٪"
        else -> "⬇ " + label
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (state.finished) AlColors.gold.copy(alpha = 0.18f) else AlColors.raised)
            .border(1.dp, if (state.finished) AlColors.gold else AlColors.line, RoundedCornerShape(9.dp))
            .clickable { if (state.finished) onClear() else onDownload() }
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(text, fontSize = 11.sp, color = if (state.finished) AlColors.gold else AlColors.ink, fontWeight = if (state.finished) FontWeight.Bold else FontWeight.Normal)
    }
}
