package com.almuslim.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * تحديد المحافظة من موقع الجهاز.
 * القاعدة: نحسب المحافظة اللى النقطة جوّاها من حدود المحافظات (مش أقرب عاصمة)،
 * ولو دقة الموقع أسوأ من ٣٠٠ متر بنشوف دايرة الدقة بتعدى حدود محافظة تانية ولا لأ،
 * ولو بتعدى بنقول «مش متأكد» بدل ما نعرض محافظة غلط بثقة.
 */
object LocationDetector {

    const val TAG = "AlMuslimLoc"
    const val MAX_AGE_MS = 15 * 60 * 1000L
    const val CONFIDENT_ACCURACY_M = 300.0
    const val FRESH_WAIT_MS = 8000L

    data class Fix(
        val provider: String,
        val lat: Double,
        val lng: Double,
        val accuracyM: Double,
        val ageMs: Long
    )

    sealed class Result {
        data class Ok(val gov: Governorate, val fix: Fix) : Result()
        data class Unsure(val reason: String, val fix: Fix?) : Result()
        object NoPermission : Result()
        object Unavailable : Result()
    }

    private fun fixOf(loc: Location): Fix = Fix(
        provider = loc.provider ?: "?",
        lat = loc.latitude,
        lng = loc.longitude,
        accuracyM = if (loc.hasAccuracy()) loc.accuracy.toDouble() else Double.MAX_VALUE,
        ageMs = System.currentTimeMillis() - loc.time
    )

    /** أقرب موقع معروف من أى provider، ونطبع كل اللى لقيناه. */
    private fun bestLastKnown(lm: LocationManager): Fix? {
        var best: Fix? = null
        listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).forEach { p ->
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: return@forEach
            val f = fixOf(loc)
            Log.i(TAG, "lastKnown provider=${f.provider} lat=${f.lat} lng=${f.lng} acc=${f.accuracyM} ageMs=${f.ageMs}")
            if (best == null || f.ageMs < best!!.ageMs) best = f
        }
        return best
    }

    private suspend fun freshFix(context: Context): Fix? = withTimeoutOrNull(FRESH_WAIT_MS) {
        suspendCancellableCoroutine { cont ->
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm == null) { cont.resume(null); return@suspendCancellableCoroutine }
            val provider = when {
                runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) -> LocationManager.NETWORK_PROVIDER
                runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) -> LocationManager.GPS_PROVIDER
                else -> null
            }
            if (provider == null) { cont.resume(null); return@suspendCancellableCoroutine }
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (cont.isActive) cont.resume(fixOf(location))
                }
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
                @Deprecated("legacy")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
            }
            runCatching {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }.onFailure { cont.resume(null) }
            cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
        }
    }

    fun classify(context: Context, fix: Fix): Result {
        GovernorateMap.ensure(context)
        if (fix.ageMs > MAX_AGE_MS) {
            Log.i(TAG, "decision=stale ageMs=${fix.ageMs}")
            return Result.Unsure(com.almuslim.app.data.Strings.t("الموقع قديم"), fix)
        }
        val name = GovernorateMap.containing(fix.lat, fix.lng)
        if (name == null) {
            Log.i(TAG, "decision=outside lat=${fix.lat} lng=${fix.lng}")
            return Result.Unsure(com.almuslim.app.data.Strings.t("النقطة بره حدود المحافظات"), fix)
        }
        val gov = Governorates.byName(name)
        if (gov == null) {
            Log.i(TAG, "decision=unknown-name name=$name")
            return Result.Unsure(com.almuslim.app.data.Strings.t("محافظة غير معروفة"), fix)
        }
        if (fix.accuracyM > CONFIDENT_ACCURACY_M) {
            var sameGov = true
            for (k in 0 until 8) {
                val ang = Math.toRadians(k * 45.0)
                val dLat = (fix.accuracyM * Math.cos(ang)) / 111320.0
                val dLng = (fix.accuracyM * Math.sin(ang)) / (111320.0 * Math.cos(Math.toRadians(fix.lat)))
                val n = GovernorateMap.containing(fix.lat + dLat, fix.lng + dLng)
                if (n != name) { sameGov = false; break }
            }
            if (!sameGov) {
                Log.i(TAG, "decision=border-unsure name=$name acc=${fix.accuracyM}")
                return Result.Unsure(com.almuslim.app.data.Strings.t("قريب من حدود محافظة تانية"), fix)
            }
        }
        Log.i(TAG, "decision=ok name=$name acc=${fix.accuracyM} lat=${fix.lat} lng=${fix.lng} ageMs=${fix.ageMs}")
        return Result.Ok(gov, fix)
    }

    suspend fun detect(context: Context): Result {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        Log.i(TAG, "permission=$granted")
        if (!granted) return Result.NoPermission
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.Unavailable
        val last = bestLastKnown(lm)
        if (last != null && last.ageMs <= MAX_AGE_MS) return classify(context, last)
        val fresh = freshFix(context)
        if (fresh != null) {
            Log.i(TAG, "fresh provider=${fresh.provider} lat=${fresh.lat} lng=${fresh.lng} acc=${fresh.accuracyM}")
            return classify(context, fresh)
        }
        return if (last != null) classify(context, last) else Result.Unavailable
    }
}
