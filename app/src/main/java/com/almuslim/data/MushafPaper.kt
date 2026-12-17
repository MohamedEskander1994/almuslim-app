package com.almuslim.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * خلفيات صفحة المصحف: قائمة فاتحة للنهار وقائمة داكنة لليل،
 * والاختيار بيتحفظ في الإعدادات وبيخص صفحة المصحف بس.
 */
object MushafPaper {

    data class Option(val id: String, val label: String, val light: Long, val dark: Long)

    val options = listOf(
        Option("white", "أبيض ناصع", 0xFFFFFFFF, 0xFF151B28),
        Option("cream", "ورق كريمي", 0xFFF4EDDD, 0xFF0E1626),
        Option("parchment", "ورق دافئ", 0xFFF7E9CD, 0xFF1D1710),
        Option("green", "أخضر هادي", 0xFFE8F0E7, 0xFF0F201A),
        Option("grey", "رمادي فاتح", 0xFFF0F1F3, 0xFF181C22)
    )

    var selected by mutableStateOf("white")
        private set

    fun load(context: Context) {
        selected = Settings(context).mushafPaper
    }

    fun select(context: Context, id: String) {
        selected = options.firstOrNull { it.id == id }?.id ?: "white"
        Settings(context).mushafPaper = selected
    }

    fun color(dark: Boolean = com.almuslim.app.ui.AlColors.dark): Color {
        val o = options.firstOrNull { it.id == selected } ?: options.first()
        return Color(if (dark) o.dark else o.light)
    }
}
