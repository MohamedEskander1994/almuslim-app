package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.almuslim.app.radio.RadioPlayback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
        paperColor == null -> if (AlColors.dark) androidx.compose.ui.graphics.Color(0xF21B2338) else androidx.compose.ui.graphics.Color(0xF7FFFDF4)
        darkPaper -> androidx.compose.ui.graphics.lerp(paperColor, androidx.compose.ui.graphics.Color.White, 0.08f)
        else -> androidx.compose.ui.graphics.lerp(paperColor, androidx.compose.ui.graphics.Color.Black, 0.05f)
    }
    val idleTint = when {
        paperColor == null -> AlColors.ink3
        darkPaper -> androidx.compose.ui.graphics.Color(0xFFB9C2CF)
        else -> androidx.compose.ui.graphics.Color(0xFF6B6459)
    }
    Surface(modifier = modifier.fillMaxWidth(), color = barColor, shadowElevation = if (paperColor == null) 12.dp else 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(barColor)
                .padding(vertical = if (compact) 4.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val ctxBar = androidx.compose.ui.platform.LocalContext.current
            val order = androidx.compose.runtime.remember(ctxBar) {
                com.almuslim.app.data.AppConfig.tabs(ctxBar).mapNotNull { e -> tabFor(e.key) }
                    .ifEmpty { AlTab.entries.toList() }
            }
            order.forEach { tab ->
                val isActive = tab == active
                val live = tab == AlTab.Radio && RadioPlayback.playing
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onSelect(tab) }.padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Image(
                        painter = painterResource(tab.iconRes),
                        contentDescription = com.almuslim.app.data.Strings.t(tab.label),
                        modifier = Modifier
                            .size(if (compact) 22.dp else 28.dp)
                            .alpha(if (isActive || live) 1f else 0.5f)
                    )
                    Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                    Text(
                        if (live) com.almuslim.app.data.Strings.t("● الإذاعة") else com.almuslim.app.data.Strings.t(tab.label),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = if (compact) 9.sp else 12.sp,
                        color = if (isActive || live) AlColors.gold else idleTint
                    )
                }
            }
        }
    }
}
