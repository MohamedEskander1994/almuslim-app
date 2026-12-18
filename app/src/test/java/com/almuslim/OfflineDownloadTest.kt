package com.almuslim.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** تجربة الأوفلاين من غير إنترنت: بنحط ملفات الآيات في مكانها ونتأكد إن التطبيق بيعرفها وبيقراها من الجهاز. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineDownloadTest {

    @Test
    fun localFilesAreUsedWhenPresent() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val reciter = "Alafasy_128kbps"
        val d = com.almuslim.app.quran.QuranDownloads
        // نضيف ملفات آيات سورة الفاتحة (٧ آيات) بحجم وهمي
        for (a in 1..7) {
            val f = d.ayahFile(ctx, reciter, 1, a)
            f.parentFile?.mkdirs()
            f.writeBytes(ByteArray(1024) { 0x41 })
        }
        for (a in 1..7) assertTrue("ayah $a not seen as downloaded", d.isAyahDownloaded(ctx, reciter, 1, a))
        assertTrue("localAyah null", d.localAyah(ctx, reciter, 1, 1) != null)
        d.refresh(ctx, reciter, 1, com.almuslim.app.quran.QuranDownloads.Kind.AYAH)
        val st = d.state(reciter, 1, com.almuslim.app.quran.QuranDownloads.Kind.AYAH)
        println("OFFLINE state=$st bytes=${d.bytesOnDisk(ctx, reciter, com.almuslim.app.quran.QuranDownloads.Kind.AYAH)}")
        assertTrue("bytes on disk is zero", d.bytesOnDisk(ctx, reciter, com.almuslim.app.quran.QuranDownloads.Kind.AYAH) >= 7 * 1024L)
        // المسح بيشيلهم فعلاً
        d.deleteSurah(ctx, reciter, 1, com.almuslim.app.quran.QuranDownloads.Kind.AYAH)
        assertFalse("still downloaded after delete", d.isAyahDownloaded(ctx, reciter, 1, 1))
        assertEquals(0L, d.bytesOnDisk(ctx, reciter, com.almuslim.app.quran.QuranDownloads.Kind.AYAH))
    }
}
