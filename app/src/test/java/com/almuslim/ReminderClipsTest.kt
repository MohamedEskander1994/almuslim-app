package com.almuslim.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ReminderClipsTest {

    @Test
    fun everyPrayerHasItsOwnClip() {
        val ctx: Application = ApplicationProvider.getApplicationContext()
        val keys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        val seen = HashMap<Int, String>()
        keys.forEach { key ->
            val id = ctx.resources.getIdentifier("reminder_$key", "raw", ctx.packageName)
            assertTrue("missing reminder_$key", id != 0)
            val bytes = ctx.resources.openRawResource(id).use { it.readBytes() }
            assertTrue("clip too small $key", bytes.size > 40_000)
            // رأس WAV: لازم يبدأ بـRIFF وWAVE
            assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
            val dup = seen.put(id, key)
            println("CLIP $key res=$id bytes=${bytes.size} dupOf=$dup")
        }
        // مفيش ملفين بنفس المحتوى
        val digests = keys.map { key ->
            val id = ctx.resources.getIdentifier("reminder_$key", "raw", ctx.packageName)
            ctx.resources.openRawResource(id).use { it.readBytes() }.contentHashCode()
        }
        assertEquals(keys.size, digests.toSet().size)
        // الجرس القديم لازم يكون اختفى
        assertEquals(0, ctx.resources.getIdentifier("reminder_chime", "raw", ctx.packageName))
        println("CLIP chime_gone=true")
    }
}
