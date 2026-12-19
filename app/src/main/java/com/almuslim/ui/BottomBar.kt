package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.almuslim.app.radio.RadioPlayback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AlTab(val label: String, val iconRes: Int) {
    Home(com.almuslim.app.data.Strings.t("الرئيسية"), com.almuslim.app.R.drawable.ic_bar_home),
    Prayer(com.almuslim.app.data.Strings.t("الصلاة"), com.almuslim.app.R.drawable.ic_bar_prayer),
    Quran(com.almuslim.app.data.Strings.t("القرآن"), com.almuslim.app.R.drawable.ic_bar_quran),
    Adhkar(com.almuslim.app.data.Strings.t("الأذكار"), com.almuslim.app.R.drawable.ic_bar_adhkar),
    Radio(com.almuslim.app.data.Strings.t("الإذاعة"), com.almuslim.app.R.drawable.ic_bar_radio)
}

/** مفاتيح تبويبات الشريط السفلي في لوحة التحكم. */
private fun tabFor(key: String): AlTab? = when (key) {
    "home" -> AlTab.Home
    "prayer" -> AlTab.Prayer
    "quran" -> AlTab.Quran
    "adhkar" -> AlTab.Adhkar
    "radio" -> AlTab.Radio
    else -> null
}

@Composable
fun AlBottomBar(
    active: AlTab,
    onSelect: (AlTab) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    paperColor: androidx.compose.ui.graphics.Color? = null
) {
    // لو الشريط فوق ورق المصحف: لونه مشتق من نفس لوحة الورق عشان ما يبانش جسم غريب
    val darkPaper = paperColor != null && paperColor.luminance() < 0.35f
    val barColor = when {
        // الشريط زجاجي بس أتقل شوية عشان الكلام اللي وراه ما يبانش من خلاله
        paperColor == null -> if (AlColors.dark) Color(0xFA1B2338) else Color(0xFAFFFDF4)
        darkPaper -> androidx.compose.ui.graphics.lerp(paperColor, Color.White, 0.08f)
        else -> androidx.compose.ui.graphics.lerp(paperColor, Color.Black, 0.05f)
    }
    val idleTint = when {
        paperColor == null -> AlColors.ink3
        darkPaper -> Color(0xFFB9C2CF)
        else -> Color(0xFF6B6459)
    }
    val ctxBar = androidx.compose.ui.platform.LocalContext.current
    val order = androidx.compose.runtime.remember(ctxBar) {
        com.almuslim.app.data.AppConfig.tabs(ctxBar).mapNotNull { e -> tabFor(e.key) }
            .ifEmpty { AlTab.entries.toList() }
    }
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            order.forEach { tab ->
                val isActive = tab == active
                val live = tab == AlTab.Radio && RadioPlayback.playing
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onSelect(tab) }.padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    if (tab == AlTab.Adhkar) {
                        // الأيدي مرسومة على قد الفريم كله، فبنصغرها جوه فريم بنفس مقاس
                        // التانيين: كده قاع الرسمة يقف على نفس مستوى باقي الأيقونات،
                        // وسطر الاسم تحتها ما يتزحش.
                        Box(
                            Modifier.size(if (compact) 22.dp else 26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(com.almuslim.app.R.drawable.ic_obj_adhkar_hands),
                                contentDescription = com.almuslim.app.data.Strings.t(tab.label),
                                modifier = Modifier
                                    .size(if (compact) 20.dp else 24.dp)
                                    .alpha(if (isActive) 1f else 0.5f)
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(tab.iconRes),
                            contentDescription = com.almuslim.app.data.Strings.t(tab.label),
                            modifier = Modifier
                                .size(if (compact) 22.dp else 26.dp)
                                .alpha(if (isActive || live) 1f else 0.5f)
                        )
                    }
                    Spacer(Modifier.height(if (compact) 2.dp else 3.dp))
                    Text(
                        if (live) com.almuslim.app.data.Strings.t("● الإذاعة") else com.almuslim.app.data.Strings.t(tab.label),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = if (compact) 9.sp else 11.sp,
                        color = if (isActive || live) AlColors.gold else idleTint,
                        maxLines = 1
                    )
                }
            }
        }
    }
    if (paperColor == null) {
        // شريط عايم: كبسولة زجاج بحافة ضوء، مش ملزوقة في حواف الشاشة
        val shape = RoundedCornerShape(26.dp)
        val rim = Brush.verticalGradient(
            listOf(
                if (AlColors.dark) Color(0xB3F3E3BC) else Color(0xFFFFFFFF),
                if (AlColors.dark) Color(0x3DE7C179) else Color(0x3DC8A24A),
                if (AlColors.dark) Color(0x8CE7C179) else Color(0x99B98F3E)
            )
        )
        Box(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(barColor)
                    .border(1.2.dp, rim, shape)
                    .padding(horizontal = 6.dp, vertical = if (compact) 5.dp else 8.dp)
            ) { row() }
        }
    } else {
        Surface(modifier = modifier.fillMaxWidth(), color = barColor, shadowElevation = 0.dp) {
            Box(Modifier.fillMaxWidth().background(barColor).padding(vertical = if (compact) 4.dp else 8.dp)) { row() }
        }
    }
}

