package com.almuslim.app.radio

import java.net.HttpURLConnection
import java.net.URL

/** سلسلة صوتية (بودكاست): اسمها وملف RSS بتاعها. */
internal data class PodcastShow(
    val id: String,
    val name: String,
    val badge: String,
    val feed: String
)

/** حلقة واحدة جوه السلسلة. */
internal data class PodcastEpisode(
    val title: String,
    val url: String
)

internal val podcastShows = listOf(
    PodcastShow("seerah", com.almuslim.app.data.Strings.t("عيش السيرة"), com.almuslim.app.data.Strings.t("س"), "https://anchor.fm/s/be463ea8/podcast/rss"),
    PodcastShow("khalid", com.almuslim.app.data.Strings.t("حسنة · سيرة خالد بن الوليد"), com.almuslim.app.data.Strings.t("ح"), "https://anchor.fm/s/f8c025f8/podcast/rss"),
    PodcastShow("badr", com.almuslim.app.data.Strings.t("تفسير آيات · الشيخ عبد الرزاق البدر"), com.almuslim.app.data.Strings.t("ت"), "https://anchor.fm/s/11b1ac6f8/podcast/rss"),
    PodcastShow("emadi", com.almuslim.app.data.Strings.t("القرآن الكريم · الشيخ أنس العمادي"), com.almuslim.app.data.Strings.t("ق"), "https://feeds.simplecast.com/98HM_SvO"),
    PodcastShow("basit_pod", com.almuslim.app.data.Strings.t("القرآن الكريم · عبد الباسط عبد الصمد"), com.almuslim.app.data.Strings.t("ع"), "https://feeds.redcircle.com/e2da2026-7649-4754-9b48-0f67f718fabb")
)

/**
 * قراءة حلقات البودكاست من ملف RSS.
 * الـloader بيتستبدل في الاختبارات بحلقات ثابتة عشان الرندر ما يحتاجش نت.
 */
internal object PodcastFeed {

    var loader: (String) -> List<PodcastEpisode> = { fetch(it) }

    fun episodes(feed: String): List<PodcastEpisode> = runCatching { loader(feed) }.getOrDefault(emptyList())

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
