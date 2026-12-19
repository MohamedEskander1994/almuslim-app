package com.almuslim.app

import com.almuslim.app.data.Settings
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** افتراضيات اللوحة (app_prefs): بتتطبق على الفاضى بس، وما تمسحش اختيار المستخدم. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PanelPrefsTest {

    private fun json(vararg pairs: Pair<String, Any>): JSONObject {
        val o = JSONObject()
        pairs.forEach { (k, v) -> o.put(k, v) }
        return o
    }

    @Test
    fun appliesWhenUnset() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val s = Settings(ctx)
        s.applyPanelDefaults(
            json(
                "city_name" to "الإسكندرية", "dst_mode" to "off", "calc_method" to "mwl",
                "asr_hanafi" to true, "remind_before" to false, "remind_minutes" to 15,
                "adhan_sound" to "short", "morning_h" to 5, "morning_m" to 45,
                "salawat_per_day" to 7, "quran_font_size" to 24, "dark_mode" to true,
                "enabled" to org.json.JSONArray(listOf("fajr", "isha"))
            )
        )
        assertEquals("الإسكندرية", s.cityName)
        assertEquals("off", s.dstMode)
        assertEquals("mwl", s.calcMethodId)
        assertTrue(s.asrHanafi)
        assertFalse(s.remindBefore)
        assertEquals(15, s.remindBeforeMinutes)
        assertEquals("short", s.adhanSound)
        assertEquals(5 to 45, s.adhkarTime("morning", 6, 0))
        assertEquals(7, s.salawatPerDay)
        assertEquals(24, s.quranFontSize)
        assertTrue(s.darkMode)
        assertEquals(setOf("fajr", "isha"), s.enabled)
    }

    @Test
    fun doesNotOverrideUserChoice() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val s = Settings(ctx)
        s.cityName = "القاهرة"
        s.quranFontSize = 19
        s.remindBefore = true
        s.applyPanelDefaults(
            json("city_name" to "أسوان", "quran_font_size" to 30, "remind_before" to false)
        )
        assertEquals("القاهرة", s.cityName)
        assertEquals(19, s.quranFontSize)
        assertTrue(s.remindBefore)
    }
}
