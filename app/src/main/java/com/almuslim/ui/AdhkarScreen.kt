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
import androidx.compose.material3.Surface
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Adhkar
import com.almuslim.app.data.CustomAdhkar

private fun ar(n: Int): String = n.toString().map { c ->
    if (c in '0'..'9') '٠' + (c - '0') else c
}.joinToString("")

@Composable
fun AdhkarScreen(onSelectTab: (AlTab) -> Unit, startCategory: String? = null, onOpenSettings: () -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf<Adhkar.Category?>(Adhkar.categories.firstOrNull { it.id == startCategory } ?: if (startCategory == "mine") CustomAdhkar.category(CustomAdhkar.load(context)) else null) }
    var mine by remember { mutableStateOf(CustomAdhkar.load(context)) }
    var managing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomAdhkar.Entry?>(null) }
    var adding by remember { mutableStateOf(false) }
    var openGroup by remember { mutableStateOf<com.almuslim.app.data.AdhkarLibrary.Group?>(null) }
    var libraryOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    fun update(list: List<CustomAdhkar.Entry>) { mine = list; CustomAdhkar.save(context, list) }
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            val category = open
            if (managing) {
                MineManager(
                    items = mine,
                    onBack = { managing = false },
                    onAdd = { adding = true },
                    onEdit = { editing = it },
                    onDelete = { e -> update(mine.filter { it.id != e.id }) },
                    onRead = { managing = false; open = CustomAdhkar.category(mine) }
                )
            } else if (settingsOpen) {
                // «المزيد» بقى هو نفسه صفحة الإعدادات — من غير كارت وسيط ولا تاب تانية
                AdhkarSettingsScreen(onBack = null, title = "المزيد")
            } else if (category != null) {
                AdhkarReader(category, onBack = { open = null })
            } else if (openGroup != null) {
                GroupChapters(
                    group = openGroup!!,
                    onBack = { openGroup = null },
                    onOpen = { open = it }
                )
            } else if (libraryOpen) {
                GroupsScreen(onBack = { libraryOpen = false }, onOpenGroup = { openGroup = it })
            } else {
                AdhkarIndex(
                    onBack = { onSelectTab(AlTab.Home) },
                    onOpen = { open = it },
                    onOpenLibrary = { libraryOpen = true },
                    mineCount = mine.size,
                    onOpenMine = { if (mine.isEmpty()) adding = true else open = CustomAdhkar.category(mine) },
                    onAddMine = { adding = true },
                    onManageMine = { managing = true }
                )
            }
            AdhkarBar(
                openId = category?.id,
                onHome = { onSelectTab(AlTab.Home) },
                onSection = { id ->
                    managing = false
                    open = Adhkar.categories.firstOrNull { it.id == id }
                },
                onMine = {
                    managing = false
                    if (mine.isEmpty()) adding = true else open = CustomAdhkar.category(mine)
                },
                onMore = { managing = false; open = null; settingsOpen = true },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        if (adding || editing != null) {
            val current = editing
            MineDialog(
                initial = current,
                onDismiss = { adding = false; editing = null },
                onSave = { text, count ->
                    if (current == null) update(mine + CustomAdhkar.Entry(System.currentTimeMillis(), text, count))
                    else update(mine.map { if (it.id == current.id) it.copy(text = text, count = count) else it })
                    adding = false; editing = null
                }
            )
        }
    }
}

@Composable
private fun MineDialog(initial: CustomAdhkar.Entry?, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var count by remember { mutableStateOf((initial?.count ?: 33).toString()) }
    val n = count.filter { it in '0'..'9' }.toIntOrNull() ?: 0
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ذكر جديد" else "تعديل الذكر", color = AlColors.ink) },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text(com.almuslim.app.data.Strings.t("نص الذكر")) }, minLines = 2, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = count, onValueChange = { count = it.filter { c -> c in '0'..'9' }.take(5) },
                    label = { Text(com.almuslim.app.data.Strings.t("العدد")) }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(enabled = text.isNotBlank() && n >= 1, onClick = { onSave(text.trim(), n) }) { Text(com.almuslim.app.data.Strings.t("حفظ"), color = AlColors.gold) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(com.almuslim.app.data.Strings.t("إلغاء"), color = AlColors.ink2) } }
    )
}

@Composable
private fun MineManager(
    items: List<CustomAdhkar.Entry>, onBack: () -> Unit, onAdd: () -> Unit,
    onEdit: (CustomAdhkar.Entry) -> Unit, onDelete: (CustomAdhkar.Entry) -> Unit, onRead: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 14.dp, bottom = 96.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackArrowButton(onBack)
            Spacer(Modifier.width(10.dp))
            Text(com.almuslim.app.data.Strings.t("أذكاري"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            GlossyButton(com.almuslim.app.data.Strings.t("+ ذكر جديد"), onAdd, Modifier.weight(1f), radius = 14)
            if (items.isNotEmpty()) GlossyButton(com.almuslim.app.data.Strings.t("ابدأ القراءة"), onRead, Modifier.weight(1f), primary = false, radius = 14)
        }
        Spacer(Modifier.height(14.dp))
        if (items.isEmpty()) Text(com.almuslim.app.data.Strings.t("لسه مفيش أذكار. اضغط «ذكر جديد» وضيف أول ذكر."), color = AlColors.ink3, fontSize = 14.sp)
        items.forEach { e ->
            Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).cardDepth(DepthStyle.Embossed, RoundedCornerShape(16.dp), AlColors.card).padding(14.dp)) {
                Text(e.text, fontSize = 17.sp, lineHeight = 28.sp, color = AlColors.ink)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.count.toString() + " مرة", color = AlColors.ink3, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Text(com.almuslim.app.data.Strings.t("تعديل"), color = AlColors.gold, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clickable { onEdit(e) }.padding(8.dp))
                    Text(com.almuslim.app.data.Strings.t("حذف"), color = AlColors.red, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clickable { onDelete(e) }.padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun AdhkarIndex(
    onBack: () -> Unit,
    onOpen: (Adhkar.Category) -> Unit,
    onOpenLibrary: () -> Unit,
    mineCount: Int,
    onOpenMine: () -> Unit,
    onAddMine: () -> Unit,
    onManageMine: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val library = remember { com.almuslim.app.data.AdhkarLibrary.groups(context) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 96.dp)
    ) {
        // نفس هيدر باقي التطبيق بالظبط (زر الرجوع في نفس المكان والمقاس)
        ScreenHead(
            title = com.almuslim.app.data.Strings.t("الأذكار والأدعية"),
            iconRes = com.almuslim.app.R.drawable.ic_obj_adhkar,
            onBack = onBack
        )
        Spacer(Modifier.height(3.dp))
        Text(
            com.almuslim.app.data.Strings.t("اغتنم أوقاتك بالأذكار والأدعية المأثورة"),
            style = MaterialTheme.typography.labelMedium, color = AlColors.ink2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Adhkar.categories.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { category ->
                    CategoryCard(category, Modifier.weight(1f)) { onOpen(category) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
                .clickable { onOpenLibrary() }.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(com.almuslim.app.data.Strings.t("المزيد من الأذكار"), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                }
                Text("‹", fontSize = 18.sp, color = AlColors.ink3)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CategoryCard(category: Adhkar.Category, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .cardDepth(DepthStyle.Embossed, RoundedCornerShape(20.dp), AlColors.card)
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(AlColors.goldWash)
                .border(1.dp, AlColors.line2, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(categoryArt(category.id)),
                contentDescription = null,
                modifier = Modifier.size(42.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(category.title, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = AlColors.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(3.dp))
        Text(ar(category.items.size) + " ذكر", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.gold)
        Spacer(Modifier.height(2.dp))
        Text(category.hint, fontSize = 11.5.sp, color = AlColors.ink2, textAlign = TextAlign.Center)
    }
}

private fun categoryArt(id: String): Int = when (id) {
    "morning" -> com.almuslim.app.R.drawable.ic_adhkar_sabah
    "evening" -> com.almuslim.app.R.drawable.ic_adhkar_masa
    "prayer" -> com.almuslim.app.R.drawable.ic_adhkar_salah
    else -> com.almuslim.app.R.drawable.ic_adhkar_nawm
}

@Composable
private fun AdhkarReader(category: Adhkar.Category, onBack: () -> Unit) {
    val total = category.items.size
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var index by remember(category.id) {
        mutableStateOf(com.almuslim.app.data.AdhkarState.savedIndex(appContext, category.id))
    }
    var remaining by remember(category.id) {
        mutableStateOf(category.items.getOrNull(index)?.count ?: 0)
    }
    val rootView = androidx.compose.ui.platform.LocalView.current
    val audio = appContext.getSystemService(android.media.AudioManager::class.java)
    val clickOn = com.almuslim.app.data.Settings(appContext).adhkarClickOn(appContext)
    fun tick() {
        if (clickOn) com.almuslim.app.data.ClickSound.play(appContext)
        // مفيش اهتزاز مع الضغطات — الاهتزاز بس فى نهاية كل ذكر (هزتين)
    }
    fun goTo(i: Int) {
        index = i
        remaining = category.items.getOrNull(i)?.count ?: 0
        com.almuslim.app.data.AdhkarState.record(appContext, category.id, i, total)
    }
    val finished = index >= total
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 84.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenHead(title = category.title, iconRes = com.almuslim.app.R.drawable.ic_obj_adhkar, onBack = onBack, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(
                (if (finished) total else index + 1).toString() + " / " + total,
                fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)).background(AlColors.raised)) {
            Box(
                Modifier
                    .fillMaxWidth(if (total == 0) 0f else (if (finished) total else index).toFloat() / total)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(AlColors.gold)
            )
        }
        Spacer(Modifier.height(14.dp))
        if (finished) {
            Column(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(AlColors.card)
                    .border(1.dp, AlColors.line2, RoundedCornerShape(24.dp)).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(Modifier.size(88.dp).clip(CircleShape).background(AlColors.goldWash).border(1.dp, AlColors.gold, CircleShape), contentAlignment = Alignment.Center) {
                    Text("\u2713", fontSize = 40.sp, color = AlColors.gold, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(18.dp))
                Text(com.almuslim.app.data.Strings.t("تقبّل الله منك"), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Spacer(Modifier.height(6.dp))
                Text(com.almuslim.app.data.Strings.t("أتممت ") + category.title + " (" + total + " ذكر)", fontSize = 14.sp, color = AlColors.ink2, textAlign = TextAlign.Center)
                Spacer(Modifier.height(22.dp))
                GlossyButton(com.almuslim.app.data.Strings.t("إعادة من الأول"), { goTo(0) }, radius = 14)
                Spacer(Modifier.height(10.dp))
                GlossyButton(com.almuslim.app.data.Strings.t("رجوع للأذكار"), onBack, primary = false, radius = 14)
            }
        } else {
            val item = category.items[index]
            val progress = if (item.count == 0) 1f else (item.count - remaining).toFloat() / item.count
            Column(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(AlColors.card)
                    .border(1.dp, AlColors.line2, RoundedCornerShape(24.dp))
                    .clickable {
                        tick()
                        if (remaining > 1) {
                            remaining -= 1
                        } else {
                            // اهتزاز خفيف مرة واحدة عند الانتقال للذكر اللي بعده — بيتقفل من إعدادات الأذكار
                            if (com.almuslim.app.data.Settings(appContext).adhkarVibrate) {
                                com.almuslim.app.data.Haptics.strong(appContext)
                            }
                            goTo(index + 1)
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                    Column(Modifier.padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            item.text,
                            fontSize = if (item.text.length > 260) 22.sp else if (item.text.length > 120) 25.sp else 28.sp,
                            lineHeight = if (item.text.length > 260) 40.sp else if (item.text.length > 120) 45.sp else 50.sp,
                            color = AlColors.ink,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            style = TextStyle(textDirection = TextDirection.Rtl)
                        )
                        if (item.ref.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(item.ref, fontSize = 11.sp, lineHeight = 18.sp, color = AlColors.ink3.copy(alpha = 0.85f), fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, textAlign = TextAlign.Center)
                        }
                    }
                    }
                    // تلاشي سفلي بسيط يدل إن فيه باقي كلام وتحت، عشان ما يبانش سطر مقطوع
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(16.dp)
                            .background(Brush.verticalGradient(listOf(AlColors.card.copy(alpha = 0f), AlColors.card)))
                    )
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val w = 7.dp.toPx()
                        drawArc(AlColors.raised, 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                        drawArc(AlColors.gold, -90f, 360f * progress, false, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                    Text(remaining.toString(), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = AlColors.gold2)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (item.count > 1) "اضغط للعدّ · ${item.count} مرة" else com.almuslim.app.data.Strings.t("اضغط للانتقال للذكر التالي"),
                    style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlossyButton(com.almuslim.app.data.Strings.t("السابق"), { goTo(index - 1) }, Modifier.weight(1f).height(50.dp), primary = false, enabled = index > 0, radius = 14)
                GlossyButton(com.almuslim.app.data.Strings.t("تخطّي"), { goTo(index + 1) }, Modifier.weight(1f).height(50.dp), radius = 14)
            }
        }
    }
}


private data class BarItem(val label: String, val icon: Int, val action: () -> Unit)

@Composable
private fun AdhkarBar(openId: String?, onHome: () -> Unit, onSection: (String) -> Unit, onMine: () -> Unit, onMore: () -> Unit, modifier: Modifier = Modifier) {
    val sections = listOf(
        Triple("morning", com.almuslim.app.data.Strings.t("الصباح"), com.almuslim.app.R.drawable.ic_adhkar_sabah),
        Triple("evening", com.almuslim.app.data.Strings.t("المساء"), com.almuslim.app.R.drawable.ic_adhkar_masa),
        Triple("sleep", com.almuslim.app.data.Strings.t("النوم"), com.almuslim.app.R.drawable.ic_adhkar_nawm)
    )
    val items = mutableListOf(BarItem(com.almuslim.app.data.Strings.t("الرئيسية"), com.almuslim.app.R.drawable.ic_bar_home, onHome))
    sections.filter { it.first != openId }.forEach { sec ->
        items.add(BarItem(sec.second, sec.third, { onSection(sec.first) }))
    }
    items.add(BarItem(com.almuslim.app.data.Strings.t("المزيد"), 0, onMore))
    Surface(modifier = modifier.fillMaxWidth(), color = AlColors.card, shadowElevation = 12.dp) {
        Row(
            Modifier.fillMaxWidth().background(AlColors.card).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEach { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { item.action() }.padding(horizontal = 3.dp, vertical = 2.dp)
                ) {
                    if (item.icon == 0) {
                        Row(
                            modifier = Modifier.size(width = 28.dp, height = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(3.5f, 3.5f, 3.5f).forEachIndexed { i, r ->
                                if (i > 0) Spacer(Modifier.width(2.dp))
                                Box(
                                    Modifier.size(r.dp * 2).clip(CircleShape).background(
                                        Brush.verticalGradient(listOf(AlColors.gold2, AlColors.gold))
                                    )
                                )
                            }
                        }
                    } else {
                        Image(
                            painter = painterResource(item.icon),
                            contentDescription = item.label,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(item.label, style = MaterialTheme.typography.labelMedium, fontSize = 11.sp, color = AlColors.ink2)
                }
            }
        }
    }
}

@Composable
private fun GroupChapters(
    group: com.almuslim.app.data.AdhkarLibrary.Group,
    onBack: () -> Unit,
    onOpen: (Adhkar.Category) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 96.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackArrowButton(onBack)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(group.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Text(ar(group.chapters.size) + " باب · " + ar(group.items) + " ذكر", style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
        ) {
            group.chapters.forEachIndexed { i, ch ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(AlColors.line2))
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(ch) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ch.title, fontSize = 15.sp, color = AlColors.ink)
                        Text(ar(ch.items.size) + " ذكر", style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                    }
                    Text("‹", fontSize = 18.sp, color = AlColors.ink3)
                }
            }
        }
    }
}


/** شاشة «أذكاري» — بتتفتح من المسبحة. نفس إدارة وقراءة الأذكار الخاصة. */
@Composable
fun MyAdhkarScreen(onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var mine by remember { mutableStateOf(CustomAdhkar.load(context)) }
    var managing by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf<CustomAdhkar.Entry?>(null) }
    var adding by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Adhkar.Category?>(null) }
    fun update(list: List<CustomAdhkar.Entry>) { mine = list; CustomAdhkar.save(context, list) }
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            val cat = open
            if (cat != null) {
                AdhkarReader(cat, onBack = { open = null })
            } else {
                MineManager(
                    items = mine,
                    onBack = onClose,
                    onAdd = { adding = true },
                    onEdit = { editing = it },
                    onDelete = { e -> update(mine.filter { it.id != e.id }) },
                    onRead = { open = CustomAdhkar.category(mine) }
                )
            }
        }
        if (adding || editing != null) {
            val current = editing
            MineDialog(
                initial = current,
                onDismiss = { adding = false; editing = null },
                onSave = { text, count ->
                    if (current == null) update(mine + CustomAdhkar.Entry(System.currentTimeMillis(), text, count))
                    else update(mine.map { if (it.id == current.id) it.copy(text = text, count = count) else it })
                    adding = false; editing = null
                }
            )
        }
    }
}


@Composable
private fun GroupsScreen(onBack: () -> Unit, onOpenGroup: (com.almuslim.app.data.AdhkarLibrary.Group) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val library = remember { com.almuslim.app.data.AdhkarLibrary.groups(context) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 96.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackArrowButton(onBack)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(com.almuslim.app.data.Strings.t("المزيد من الأذكار"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AlColors.ink)
                Text(
                    ar(library.sumOf { it.chapters.size }) + " باب · " + ar(library.sumOf { it.items }) + " ذكر",
                    style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
        ) {
            library.forEachIndexed { i, g ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(AlColors.line2))
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenGroup(g) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(g.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                        Text(ar(g.chapters.size) + " باب · " + ar(g.items) + " ذكر", style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                    }
                    Text("‹", fontSize = 18.sp, color = AlColors.ink3)
                }
            }
        }
    }
}

private fun arText(n: Int): String =
    n.toString().map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")

@Composable
private fun adhkarArTime(hour24: Int, minute: Int): String {
    val h = if (hour24 % 12 == 0) 12 else hour24 % 12
    return h.toString() + ":" + minute.toString().padStart(2, '0') + (if (hour24 < 12) " ص" else " م")
}

/** إعدادات الأذكار لوحدها: مواعيد تذكير الصباح والمساء والنوم + صوت العدّ. */
@Composable
internal fun AdhkarSettingsScreen(onBack: (() -> Unit)? = null, title: String = "إعدادات الأذكار") {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings = remember { com.almuslim.app.data.Settings(context) }
    // حالة الإشعارات والمنبهات الدقيقة: لو مقفولة التذكير بيضيع من غير ما المستخدم يعرف
    var notifBlocked by remember { mutableStateOf(!com.almuslim.app.notify.AdhkarReminder.notificationsAllowed(context)) }
    var exactBlocked by remember { mutableStateOf(exactAlarmsBlocked(context)) }
    val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) {
        notifBlocked = !com.almuslim.app.notify.AdhkarReminder.notificationsAllowed(context)
        exactBlocked = exactAlarmsBlocked(context)
        com.almuslim.app.notify.AdhkarReminder.rescheduleAll(context)
    }
    val askPermissions: () -> Unit = {
        val needPerm = android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (needPerm) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        else {
            notifBlocked = !com.almuslim.app.notify.AdhkarReminder.notificationsAllowed(context)
            exactBlocked = exactAlarmsBlocked(context)
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 96.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                BackArrowButton(onBack)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                com.almuslim.app.data.Strings.t(title),
                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AlColors.ink
            )
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
        ) {
            // إشعار التسبيح مكانه «المزيد» — مش بيتكرر هنا
            com.almuslim.app.notify.AdhkarReminder.kinds.filter { it.key != "tasbeeh" }.forEachIndexed { i, kind ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(AlColors.line2))
                var on by remember { mutableStateOf(settings.adhkarOn(kind.key)) }
                var time by remember { mutableStateOf(settings.adhkarTime(kind.key, kind.defHour, kind.defMin)) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(kind.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                        Text(
                            if (on) "تذكير يومي الساعة " + adhkarArTime(time.first, time.second)
                            else com.almuslim.app.data.Strings.t("متوقف"),
                            style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                        )
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(10.dp))
                            .clickable {
                                android.app.TimePickerDialog(context, { _, h, m ->
                                    time = h to m
                                    settings.setAdhkarTime(kind.key, h, m)
                                    if (!on) { on = true; settings.setAdhkarOn(kind.key, true) }
                                    com.almuslim.app.notify.AdhkarReminder.schedule(context, settings, kind)
                                    askPermissions()
                                }, time.first, time.second, false).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text(adhkarArTime(time.first, time.second), fontSize = 13.sp, color = AlColors.gold, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(10.dp))
                    GlossySwitch(
                        checked = on,
                        onCheckedChange = {
                            on = it
                            settings.setAdhkarOn(kind.key, it)
                            com.almuslim.app.notify.AdhkarReminder.schedule(context, settings, kind)
                            if (it) askPermissions()
                        }
                    )
                }
            }
        }
        if (notifBlocked || exactBlocked) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AlColors.goldWash)
                    .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp))
                    .clickable {
                        if (notifBlocked) openAppNotificationSettings(context) else openExactAlarmSettings(context)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    if (notifBlocked)
                        "الإشعارات مقفولة لتطبيق المسلم — التذكيرات مش هتوصلك. اضغط هنا لفتح الإعدادات"
                    else
                        "«المنبهات والتذكيرات» مقفولة — التذكير ممكن يتأخر. اضغط هنا لفتح الإعدادات",
                    fontSize = 13.sp, color = AlColors.ink
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        // الصلاة على النبي ﷺ: مفتاح + عدد مرات فى اليوم، والتنبيهات موزّعة على اليوم
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            var salawatOn by remember { mutableStateOf(settings.salawatOn) }
            var perDay by remember { mutableStateOf(settings.salawatPerDay) }
            Column(Modifier.weight(1f)) {
                Text(
                    com.almuslim.app.data.Strings.t("الصلاة على النبي ﷺ"),
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink
                )
                Text(
                    if (salawatOn) arText(perDay) + " " + com.almuslim.app.data.Strings.t("مرات في اليوم")
                    else com.almuslim.app.data.Strings.t("متوقف"),
                    style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                )
            }
            if (salawatOn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(9.dp))
                            .clickable {
                                perDay = (perDay - 1).coerceAtLeast(1)
                                settings.salawatPerDay = perDay
                                com.almuslim.app.notify.SalawatReminder.reschedule(context, settings)
                            },
                        contentAlignment = Alignment.Center
                    ) { Text("−", fontSize = 16.sp, color = AlColors.gold, fontWeight = FontWeight.Bold) }
                    Text(
                        arText(perDay), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.ink,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Box(
                        Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(AlColors.goldWash)
                            .border(1.dp, AlColors.line2, RoundedCornerShape(9.dp))
                            .clickable {
                                perDay = (perDay + 1).coerceAtMost(20)
                                settings.salawatPerDay = perDay
                                com.almuslim.app.notify.SalawatReminder.reschedule(context, settings)
                            },
                        contentAlignment = Alignment.Center
                    ) { Text("+", fontSize = 16.sp, color = AlColors.gold, fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.width(10.dp))
            }
            GlossySwitch(
                checked = salawatOn,
                onCheckedChange = {
                    salawatOn = it
                    settings.salawatOn = it
                    com.almuslim.app.notify.SalawatReminder.reschedule(context, settings)
                }
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            var clickOn by remember { mutableStateOf(settings.adhkarClickOn(context)) }
            Column(Modifier.weight(1f)) {
                Text(com.almuslim.app.data.Strings.t("الصوت"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                Text(
                    if (clickOn) com.almuslim.app.data.Strings.t("مفعّل") else com.almuslim.app.data.Strings.t("متوقف"),
                    style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                )
            }
            GlossySwitch(
                checked = clickOn,
                onCheckedChange = {
                    clickOn = it
                    settings.adhkarClick = if (it) "on" else "off"
                    if (it) com.almuslim.app.data.ClickSound.play(context)
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AlColors.card)
                .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            var vib by remember { mutableStateOf(settings.adhkarVibrate) }
            Column(Modifier.weight(1f)) {
                Text(com.almuslim.app.data.Strings.t("الاهتزاز"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                Text(
                    if (vib) com.almuslim.app.data.Strings.t("مفعّل") else com.almuslim.app.data.Strings.t("متوقف"),
                    style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                )
            }
            GlossySwitch(checked = vib, onCheckedChange = { vib = it; settings.adhkarVibrate = it })
        }
    }
}

/* ---------- حالة الإشعارات والمنبهات الدقيقة (تذكيرات الأذكار) ---------- */

internal fun exactAlarmsBlocked(context: android.content.Context): Boolean {
    if (android.os.Build.VERSION.SDK_INT < 31) return false
    val am = context.getSystemService(android.content.Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return false
    return !am.canScheduleExactAlarms()
}

internal fun openAppNotificationSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

internal fun openExactAlarmSettings(context: android.content.Context) {
    if (android.os.Build.VERSION.SDK_INT < 31) return
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                android.net.Uri.parse("package:" + context.packageName)
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
