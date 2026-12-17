package com.almuslim.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.quran.QuranAudio
import com.almuslim.app.quran.QuranDownloads
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class QuranDownloadTest {

    @Test
    fun downloadFatihaThenPlayFromDisk() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        QuranAudio.loadReciter(ctx)
        val latch = CountDownLatch(1)
        QuranDownloads.downloadSurah(ctx, "Alafasy_128kbps", 1, QuranDownloads.Kind.AYAH) { latch.countDown() }
        assertTrue("download timed out", latch.await(90, TimeUnit.SECONDS))
        val st = QuranDownloads.state("Alafasy_128kbps", 1, QuranDownloads.Kind.AYAH)
        println("DL_STATE done=${st.done} total=${st.total} bytes=${st.bytes} failed=${st.failed}")
        assertTrue("not all ayahs downloaded", st.done == st.total && st.total == 7)
        (1..7).forEach { a ->
            val f = QuranDownloads.localAyah(ctx, "Alafasy_128kbps", 1, a)
            assertTrue("ayah $a missing on disk", f != null && f.length() > 0)
        }
        // حذف ملف واحد: المفروض يرجع للشبكة مش يعلّق
        QuranDownloads.ayahFile(ctx, "Alafasy_128kbps", 1, 3).delete()
        assertTrue("deleted file still reported local", QuranDownloads.localAyah(ctx, "Alafasy_128kbps", 1, 3) == null)
        assertTrue("other ayahs lost", QuranDownloads.localAyah(ctx, "Alafasy_128kbps", 1, 4) != null)
        println("DL_BYTES=" + QuranDownloads.bytesOnDisk(ctx, "Alafasy_128kbps", QuranDownloads.Kind.AYAH))
    }
}
