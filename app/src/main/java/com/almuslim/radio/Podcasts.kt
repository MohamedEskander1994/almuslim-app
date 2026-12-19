package com.almuslim.app.radio

import java.net.HttpURLConnection
import java.net.URL

/** سلسلة صوتية (بودكاست): اسمها وملف RSS بتاعها. */
internal data class PodcastShow(
    val id: String,
    val name: String,
    val badge: String,
    val feed: String,
    /** لو مش فاضي، بنعرض الحلقات اللي عنوانها فيه بس (سلسلة جوه فيد فيه أكتر من سلسلة). */
    val filter: String = ""
)

/** حلقة واحدة جوه السلسلة. */
internal data class PodcastEpisode(
    val title: String,
    val url: String,
    val number: Int? = null
)

internal val podcastShows = listOf(
    PodcastShow(
        id = "alaa_seerah",
        name = com.almuslim.app.data.Strings.t("السيرة النبوية · الشيخ علاء حامد"),
        badge = com.almuslim.app.data.Strings.t("س"),
        feed = "https://anchor.fm/s/1022903e4/podcast/rss",
        filter = "السيرة النبوية"
    )
)

/**
 * قراءة حلقات البودكاست من ملف RSS.
 * الـloader بيتستبدل في الاختبارات بحلقات ثابتة عشان الرندر ما يحتاجش نت.
 */
internal object PodcastFeed {

    var loader: (String) -> List<PodcastEpisode> = { fetch(it) }

    /** حلقات اتقرت قبل كده: بتظهر على طول من غير ما نستنى النت. */
    private val cache = mutableMapOf<String, List<PodcastEpisode>>()

    fun cached(show: PodcastShow): List<PodcastEpisode>? = cache[show.id]

    fun episodes(feed: String): List<PodcastEpisode> = runCatching { loader(feed) }.getOrDefault(emptyList())

    /** حلقات سلسلة معيّنة: مفلترة ومترتبة ورقّامها مستخرجة من العنوان. */
    fun episodesFor(show: PodcastShow): List<PodcastEpisode> {
        val all = episodes(show.feed)
        val result = if (show.filter.isBlank()) all
        else all.filter { it.title.contains(show.filter) }
            .map { tidy(it) }
            .sortedWith(compareBy({ it.number ?: Int.MAX_VALUE }, { it.title }))
        cache[show.id] = result
        return result
    }

    /** بينضّف العنوان: يشيل وسم السلسلة والرموز، ويطلع رقم الحلقة. */
    fun tidy(episode: PodcastEpisode): PodcastEpisode {
        val tag = Regex("السيرة النبوية\\s*\\(?\\s*(\\d+)")
        val number = tag.find(episode.title)?.groupValues?.get(1)?.toIntOrNull() ?: episode.number
        var text = episode.title.replace(Regex("\\s*[_–-]*\\s*\\(?\\s*السيرة النبوية\\s*\\(?\\s*\\d+\\s*\\)?\\s*\\)?\\s*$"), " ")
        text = text.filter { it.isLetterOrDigit() || it == ' ' || it in "،؟!:.-" }
            .replace(Regex("\\s+"), " ")
            .trim()
        if (text.isEmpty()) text = episode.title
        return episode.copy(title = text, number = number)
    }

    private fun fetch(feedUrl: String): List<PodcastEpisode> {
        val conn = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AlMuslim/2.0.3 (Android)")
        }
        return try {
            val xml = conn.inputStream.bufferedReader().use { it.readText() }
            parse(xml)
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    fun parse(xml: String): List<PodcastEpisode> =
        Regex("<item>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL)).findAll(xml).mapNotNull { m ->
            val item = m.groupValues[1]
            val title = Regex("<title>(.*?)</title>", setOf(RegexOption.DOT_MATCHES_ALL)).find(item)?.groupValues?.get(1)
            val url = Regex("<enclosure[^>]*?url=\"([^\"]+)\"").find(item)?.groupValues?.get(1)
                ?: Regex("<media:content[^>]*?url=\"([^\"]+)\"").find(item)?.groupValues?.get(1)
            if (title == null || url == null) null
            else PodcastEpisode(clean(title), url.replace("&amp;", "&"))
        }.toList()

    private fun clean(raw: String): String = raw
        .replace("<![CDATA[", "")
        .replace("]]>", "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("<[^>]+>"), "")
        .trim()
}
