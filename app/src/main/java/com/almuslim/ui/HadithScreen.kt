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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.almuslim.app.data.Hadith
import com.almuslim.app.data.HadithBook
import com.almuslim.app.data.HadithCollection
import com.almuslim.app.data.HadithItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun hadithFont(context: android.content.Context): androidx.compose.ui.text.font.FontFamily =
    androidx.compose.ui.text.font.FontFamily(
        androidx.compose.ui.text.font.Font("fonts/amiri-regular.ttf", assetManager = context.assets)
    )

private fun ar(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

@Composable
fun HadithScreen(onBack: () -> Unit, initialCollectionId: String? = null, initialBook: Int? = null) {
    val context = LocalContext.current
    val collections = remember { Hadith.collections(context) }
    var open by remember { mutableStateOf(initialCollectionId?.let { id -> collections.firstOrNull { it.id == id } }) }
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            val selected = open
            if (selected == null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 14.dp, bottom = 32.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        ScreenHead(title = com.almuslim.app.data.Strings.t("الحديث"), iconRes = com.almuslim.app.R.drawable.ic_obj_hadith, onBack = onBack)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(com.almuslim.app.data.Strings.t("كتب الحديث كلها جوّه التطبيق — أوفلاين"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                    Spacer(Modifier.height(14.dp))
                    collections.forEach { c ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AlColors.card)
                                .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                                .clickable { open = c }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(AlColors.goldWash),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_obj_hadith),
                                    contentDescription = null,
                                    modifier = Modifier.size(29.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                                Text(
                                    c.author + " · " + ar(c.count) + " حديث",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AlColors.ink3
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            } else {
                HadithReader(selected, onBack = { open = null }, initialBook = initialBook)
            }
        }
    }
}

@Composable
private fun HadithReader(collection: HadithCollection, onBack: () -> Unit, initialBook: Int? = null) {
    val context = LocalContext.current
    val books by produceState(initialValue = emptyList<HadithBook>(), collection.id) {
        value = withContext(Dispatchers.IO) { Hadith.books(context, collection.id) }
    }
    var openBook by remember { mutableStateOf<HadithBook?>(null) }
    LaunchedEffect(books, initialBook) {
        if (openBook == null && initialBook != null && books.isNotEmpty()) {
            openBook = books.firstOrNull { it.number == initialBook }
        }
    }

    val current = openBook
    if (current == null) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // سهم الرجوع أول العنصر = على اليمين فى العربي، زى باقي التطبيق
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { Text("\u2192", fontSize = 18.sp, color = AlColors.ink) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(collection.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                    Text(
                        collection.author + " · " + ar(collection.count) + " حديث · " + ar(books.size) + " كتاب",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlColors.ink3
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (books.isEmpty()) {
                Text(com.almuslim.app.data.Strings.t("بيتحمّل…"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(bottom = 20.dp)) {
                    items(books, key = { it.number }) { b ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AlColors.card)
                                .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                                .clickable { openBook = b }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(AlColors.goldWash),
                                contentAlignment = Alignment.Center
                            ) { Text(ar(b.number), fontSize = 12.sp, color = AlColors.gold, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                b.title.ifBlank { "كتاب " + ar(b.number) },
                                fontSize = 15.sp,
                                color = AlColors.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(ar(b.count) + " حديث", style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    } else {
        HadithBookReader(collection, current, onBack = { openBook = null })
    }
}

@Composable
private fun HadithBookReader(collection: HadithCollection, book: HadithBook, onBack: () -> Unit) {
    val context = LocalContext.current
    val items by produceState(initialValue = emptyList<HadithItem>(), collection.id, book.number) {
        value = withContext(Dispatchers.IO) { Hadith.hadithsOfBook(context, collection.id, book.number) }
    }
    val prefs = remember { com.almuslim.app.data.Settings(context) }
    var hadithSize by remember { mutableStateOf(prefs.hadithFontSize) }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // سهم الرجوع على اليمين
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(AlColors.card)
                    .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Text("\u2192", fontSize = 18.sp, color = AlColors.ink) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(book.title.ifBlank { "كتاب " + ar(book.number) }, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Text(
                    collection.name + " · " + ar(book.count) + " حديث",
                    style = MaterialTheme.typography.labelMedium,
                    color = AlColors.ink3
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // حجم نص الحديث: صغير / متوسط / كبير / كبير جدا
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line, RoundedCornerShape(14.dp)).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(15 to com.almuslim.app.data.Strings.t("صغير"), 18 to com.almuslim.app.data.Strings.t("متوسط"), 21 to com.almuslim.app.data.Strings.t("كبير"), 24 to com.almuslim.app.data.Strings.t("كبير جدا")).forEach { (sz, label) ->
                val sel = hadithSize == sz
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                        .background(if (sel) AlColors.goldWash else AlColors.card)
                        .border(1.dp, if (sel) AlColors.line2 else AlColors.line, RoundedCornerShape(10.dp))
                        .clickable { hadithSize = sz; prefs.hadithFontSize = sz }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label, fontSize = 12.5.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (sel) AlColors.gold else AlColors.ink
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            Text(com.almuslim.app.data.Strings.t("بيتحمّل…"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(bottom = 20.dp)) {
                items(items, key = { it.number + "-" + it.text.take(12) }) { item ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (AlColors.dark) androidx.compose.ui.graphics.Color(0xFF1B1F24) else androidx.compose.ui.graphics.Color(0xFFFBF6EC))
                            .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(AlColors.goldWash),
                            contentAlignment = Alignment.Center
                        ) { Text(item.number, fontSize = 11.sp, color = AlColors.gold, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            item.text,
                            fontSize = hadithSize.sp,
                            lineHeight = (hadithSize * 2.05f).sp,
                            color = if (AlColors.dark) AlColors.ink else androidx.compose.ui.graphics.Color(0xFF2A2622),
                            style = TextStyle(
                                textDirection = TextDirection.Rtl,
                                fontFamily = hadithFont(context),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Justify
                            )
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}
