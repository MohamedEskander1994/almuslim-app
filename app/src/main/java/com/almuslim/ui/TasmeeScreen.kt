package com.almuslim.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.almuslim.app.data.ArabicText
import com.almuslim.app.data.Quran
import com.almuslim.app.data.SURAHS
import com.almuslim.app.data.TasmeeMatch
import com.almuslim.app.speech.OfflineModel
import com.almuslim.app.speech.VoiceCallback
import com.almuslim.app.speech.VoiceController

private fun ar(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

private fun mbAr(bytes: Long): String = ar(((bytes + 500_000L) / 1_000_000L).toInt()) + " م.ب"

@Composable
fun TasmeeScreen(
    onBack: () -> Unit,
    initialPage: Int = 1,
    previewPos: Int = 0,
    previewWrong: Set<Int> = emptySet(),
    previewSaid: String = "",
    previewModel: OfflineModel.State? = null,
    previewSurah: Int = 0,
    previewStarted: Boolean = false,
    previewPicker: Boolean = false,
) {
    val context = LocalContext.current
    var page by remember { mutableStateOf(initialPage) }
    var picking by remember { mutableStateOf(previewPicker) }
    var pos by remember { mutableStateOf(previewPos) }
    var wrong by remember { mutableStateOf(previewWrong) }
    var said by remember { mutableStateOf(previewSaid) }
    var listening by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var started by remember { mutableStateOf(previewStarted || previewPos > 0 || previewWrong.isNotEmpty() || previewSaid.isNotBlank()) }

    // السوره المختاره بتتحفظ بالـID بتاعها، مش بأول سوره فى الصفحه (النازعات تبدأ فى نص صفحه النبأ)
    var chosenSurah by remember { mutableStateOf(previewSurah) }
    val surahNo = if (chosenSurah > 0) chosenSurah else (Quran.pageMeta(context)[page]?.surah ?: 1)
    val surah = SURAHS.firstOrNull { it.n == surahNo } ?: SURAHS[0]
    val refPages by produceState(initialValue = emptyList<List<List<Quran.WordRef>>>(), Unit) { value = Quran.pageRefs(context) }
    val pageLines by produceState(initialValue = emptyList<List<String>>(), Unit) { value = Quran.pageLines(context) }
    val modelState: OfflineModel.State = previewModel ?: OfflineModel.state

    if (previewModel == null) {
        LaunchedEffect(Unit) { OfflineModel.refresh(context) }
    }

    val controller = remember { VoiceController(context) }
    DisposableEffect(Unit) { onDispose { controller.stop() } }

    // كل كلمات الصفحه بترتيبها، وبعدها بنبدأ من أول كلمه للسوره المختاره لو بتبدأ فى نص الصفحه
    val allWords = remember(refPages, pageLines, page) {
        val lines = pageLines.getOrNull(page - 1) ?: emptyList()
        refPages.getOrNull(page - 1)?.flatMapIndexed { li, refs ->
            val line = lines.getOrNull(li).orEmpty()
            refs.filter { it.word > 0 }.mapNotNull { r ->
                if (r.end <= line.length) ArabicText.normalizeWord(line.substring(r.start, r.end)) else null
            }
        } ?: emptyList()
    }
    val wordSurahs = remember(refPages, page) {
        refPages.getOrNull(page - 1)?.flatMap { line -> line.filter { it.word > 0 }.map { it.surah } } ?: emptyList()
    }
    val startOffset = remember(wordSurahs, surahNo) {
        if (chosenSurah <= 0) 0 else wordSurahs.indexOfFirst { it == surahNo }.coerceAtLeast(0)
    }
    // نص الكلمات زى ما هو مطبوع (بالتشكيل) للعرض، ونفس الترتيب اللى المحاذاة بتستخدمه
    val displayWords = remember(refPages, pageLines, page) {
        val lines = pageLines.getOrNull(page - 1) ?: emptyList()
        refPages.getOrNull(page - 1)?.flatMapIndexed { li, refs ->
            val line = lines.getOrNull(li).orEmpty()
            refs.filter { it.word > 0 }.mapNotNull { r -> if (r.end <= line.length) line.substring(r.start, r.end) else null }
        } ?: emptyList()
    }
    val pageAyahs = remember(refPages, page) {
        refPages.getOrNull(page - 1)?.flatMap { line -> line.filter { it.word > 0 }.map { it.ayah } } ?: emptyList()
    }
    val refWords = remember(allWords, startOffset) { allWords.drop(startOffset) }
    val pageWords = remember(displayWords, startOffset) { displayWords.drop(startOffset) }
    val total = refWords.size
    // محاذاة مقيّدة من موضع المؤشر: النص ما يتكشفيش غير بكلامه هو، والتقدّم ما يسبقش كلامه
    val match = remember(said, refWords, pos) {
        if (said.isBlank() || refWords.isEmpty()) null
        else TasmeeMatch.alignFrom(refWords, ArabicText.words(said), pos)
    }

    val effPos = maxOf(pos, match?.cursor ?: 0)
    val effWrong = wrong + (match?.wrong ?: emptySet())
    val effCorrect = (match?.ok ?: emptySet()) - effWrong
    val done = total > 0 && effPos >= total

    fun goTo(p: Int, keepSurah: Boolean = false) {
        page = p.coerceIn(1, 604)
        if (!keepSurah) chosenSurah = 0
        pos = 0
        wrong = emptySet()
        said = ""
        voiceError = null
    }

    var reveal by remember { mutableStateOf(false) }

    fun beginVoice() {
        voiceError = null
        said = ""
        pos = 0
        wrong = emptySet()
        listening = true
        controller.start(object : VoiceCallback {
            override fun onText(text: String, isFinal: Boolean) {
                said = text
                // التقدّم بيتحفظ فى pos على طول، فلو التعرّف أعاد التشغيل بعد سكتة الكلام اللى فات ما يضيعش
                if (isFinal) {
                    val cursor = runCatching {
                        TasmeeMatch.alignFrom(refWords, ArabicText.words(text), pos)?.cursor ?: 0
                    }.getOrDefault(0)
                    if (cursor > pos) pos = cursor
                }
            }

            override fun onError(message: String) {
                voiceError = message
                // الميك مش بيقفل لوحده: طالما المستخدم لسه بيسجّل، بنعيد التشغيل
                if (listening) {
                    controller.stop()
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        // keepText = true: السكتة بتوقف التعرّف بس، مش بتلغي اللى اتسمع
                        if (listening) controller.start(this, keepText = true)
                    }, 500)
                }
            }
        })
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginVoice() else voiceError = com.almuslim.app.data.Strings.t("إذن الميكروفون مرفوض. اسمح للميكروفون من إعدادات التطبيق.")
    }

    fun toggleVoice() {
        if (listening) {
            listening = false
            controller.stop()
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) beginVoice() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun startSession() {
        pos = 0
        wrong = emptySet()
        said = ""
        voiceError = null
        started = true
    }

    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        if (!started) {
            val settings = remember { com.almuslim.app.data.Settings(context) }
            val starts = remember { Quran.surahStartPage(context) }
            TasmeeSurahList(
                scores = { n -> settings.tasmeeScore(n) },
                onStart = { n ->
                    chosenSurah = n
                    goTo(starts[n] ?: 1, keepSurah = true)
                    startSession()
                },
                onResume = { startSession() },
                onBack = onBack,
                modelState = modelState,
                onDownload = { OfflineModel.download(context) },
                onDelete = { OfflineModel.delete(context) }
            )
        } else {
            Column(Modifier.fillMaxSize().background(AlColors.bg).padding(top = 10.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Text(
                        com.almuslim.app.data.Strings.t("التسميع"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = AlColors.ink,
                        modifier = Modifier.clickable {
                            listening = false
                            controller.stop()
                            started = false
                        }.padding(end = 6.dp)
                    )
                    Box(
                        Modifier.cardDepth(DepthStyle.Embossed, RoundedCornerShape(999.dp), AlColors.card)
                            .clickable { picking = true }.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        // اسم السوره ما يظهرش قبل ما يبدأ التسميع
                        Text(
                            if (pos > 0 || reveal) "سورة " + surah.name + " ▾" else "اختار السورة ▾",
                            fontSize = 13.sp, color = AlColors.ink
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(10.dp)).clickable(enabled = page < 604) { goTo(page + 1) }, contentAlignment = Alignment.Center) { Text("\u2190", fontSize = 16.sp, color = AlColors.ink) }
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(10.dp)).clickable(enabled = page > 1) { goTo(page - 1) }, contentAlignment = Alignment.Center) { Text("\u2192", fontSize = 16.sp, color = AlColors.ink) }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) { Icon(AlIcons.home, contentDescription = com.almuslim.app.data.Strings.t("رجوع"), tint = AlColors.ink, modifier = Modifier.size(18.dp)) }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // الوضع: غياباً من حفظك (الكلمات مخفية) أو نظراً والنص أمامك
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(999.dp)).background(AlColors.raised)
                            .border(1.dp, AlColors.line, RoundedCornerShape(999.dp)).padding(3.dp)
                    ) {
                        ModeChip("غياباً من حفظك", !reveal) { reveal = false }
                        ModeChip("نظراً والنص أمامك", reveal) { reveal = true }
                    }
                    Spacer(Modifier.width(10.dp))
                    TasmeeProgress(
                        percent = if (total <= 0) 0 else (effPos * 100 / total).coerceIn(0, 100)
                    )
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("الصفحة " + ar(page) + " · " + ar(total) + " كلمة", fontSize = 12.sp, color = AlColors.ink2)
                    Spacer(Modifier.weight(1f))
                    Text("تم " + ar(effPos) + " من " + ar(total), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                    Spacer(Modifier.width(10.dp))
                    Text("\u2713 صح " + ar((effPos - effWrong.size).coerceAtLeast(0)), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.ok)
                    Spacer(Modifier.width(10.dp))
                    Text("\u2717 غلط " + ar(effWrong.size), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.red)
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (listening) AlColors.gold else AlColors.card)
                            .border(1.dp, if (listening) AlColors.gold else AlColors.line, RoundedCornerShape(14.dp))
                            .clickable { toggleVoice() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AlIcons.mic, contentDescription = com.almuslim.app.data.Strings.t("ميكروفون"),
                            tint = if (listening) AlColors.goldInk else AlColors.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    // زرار العين: يظهر الآيات طالما ضاغط عليه
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (reveal) AlColors.goldWash else AlColors.card)
                            .border(1.dp, if (reveal) AlColors.gold else AlColors.line, RoundedCornerShape(14.dp))
                            .clickable { reveal = !reveal },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("\uD83D\uDC41", fontSize = 18.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (listening) com.almuslim.app.data.Strings.t("بيسمع… اتكلم") else com.almuslim.app.data.Strings.t("التسميع بالصوت"),
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.ink
                        )
                        val line = voiceError ?: said
                        if (line.isNotBlank()) {
                            Text(
                                line,
                                fontSize = 11.sp,
                                color = if (voiceError != null) AlColors.red else AlColors.ink3,
                                maxLines = 2
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    // التسميع بقى على صفحة الصور نفسها (نفس ترتيب الكلمات المطبوع)
                    // شريط اسم السوره المختاره: بنغطى اللى فوقه لو السوره بتبدأ فى نص الصفحه
                    val bandTop = remember(page, surahNo, chosenSurah) {
                        if (chosenSurah <= 0) null
                        else runCatching {
                            com.almuslim.app.data.MushafHeads.list(context, page)
                                .firstOrNull { it.surah == chosenSurah }?.y0
                        }.getOrNull()
                    }
                    // التسميع بقى عرض كلمات لوحده (مش صفحة المصحف): الكلمة بتظهر لوحدها بالظبط
                    TasmeeWordsPage(
                        words = pageWords,
                        ayahs = remember(pageAyahs, startOffset) { pageAyahs.drop(startOffset) },
                        surahName = surah.name,
                        pos = if (done) Int.MAX_VALUE else effPos,
                        wrong = effWrong,
                        correct = effCorrect,
                        reveal = reveal
                    )
                }
                if (done) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(14.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(14.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("تم تسميع الصفحة " + ar(page), fontWeight = FontWeight.Bold, color = AlColors.gold2)
                            Text(if (effWrong.isEmpty()) com.almuslim.app.data.Strings.t("بدون أخطاء") else ar(effWrong.size) + " خطأ", fontSize = 12.sp, color = AlColors.ink2)
                        }
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(AlColors.gold).clickable { goTo(page + 1) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text(com.almuslim.app.data.Strings.t("الصفحة التالية"), color = AlColors.goldInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                            .clickable {
                                pos = 0
                                wrong = emptySet()
                                said = ""
                                voiceError = null
                            }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(com.almuslim.app.data.Strings.t("من الأول"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink) }
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AlColors.card).border(1.dp, AlColors.red.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable(enabled = !done) { wrong = wrong + effPos; pos = effPos + 1 }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(com.almuslim.app.data.Strings.t("غلط"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AlColors.red) }
                    Box(
                        Modifier.weight(1.4f).clip(RoundedCornerShape(14.dp)).background(AlColors.gold)
                            .clickable(enabled = !done) { pos = effPos + 1 }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(com.almuslim.app.data.Strings.t("صح، الكلمة التالية"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk) }
                }
            }
        }
    }

    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = false }) { Text(com.almuslim.app.data.Strings.t("إلغاء"), color = AlColors.gold) } },
            title = { Text(com.almuslim.app.data.Strings.t("اختار السورة"), color = AlColors.ink) },
            text = {
                Column(Modifier.height(420.dp).verticalScroll(rememberScrollState())) {
                    // خريطة بدايات السور: لو ناقصه سوره، بنجيب أول صفحه ليها من بيانات المصحف
                    val starts = remember {
                        val m = HashMap<Int, Int>(Quran.surahStartPage(context))
                        val meta = Quran.pageMeta(context)
                        for (p in 1..604) {
                            val sn = meta[p]?.surah ?: continue
                            if (!m.containsKey(sn)) m[sn] = p
                        }
                        m
                    }
                    val pickList = remember {
                        val order = com.almuslim.app.data.AppConfig.surahs(context)
                        if (order.isEmpty()) SURAHS
                        else order.filter { it.on }.mapNotNull { e -> SURAHS.firstOrNull { it.n == e.key.toIntOrNull() } }.ifEmpty { SURAHS }
                    }
                    pickList.forEach { s2 ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    chosenSurah = s2.n
                                    goTo(starts[s2.n] ?: 1, keepSurah = true)
                                    picking = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ar(s2.n), fontSize = 12.sp, color = AlColors.gold, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(10.dp))
                            Text(s2.name, fontSize = 15.sp, color = AlColors.ink)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun OfflineCard(state: OfflineModel.State, onDownload: () -> Unit, onDelete: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(AlColors.card)
            .border(1.dp, AlColors.line2, RoundedCornerShape(18.dp)).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(com.almuslim.app.data.Strings.t("التسميع أوفلاين"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.ink, modifier = Modifier.weight(1f))
            Text(
                when (state) {
                    is OfflineModel.State.Ready -> com.almuslim.app.data.Strings.t("جاهز")
                    is OfflineModel.State.Downloading -> "بيتحمّل " + ar(state.percent) + "٪"
                    is OfflineModel.State.Unpacking -> com.almuslim.app.data.Strings.t("بيفك الضغط")
                    is OfflineModel.State.Failed -> com.almuslim.app.data.Strings.t("فشل")
                    else -> com.almuslim.app.data.Strings.t("مش متحمّل")
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = when (state) {
                    is OfflineModel.State.Ready -> AlColors.ok
                    is OfflineModel.State.Failed -> AlColors.red
                    else -> AlColors.ink3
                }
            )
        }
        when (state) {
            is OfflineModel.State.Downloading -> {
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)).background(AlColors.raised)
                ) {
                    Box(
                        Modifier.fillMaxWidth((state.percent / 100f).coerceIn(0f, 1f)).fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp)).background(AlColors.gold)
                    )
                }
            }
            is OfflineModel.State.Unpacking -> Unit
            is OfflineModel.State.Ready -> {
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.raised)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).clickable(onClick = onDelete)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) { Text(com.almuslim.app.data.Strings.t("امسح النموذج"), fontSize = 12.sp, color = AlColors.ink) }
            }
            is OfflineModel.State.Failed -> {
                Spacer(Modifier.height(8.dp))
                Text(state.message, fontSize = 11.sp, color = AlColors.red)
                Spacer(Modifier.height(8.dp))
                GoldButton(com.almuslim.app.data.Strings.t("جرّب تانى"), onDownload)
            }
            else -> {
                Spacer(Modifier.height(10.dp))
                GoldButton("حمّل النموذج (" + mbAr(OfflineModel.ZIP_BYTES) + ")", onDownload)
            }
        }
    }
}

@Composable
private fun GoldButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.gold)
            .clickable(onClick = onClick).padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk) }
}

/**
 * صفحة التسميع: برواز الصفحه + شريط اسم السوره، والكلمات بتظهر واحدة واحدة.
 * الكلمة المخفية بتاخد مساحتها بلون الورق، فالأسطر ما بتتحركش لما تتقال.
 */
@Composable
private fun TasmeeWordsPage(
    words: List<String>,
    ayahs: List<Int>,
    surahName: String,
    pos: Int,
    wrong: Set<Int>,
    correct: Set<Int>,
    reveal: Boolean
) {
    val context = LocalContext.current
    val paper = com.almuslim.app.data.MushafPaper.color()
    val paperDark = (paper.red + paper.green + paper.blue) / 3f < 0.45f
    val ink = if (paperDark) androidx.compose.ui.graphics.Color(0xFFF1EADC) else androidx.compose.ui.graphics.Color(0xFF1D2B22)
    val bandInk = if (paperDark) androidx.compose.ui.graphics.Color(0xFFB3D3BD) else androidx.compose.ui.graphics.Color(0xFF3C5A46)
    val frame = if (paperDark) androidx.compose.ui.graphics.Color(0xFF7C9A86) else androidx.compose.ui.graphics.Color(0xFF9C7B22)
    val rosette = if (paperDark) androidx.compose.ui.graphics.Color(0xFFB3D3BD) else androidx.compose.ui.graphics.Color(0xFF2F6B4F)
    val text = remember(words, ayahs, pos, wrong, correct, reveal, ink) {
        androidx.compose.ui.text.buildAnnotatedString {
            words.forEachIndexed { i, w ->
                if (i > 0) append(" ")
                val shown = reveal || i < pos
                val color = when {
                    !shown -> androidx.compose.ui.graphics.Color.Transparent
                    i in wrong -> AlColors.red
                    i in correct -> AlColors.ok
                    else -> ink
                }
                pushStyle(androidx.compose.ui.text.SpanStyle(color = color))
                append(w)
                pop()
                // رقم الآية بعد آخر كلمة فيها، بشكل الوردة المطبوعة
                val lastOfAyah = i == words.lastIndex || (ayahs.getOrNull(i + 1) != ayahs.getOrNull(i))
                if (lastOfAyah) {
                    val num = ayahs.getOrNull(i) ?: 0
                    if (num > 0) {
                        append(" ")
                        pushStyle(
                            androidx.compose.ui.text.SpanStyle(
                                color = if (reveal || i < pos) rosette else androidx.compose.ui.graphics.Color.Transparent,
                                fontSize = 15.sp,
                                // رقم الآية لوحده من غير أى علامة أو وردة حواليه
                                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif
                            )
                        )
                        append(num.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString(""))
                        pop()
                    }
                }
            }
        }
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 8.dp).padding(bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp)).background(paper)
            .border(2.dp, frame, RoundedCornerShape(14.dp)).padding(8.dp)
    ) {
        // شريط اسم السوره جوه البرواز
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(if (paperDark) androidx.compose.ui.graphics.Color(0xFF1B2A22) else androidx.compose.ui.graphics.Color(0xFFE7F0E7))
                .border(1.dp, frame.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "سورة " + surahName,
                fontSize = 17.sp, fontWeight = FontWeight.Bold, color = bandInk,
                fontFamily = quranFont(context)
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
            androidx.compose.foundation.text.BasicText(
                text = text,
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 23.sp,
                    lineHeight = 46.sp,
                    fontFamily = quranFont(context),
                    color = ink,
                    textAlign = TextAlign.Justify,
                    textDirection = androidx.compose.ui.text.style.TextDirection.Rtl
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * قايمة السور للتسميع: كارت لكل سوره (رقمها فى مثمن، اسمها، مكية/مدنية · آيات · جزء)،
 * آخر نسبة تسميع، وزرار مايك يبدأ السوره. وفوق بحث و«سمّع من أى موضع».
 */
@Composable
internal fun TasmeeSurahList(
    scores: (Int) -> Int,
    onStart: (Int) -> Unit,
    onResume: () -> Unit,
    onBack: () -> Unit,
    modelState: OfflineModel.State,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val meta = remember(ctx) { com.almuslim.app.data.Quran.pageMeta(ctx) }
    val starts = remember(ctx) { com.almuslim.app.data.Quran.surahStartPage(ctx) }
    val allSurahs = remember(ctx) {
        val order = com.almuslim.app.data.AppConfig.surahs(ctx)
        if (order.isEmpty()) SURAHS
        else order.filter { it.on }.mapNotNull { e -> SURAHS.firstOrNull { it.n == e.key.toIntOrNull() } }.ifEmpty { SURAHS }
    }
    val shown = remember(query, allSurahs) {
        val q = query.trim()
        if (q.isEmpty()) allSurahs
        else allSurahs.filter { it.name.contains(q) || it.n.toString() == q || ar(it.n) == q }
    }
    Column(Modifier.fillMaxSize().background(AlColors.bg).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("تسميع القرآن الكريم", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Text("مئة وأربعة عشر سورة · رواية حفص عن عاصم", fontSize = 11.5.sp, color = AlColors.ink3)
            }
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                    .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Icon(AlIcons.home, contentDescription = "رجوع", tint = AlColors.ink, modifier = Modifier.size(18.dp)) }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AlColors.goldWash)
                .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp)).clickable { onResume() }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(999.dp)).background(AlColors.gold)
                    .border(2.dp, AlColors.gold2, RoundedCornerShape(999.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(AlIcons.mic, contentDescription = null, tint = AlColors.goldInk, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("سمّع من أى موضع", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Text("اقرأ من حفظك، ونكمل من المكان اللى وقفت عنده", fontSize = 11.5.sp, color = AlColors.ink2)
            }
            Text("‹", fontSize = 20.sp, color = AlColors.ink3)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = AlColors.ink, textAlign = TextAlign.Right),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("ابحث باسم السورة أو رقمها…", fontSize = 13.5.sp, color = AlColors.ink3)
                    inner()
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
            shown.forEach { s ->
                val juz = meta[starts[s.n] ?: 1]?.juz ?: 1
                val score = scores(s.n)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                        .background(AlColors.card).border(1.dp, AlColors.line, RoundedCornerShape(16.dp))
                        .clickable { onStart(s.n) }.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text(ar(s.n), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold2) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                        Text(
                            s.place + " · " + ar(s.ayahs) + " آية · الجزء " + ar(juz),
                            fontSize = 11.5.sp, color = AlColors.ink3
                        )
                        if (score > 0) {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier.clip(RoundedCornerShape(999.dp)).background(AlColors.ok.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("آخر تسميع " + ar(score) + "٪", fontSize = 10.5.sp, color = AlColors.ok, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(12.dp)).clickable { onStart(s.n) },
                        contentAlignment = Alignment.Center
                    ) { Icon(AlIcons.mic, contentDescription = "ابدأ " + s.name, tint = AlColors.gold2, modifier = Modifier.size(17.dp)) }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}


@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (selected) AlColors.gold else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) AlColors.goldInk else AlColors.ink2
        )
    }
}

/** نسبة التقدم الدائرية. */
@Composable
private fun TasmeeProgress(percent: Int) {
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx()
            drawCircle(color = AlColors.raised, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            drawArc(
                color = AlColors.gold,
                startAngle = -90f,
                sweepAngle = 360f * percent / 100f,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
        }
        Text(ar(percent) + "٪", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
    }
}
