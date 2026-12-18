package com.almuslim

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.quran.QuranAudio
import com.almuslim.app.quran.QuranDownloads
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

/** بيتأكد إن التشغيل بيقرأ من الملفات اللي على الجهاز، مش من الشبكة، لو الملف موجود. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class OfflinePlaybackTest {

    @Test
    fun playsAyahFromLocalFile() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        QuranAudio.loadReciter(ctx)
        QuranAudio.selectReciter(ctx, "Alafasy_128kbps")
        val f = QuranDownloads.ayahFile(ctx, "Alafasy_128kbps", 2, 5)
        f.parentFile?.mkdirs()
        f.writeBytes(ByteArray(4096))
        var captured: DataSource? = null
        ShadowMediaPlayer.setMediaInfoProvider { ds ->
            captured = ds
            ShadowMediaPlayer.MediaInfo(1000, 0)
        }
        QuranAudio.playAyah(2, 5)
        println("OFFLINE_AYAH_SRC=" + captured)
        assertNotNull("no data source was set", captured)
        assertEquals(DataSource.toDataSource(f.absolutePath), captured)
        QuranAudio.stop()
    }

    @Test
    fun playsWordFromLocalFile() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        QuranAudio.loadReciter(ctx)
        // الملف بيتخزن برقم مقطع الصوت (مش ترتيب الكلمة)، فبنجيبه من نفس الجدول
        val idx = com.almuslim.app.data.WordAudio.index(ctx, 2, 5, 3)
        check(idx > 0) { "no audio index for 2:5:3" }
        val f = QuranDownloads.wordFile(ctx, 2, 5, idx)
        f.parentFile?.mkdirs()
        f.writeBytes(ByteArray(2048))
        var captured: DataSource? = null
        ShadowMediaPlayer.setMediaInfoProvider { ds ->
            captured = ds
            ShadowMediaPlayer.MediaInfo(1000, 0)
        }
        QuranAudio.playWord(ctx, 2, 5, 3)
        println("OFFLINE_WORD_SRC=" + captured)
        assertNotNull("no data source was set", captured)
        assertEquals(DataSource.toDataSource(f.absolutePath), captured)
        QuranAudio.stop()
    }

    @Test
    fun fallsBackToNetworkWhenNoLocalFile() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        QuranAudio.loadReciter(ctx)
        QuranAudio.selectReciter(ctx, "Alafasy_128kbps")
        QuranDownloads.ayahFile(ctx, "Alafasy_128kbps", 9, 9).delete()
        var captured: DataSource? = null
        ShadowMediaPlayer.setMediaInfoProvider { ds ->
            captured = ds
            ShadowMediaPlayer.MediaInfo(1000, 0)
        }
        QuranAudio.playAyah(9, 9)
        println("ONLINE_FALLBACK_SRC=" + captured)
        assertNotNull("no data source was set", captured)
        assertEquals(DataSource.toDataSource("https://everyayah.com/data/Alafasy_128kbps/009009.mp3"), captured)
        QuranAudio.stop()
    }
}
