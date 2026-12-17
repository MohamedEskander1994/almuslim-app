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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.almuslim.backup.DriveBackup
import com.google.android.gms.auth.api.signin.GoogleSignIn
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Governorates
import com.almuslim.app.data.Settings
import com.almuslim.app.notify.AdhanScheduler

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var governorate by remember { mutableStateOf(settings.governorate) }
    var adhanOn by remember { mutableStateOf(settings.adhanOn) }
    var remindBefore by remember { mutableStateOf(settings.remindBefore) }
    var picking by remember { mutableStateOf(false) }
    var adhanSound by remember { mutableStateOf(settings.adhanSound) }
    var adhanVoice by remember { mutableStateOf(settings.adhanVoice) }
    var darkMode by remember { mutableStateOf(settings.darkMode) }
    var cloudStatus by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var signedEmail by remember { mutableStateOf(DriveBackup.account(context)?.email) }
    var accessToken by remember { mutableStateOf<String?>(null) }
    var authTries by remember { mutableStateOf(0) }
    var launchAuth: ((android.content.IntentSender) -> Unit)? = null

    fun authorizeDrive() {
        val act = context as? android.app.Activity
        if (act == null) {
            cloudStatus = com.almuslim.app.data.Strings.t("لازم يتفتح من التطبيق نفسه.")
            return
        }
        val client = com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(act)
        val request = com.google.android.gms.auth.api.identity.AuthorizationRequest.builder()
            .setRequestedScopes(listOf(com.google.android.gms.common.api.Scope(DriveBackup.SCOPE)))
            .build()
        client.authorize(request)
            .addOnSuccessListener { r ->
                val sender = r.pendingIntent?.intentSender
                if (sender != null && r.accessToken == null) {
                    launchAuth?.invoke(sender)
                } else {
                    accessToken = r.accessToken
                    cloudStatus = if (r.accessToken != null) "تم تسجيل الدخول." else "مفيش توكن من جوجل."
                }
            }
            .addOnFailureListener { e ->
                val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
                cloudStatus = "فشل تسجيل الدخول · كود " + (code ?: -1) + " · " + (e.message ?: "")
                android.util.Log.w("AlMuslimDrive", "authorize failed code=" + code, e)
            }
    }

    val authLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK && authTries < 3) {
            authTries += 1
            authorizeDrive()
        } else if (res.resultCode != android.app.Activity.RESULT_OK) {
            cloudStatus = "تسجيل الدخول اتلغى · كود " + res.resultCode
        } else {
            cloudStatus = com.almuslim.app.data.Strings.t("جوجل وافق بس مفيش توكن.")
        }
    }
    launchAuth = { sender -> authLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(sender).build()) }

    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = 32.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        ScreenHead(title = com.almuslim.app.data.Strings.t("الإعدادات"), onBack = onBack)
                    }
                Spacer(Modifier.height(16.dp))
                // اختيار لغة الواجهة — الافتراضي عربي، والمحتوى بيفضل عربي في كل اللغات
                Text("اللغة", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.almuslim.app.data.Strings.Lang.entries.forEach { lg ->
                        val on = com.almuslim.app.data.Strings.lang == lg
                        Box(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) AlColors.goldWash else AlColors.bg)
                                .border(1.dp, if (on) AlColors.gold else AlColors.line, RoundedCornerShape(10.dp))
                                .clickable { com.almuslim.app.data.Strings.set(context, lg) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                lg.label,
                                fontSize = 13.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                color = if (on) AlColors.gold else AlColors.ink
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (DriveBackup.ENABLED) {
                    Text(com.almuslim.app.data.Strings.t("نسخة احتياطية على جوجل"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier.fillMaxWidth().cardDepth(DepthStyle.Embossed, RoundedCornerShape(16.dp), AlColors.card)
                    ) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { authorizeDrive() }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoogleMark(sizeDp = 18)
                            Spacer(Modifier.width(10.dp))
                            Text(com.almuslim.app.data.Strings.t("الحساب"), fontSize = 15.sp, color = AlColors.ink)
                            Spacer(Modifier.weight(1f))
                            Text(
                                (signedEmail ?: if (accessToken != null) "متصل" else "تسجيل الدخول"),
                                style = MaterialTheme.typography.labelMedium,
                                color = AlColors.ink2
                            )
                        }
                        Divider()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            GlossyButton(
                                text = com.almuslim.app.data.Strings.t("ارفع نسخة"),
                                onClick = {
                                    busy = true
                                    cloudStatus = com.almuslim.app.data.Strings.t("بيرفع…")
                                    Thread {
                                        val err = DriveBackup.uploadWith(context, accessToken)
                                        cloudStatus = err ?: com.almuslim.app.data.Strings.t("اترفعت نسخة.")
                                        busy = false
                                    }.start()
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !busy,
                                radius = 12,
                                fontSize = 13
                            )
                            Spacer(Modifier.width(10.dp))
                            GlossyButton(
                                text = com.almuslim.app.data.Strings.t("استرجع نسخة"),
                                onClick = {
                                    busy = true
                                    cloudStatus = com.almuslim.app.data.Strings.t("بيسترجع…")
                                    Thread {
                                        val n = DriveBackup.restoreWith(context, accessToken)
                                        cloudStatus = if (n == null) "مفيش نسخة على الحساب." else "اترجعت البيانات، اقفل الإعدادات وشوف."
                                        busy = false
                                    }.start()
                                },
                                modifier = Modifier.weight(1f),
                                primary = false,
                                enabled = !busy,
                                radius = 12,
                                fontSize = 13
                            )
                        }
                        cloudStatus?.let {
                            Divider()
                            Text(it, fontSize = 11.sp, color = AlColors.ink3, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                Text(com.almuslim.app.data.Strings.t("إعدادات الأذكار"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.fillMaxWidth().cardDepth(DepthStyle.Embossed, RoundedCornerShape(16.dp), AlColors.card)
                ) {
                    com.almuslim.app.notify.AdhkarReminder.kinds.forEachIndexed { i, kind ->
                        if (i > 0) Divider()
                        var on by remember { mutableStateOf(settings.adhkarOn(kind.key)) }
                        var time by remember { mutableStateOf(settings.adhkarTime(kind.key, kind.defHour, kind.defMin)) }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(kind.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                                Text(
                                    if (on) "تذكير يومي الساعة " + arTime(time.first, time.second) else com.almuslim.app.data.Strings.t("متوقف"),
                                    style = MaterialTheme.typography.labelMedium, color = AlColors.ink3
                                )
                            }
                            Box(
                                Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.goldWash).border(1.dp, AlColors.line2, RoundedCornerShape(10.dp))
                                    .clickable {
                                        android.app.TimePickerDialog(context, { _, h, m ->
                                            time = h to m
                                            settings.setAdhkarTime(kind.key, h, m)
                                            if (!on) { on = true; settings.setAdhkarOn(kind.key, true) }
                                            com.almuslim.app.notify.AdhkarReminder.schedule(context, settings, kind)
                                        }, time.first, time.second, false).show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) { Text(arTime(time.first, time.second), fontSize = 13.sp, color = AlColors.gold, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.width(10.dp))
                            GlossySwitch(
                                checked = on,
                                onCheckedChange = {
                                    on = it
                                    settings.setAdhkarOn(kind.key, it)
                                    com.almuslim.app.notify.AdhkarReminder.schedule(context, settings, kind)
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().cardDepth(DepthStyle.Embossed, RoundedCornerShape(16.dp), AlColors.card)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var clickOn by remember { mutableStateOf(settings.adhkarClickOn(context)) }
                    Column(Modifier.weight(1f)) {
                        Text(com.almuslim.app.data.Strings.t("صوت الضغط عند العدّ"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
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
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(com.almuslim.app.data.Strings.t("صوت الأذان"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .cardDepth(DepthStyle.Embossed, RoundedCornerShape(16.dp), AlColors.card)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("full" to com.almuslim.app.data.Strings.t("أذان كامل"), "short" to com.almuslim.app.data.Strings.t("تكبير فقط"), "silent" to com.almuslim.app.data.Strings.t("صامت")).forEach { (key, label) ->
                        val selected = adhanSound == key
                        GlossyButton(
                            text = label,
                            onClick = {
                                adhanSound = key
                                settings.adhanSound = key
                                AdhanScheduler.rescheduleAsync(context, settings)
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            primary = selected,
                            radius = 12,
                            fontSize = 13
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(com.almuslim.app.data.Strings.t("أصوات الأذان"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.fillMaxWidth().cardDepth(DepthStyle.Embossed, RoundedCornerShape(16.dp), AlColors.card).padding(8.dp)
                ) {
                    com.almuslim.app.notify.adhanVoices.forEach { voice ->
                        val selected = adhanVoice == voice.id
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (selected) AlColors.goldWash else AlColors.card)
                                .border(1.dp, if (selected) AlColors.line2 else AlColors.line, RoundedCornerShape(12.dp))
                                .clickable { adhanVoice = voice.id; settings.adhanVoice = voice.id }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(voice.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
                                Text(voice.credit, fontSize = 11.sp, color = AlColors.ink3)
                            }
                            if (selected) Text("✓", fontSize = 14.sp, color = AlColors.gold)
                            Spacer(Modifier.width(10.dp))
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AlColors.goldWash)
                                    .clickable {
                                        if (com.almuslim.app.notify.AdhanPlayer.playing) {
                                            com.almuslim.app.notify.AdhanPlayer.stop(context)
                                        } else {
                                            com.almuslim.app.notify.AdhanPlayer.start(context, com.almuslim.app.data.Strings.t("معاينة"), true, preview = true, voice = voice.id)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (com.almuslim.app.notify.AdhanPlayer.playing) AlIcons.pause else AlIcons.play,
                                    contentDescription = "معاينة " + voice.name,
                                    tint = AlColors.gold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Spacer(Modifier.height(16.dp))
                Text(com.almuslim.app.data.Strings.t("عن التطبيق"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AlColors.gold)
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .cardDepth(DepthStyle.Embossed, RoundedCornerShape(16.dp), AlColors.card)
                ) {
                    SettingRow(title = com.almuslim.app.data.Strings.t("الإصدار"), value = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }, onClick = null)
                    Divider()
                    SettingRow(
                        title = com.almuslim.app.data.Strings.t("وقف لله تعالى"),
                        value = com.almuslim.app.data.Strings.t("أذكار حصن المسلم — للشيخ سعيد بن علي بن وهف القحطاني، طبعة ١٤٣٦هـ"),
                        onClick = null
                    )
                    Divider()
                    SettingRow(
                        title = com.almuslim.app.data.Strings.t("بيانات القرآن والتلاوات"),
                        value = "Quran data provided by Quran Foundation",
                        onClick = null
                    )
                    Divider()
                    SettingRow(
                        title = com.almuslim.app.data.Strings.t("طريقة حساب مواقيت الصلاة"),
                        value = com.almuslim.app.prayer.CalcMethods.byId(settings.calcMethodId).name,
                        onClick = null
                    )
                    Divider()
                    SettingRow(
                        title = com.almuslim.app.data.Strings.t("سياسة الخصوصية"),
                        value = com.almuslim.app.data.Strings.t("افتح"),
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://mohamedeskander1994.github.io/almuslim-app/privacy.html"))
                                )
                            }
                        }
                    )
                    Divider()
                    SettingRow(title = com.almuslim.app.data.Strings.t("التواصل"), value = "محمد السيد إسكندر - 01013940384", onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01013940384"))) }
                    })
                }
            }
        }
    }

    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(com.almuslim.app.data.Strings.t("إلغاء"), color = AlColors.gold) }
            },
            title = { Text(com.almuslim.app.data.Strings.t("اختار المحافظة"), color = AlColors.ink) },
            text = {
                Column(Modifier.height(420.dp).verticalScroll(rememberScrollState())) {
                    Governorates.all.forEach { gov ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    governorate = gov
                                    settings.governorateName = gov.name
                                    AdhanScheduler.rescheduleAsync(context, settings)
                                    picking = false
                                }
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(8.dp).clip(CircleShape)
                                    .background(if (gov.name == governorate.name) AlColors.gold else AlColors.line2)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                gov.name,
                                fontSize = 15.sp,
                                color = if (gov.name == governorate.name) AlColors.gold else AlColors.ink,
                                fontWeight = if (gov.name == governorate.name) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        )
    }

}

@Composable
private fun SettingRow(title: String, value: String, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 15.sp, color = AlColors.ink)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelMedium, color = AlColors.ink2)
    }
}

@Composable
private fun SettingToggle(title: String, subtitle: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = AlColors.ink)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = AlColors.ink3)
        }
        GlossySwitch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(AlColors.line))
}

private fun arTime(hour24: Int, minute: Int): String {
    val h = if (hour24 % 12 == 0) 12 else hour24 % 12
    return h.toString() + ":" + minute.toString().padStart(2, '0') + (if (hour24 < 12) " ص" else " م")

}
