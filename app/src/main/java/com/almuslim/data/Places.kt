package com.almuslim.app.data

import android.content.Context
import org.json.JSONArray

/**
 * دول ومدن العالم لمواقيت الصلاة.
 * البيانات من GeoNames (cities15000) برخصة CC BY 4.0، مع أسماء الدول بالعربي،
 * ومنطقة زمنية لكل مدينة، وطريقة حساب افتراضية لكل دولة.
 */
object Places {

    data class City(
        val nameAr: String,
        val nameEn: String,
        val admin1: String,
        val tz: String,
        val lat: Double,
        val lng: Double
    ) {
        val display: String get() = nameAr.ifBlank { nameEn }
    }

    data class Country(
        val iso2: String,
        val nameAr: String,
        val nameEn: String,
        val method: String,
        val cities: List<City>
    ) {
        val display: String get() = nameAr.ifBlank { nameEn }
    }

    const val DEFAULT_ISO = "EG"
    const val DEFAULT_CITY = "الغربية"

    @Volatile
    private var cached: List<Country>? = null

    fun all(context: Context): List<Country> {
        cached?.let { return it }
        val list = runCatching {
            val text = context.assets.open("places.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(text)
            ArrayList<Country>(arr.length()).apply {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cs = o.getJSONArray("cities")
                    val cities = ArrayList<City>(cs.length())
                    for (j in 0 until cs.length()) {
                        val c = cs.getJSONObject(j)
                        cities.add(
                            City(
                                nameAr = c.optString("nameAr"),
                                nameEn = c.optString("nameEn"),
                                admin1 = c.optString("admin1"),
                                tz = c.optString("tz", "UTC"),
                                lat = c.optDouble("lat", 0.0),
                                lng = c.optDouble("lng", 0.0)
                            )
                        )
                    }
                    add(
                        Country(
                            iso2 = o.optString("iso2"),
                            nameAr = o.optString("nameAr"),
                            nameEn = o.optString("nameEn"),
                            method = o.optString("method", "mwl"),
                            cities = cities
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
        cached = list
        return list
    }

    fun country(context: Context, iso2: String): Country? =
        all(context).firstOrNull { it.iso2.equals(iso2, ignoreCase = true) }

    fun city(context: Context, iso2: String, name: String): City? =
        country(context, iso2)?.cities?.firstOrNull { it.nameAr == name || it.nameEn == name }

    /** أقرب مدينة للموقع الحالى (بالدرجات) — للكشف التلقائى. */
    private val tzAr = mapOf(
        "Cairo" to "القاهرة", "Riyadh" to "الرياض", "Dubai" to "دبي", "Kuwait" to "الكويت",
        "Qatar" to "الدوحة", "Bahrain" to "البحرين", "Muscat" to "مسقط", "Amman" to "عمّان",
        "Beirut" to "بيروت", "Damascus" to "دمشق", "Baghdad" to "بغداد", "Gaza" to "غزة",
        "Hebron" to "الخليل", "Aden" to "عدن", "Khartoum" to "الخرطوم", "Tripoli" to "طرابلس",
        "Tunis" to "تونس", "Algiers" to "الجزائر", "Casablanca" to "الدار البيضاء",
        "London" to "لندن", "Dublin" to "دبلن", "Paris" to "باريس", "Berlin" to "برلين",
        "Rome" to "روما", "Madrid" to "مدريد", "Lisbon" to "لشبونة", "Amsterdam" to "أمستردام",
        "Brussels" to "بروكسل", "Zurich" to "زيورخ", "Vienna" to "فيينا", "Stockholm" to "ستوكهولم",
        "Oslo" to "أوسلو", "Copenhagen" to "كوبنهاجن", "Helsinki" to "هلسنكي", "Warsaw" to "وارسو",
        "Prague" to "براغ", "Athens" to "أثينا", "Istanbul" to "إسطنبول", "Moscow" to "موسكو",
        "Kyiv" to "كييف", "Bucharest" to "بوخارست", "Sofia" to "صوفيا", "Budapest" to "بودابست",
        "Belgrade" to "بلغراد", "Sarajevo" to "سراييفو", "Tirane" to "تيرانا", "Skopje" to "سكوبيه",
        "New_York" to "نيويورك", "Chicago" to "شيكاغو", "Denver" to "دنفر", "Los_Angeles" to "لوس أنجلوس",
        "Toronto" to "تورونتو", "Vancouver" to "فانكوفر", "Mexico_City" to "مكسيكو سيتي",
        "Sao_Paulo" to "ساو باولو", "Buenos_Aires" to "بوينس آيرس", "Sydney" to "سيدني",
        "Melbourne" to "ملبورن", "Auckland" to "أوكلاند", "Tokyo" to "طوكيو", "Seoul" to "سيول",
        "Shanghai" to "شنغهاي", "Hong_Kong" to "هونغ كونغ", "Singapore" to "سنغافورة",
        "Kuala_Lumpur" to "كوالالمبور", "Jakarta" to "جاكرتا", "Karachi" to "كراتشي",
        "Kolkata" to "كولكاتا", "Dhaka" to "دكا", "Kabul" to "كابول", "Tehran" to "طهران",
        "Lagos" to "لاغوس", "Nairobi" to "نيروبي", "Johannesburg" to "جوهانسبرغ",
        "Addis_Ababa" to "أديس أبابا", "Dakar" to "داكار", "Almaty" to "ألماتي", "Tashkent" to "طشقند",
        "Baku" to "باكو", "Tbilisi" to "تبليسي", "Yerevan" to "يريفان"
    )

    /** اسم المنطقة الزمنية بالعربي، أو نص فاضي لو مش معروفة/مش مختلفة عن توقيت القاهرة. */
    fun tzLabelAr(tz: String): String {
        if (tz == "Africa/Cairo" || tz.isBlank()) return ""
        val city = tz.substringAfterLast('/')
        val name = tzAr[city] ?: tzAr[city.replace('_', ' ')] ?: return ""
        return "توقيت " + name
    }

    fun nearest(context: Context, lat: Double, lng: Double): Pair<Country, City>? {
        var best: Pair<Country, City>? = null
        var bestD = Double.MAX_VALUE
        all(context).forEach { country ->
            country.cities.forEach { c ->
                val dLat = (c.lat - lat) * (c.lat - lat)
                val dLng = (c.lng - lng) * (c.lng - lng) * kotlin.math.cos(Math.toRadians(lat)) * kotlin.math.cos(Math.toRadians(lat))
                val d = dLat + dLng
                if (d < bestD) {
                    bestD = d
                    best = country to c
                }
            }
        }
        return best
    }
}
