package com.almuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.quran.Tajweed

/**
 * دليل الألوان: صف لكل لون مستخدم فعلًا في التلوين — مربّع اللون + اسم الحكم بس.
 * مفيش أمثلة ولا شرح، ومفيش حكم مش مستخدم.
 */
private val legendRows = listOf(
    "ghunnah" to com.almuslim.app.data.Strings.t("غنة"),
    "idghaam" to com.almuslim.app.data.Strings.t("إدغام"),
    "ikhfa" to com.almuslim.app.data.Strings.t("إخفاء"),
    "iqlab" to com.almuslim.app.data.Strings.t("إقلاب"),
    "qalqalah" to com.almuslim.app.data.Strings.t("قلقلة"),
    "izhar" to com.almuslim.app.data.Strings.t("إظهار"),
    "madd" to com.almuslim.app.data.Strings.t("مد")
)

private fun swatch(key: String): androidx.compose.ui.graphics.Color =
    (if (AlColors.dark) Tajweed.colorDark(key) else Tajweed.color(key)) ?: AlColors.ink3

/** صفحة دليل وقواعد علامات التجويد. */
@Composable
internal fun TajweedLegendPage(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = AlColors.card,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(com.almuslim.app.data.Strings.t("إغلاق"), color = AlColors.gold) } },
        title = { Text(com.almuslim.app.data.Strings.t("دليل وقواعد علامات التجويد"), color = AlColors.ink, fontSize = 16.sp) },
        text = {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AlColors.card2)
                    .border(1.dp, AlColors.line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                legendRows.forEachIndexed { i, (key, name) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(swatch(key)))
                        Spacer(Modifier.width(10.dp))
                        Text(name, fontSize = 14.sp, color = AlColors.ink)
                        Spacer(Modifier.weight(1f))
                    }
                    if (i != legendRows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(AlColors.line))
                }
            }
        }
    )
}
