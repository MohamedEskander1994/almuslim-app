package com.almuslim.app.data

/** Egyptian governorates with their capitals' coordinates, same values the web app uses. */
data class Governorate(val name: String, val lat: Double, val lng: Double)

object Governorates {
    val all: List<Governorate> = listOf(
        Governorate("الإسكندرية", 31.2000924, 29.9187387),
        Governorate("القاهرة", 30.0444196, 31.2357116),
        Governorate("الجيزة", 30.0130557, 31.2088526),
        Governorate("القليوبية", 30.4659929, 31.1848307),
        Governorate("الغربية", 30.7865086, 31.0003757),
        Governorate("المنوفية", 30.5604617, 31.0092464),
        Governorate("الدقهلية", 31.0409483, 31.3784704),
        Governorate("الشرقية", 30.5765383, 31.5040656),
        Governorate("البحيرة", 31.0424566, 30.4727503),
        Governorate("كفر الشيخ", 31.1090958, 30.9426359),
        Governorate("دمياط", 31.4175388, 31.8144434),
        Governorate("بورسعيد", 31.2652893, 32.3018661),
        Governorate("الإسماعيلية", 30.5964923, 32.2714587),
        Governorate("السويس", 29.9667903, 32.5498277),
        Governorate("الفيوم", 29.3084021, 30.8428497),
        Governorate("بني سويف", 29.0661274, 31.0993845),
        Governorate("المنيا", 28.0870967, 30.7618397),
        Governorate("أسيوط", 27.1783117, 31.1859257),
        Governorate("سوهاج", 26.5590737, 31.6956705),
        Governorate("قنا", 26.155061, 32.7160121),
        Governorate("الأقصر", 25.6872431, 32.6396357),
        Governorate("أسوان", 24.088938, 32.8998293),
        Governorate("مطروح", 31.3543445, 27.2373159),
        Governorate("البحر الأحمر", 27.2578957, 33.8116067),
        Governorate("جنوب سيناء", 27.9654198, 34.3617769),
        Governorate("شمال سيناء", 31.132093, 33.8032762),
        Governorate("الوادي الجديد", 25.4514104, 30.5462164),
        Governorate("الجيزة - ٦ أكتوبر", 29.9285, 30.9188)
    )

    /** المدينة الافتراضية لأول تشغيل قبل أي اختيار أو تحديد من الموقع: الغربية (طنطا). */
    val default: Governorate = all.firstOrNull { it.name == "الغربية" } ?: all.first()

    /** المحافظة بالاسم العربى زى ما هو مخزّن. */
    fun byName(name: String): Governorate? = all.firstOrNull { it.name == name }

    /** أقرب محافظة لإحداثيات معينة (المسافة بالتقريب المستوى، كفاية لمسافة مئات الكيلومترات). */
    fun nearest(lat: Double, lng: Double): Governorate {
        var best = default
        var bestD = Double.MAX_VALUE
        all.forEach { g ->
            val dLat = g.lat - lat
            val dLng = (g.lng - lng) * Math.cos(Math.toRadians(lat))
            val d = dLat * dLat + dLng * dLng
            if (d < bestD) {
                bestD = d
                best = g
            }
        }
        return best
    }
}
