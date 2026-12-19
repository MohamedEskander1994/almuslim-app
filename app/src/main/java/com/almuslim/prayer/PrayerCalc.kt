package com.almuslim.app.prayer

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** A single prayer (or sunrise) time on a given day. */
data class PrayerEntry(val key: String, val label: String, val at: ZonedDateTime)

/**
 * طريقة حساب المواقيت: زاوية الفجر، وزاوية العشاء أو عدد دقايق بعد المغرب.
 * لما [ishaMinutes] تكون موجودة، العشاء بيتحسب بعد المغرب بالدقايق دى مش بزاوية.
 */
data class CalcMethod(
    val id: String,
    val name: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutes: Int? = null
)

object CalcMethods {
    val EGYPTIAN = CalcMethod("egypt", com.almuslim.app.data.Strings.t("الهيئة المصرية العامة للمساحة"), 19.5, 17.5)

    val all: List<CalcMethod> = listOf(
        EGYPTIAN,
        CalcMethod("umm_alqura", com.almuslim.app.data.Strings.t("أم القرى"), 18.5, 0.0, 90),
        CalcMethod("mwl", com.almuslim.app.data.Strings.t("رابطة العالم الإسلامي"), 18.0, 17.0),
        CalcMethod("isna", com.almuslim.app.data.Strings.t("أمريكا الشمالية (ISNA)"), 15.0, 15.0),
        CalcMethod("karachi", com.almuslim.app.data.Strings.t("كراتشي"), 18.0, 18.0),
        CalcMethod("dubai", com.almuslim.app.data.Strings.t("دبي"), 18.2, 18.2),
        CalcMethod("kuwait", com.almuslim.app.data.Strings.t("الكويت"), 18.0, 17.5),
        CalcMethod("qatar", com.almuslim.app.data.Strings.t("قطر"), 18.5, 0.0, 90),
        CalcMethod("turkey", com.almuslim.app.data.Strings.t("تركيا"), 18.0, 17.0),
        CalcMethod("singapore", com.almuslim.app.data.Strings.t("سنغافورة"), 20.0, 18.0),
        CalcMethod("tehran", com.almuslim.app.data.Strings.t("طهران"), 17.7, 14.0)
    )

    fun byId(id: String?): CalcMethod = all.firstOrNull { it.id == id } ?: EGYPTIAN
}

/**
 * Prayer time calculation, ported from the web app so both versions give the same numbers.
 * Default method: Egyptian General Authority of Survey (Fajr 19.5°, Isha 17.5°), Asr by shadow factor 1.
 */
object PrayerCalc {

    const val FAJR_ANGLE = 19.5
    const val ISHA_ANGLE = 17.5
    const val ASR_FACTOR = 1.0
    private const val RISE_SET_ANGLE = 0.833

    /** المنطقة الزمنية الحالية — بتتغير حسب المدينة المختارة (افتراضى: القاهرة). */
    var ZONE: ZoneId = ZoneId.of("Africa/Cairo")

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x))
    private fun darccos(x: Double) = Math.toDegrees(acos(x))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))

    private fun fix(a: Double, b: Double): Double {
        val r = a - b * floor(a / b)
        return if (r < 0) r + b else r
    }

    private fun fixAngle(a: Double) = fix(a, 360.0)
    private fun fixHour(a: Double) = fix(a, 24.0)

    private fun julian(year0: Int, month0: Int, day: Int): Double {
        var year = year0
        var month = month0
        if (month <= 2) {
            year -= 1
            month += 12
        }
        val a = floor(year / 100.0)
        val b = 2 - a + floor(a / 4)
        return floor(365.25 * (year + 4716)) + floor(30.6001 * (month + 1)) + day + b - 1524.5
    }

    /** Sun declination in degrees and the equation of time in hours. */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val decl = darcsin(dsin(e) * dsin(l))
        val eqt = q / 15.0 - fixHour(ra)
        return decl to eqt
    }

    private fun midDay(jd: Double, time: Double): Double = fixHour(12.0 - sunPosition(jd + time).second)

    private fun sunAngleTime(jd: Double, lat: Double, angle: Double, time: Double, beforeNoon: Boolean): Double {
        val decl = sunPosition(jd + time).first
        val noon = midDay(jd, time)
        val cosValue = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))
        val clamped = cosValue.coerceIn(-1.0, 1.0)
        val t = 1.0 / 15.0 * darccos(clamped)
        return noon + (if (beforeNoon) -t else t)
    }

    private fun asrAngle(lat: Double, jd: Double, time: Double, factor: Double): Double {
        val decl = sunPosition(jd + time).first
        return -darccot(factor + dtan(abs(lat - decl)))
    }

    /** Times for one day, as zoned date-times in the app's time zone. */
    fun timesFor(
        date: LocalDate,
        lat: Double,
        lng: Double,
        method: CalcMethod = CalcMethods.EGYPTIAN,
        asrHanafi: Boolean = false,
        zone: ZoneId = ZONE
    ): List<PrayerEntry> {
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - lng / (15.0 * 24.0)
        val tzHours = date.atTime(12, 0).atZone(zone).offset.totalSeconds / 3600.0

        val guesses = mapOf(
            "fajr" to 5.0 / 24.0,
            "sunrise" to 6.0 / 24.0,
            "dhuhr" to 12.0 / 24.0,
            "asr" to 13.0 / 24.0,
            "maghrib" to 18.0 / 24.0,
            "isha" to 18.0 / 24.0
        )

        val asrFactor = if (asrHanafi) 2.0 else ASR_FACTOR
        val solar = LinkedHashMap<String, Double>()
        solar["fajr"] = sunAngleTime(jd, lat, method.fajrAngle, guesses.getValue("fajr"), true)
        solar["sunrise"] = sunAngleTime(jd, lat, RISE_SET_ANGLE, guesses.getValue("sunrise"), true)
        solar["dhuhr"] = midDay(jd, guesses.getValue("dhuhr"))
        solar["asr"] = sunAngleTime(jd, lat, asrAngle(lat, jd, guesses.getValue("asr"), asrFactor), guesses.getValue("asr"), false)
        solar["maghrib"] = sunAngleTime(jd, lat, RISE_SET_ANGLE, guesses.getValue("maghrib"), false)
        // القيم هنا بالساعات، فالدقايق بتتقسم على ٦٠ (مش ٦٠×٢٤)
        solar["isha"] = method.ishaMinutes?.let { solar.getValue("maghrib") + it / 60.0 }
            ?: sunAngleTime(jd, lat, method.ishaAngle, guesses.getValue("isha"), false)

        val labels = linkedMapOf(
            "fajr" to com.almuslim.app.data.Strings.t("الفجر"),
            "sunrise" to com.almuslim.app.data.Strings.t("الشروق"),
            "dhuhr" to com.almuslim.app.data.Strings.t("الظهر"),
            "asr" to com.almuslim.app.data.Strings.t("العصر"),
            "maghrib" to com.almuslim.app.data.Strings.t("المغرب"),
            "isha" to com.almuslim.app.data.Strings.t("العشاء")
        )

        return labels.map { (key, label) ->
            val hours = solar.getValue(key) + tzHours - lng / 15.0
            // التقريب لأقرب دقيقة: الهيئة المصرية بتعلن المواقيت بالدقيقة،
            // والقيمة الخام بتطلع أحيانًا ٢٠–٣٠ ثانية قبل الدقيقة فالأذان يبقى «قبل الميعاد».
            val minutes = Math.round(hours * 60.0)
            // بنبني الوقت من ساعته المحلية نفسها، مش من «بداية اليوم + ثواني»،
            // عشان يوم بداية التوقيت الصيفي (اللي ساعة ١٢ بالليل مش موجودة فيه) ما يزحش كل المواقيت ساعة.
            val local = java.time.LocalTime.of(((minutes / 60) % 24).toInt(), (minutes % 60).toInt())
            PrayerEntry(key, label, date.atTime(local).atZone(zone))
        }
    }

    /** All entries for yesterday, today and tomorrow, so the current/next pair works across midnight. */
    fun window(
        now: ZonedDateTime,
        lat: Double,
        lng: Double,
        method: CalcMethod = CalcMethods.EGYPTIAN,
        asrHanafi: Boolean = false
    ): List<PrayerEntry> {
        val today = now.toLocalDate()
        return timesFor(today.minusDays(1), lat, lng, method, asrHanafi) +
            timesFor(today, lat, lng, method, asrHanafi) +
            timesFor(today.plusDays(1), lat, lng, method, asrHanafi)
    }

    fun currentAndNext(
        now: ZonedDateTime,
        lat: Double,
        lng: Double,
        method: CalcMethod = CalcMethods.EGYPTIAN,
        asrHanafi: Boolean = false
    ): Pair<PrayerEntry, PrayerEntry> {
        val all = window(now, lat, lng, method, asrHanafi).filter { it.key != "sunrise" }.sortedBy { it.at }
        val current = all.lastOrNull { !it.at.isAfter(now) } ?: all.first()
        val next = all.firstOrNull { it.at.isAfter(now) } ?: all.last()
        return current to next
    }

    /** Compass-free qibla bearing in degrees from true north, kept for the prayer screen header later. */
    fun qiblaBearing(lat: Double, lng: Double): Double {
        val kaabaLat = 21.4225
        val kaabaLng = 39.8262
        val dLng = Math.toRadians(kaabaLng - lng)
        val latRad = Math.toRadians(lat)
        val kaabaRad = Math.toRadians(kaabaLat)
        val y = sin(dLng)
        val x = cos(latRad) * tan(kaabaRad) - sin(latRad) * cos(dLng)
        return fix(Math.toDegrees(atan2(y, x)), 360.0)
    }
}
