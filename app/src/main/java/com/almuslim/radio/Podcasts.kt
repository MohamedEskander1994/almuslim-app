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
    val filter: String = "",
    /** الحلقات متجمّعة في سلاسل (زي «سلسلة رحلة الخلود»). */
    val series: Boolean = false,
    /** ترتيب السلاسل من اللوحة: أسماء بالترتيب، اللي مش مذكور بييجي بعدهم. */
    val seriesOrder: List<String> = emptyList()
)

/** حلقة واحدة جوه السلسلة. */
internal data class PodcastEpisode(
    val title: String,
    val url: String,
    val number: Int? = null
)

/** السلاسل المضمّنة (تظهر لو اللوحة ما فيهاش بودكاست). */
internal val builtinPodcastShows = listOf(
    PodcastShow(
        id = "alaa_seerah",
        name = com.almuslim.app.data.Strings.t("السيرة النبوية · الشيخ علاء حامد"),
        badge = com.almuslim.app.data.Strings.t("س"),
        feed = "https://anchor.fm/s/1022903e4/podcast/rss",
        filter = "السيرة النبوية"
    ),
    PodcastShow(
        id = "fahem",
        name = com.almuslim.app.data.Strings.t("فاهم · هلال السيد"),
        badge = com.almuslim.app.data.Strings.t("ف"),
        feed = "https://feeds.simplecast.com/flyig0Ev",
        series = true
    ),
    PodcastShow(
        id = "mukhtasar",
        name = com.almuslim.app.data.Strings.t("المختصر في تفسير القرآن الكريم"),
        badge = com.almuslim.app.data.Strings.t("م"),
        feed = "https://anchor.fm/s/fbad4c00/podcast/rss"
    ),
    PodcastShow(
        id = "amjad",
        name = com.almuslim.app.data.Strings.t("الشيخ أمجد سمير"),
        badge = com.almuslim.app.data.Strings.t("أ"),
        feed = "https://anchor.fm/s/105b13b94/podcast/rss",
        series = true
    ),
    PodcastShow(
        id = "samir",
        name = com.almuslim.app.data.Strings.t("الشيخ سمير مصطفى"),
        badge = com.almuslim.app.data.Strings.t("س"),
        feed = "https://storage.googleapis.com/cvsender/cv/podcast_feed.xml",
        series = true
    )
)

/** بودكاست الشاشة: من اللوحة لو فيه، وإلا المضمّن. */
internal var podcastShowsOverride: List<PodcastShow>? = null

internal fun podcastShows(context: android.content.Context): List<PodcastShow> {
    podcastShowsOverride?.let { return it }
    val cfg = com.almuslim.app.data.AppConfig.podcasts(context)
    if (cfg.isEmpty()) return builtinPodcastShows
    return cfg.filter { it.on }.map {
        PodcastShow(
            it.id, it.name, it.badge, it.feed, it.filter, it.series,
            it.seriesOrder.split(',').map { x -> x.trim() }.filter { x -> x.isNotEmpty() }
        )
    }
}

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

    /** اسم السلسلة من عنوان الحلقة، أو "" لو الحلقة مش جوه سلسلة. */
    fun seriesOf(title: String): String {
        Regex("سلسلة\\s*\\(?\\s*([^\\)\\-|]+)").find(title)?.let {
            val name = it.groupValues[1].trim().trim('(', ')', '-', '|', ' ').trimEnd('0','1','2','3','4','5','6','7','8','9',' ','-','_')
            if (name.isNotEmpty()) return name
        }
        // «السيرة النبوية _(01- …)»: اسم السلسلة قبل الشرطة السفلية
        Regex("^(.{3,40}?)\\s*_\\(\\s*\\d").find(title)?.let {
            val name = it.groupValues[1].trim().trimEnd('_', '-', '–', ' ')
            if (name.isNotEmpty()) return name
        }
        // سلاسل الشيخ أمجد سمير: الاسم في آخر العنوان بعد «|»
        val tail = title.substringAfterLast('|').trim().trim('\u2069', '\u200e', '\u2068', ' ')
        val known = listOf("قدوتكِ", "قدوتك", "اهدنا", "وتزودوا", "الشفا")
        known.forEach { k -> if (tail == k || title.contains(k)) return k }
        return ""
    }

    /** الحلقات مجمّعة بالسلاسل: (اسم السلسلة، حلقاتها). الحلقات المتفرقة بتبقى في الاخر. */
    fun grouped(episodes: List<PodcastEpisode>, seriesOrder: List<String> = emptyList()): List<Pair<String, List<PodcastEpisode>>> {
        val order = LinkedHashMap<String, MutableList<PodcastEpisode>>()
        episodes.forEach { ep ->
            val name = seriesOf(ep.title)
            order.getOrPut(name) { ArrayList() }.add(ep)
        }
        val out = ArrayList<Pair<String, List<PodcastEpisode>>>()
        order.filterKeys { it.isNotEmpty() }
            .toList()
            .sortedWith(
                compareBy(
                    { (k, _) -> seriesOrder.indexOf(k).let { if (it < 0) Int.MAX_VALUE else it } },
                    { (_, list) -> -list.size }
                )
            )
            .forEach { (k, v) -> out.add(k to v.sortedBy { inSeriesIndex(it.title) ?: showIndex(it.title) ?: Int.MAX_VALUE }) }
        order[""]?.let { if (it.isNotEmpty()) out.add("" to it.sortedByDescending { showIndex(it.title) ?: Int.MIN_VALUE }) }
        return out
    }

    /** رقم الحلقة جوه السلسلة: «(1)» في العنوان. */
    fun inSeriesIndex(title: String): Int? =
        Regex("\\(\\s*(\\d+)\\s*\\)").find(title)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("_\\(\\s*0*(\\d+)").find(title)?.groupValues?.get(1)?.toIntOrNull()

    /** رقم الحلقة في البودكاست نفسه (زي «فاهم 94»). */
    fun showIndex(title: String): Int? =
        Regex("فاهم\\s*(\\d{1,3})").find(title)?.groupValues?.get(1)?.toIntOrNull()

    /** بينضّف العنوان: يشيل وسم السلسلة والرموز، ويطلع رقم الحلقة. */
    fun tidy(episode: PodcastEpisode): PodcastEpisode {
        val tag = Regex("السيرة النبوية\\s*\\)?\\s*\\(?\\s*(\\d+)")
        val number = tag.find(episode.title)?.groupValues?.get(1)?.toIntOrNull() ?: episode.number
        var text = episode.title.substringBefore("السيرة النبوية").trim().trimEnd('_', '-', '–', '(', ')', ' ')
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
