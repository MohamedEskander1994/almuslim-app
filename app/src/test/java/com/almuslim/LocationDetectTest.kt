package com.almuslim.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.data.GovernorateMap
import com.almuslim.app.data.LocationDetector
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LocationDetectTest {

    private val ctx: Application = ApplicationProvider.getApplicationContext()

    private fun fix(lat: Double, lng: Double, acc: Double, ageMs: Long = 30_000L) =
        LocationDetector.Fix("gps", lat, lng, acc, ageMs)

    @Test
    fun containingGovernorate() {
        GovernorateMap.ensure(ctx)
        val cases = listOf(
            Triple("شبين الكوم", 30.5605, 31.0092) to "المنوفية",
            Triple("طنطا", 30.7865, 31.0004) to "الغربية",
            Triple("بنها", 30.4660, 31.1850) to "القليوبية",
            Triple("قويسنا", 30.5640, 31.1570) to "المنوفية",
            Triple("المحلة", 30.9700, 31.1670) to "الغربية",
            Triple("القاهرة", 30.0444, 31.2357) to "القاهرة"
        )
        cases.forEach { (p, want) ->
            val got = GovernorateMap.containing(p.second, p.third)
            println("MAP ${p.first} ${p.second},${p.third} -> $got (want $want)")
            assertEquals(want, got)
        }
    }

    @Test
    fun classifyGoodFix() {
        val r = LocationDetector.classify(ctx, fix(30.5605, 31.0092, 25.0))
        println("CLASSIFY good -> $r")
        assertEquals("المنوفية", (r as LocationDetector.Result.Ok).gov.name)
    }

    @Test
    fun classifyCoarseFixNearBorder() {
        // نقطة جوّه المنوفية على حدود القليوبية مباشرة: دقة ٢ كم → لازم يقول مش متأكد
        val r = LocationDetector.classify(ctx, fix(30.5200, 31.2240, 2000.0))
        println("CLASSIFY coarse -> $r")
        assertEquals(true, r is LocationDetector.Result.Unsure)
    }

    @Test
    fun classifyCoarseFixAwayFromBorder() {
        // دقة ٢ كم بس النقطة بعيدة عن الحدود → يسمّى المحافظة بثقة
        val r = LocationDetector.classify(ctx, fix(30.5640, 31.1570, 2000.0))
        println("CLASSIFY coarse-away -> $r")
        assertEquals("المنوفية", (r as LocationDetector.Result.Ok).gov.name)
    }

    @Test
    fun classifyStaleFix() {
        val r = LocationDetector.classify(ctx, fix(30.4660, 31.1850, 40.0, ageMs = 3 * 60 * 60 * 1000L))
        println("CLASSIFY stale -> $r")
        assertEquals(true, r is LocationDetector.Result.Unsure)
    }
}
