package com.almuslim.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.almuslim.app.data.Settings
import com.almuslim.app.notify.AdhanPlayer
import com.almuslim.app.notify.AdhanReceiver
import com.almuslim.app.notify.AdhanScheduler
import com.almuslim.app.notify.AdhkarReminder
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerScreen
import com.almuslim.app.prayer.PrayerUiState
import com.almuslim.app.ui.AdhanStopBar
import com.almuslim.app.ui.AdhkarScreen
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.AlTab
import com.almuslim.app.ui.HadithScreen
import com.almuslim.app.ui.HomeScreen
import com.almuslim.app.ui.LibraryScreen
import com.almuslim.app.ui.QuranScreen
import com.almuslim.app.ui.QiblaScreen
import com.almuslim.app.ui.RadioScreen
import com.almuslim.app.ui.SettingsScreen
import com.almuslim.app.ui.TasmeeScreen
import com.almuslim.app.ui.TasbeehScreen
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {

    /**
     * التطبيق عربى بالكامل، فبنثبّت اتجاه الواجهة يمين-لشمال على مستوى الـActivity
     * من أول فريم. من غير كده نوافذ الحوارات (الفهرس وغيره) بتترسم أول لحظة
     * من الشمال وبعدين تتقلب يمين، فاللى بيشوفه المستخدم إن السور "بتقفز".
     */
    override fun attachBaseContext(newBase: android.content.Context) {
        val conf = android.content.res.Configuration(newBase.resources.configuration)
        conf.setLayoutDirection(java.util.Locale("ar"))
        super.attachBaseContext(newBase.createConfigurationContext(conf))
    }

    private val io = java.util.concurrent.Executors.newSingleThreadExecutor()
    private lateinit var settings: Settings
    private var notificationOpen by mutableStateOf(0)
    private var pendingAdhkar by mutableStateOf<String?>(null)
    private var kahfRequest by mutableStateOf(0)
    private var khatmaRequest by mutableStateOf(0)
    private var detectReq by mutableStateOf(0)
    private var detectDenied by mutableStateOf(0)
    private var openGovReq by mutableStateOf(0)
    private var showLocSettings by mutableStateOf(false)
    private var showLocAsk by mutableStateOf(false)
    private var locAsked by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("openRadio", false)) notificationOpen++
        if (intent.getBooleanExtra("stopAdhan", false)) AdhanPlayer.stop(this)
        intent.getStringExtra("openAdhkar")?.let { pendingAdhkar = it }
        if (intent.getBooleanExtra(com.almuslim.app.notify.KahfReminder.EXTRA_OPEN, false)) kahfRequest++
        if (intent.getBooleanExtra(com.almuslim.app.notify.KhatmaReminder.EXTRA_OPEN, false)) khatmaRequest++
    }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
            val ok = res[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (ok) {
                detectReq++
            } else {
                detectDenied++
                // لو رفض: نوريه الشرح وزرار الإعدادات، من غير ما نفتح قايمة المحافظات فى وشه
                showLocAsk = true
                // لو أندرويد مش هيوريه تانى، نعرضله زرار يفتح إعدادات التطبيق
                if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
                    !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
                ) showLocSettings = true
            }
        }

    private fun askLocation() {
        locationPermission.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    private fun hasLocation(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        hideSystemBars()
        settings = Settings(this)
        if (intent.getBooleanExtra("stopAdhan", false)) AdhanPlayer.stop(this)
        if (intent.getBooleanExtra("playAdhan", false)) {
            val playLabel = intent.getStringExtra("playAdhanLabel") ?: com.almuslim.app.data.Strings.t("الصلاة")
            window.decorView.postDelayed({
                AdhanPlayer.start(this, playLabel, full = true, preview = false)
            }, 700L)
        }
        pendingAdhkar = intent.getStringExtra("openAdhkar")
        if (intent.getBooleanExtra(com.almuslim.app.notify.KahfReminder.EXTRA_OPEN, false)) kahfRequest++
        if (intent.getBooleanExtra(com.almuslim.app.notify.KhatmaReminder.EXTRA_OPEN, false)) khatmaRequest++
        // المنطقة الزمنية من المدينة المختارة قبل أى جدولة أو حساب مواقيت
        com.almuslim.app.prayer.PrayerCalc.ZONE = settings.zone
        AdhkarReminder.rescheduleAll(this, settings)
        com.almuslim.app.notify.KahfReminder.reschedule(this, settings)
        com.almuslim.app.notify.KhatmaReminder.reschedule(this, settings)
        com.almuslim.app.notify.SalawatReminder.reschedule(this, settings)
        com.almuslim.app.ui.AlColors.dark = settings.darkMode
        AdhanReceiver.ensureChannel(this)
        // إعدادات اللوحة: نقرا آخر نسخة محفوظة فورًا، وبنجيب الأحدث في الخلفية
        com.almuslim.app.data.AppConfig.load(this)
        com.almuslim.app.data.AppConfig.refresh(this)
        // افتراضيات اللوحة (أذكار المسبحة، ورد الختمة، كتب المكتبة) بتتحدّث في الخلفية
        com.almuslim.app.data.Defaults.refresh(this)
        askForNotifications()
        AdhanScheduler.rescheduleAsync(this@MainActivity, settings)

        // مزامنة سحابية: نسحب نسخة المستخدم من سوبابيز عند الفتح (لو موجودة)، وبعدين نرفع الحالة المحلية
        io.execute {
            val pulled = com.almuslim.app.data.Cloud.pull(this@MainActivity)
            if (pulled) {
                settings = Settings(this@MainActivity)
                com.almuslim.app.ui.AlColors.dark = settings.darkMode
                AdhanScheduler.reschedule(this@MainActivity, settings)
                AdhkarReminder.rescheduleAll(this@MainActivity, settings)
            }
            com.almuslim.app.data.Cloud.push(this@MainActivity)
            // استرجاع تلقائى أول تشغيل: لو مفيش بيانات محلية وفيه حساب جوجل مسجل
            val local = Settings(this@MainActivity)
            val empty = local.lastPage <= 1 && local.bookmarks.isEmpty() && local.khatmaDaily == 0
            if (empty && com.almuslim.backup.DriveBackup.ENABLED) {
                val restored = runCatching { com.almuslim.backup.DriveBackup.restore(this@MainActivity) }.getOrNull()
                if (restored != null && restored > 0) {
                    settings = Settings(this@MainActivity)
                    com.almuslim.app.ui.AlColors.dark = settings.darkMode
                    AdhanScheduler.reschedule(this@MainActivity, settings)
                    AdhkarReminder.rescheduleAll(this@MainActivity, settings)
                }
            }
        }

        com.almuslim.app.data.Strings.restore(this)
        applyWindowTheme(settings.darkMode)

        setContent {
            AlMuslimTheme {
              androidx.compose.runtime.LaunchedEffect(com.almuslim.app.ui.AlColors.dark) {
                  applyWindowTheme(com.almuslim.app.ui.AlColors.dark)
              }
              androidx.compose.foundation.layout.Box(
                  androidx.compose.ui.Modifier.fillMaxSize()
                      .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.displayCutout)
              ) {
                com.almuslim.app.ui.GlassBackdrop(androidx.compose.ui.Modifier.fillMaxSize())
                var state by remember {
                    mutableStateOf(
                        PrayerUiState(
                            governorate = settings.place,
                            enabled = settings.enabled,
                            remindBefore = settings.remindBefore,
                            remindMinutes = settings.remindBeforeMinutes,
                            dstOn = settings.dstActive(),
                            adhanOn = settings.adhanOn,
                            calcMethodId = settings.calcMethodId,
                            asrHanafi = settings.asrHanafi
                        )
                    )
                }
                var tab by remember { mutableStateOf(if (intent.getBooleanExtra("openRadio", false)) AlTab.Radio else if (intent.getStringExtra("openAdhkar") != null) AlTab.Adhkar else if (intent.getBooleanExtra(com.almuslim.app.notify.KahfReminder.EXTRA_OPEN, false)) AlTab.Quran else if (intent.getBooleanExtra(com.almuslim.app.notify.KhatmaReminder.EXTRA_OPEN, false)) AlTab.Quran else AlTab.Home) }
                var section by remember { mutableStateOf<String?>(null) }
                // رجوع التطبيق من الخلفية يفتح على الرئيسية على طول
                androidx.compose.runtime.LaunchedEffect(homeSignal.value) {
                    if (homeSignal.value > 0) { tab = AlTab.Home; section = null }
                }
                var adhkarRequest by remember { mutableStateOf<String?>(null) }
                androidx.compose.runtime.LaunchedEffect(notificationOpen) {
                    if (notificationOpen > 0) { section = null; tab = AlTab.Radio }
                }
                androidx.compose.runtime.LaunchedEffect(kahfRequest) {
                    if (kahfRequest > 0) { section = null; tab = AlTab.Quran }
                }
                androidx.compose.runtime.LaunchedEffect(khatmaRequest) {
                    if (khatmaRequest > 0) { section = null; tab = AlTab.Quran }
                }
                androidx.compose.runtime.LaunchedEffect(pendingAdhkar) {
                    val req = pendingAdhkar
                    if (req != null) { section = null; tab = AlTab.Adhkar; adhkarRequest = req; pendingAdhkar = null }
                }
                androidx.compose.runtime.LaunchedEffect(tab) { if (tab != AlTab.Adhkar) adhkarRequest = null }

                // أول ما تفتح صفحة الصلاة: نطلب صلاحية الموقع مرة واحدة لو مش ممنوحة
                androidx.compose.runtime.LaunchedEffect(tab) {
                    if (tab == AlTab.Prayer && !hasLocation() && !locAsked) {
                        locAsked = true
                        askLocation()
                    }
                }
                // تحديد المحافظة من الموقع — بس لما المستخدم يدوس «حدد مدينتي من الموقع»، مش تلقائيًا
                androidx.compose.runtime.LaunchedEffect(detectReq) {
                    if (detectReq == 0) return@LaunchedEffect
                    if (!hasLocation()) {
                        askLocation()
                        return@LaunchedEffect
                    }
                    when (val res = com.almuslim.app.data.LocationDetector.detect(this@MainActivity)) {
                        is com.almuslim.app.data.LocationDetector.Result.Ok -> {
                            settings.setPlace(res.gov)
                            com.almuslim.app.prayer.PrayerCalc.ZONE = settings.zone
                            state = state.copy(governorate = res.gov, locating = false)
                            AdhanScheduler.rescheduleAsync(this@MainActivity, settings, place = res.gov)
                        }
                        is com.almuslim.app.data.LocationDetector.Result.Unsure -> {
                            state = state.copy(locating = false)
                            val acc = res.fix?.accuracyM ?: Double.MAX_VALUE
                            val msg = if (acc < Double.MAX_VALUE) {
                                com.almuslim.app.data.Strings.t("مش قادر أحدد المحافظة (${res.reason}) — دقة الموقع ±${acc.toInt()} م. اختار محافظتك من القائمة.")
                            } else {
                                com.almuslim.app.data.Strings.t("مش قادر أحدد المحافظة (${res.reason}). اختار محافظتك من القائمة.")
                            }
                            android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_LONG).show()
                        }
                        else -> {
                            state = state.copy(locating = false)
                            android.widget.Toast.makeText(
                                this@MainActivity,
                                com.almuslim.app.data.Strings.t("مفيش إشارة موقع — اختار محافظتك من القائمة."),
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            openGovReq++
                        }
                    }
                }
                androidx.compose.runtime.LaunchedEffect(detectDenied) {
                    if (detectDenied > 0) state = state.copy(locating = false)
                }
                val now by produceState(initialValue = ZonedDateTime.now(PrayerCalc.ZONE)) {
                    while (true) {
                        value = ZonedDateTime.now(PrayerCalc.ZONE)
                        delay(15_000)
                    }
                }
                val nextAlarm = remember(
                    now, state.governorate, state.calcMethodId, state.asrHanafi,
                    state.enabled, state.adhanOn, state.remindBefore
                ) { com.almuslim.app.prayer.nextAlarmOf(state, now) }
                val notificationsOff = remember(now) {
                    !androidx.core.app.NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled()
                }
                val exactAlarmsOff = remember(now) {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) false
                    else !(getSystemService(android.app.AlarmManager::class.java)?.canScheduleExactAlarms() ?: true)
                }
                if (section == "podcast") {
                    com.almuslim.app.ui.PodcastScreen(onBack = { section = null })
                } else if (section == "tasbeeh") {
                    TasbeehScreen(onBack = { section = null })
                } else if (section == "qibla") {
                    QiblaScreen(
                        lat = state.governorate.lat,
                        lng = state.governorate.lng,
                        placeName = state.governorate.name,
                        onBack = { section = null }
                    )
                } else if (section == "tasmee") {
                    TasmeeScreen(onBack = { section = null })
                } else if (section == "hadith") {
                    HadithScreen(onBack = { section = null })
                } else if (section == "library") {
                    LibraryScreen(onBack = { section = null })
                } else if (section == "settings") {
                    SettingsScreen(onBack = {
                        state = state.copy(governorate = settings.place, enabled = settings.enabled, remindBefore = settings.remindBefore, remindMinutes = settings.remindBeforeMinutes, adhanOn = settings.adhanOn, calcMethodId = settings.calcMethodId, asrHanafi = settings.asrHanafi, dstOn = settings.dstActive())
                        section = null
                    })
                } else when (tab) {
                    AlTab.Prayer -> PrayerScreen(
                        state = state.copy(
                            nextAlarmLabel = nextAlarm?.first ?: "",
                            nextAlarmAt = nextAlarm?.second ?: 0L,
                            nextAlarmIsReminder = nextAlarm?.third ?: false,
                            notificationsOff = notificationsOff,
                            exactAlarmsOff = exactAlarmsOff
                        ),
                        now = now,
                        onTogglePrayer = { key ->
                            val enabled = if (key in state.enabled) state.enabled - key else state.enabled + key
                            state = state.copy(enabled = enabled)
                            settings.enabled = enabled
                            io.execute { AdhanScheduler.reschedule(this@MainActivity, settings, place = state.governorate) }
                        },
                        onToggleRemindBefore = {
                            state = state.copy(remindBefore = !state.remindBefore)
                            settings.remindBefore = state.remindBefore
                            io.execute { AdhanScheduler.reschedule(this@MainActivity, settings, place = state.governorate) }
                        },
                        onSelectGovernorate = { gov ->
                            state = state.copy(governorate = gov)
                            // المكان بيتحفظ فى الحقول التلاتة مع بعض، والأذان بيتجدول على
                            // نفس المحافظة اللي الشاشة بتعرضها مش على مكان مخزّن قديم
                            settings.setPlace(gov)
                            com.almuslim.app.prayer.PrayerCalc.ZONE = settings.zone
                            AdhanScheduler.rescheduleAsync(this@MainActivity, settings, place = gov)
                        },
                        currentIso = settings.countryIso,
                        placeLabel = settings.placeLabel,
                        onSelectPlace = { iso2, cityName ->
                            settings.countryIso = iso2
                            settings.cityName = cityName
                            settings.governorateName = cityName
                            com.almuslim.app.prayer.PrayerCalc.ZONE = settings.zone
                            state = state.copy(governorate = settings.place)
                            AdhanScheduler.rescheduleAsync(this@MainActivity, settings, place = settings.place)
                            AdhkarReminder.rescheduleAll(this@MainActivity, settings)
                        },
                        onSelectMethod = { id ->
                            state = state.copy(calcMethodId = id)
                            settings.calcMethodId = id
                            AdhanScheduler.rescheduleAsync(this@MainActivity, settings, place = state.governorate)
                        },
                        onToggleDst = {
                            val wasOn = settings.dstActive()
                            settings.dstMode = if (wasOn) "off" else "on"
                            com.almuslim.app.prayer.PrayerCalc.ZONE = settings.zone
                            state = state.copy(dstOn = settings.dstActive())
                            AdhanScheduler.rescheduleAsync(this@MainActivity, settings, place = state.governorate)
                        },
                        onToggleAsrMadhab = {
                            state = state.copy(asrHanafi = !state.asrHanafi)
                            settings.asrHanafi = state.asrHanafi
                            AdhanScheduler.rescheduleAsync(this@MainActivity, settings, place = state.governorate)
                        },
                        onDetectLocation = {
                            // أول ما يدوس: نطلب الصلاحية من النظام على طول (مش حوار شرح الأول)
                            if (hasLocation()) { state = state.copy(locating = true); detectReq++ }
                            else askLocation()
                        },
                        openGovernorates = openGovReq,
                        onSelectTab = { tab = it },
                        onOpenSettings = { section = "settings" }
                    )

                    AlTab.Adhkar -> androidx.compose.runtime.key(adhkarRequest) { AdhkarScreen(onSelectTab = { tab = it }, startCategory = adhkarRequest, onOpenSettings = { section = "settings" }) }

                    AlTab.Radio -> RadioScreen(onBack = { tab = AlTab.Home }, onSelectTab = { tab = it })

                    AlTab.Quran -> androidx.compose.runtime.key(kahfRequest, khatmaRequest) {
                        QuranScreen(
                            onSelectTab = { tab = it },
                            initialSurah = if (kahfRequest > 0) com.almuslim.app.data.SURAHS.firstOrNull { it.n == 18 } else null,
                            // من تذكير الختمة: نفتح على صفحة الختمة فى وضع الختمة نفسه،
                            // فما نزحش صفحة القراءة الحرة
                            initialPage = if (khatmaRequest > 0) com.almuslim.app.notify.KhatmaReminder.pageFor(settings) else 1,
                            initialKhatmaMode = khatmaRequest > 0
                        )
                    }

                    else -> HomeScreen(
                        governorate = state.governorate,
                        placeLabel = settings.placeLabel,
                        now = now,
                        method = com.almuslim.app.prayer.CalcMethods.byId(state.calcMethodId),
                        asrHanafi = state.asrHanafi,
                        onOpenPrayer = { tab = AlTab.Prayer },
                        onOpenSettings = { section = "settings" },
                        onSelectTab = { tab = it },
                        onOpenSection = { key ->
                            when {
                                key == "quran" -> tab = AlTab.Quran
                                key == "adhkar" -> tab = AlTab.Adhkar
                                key.startsWith("adhkar:") -> {
                                    adhkarRequest = key.substringAfter(':')
                                    tab = AlTab.Adhkar
                                }
                                key == "prayer" -> tab = AlTab.Prayer
                                key == "radio" -> tab = AlTab.Radio
                                key == "podcast" -> section = "podcast"
                                else -> section = key
                            }
                        }
                    )
                }
                    if (showLocAsk) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showLocAsk = false },
                            containerColor = com.almuslim.app.ui.AlColors.card,
                            title = { androidx.compose.material3.Text(com.almuslim.app.data.Strings.t("تحديد الموقع"), color = com.almuslim.app.ui.AlColors.ink) },
                            text = { androidx.compose.material3.Text(
                                com.almuslim.app.data.Strings.t("عشان نحدد محافظتك من موقعك، لازم تسمح للتطبيق بالوصول للموقع. تقدر كمان تختار المحافظة بنفسك من القائمة."),
                                color = com.almuslim.app.ui.AlColors.ink2
                            ) },
                            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                                showLocAsk = false; state = state.copy(locating = true); askLocation()
                            }) { androidx.compose.material3.Text(com.almuslim.app.data.Strings.t("اسمح بالموقع"), color = com.almuslim.app.ui.AlColors.gold) } },
                            dismissButton = { androidx.compose.material3.TextButton(onClick = {
                                showLocAsk = false; openGovReq++
                            }) { androidx.compose.material3.Text(com.almuslim.app.data.Strings.t("اختار المحافظة"), color = com.almuslim.app.ui.AlColors.gold) } }
                        )
                    }

                    if (showLocSettings) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showLocSettings = false },
                            containerColor = com.almuslim.app.ui.AlColors.card,
                            title = { androidx.compose.material3.Text(com.almuslim.app.data.Strings.t("إذن الموقع"), color = com.almuslim.app.ui.AlColors.ink) },
                            text = { androidx.compose.material3.Text(
                                com.almuslim.app.data.Strings.t("إذن الموقع مقفول من إعدادات التطبيق. افتح الإعدادات واسمح بالموقع، أو اختار محافظتك من القائمة."),
                                color = com.almuslim.app.ui.AlColors.ink2
                            ) },
                            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                                showLocSettings = false
                                runCatching {
                                    startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.parse("package:" + packageName)))
                                }
                            }) { androidx.compose.material3.Text(com.almuslim.app.data.Strings.t("افتح الإعدادات"), color = com.almuslim.app.ui.AlColors.gold) } },
                            dismissButton = { androidx.compose.material3.TextButton(onClick = {
                                showLocSettings = false; openGovReq++
                            }) { androidx.compose.material3.Text(com.almuslim.app.data.Strings.t("اختار المحافظة"), color = com.almuslim.app.ui.AlColors.gold) } }
                        )
                    }

                if (AdhanPlayer.playing) {
                    AdhanStopBar(
                        onStop = { AdhanPlayer.stop(this@MainActivity) },
                        modifier = androidx.compose.ui.Modifier
                            .align(androidx.compose.ui.Alignment.BottomCenter)
                            .padding(bottom = 92.dp)
                    )
                }
              }
            }
        }
    }

    /** خلفية النافذة وأشرطة النظام تتبع الثيم — من غيرها بيفضل شريط فاتح فوق فى الوضع الليلى. */
    private fun applyWindowTheme(dark: Boolean) {
        val argb = if (dark) 0xFF0E1626.toInt() else 0xFFF4EDDD.toInt()
        runCatching { window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(argb)) }
        runCatching { window.decorView.setBackgroundColor(argb) }
        @Suppress("DEPRECATION")
        runCatching {
            window.statusBarColor = argb
            window.navigationBarColor = argb
        }
        runCatching {
            val c = WindowInsetsControllerCompat(window, window.decorView)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
    }

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    /** بيتزوّد كل مرة التطبيق يرجع من الخلفية — الشاشة بترجع للرئيسية. */
    private val homeSignal = androidx.compose.runtime.mutableStateOf(0)
    private var wasStopped = false

    override fun onStart() {
        super.onStart()
        if (wasStopped) {
            wasStopped = false
            homeSignal.value = homeSignal.value + 1
        }
    }

    override fun onResume() {
        super.onResume()
        if (AdhanPlayer.playing) AdhanPlayer.stop(this)
        if (::settings.isInitialized) {
            AdhanScheduler.reschedule(this@MainActivity, settings)
        }
        // لو إذن الإشعارات مرفوض أو اتقفل من إعدادات النظام، بنطلبه تانى كل مرة يفتح التطبيق
        askForNotifications()
    }

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onStop() {
        super.onStop()
        wasStopped = true
        io.execute { com.almuslim.app.data.Cloud.push(this) }
        AdhanScheduler.rescheduleAsync(this, settings)
    }
}
