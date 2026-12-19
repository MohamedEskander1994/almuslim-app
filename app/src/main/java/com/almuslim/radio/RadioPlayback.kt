package com.almuslim.app.radio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.almuslim.app.MainActivity

internal enum class RadioGroup(val label: String) {
    Idhaat(com.almuslim.app.data.Strings.t("الإذاعة")),
    Qanawat(com.almuslim.app.data.Strings.t("القنوات")),
    Tilawat(com.almuslim.app.data.Strings.t("التلاوات")),
    Podcast(com.almuslim.app.data.Strings.t("بودكاست"))
}

internal data class RadioStation(
    val id: String,
    val name: String,
    val badge: String,
    val group: RadioGroup,
    val urls: List<String>
)

private const val UA = "AlMuslim/2.0.3 (Android)"

internal val radioStations = listOf(
    RadioStation("cairo", com.almuslim.app.data.Strings.t("إذاعة القرآن الكريم من القاهرة"), com.almuslim.app.data.Strings.t("ق"), RadioGroup.Idhaat, listOf(
        "https://stream.surfernetwork.com/tv0x28xvyc9uv",
        "https://stream.zeno.fm/tv0x28xvyc9uv"
    )),
    RadioStation("sharjah", com.almuslim.app.data.Strings.t("إذاعة القرآن الكريم من الشارقة"), com.almuslim.app.data.Strings.t("ش"), RadioGroup.Idhaat, listOf(
        "https://l3.itworkscdn.net/smcquranlive/quranradiolive/icecast.audio"
    )),
    RadioStation("hussary", com.almuslim.app.data.Strings.t("الشيخ محمود خليل الحصري"), com.almuslim.app.data.Strings.t("ح"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/mahmoud_khalil_alhussary",
        "https://backup.qurango.net/radio/mahmoud_khalil_alhussary"
    )),
    RadioStation("minshawi", com.almuslim.app.data.Strings.t("الشيخ محمد صديق المنشاوي"), "م", RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/mohammed_siddiq_alminshawi",
        "https://backup.qurango.net/radio/mohammed_siddiq_alminshawi"
    )),
    RadioStation("minshawi_mojawwad", com.almuslim.app.data.Strings.t("المنشاوي · مجوّد"), "م", RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/mohammed_siddiq_alminshawi_mojawwad"
    )),
    RadioStation("ismail", com.almuslim.app.data.Strings.t("الشيخ مصطفى إسماعيل"), "ص", RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/mustafa_ismail",
        "https://backup.qurango.net/radio/mustafa_ismail"
    )),
    RadioStation("banna", com.almuslim.app.data.Strings.t("الشيخ محمود علي البنا"), com.almuslim.app.data.Strings.t("ب"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/mahmoud_ali__albanna"
    )),
    RadioStation("basit", com.almuslim.app.data.Strings.t("الشيخ عبدالباسط عبدالصمد"), com.almuslim.app.data.Strings.t("ع"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/abdulbasit_abdulsamad",
        "https://qurango.net/radio/abdulbasit_abdulsamad_mojawwad"
    )),
    RadioStation("maher", com.almuslim.app.data.Strings.t("الشيخ ماهر المعيقلي"), com.almuslim.app.data.Strings.t("م"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/maher_almuaiqly",
        "https://backup.qurango.net/radio/maher_almuaiqly"
    )),
    RadioStation("maher_mojawwad", com.almuslim.app.data.Strings.t("ماهر المعيقلي · مجوّد"), "م", RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/maher_almuaiqly_mojawwad"
    )),
    RadioStation("sudais", com.almuslim.app.data.Strings.t("الشيخ عبدالرحمن السديس"), com.almuslim.app.data.Strings.t("س"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/abdulrahman_alsudaes",
        "https://backup.qurango.net/radio/abdulrahman_alsudaes"
    )),
    RadioStation("shuraim", com.almuslim.app.data.Strings.t("الشيخ سعود الشريم"), com.almuslim.app.data.Strings.t("ش"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/saud_alshuraim",
        "https://backup.qurango.net/radio/saud_alshuraim"
    )),
    RadioStation("dosari", com.almuslim.app.data.Strings.t("الشيخ ياسر الدوسري"), com.almuslim.app.data.Strings.t("ي"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/yasser_aldosari",
        "https://backup.qurango.net/radio/yasser_aldosari"
    )),
    RadioStation("afasy", com.almuslim.app.data.Strings.t("الشيخ مشاري العفاسي"), com.almuslim.app.data.Strings.t("م"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/mishary_alafasi",
        "https://backup.qurango.net/radio/mishary_alafasi"
    )),
    RadioStation("huthaifi", com.almuslim.app.data.Strings.t("الشيخ علي الحذيفي"), com.almuslim.app.data.Strings.t("ح"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/ali_alhuthaifi",
        "https://backup.qurango.net/radio/ali_alhuthaifi"
    )),
    RadioStation("jaber", com.almuslim.app.data.Strings.t("الشيخ علي جابر"), com.almuslim.app.data.Strings.t("ج"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/ali_jaber",
        "https://backup.qurango.net/radio/ali_jaber"
    )),
    RadioStation("abbad", com.almuslim.app.data.Strings.t("الشيخ فارس عباد"), com.almuslim.app.data.Strings.t("ف"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/fares_abbad",
        "https://backup.qurango.net/radio/fares_abbad"
    )),
    RadioStation("qatami", com.almuslim.app.data.Strings.t("الشيخ ناصر القطامي"), com.almuslim.app.data.Strings.t("ن"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/nasser_alqatami",
        "https://backup.qurango.net/radio/nasser_alqatami"
    )),
    RadioStation("budair", com.almuslim.app.data.Strings.t("الشيخ صلاح البدير"), com.almuslim.app.data.Strings.t("ص"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/salah_albudair",
        "https://backup.qurango.net/radio/salah_albudair"
    )),
    RadioStation("tarabulsi", com.almuslim.app.data.Strings.t("الشيخ أحمد خضر الطرابلسي"), com.almuslim.app.data.Strings.t("أ"), RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/ahmad_khader_altarabulsi",
        "https://backup.qurango.net/radio/ahmad_khader_altarabulsi"
    )),
    RadioStation("hussary_mojawwad", com.almuslim.app.data.Strings.t("الحصري · مجوّد"), "ح", RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/mahmoud_khalil_alhussary_mojawwad",
        "https://backup.qurango.net/radio/mahmoud_khalil_alhussary_mojawwad"
    )),
    RadioStation("basit_mojawwad", com.almuslim.app.data.Strings.t("عبدالباسط · مجوّد"), "ع", RadioGroup.Tilawat, listOf(
        "https://qurango.net/radio/abdulbasit_abdulsamad_mojawwad",
        "https://backup.qurango.net/radio/abdulbasit_abdulsamad_mojawwad"
    )),
    RadioStation("makkah", com.almuslim.app.data.Strings.t("قناة القرآن الكريم · الحرم المكي"), com.almuslim.app.data.Strings.t("ك"), RadioGroup.Qanawat, listOf(
        "https://cdn-globecast.akamaized.net/live/eds/saudi_quran/hls_roku/index.m3u8"
    )),
    RadioStation("tarateel", com.almuslim.app.data.Strings.t("إذاعة الترتيل المتواصل"), com.almuslim.app.data.Strings.t("ت"), RadioGroup.Qanawat, listOf(
        "https://qurango.net/radio/tarateel",
        "https://backup.qurango.net/radio/tarateel"
    )),
    RadioStation("tafseer", com.almuslim.app.data.Strings.t("إذاعة التفسير"), com.almuslim.app.data.Strings.t("ف"), RadioGroup.Qanawat, listOf(
        "https://qurango.net/radio/tafseer",
        "https://backup.qurango.net/radio/tafseer"
    )),
    RadioStation("sunnah", com.almuslim.app.data.Strings.t("قناة السنة النبوية"), com.almuslim.app.data.Strings.t("س"), RadioGroup.Qanawat, listOf(
        "https://cdn-globecast.akamaized.net/live/eds/saudi_sunnah/hls_roku/index.m3u8"
    ))
)

/**
 * المحطات اللي تظهر في الشاشة: من اللوحة لو فيها محطات منشورة،
 * وإلا المحطات المضمّنة زي ما هي.
 */
internal fun radioStationsFor(context: android.content.Context): List<RadioStation> {
    val cfg = com.almuslim.app.data.AppConfig.stations(context)
    if (cfg.isEmpty()) return radioStations
    val out = cfg.filter { it.on }.mapNotNull { s ->
        val group = when (s.group) {
            "tilawat" -> RadioGroup.Tilawat
            "qanawat" -> RadioGroup.Qanawat
            "podcast" -> RadioGroup.Podcast
            else -> RadioGroup.Idhaat
        }
        RadioStation(s.id, s.name, s.badge, group, s.urls)
    }
    return out.ifEmpty { radioStations }
}

internal object RadioPlayback {
    var station by mutableStateOf(radioStations.first())
        private set
    var playing by mutableStateOf(false)
        internal set
    var loading by mutableStateOf(false)
        internal set
    var error by mutableStateOf<String?>(null)
        internal set
    var volume by mutableStateOf(1f)
        private set
    val status: String
        get() = when {
            playing -> com.almuslim.app.data.Strings.t("شغّالة دلوقتي")
            loading -> com.almuslim.app.data.Strings.t("بيحمّل…")
            error != null -> "مش شغالة"
            else -> com.almuslim.app.data.Strings.t("متوقفة")
        }

    /** إيقاف نهائى (مش toggle): بيستخدمه إغلاق شيت البودكاست. */
    fun stop(context: Context) {
        if (playing || loading) context.stopService(Intent(context, RadioService::class.java))
    }

    fun toggle(context: Context) {
        if (playing || loading) context.stopService(Intent(context, RadioService::class.java))
        else start(context)
    }

    fun start(context: Context) {
        runCatching {
            error = null
            loading = true
            ContextCompat.startForegroundService(context, Intent(context, RadioService::class.java))
        }.onFailure {
            loading = false
            error = com.almuslim.app.data.Strings.t("مش قادر أشغّل الإذاعة دلوقتي. جرّب تاني.")
        }
    }

    fun select(context: Context, target: RadioStation) {
        if (target == station) return
        if (playing || loading) context.stopService(Intent(context, RadioService::class.java))
        station = target
        error = null
        playing = false
        loading = false
    }

    /** تشغيل حلقة بودكاست على الطلب (زي أي محطة، بس بحلقة واحدة). */
    fun playEpisode(context: Context, show: PodcastShow, episode: PodcastEpisode) {
        if (playing || loading) context.stopService(Intent(context, RadioService::class.java))
        station = RadioStation("ep:" + episode.url, episode.title, show.badge, RadioGroup.Podcast, listOf(episode.url))
        error = null
        start(context)
    }

    /** اختيار محطة من القائمة يبدأ تشغيلها على طول. */
    fun selectAndPlay(context: Context, target: RadioStation) {
        if (target == station && (playing || loading)) return
        if (playing || loading) context.stopService(Intent(context, RadioService::class.java))
        station = target
        error = null
        start(context)
    }

    fun applyVolume(context: Context, value: Float) {
        volume = value.coerceIn(0f, 1f)
        if (playing || loading) context.startService(Intent(context, RadioService::class.java).setAction("volume"))
    }
}

class RadioService : Service() {

    private var player: ExoPlayer? = null
    private var current: RadioStation = radioStations.first()
    private var index = 0
    private val handler = Handler(Looper.getMainLooper())
    private var deadline: Runnable? = null

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            when (state) {
                Player.STATE_READY -> {
                    cancelDeadline()
                    RadioPlayback.loading = false
                    RadioPlayback.playing = true
                    notify(com.almuslim.app.data.Strings.t("البث شغّال"))
                }
                Player.STATE_ENDED -> {
                    if (current.id.startsWith("ep:")) {
                        RadioPlayback.playing = false
                        RadioPlayback.loading = false
                        stopSelf()
                    } else play(index + 1)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (current.id.startsWith("ep:")) {
                fail(com.almuslim.app.data.Strings.t("الحلقة مش شغالة دلوقتي. جرّب حلقة تانية."))
            } else play(index + 1)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "stop" -> stopSelf()
            "volume" -> player?.volume = RadioPlayback.volume
            else -> if (player == null) {
                current = RadioPlayback.station
                channel()
                startForeground(8104, notification(com.almuslim.app.data.Strings.t("جاري الاتصال بالبث")))
                ensurePlayer()
                play(0)
            }
        }
        return START_NOT_STICKY
    }

    private fun channel() {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel("radio", com.almuslim.app.data.Strings.t("الإذاعة"), NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val p = ExoPlayer.Builder(this).build()
        p.setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            true
        )
        p.setHandleAudioBecomingNoisy(true)
        p.setWakeMode(C.WAKE_MODE_NETWORK)
        p.volume = RadioPlayback.volume
        p.addListener(listener)
        player = p
        return p
    }

    private fun sourceFor(url: String): MediaSource {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(UA)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)
        return if (url.contains(".m3u8", ignoreCase = true)) {
            HlsMediaSource.Factory(http).createMediaSource(MediaItem.fromUri(url))
        } else {
            ProgressiveMediaSource.Factory(http).createMediaSource(MediaItem.fromUri(url))
        }
    }

    private fun play(i: Int) {
        val p = player ?: return
        if (i >= current.urls.size) {
            fail("«" + current.name + "» مش شغالة دلوقتي. جرّب محطة تانية.")
            return
        }
        index = i
        RadioPlayback.loading = true
        RadioPlayback.playing = false
        cancelDeadline()
        runCatching {
            p.stop()
            p.setMediaSource(sourceFor(current.urls[i]))
            p.prepare()
            p.playWhenReady = true
            p.volume = RadioPlayback.volume
        }.onFailure { play(i + 1) }
        armDeadline()
    }

    private fun armDeadline() {
        deadline = Runnable { play(index + 1) }.also { handler.postDelayed(it, 20_000) }
    }

    private fun cancelDeadline() {
        deadline?.let(handler::removeCallbacks)
        deadline = null
    }

    private fun notification(detail: String): android.app.Notification {
        val open = PendingIntent.getActivity(
            this, 8104,
            Intent(this, MainActivity::class.java).putExtra("openRadio", true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 8104,
            Intent(this, RadioService::class.java).setAction("stop"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, "radio")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(current.name)
            .setContentText(detail)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(android.R.drawable.ic_media_pause, com.almuslim.app.data.Strings.t("إيقاف"), stop)
            .build()
    }

    private fun notify(detail: String) {
        runCatching { getSystemService(NotificationManager::class.java).notify(8104, notification(detail)) }
    }

    private fun fail(message: String) {
        RadioPlayback.error = message
        RadioPlayback.loading = false
        RadioPlayback.playing = false
        stopSelf()
    }

    override fun onDestroy() {
        cancelDeadline()
        player?.let { p ->
            runCatching { p.removeListener(listener); p.release() }
        }
        player = null
        RadioPlayback.playing = false
        RadioPlayback.loading = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
