package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.almuslim.app.data.Tafsir

private fun ar(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

/** قسم «التفسير» في المكتبة: الكتب السبعة، تنزيل، وقراءة سورة سورة. */
@Composable
fun TafsirLibraryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf<String?>(null) }
    val states = Tafsir.states.toMap()
    Box(Modifier.fillMaxSize().background(AlColors.bg)) {
        val slug = open
        if (slug == null) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp).padding(top = 14.dp, bottom = 32.dp)
            ) {
                ScreenHead(title = com.almuslim.app.data.Strings.t("التفسير"), iconRes = com.almuslim.app.R.drawable.ic_obj_library, onBack = onBack)
                Spacer(Modifier.height(6.dp))
                Text(
                    com.almuslim.app.data.Strings.t("اختار التفسير ونزّله مرة واحدة، وبعدها يفتح بلا إنترنت."),
                    style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                )
                Spacer(Modifier.height(14.dp))
                val allowedEd = remember { com.almuslim.app.data.AppConfig.tafsirEditions(ctx).map { it.key }.toSet() }
                Tafsir.editions.filter { it.slug in allowedEd }.forEach { ed ->
                    val done = Tafsir.downloaded(ctx, ed.slug)
                    val running = Tafsir.states[ed.slug]?.second == true
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AlColors.card)
                            .border(1.dp, AlColors.line, RoundedCornerShape(16.dp))
                            .clickable { open = ed.slug }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(AlColors.goldWash),
                            contentAlignment = Alignment.Center
                        ) { Text("ت", color = AlColors.gold, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ed.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                            Text(ed.author, fontSize = 11.5.sp, color = AlColors.ink3)
                            Text(
                                if (ed.bundled) com.almuslim.app.data.Strings.t("مضمّن — بلا إنترنت")
                                else if (running) com.almuslim.app.data.Strings.t("بينزّل… ") + ar(done) + "/١١٤"
                                else ar(done) + "/١١٤",
                                fontSize = 11.sp, color = if (done >= 114) AlColors.ok else AlColors.ink3
                            )
                        }
                        if (!ed.bundled && done < 114 && !running) {
                            Box(
                                Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.gold)
                                    .clickable { Tafsir.download(ctx, ed.slug) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) { Text(com.almuslim.app.data.Strings.t("تنزيل"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk) }
                        } else if (!ed.bundled) {
                            Box(
                                Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.raised)
                                    .border(1.dp, AlColors.line, RoundedCornerShape(10.dp))
                                    .clickable { Tafsir.delete(ctx, ed.slug) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) { Text(com.almuslim.app.data.Strings.t("حذف"), fontSize = 12.sp, color = AlColors.ink2) }
                        }
                    }
                }
            }
        } else {
            TafsirBookScreen(slug = slug, onBack = { open = null })
        }
    }
}

@Composable
private fun TafsirBookScreen(slug: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ed = Tafsir.bySlug(slug)
    var surah by remember { mutableStateOf(0) }
    if (surah == 0) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 14.dp)) {
            ScreenHead(title = ed.name, iconRes = com.almuslim.app.R.drawable.ic_obj_library, onBack = onBack)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.fillMaxSize()) {
                items((1..114).toList()) { s ->
                    val ready = ed.bundled || Tafsir.surahFile(ctx, slug, s).let { it.isFile && it.length() > 0 }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                            .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                            .clickable { if (ready) surah = s }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            com.almuslim.app.data.SURAHS.firstOrNull { it.n == s }?.name ?: "",
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(ar(s), fontSize = 12.sp, color = AlColors.ink3)
                    }
                }
            }
        }
    } else {
        TafsirSurahScreen(slug = slug, surah = surah, onBack = { surah = 0 })
    }
}

@Composable
internal fun TafsirSurahScreen(slug: String, surah: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val name = com.almuslim.app.data.SURAHS.firstOrNull { it.n == surah }?.name ?: ""
    val count = remember(surah) { com.almuslim.app.data.Quran.surahAyahs(ctx, surah).size }
    val bookName = remember(slug) { com.almuslim.app.data.Tafsir.bySlug(slug).name }

    // نفس قارئ المكتبة هو اللى بيعرض التفسير: بنجهّز نص كل صفحة وبنسلّمه له
    val texts = remember(slug, surah, count) {
        val out = ArrayList<String>()
        var buf = StringBuilder()
        for (a in 1..count) {
            val t = com.almuslim.app.data.Tafsir.textOf(ctx, slug, 0, surah, a) ?: ""
            val piece = "﴿" + ar(a) + "﴾ " + t
            if (buf.isNotEmpty() && buf.length + piece.length > 900) {
                out.add(buf.toString().trim())
                buf = StringBuilder()
            }
            if (buf.isNotEmpty()) buf.append("\n\n")
            buf.append(piece)
        }
        if (buf.isNotEmpty()) out.add(buf.toString().trim())
        if (out.isEmpty()) out.add(com.almuslim.app.data.Strings.t("مش منزّل — نزّل الكتاب من القائمة."))
        out
    }

    // معرّف ثابت لكل (تفسير، سورة) عشان الموضع والعلامات يتحفظوا لكل سورة لوحدها
    val slugIndex = remember(slug) { com.almuslim.app.data.Tafsir.editions.indexOfFirst { it.slug == slug }.coerceAtLeast(0) }
    val bookId = remember(slugIndex, surah) { -(10000 + slugIndex * 1000 + surah) }

    com.almuslim.app.ui.BookReader(
        book = com.almuslim.app.data.LibraryBook(
            id = bookId,
            name = bookName + " · " + name,
            author = "سورة " + name,
            pages = texts.size
        ),
        onBack = onBack,
        customTexts = texts
    )
}