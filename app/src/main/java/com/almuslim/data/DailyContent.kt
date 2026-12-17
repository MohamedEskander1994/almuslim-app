package com.almuslim.app.data

import android.content.Context
import java.time.LocalDate

/**
 * «حديث اليوم» و«دعاء اليوم»: اختيار ثابت بالتاريخ (نفس اليوم = نفس العنصر دايمًا)
 * من بيانات التطبيق نفسها اللى عليها مصادرها — مفيش نصوص مولّدة ولا مترجمة.
 */
object DailyContent {

    data class Item(val title: String, val text: String, val source: String)

    private var hadithCache: Item? = null
    private var hadithCacheDay: Long = -1

    /** حديث من صحيح البخارى: (كتاب، رقم حديث) مشتقين من رقم اليوم. */
    fun hadith(context: Context, date: LocalDate = LocalDate.now()): Item? {
        val day = date.toEpochDay()
        if (hadithCacheDay == day) hadithCache?.let { return it }
        val collection = "bukhari"
        val books = runCatching { Hadith.books(context, collection) }.getOrDefault(emptyList())
        if (books.isEmpty()) return null
        val book = books[((day % books.size) + books.size).toInt() % books.size]
        val items = runCatching { Hadith.hadithsOfBook(context, collection, book.number) }.getOrDefault(emptyList())
        if (items.isEmpty()) return null
        val pick = items[((day / books.size) % items.size).toInt() % items.size]
        val item = Item(
            title = com.almuslim.app.data.Strings.t("حديث اليوم"),
            text = pick.text,
            source = "صحيح البخاري · " + book.title + " · حديث " + pick.number
        )
        hadithCache = item
        hadithCacheDay = day
        return item
    }

    /** دعاء من أذكار التطبيق نفسها (نصها ومصدرها من الملفات المرفقة بالتطبيق). */
    fun dua(date: LocalDate = LocalDate.now()): Item {
        val pool = Adhkar.categories.flatMap { it.items }
        if (pool.isEmpty()) return Item("دعاء اليوم", "", "")
        val day = date.toEpochDay()
        val pick = pool[((day % pool.size) + pool.size).toInt() % pool.size]
        return Item(title = com.almuslim.app.data.Strings.t("دعاء اليوم"), text = pick.text, source = pick.ref)
    }
}
