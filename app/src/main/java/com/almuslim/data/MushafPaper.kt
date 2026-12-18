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
        Option("white", "أبيض ناصع", 0xFFFFFFFF, 0xFF000000),
        Option("cream", "ورق كريمي", 0xFFF4EDDD, 0xFF000000),
        Option("parchment", "ورق دافئ", 0xFFF7E9CD, 0xFF000000),
        Option("green", "أخضر هادي", 0xFFE8F0E7, 0xFF000000),
        Option("grey", "رمادي فاتح", 0xFFF0F1F3, 0xFF000000)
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

    /** فى الوضع الليلى: خلفية سوداء وكتابة بيضا (بطلب المستخدم) مهما كان اللون المختار. */
    fun color(dark: Boolean = com.almuslim.app.ui.AlColors.dark): Color {
        val o = options.firstOrNull { it.id == selected } ?: options.first()
        return Color(if (dark) o.dark else o.light)
    }
}
