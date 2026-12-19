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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.almuslim.app.radio.PodcastEpisode
import com.almuslim.app.radio.PodcastFeed
import com.almuslim.app.radio.PodcastShow
import com.almuslim.app.radio.RadioPlayback
import com.almuslim.app.radio.podcastShows

private fun arNum(n: Int): String =
    n.toString().map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

/** شاشة البودكاست: قائمة السلاسل، وكل سلسلة بحلقاتها. */
@Composable
fun PodcastScreen(onBack: () -> Unit, onSelectTab: ((AlTab) -> Unit)? = null) {
    val context = LocalContext.current
    var openShow by remember { mutableStateOf<PodcastShow?>(null) }
    val shows = remember { podcastShows(context) }
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = if (onSelectTab != null) 84.dp else 32.dp)
            ) {
                ScreenHead(
                    title = com.almuslim.app.data.Strings.t("بودكاست"),
                    iconRes = com.almuslim.app.R.drawable.ic_obj_podcast,
                    onBack = onBack
                )
                Spacer(Modifier.height(16.dp))
                shows.forEach { show ->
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
                            Modifier.size(40.dp).clip(CircleShape).background(AlColors.goldWash),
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
            openShow?.let { show ->
                AlertDialog(
                    onDismissRequest = { RadioPlayback.stop(context); openShow = null },
                    containerColor = AlColors.sheet,
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { RadioPlayback.stop(context); openShow = null }) {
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
            if (onSelectTab != null) AlBottomBar(AlTab.Home, onSelectTab, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** حلقات السلسلة: بتتنزّل من ملف RSS لما تفتح، ومتجمّعة بالسلاسل لو السلسلة كده. */
@Composable
internal fun PodcastBody(show: PodcastShow, onPlay: (PodcastEpisode) -> Unit, scrollStart: Int = 0) {
    var episodes by remember(show.id) { mutableStateOf(PodcastFeed.cached(show)) }
    LaunchedEffect(show.id) {
        if (episodes == null) {
            episodes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PodcastFeed.episodesFor(show) }
        }
    }
    val list = episodes
    val context = androidx.compose.ui.platform.LocalContext.current
    fun isPlaying(e: PodcastEpisode): Boolean =
        RadioPlayback.playing && RadioPlayback.station.urls.firstOrNull() == e.url
    Column(
        Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState(scrollStart)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            list == null -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    com.almuslim.app.data.Strings.t("جارى التحميل"),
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
            show.series -> {
                var n = 0
                PodcastFeed.grouped(list, show.seriesOrder).forEach { pair ->
                    val seriesName = pair.first
                    val eps = pair.second
                    if (seriesName.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            seriesName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AlColors.gold,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    eps.forEach { episode ->
                        n += 1
                        EpisodeRow(episode, n, isPlaying(episode)) {
                            if (isPlaying(episode)) RadioPlayback.stop(context) else onPlay(episode)
                        }
                    }
                }
            }
            else -> list.forEachIndexed { index, episode ->
                EpisodeRow(episode, episode.number ?: (index + 1), isPlaying(episode)) {
                    if (isPlaying(episode)) RadioPlayback.stop(context) else onPlay(episode)
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: PodcastEpisode, number: Int, playing: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (playing) AlColors.goldWash else AlColors.card)
            .border(if (playing) 1.5.dp else 1.dp, if (playing) AlColors.gold else AlColors.line, RoundedCornerShape(12.dp))
            .clickable { onToggle() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(arNum(number), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlColors.gold2)
        Spacer(Modifier.width(10.dp))
        Text(
            episode.title, fontSize = 13.5.sp, modifier = Modifier.weight(1f), maxLines = 2,
            color = AlColors.ink, fontWeight = if (playing) FontWeight.Bold else FontWeight.Normal
        )
        if (playing) {
            Text(
                com.almuslim.app.data.Strings.t("شغّالة"),
                fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = AlColors.gold
            )
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            if (playing) AlIcons.pause else AlIcons.play,
            contentDescription = if (playing) com.almuslim.app.data.Strings.t("إيقاف") else com.almuslim.app.data.Strings.t("تشغيل"),
            tint = if (playing) AlColors.gold else AlColors.ink3,
            modifier = Modifier.size(18.dp)
        )
    }
    Spacer(Modifier.height(6.dp))
}
