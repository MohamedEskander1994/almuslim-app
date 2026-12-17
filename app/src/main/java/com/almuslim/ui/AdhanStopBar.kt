package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** شريط يظهر جوه التطبيق طول ما الأذان شغال، فيه زرار إيقاف فورى. */
@Composable
fun AdhanStopBar(onStop: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp)).background(AlColors.card)
            .border(1.dp, AlColors.line2, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(AlIcons.volume, contentDescription = null, tint = AlColors.gold, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(com.almuslim.app.data.Strings.t("الأذان شغال"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink, modifier = Modifier.weight(1f))
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).background(AlColors.gold)
                .clickable(onClick = onStop).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(com.almuslim.app.data.Strings.t("إيقاف الأذان"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlColors.goldInk)
        }
    }
}
