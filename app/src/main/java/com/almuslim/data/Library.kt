package com.almuslim.app.data

import android.content.Context
import org.json.JSONObject

data class LibraryFile(val name: String, val from: Int, val to: Int)
data class LibraryBook(
    val id: Int,
    val name: String,
    val author: String,
    val pages: Int,
    val files: List<LibraryFile> = emptyList(),
    val bytes: Int = 0,
    val licence: String = "",
    val source: String = "",
    val officialUrl: String? = null
)
data class LibrarySection(val id: String, val name: String, val books: List<LibraryBook>)
data class LibraryPage(val page: Int, val text: String)

object Library {

    private var cache: List<LibrarySection>? = null
    private val chunkCache = LinkedHashMap<String, List<LibraryPage>>()

    @Synchronized
    fun sections(context: Context): List<LibrarySection> {
        cache?.let { return it }
        val text = context.assets.open("library/manifest.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val sections = root.getJSONArray("sections")
        val out = ArrayList<LibrarySection>()
        for (i in 0 until sections.length()) {
            val s = sections.getJSONObject(i)
            val booksArr = s.optJSONArray("books") ?: continue
            val books = ArrayList<LibraryBook>()
            for (j in 0 until booksArr.length()) {
                val b = booksArr.getJSONObject(j)
                val filesArr = b.optJSONArray("files")
                val files = ArrayList<LibraryFile>()
                if (filesArr != null) {
                    for (k in 0 until filesArr.length()) {
                        val f = filesArr.getJSONObject(k)
                        files.add(LibraryFile(f.optString("f"), f.optInt("from"), f.optInt("to")))
                    }
                }
                books.add(
                    LibraryBook(
                        id = b.optInt("id"),
                        name = b.optString("name"),
                        author = b.optString("author"),
                        pages = b.optInt("pages"),
                        files = files,
                        bytes = b.optInt("bytes"),
                        licence = b.optString("lic"),
                        source = b.optString("src"),
                        officialUrl = b.optString("official_url").takeIf { it.isNotBlank() }
                    )
                )
            }
            out.add(LibrarySection(s.optString("id"), s.optString("name"), books))
        }
        cache = out
        return out
    }

    fun book(context: Context, id: Int): LibraryBook? =
        sections(context).flatMap { it.books }.firstOrNull { it.id == id }

    /** الملف (١٠٠ صفحة) اللي فيه الصفحة المطلوبة. */
    fun fileFor(book: LibraryBook, page: Int): LibraryFile? =
        book.files.firstOrNull { page >= it.from && page <= it.to }
            ?: book.files.minByOrNull { kotlin.math.abs(it.from - page) }

    /** صفحات ملف واحد بس — مش الكتاب كله. */
    @Synchronized
    fun chunk(context: Context, bookId: Int, fileName: String): List<LibraryPage> {
        val key = "$bookId/$fileName"
        chunkCache[key]?.let { return it }
        val text = runCatching {
            context.assets.open("library/$bookId/$fileName").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()
        val arr = runCatching { JSONObject(text).optJSONArray("pages") }.getOrNull() ?: return emptyList()
        val out = ArrayList<LibraryPage>(arr.length())
        for (i in 0 until arr.length()) {
            val p = arr.getJSONObject(i)
            out.add(LibraryPage(p.optInt("p"), p.optString("t")))
        }
        if (chunkCache.size > 8) {
            val oldest = chunkCache.keys.firstOrNull()
            if (oldest != null) chunkCache.remove(oldest)
        }
        chunkCache[key] = out
        return out
    }

    fun pagesFrom(context: Context, book: LibraryBook, startPage: Int): List<LibraryPage> {
        val file = fileFor(book, startPage) ?: return emptyList()
        return chunk(context, book.id, file.name).filter { it.page >= startPage }.ifEmpty {
            chunk(context, book.id, file.name)
        }
    }

    /** كل صفحات الكتاب — للاستخدام فى البحث والاختبارات بس. */
    @Synchronized
    fun pages(context: Context, bookId: Int): List<LibraryPage> {
        val book = book(context, bookId) ?: return emptyList()
        val all = ArrayList<LibraryPage>()
        book.files.forEach { f -> all.addAll(chunk(context, bookId, f.name)) }
        return all
    }

    fun licenceLine(book: LibraryBook): String {
        val licence = when (book.licence.lowercase()) {
            "nc" -> com.almuslim.app.data.Strings.t("CC BY-NC-SA (غير تجاري)")
            "" -> ""
            else -> book.licence
        }
        val parts = listOfNotNull(
            book.source.takeIf { it.isNotBlank() }?.let { "المصدر: $it" },
            licence.takeIf { it.isNotBlank() }?.let { "الترخيص: $it" }
        )
        return parts.joinToString(" · ")
    }
}
