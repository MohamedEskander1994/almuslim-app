package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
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
import com.almuslim.app.radio.PodcastEpisode
import com.almuslim.app.radio.PodcastFeed
import com.almuslim.app.radio.PodcastShow
import com.almuslim.app.radio.RadioGroup
import com.almuslim.app.radio.RadioPlayback
import com.almuslim.app.radio.podcastShows
import com.almuslim.app.radio.radioStations

@Composable
fun RadioScreen(onBack: () -> Unit, onSelectTab: ((AlTab) -> Unit)? = null) {
    val controller = RadioPlayback
    val context = LocalContext.current
    var openShow by remember { mutableStateOf<PodcastShow?>(null) }
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = if (onSelectTab != null) 84.dp else 32.dp)
            ) {
                ScreenHead(title = com.almuslim.app.data.Strings.t("الإذاعة"), iconRes = com.almuslim.app.R.drawable.ic_obj_radio, onBack = onBack)
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(AlColors.card)
                        .border(1.dp, AlColors.line2, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(if (controller.playing) AlColors.goldWash else AlColors.raised)
                            .border(1.dp, if (controller.playing) AlColors.gold else AlColors.line2, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(com.almuslim.app.R.drawable.ic_obj_radio),
                            contentDescription = null,
                            modifier = Modifier.size(60.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(controller.station.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AlColors.ink, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        controller.status,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            controller.playing -> AlColors.gold2
                            controller.error != null -> AlColors.red
                            else -> AlColors.ink3
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    GlossyButton(
                        text = if (controller.playing || controller.loading) com.almuslim.app.data.Strings.t("إيقاف البث") else com.almuslim.app.data.Strings.t("تشغيل البث"),
                        onClick = { controller.toggle(context) },
                        radius = 999,
                        trailing = {
                            Icon(
                                if (controller.playing || controller.loading) AlIcons.pause else AlIcons.play,
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color(0xFF241A06),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(AlIcons.volume, contentDescription = com.almuslim.app.data.Strings.t("الصوت"), tint = AlColors.ink3, modifier = Modifier.size(15.dp))
                        Slider(
                            value = controller.volume,
                            onValueChange = { controller.applyVolume(context, it) },
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                    }
                }
                controller.error?.let { message ->
                    Spacer(Modifier.height(12.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AlColors.card)
                            .border(1.dp, AlColors.red.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(message, fontSize = 13.sp, color = AlColors.red, lineHeight = 22.sp)
                        Spacer(Modifier.height(10.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(AlColors.goldWash)
                                .border(1.dp, AlColors.line2, RoundedCornerShape(10.dp))
                                .clickable { controller.start(context) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(com.almuslim.app.data.Strings.t("جرّب تاني"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlColors.gold2)
                        }
                    }
                }
                val stations = remember { com.almuslim.app.radio.radioStationsFor(context) }
                RadioGroup.entries.forEach { group ->
                    Spacer(Modifier.height(18.dp))
                    Text(group.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                    Spacer(Modifier.height(8.dp))
                    if (group == RadioGroup.Podcast) {
                        podcastShows.forEach { show ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AlColors.card)
                                    .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                                    .clickable { openShow = show }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(38.dp).clip(CircleShape).background(AlColors.goldWash),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(show.badge, fontWeight = FontWeight.Bold, color = AlColors.gold2)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(show.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                                    Text(
                                        com.almuslim.app.data.Strings.t("حلقات صوتية"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AlColors.ink3
                                    )
                                }
                                Icon(AlIcons.play, contentDescription = null, tint = AlColors.gold2, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    stations.filter { it.group == group }.forEach { station ->
                        val selected = station.id == controller.station.id
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) AlColors.goldWash else AlColors.card)
                                .border(1.dp, if (selected) AlColors.line2 else AlColors.line, RoundedCornerShape(14.dp))
                                .clickable { controller.selectAndPlay(context, station) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(AlColors.goldWash),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(station.badge, fontWeight = FontWeight.Bold, color = AlColors.gold2)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(station.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                                Text(
                                    if (station.group == RadioGroup.Tilawat) "تلاوة متواصلة" else "بث مباشر",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AlColors.ink3
                                )
                            }
                            if (selected && controller.playing) {
                                Text(com.almuslim.app.data.Strings.t("شغالة"), style = MaterialTheme.typography.labelMedium, color = AlColors.gold2)
                            } else if (selected && controller.loading) {
                                Text(com.almuslim.app.data.Strings.t("بيحمّل…"), style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            openShow?.let { show ->
                AlertDialog(
                    onDismissRequest = { openShow = null },
                    containerColor = AlColors.card,
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { openShow = null }) {
                            Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold)
                        }
                    },
                    title = { Text(show.name, color = AlColors.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
                    text = {
                        PodcastBody(show, onPlay = { episode ->
                            RadioPlayback.playEpisode(context, show, episode)
                            openShow = null
                        })
                    }
                )
            }
            if (onSelectTab != null) AlBottomBar(AlTab.Radio, onSelectTab, Modifier.align(Alignment.BottomCenter))
        }
    }
}

private fun arNum(n: Int): String =
    n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

/** حلقات السلسلة: بتتنزّل من ملف RSS لما تفتح. */
@Composable
internal fun PodcastBody(show: PodcastShow, onPlay: (PodcastEpisode) -> Unit, scrollStart: Int = 0) {
    var episodes by remember(show.id) { mutableStateOf(PodcastFeed.cached(show)) }
    LaunchedEffect(show.id) {
        if (episodes == null) {
            episodes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PodcastFeed.episodesFor(show) }
        }
    }
    val list = episodes
    Column(
        Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState(scrollStart)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            list == null -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    com.almuslim.app.data.Strings.t("بيجيب الحلقات…"),
                    style = MaterialTheme.typography.labelMedium,
                    color = AlColors.ink3
                )
                Spacer(Modifier.height(10.dp))
            }
            list.isEmpty() -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    com.almuslim.app.data.Strings.t("مش قادر أجيب الحلقات دلوقتي. جرّب تاني."),
                    fontSize = 13.sp,
                    color = AlColors.ink3,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
            }
            else -> list.forEachIndexed { index, episode ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (episode.url == RadioPlayback.station.urls.firstOrNull() && RadioPlayback.station.id.startsWith("ep:")) AlColors.goldWash else AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(12.dp))
                        .clickable { onPlay(episode) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        arNum(episode.number ?: (index + 1)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlColors.gold2
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        episode.title,
                        fontSize = 13.5.sp,
                        color = AlColors.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    Icon(AlIcons.play, contentDescription = null, tint = AlColors.ink3, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
