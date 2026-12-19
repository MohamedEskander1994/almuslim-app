package com.almuslim.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.almuslim.app.data.AppConfig
import com.almuslim.app.data.Settings
import com.almuslim.app.data.Governorates
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.HomeScreen
import java.io.File
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * فحص قبول للرجوع: تغيير إعداد من نسخة إعدادات، الرجوع لنسخة أعلى،
 * والسلوك لو المستند اتشال أو بايظ. بيشتغل على نفس مسار التطبيق:
 * النسخة بتتحفظ في التخزين المحلي زي ما refresh بيعمل، و load هي اللي بيقراها.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ConfigRollbackTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val ctx: Context get() = RuntimeEnvironment.getApplication()

    private fun prefs() = ctx.getSharedPreferences("almuslim", 0)

    private fun deliver(version: Int, doc: String) {
        prefs().edit().putString("app_config_json", doc).putInt("app_config_version", version).commit()
        AppConfig.resetForTest()
        AppConfig.load(ctx)
    }

    private fun doc(version: Int, remind: Int, name: String = "المُسْلِم") = """
        {"version": $version,
         "app": {"name": "$name"},
         "defaults": {"remind_minutes": $remind, "calc_method": "egypt"}}
    """.trimIndent()

    @Test
    fun changeThenRevert() {
        prefs().edit().clear().commit()
        AppConfig.resetForTest()
        AppConfig.load(ctx)
        val base = Settings(ctx).remindBeforeMinutes
        println("ROLLBACK base remind=$base name=" + AppConfig.appName(ctx))
        assertEquals(10, base)

        // 1) نسخة تجريبية فيها تغيير غير مؤذي
        deliver(2, doc(2, 25, "تطبيق المسلم - تجربة"))
        val changed = Settings(ctx).remindBeforeMinutes
        println("ROLLBACK after change remind=$changed name=" + AppConfig.appName(ctx))
        assertEquals(25, changed)
        assertEquals("تطبيق المسلم - تجربة", AppConfig.appName(ctx))

        // 2) نفس القراءة من التخزين المحلي من غير نت = حالة الأوفلاين
        AppConfig.resetForTest()
        AppConfig.load(ctx)
        println("ROLLBACK offline remind=" + Settings(ctx).remindBeforeMinutes + " name=" + AppConfig.appName(ctx))
        assertEquals(25, Settings(ctx).remindBeforeMinutes)

        // 3) الرجوع: نسخة أعلى بالقيَم الأصلية
        deliver(3, doc(3, 10, "المُسْلِم"))
        println("ROLLBACK reverted remind=" + Settings(ctx).remindBeforeMinutes + " name=" + AppConfig.appName(ctx))
        assertEquals(10, Settings(ctx).remindBeforeMinutes)
        assertEquals("المُسْلِم", AppConfig.appName(ctx))
    }

    @Test
    fun corruptDocumentFallsBack() {
        prefs().edit().clear().commit()
        AppConfig.resetForTest()
        deliver(4, doc(4, 30))
        assertEquals(30, Settings(ctx).remindBeforeMinutes)

        // مستند بايظ برقم نسخة أعلى
        prefs().edit().putString("app_config_json", "{ هذا مش JSON").putInt("app_config_version", 5).commit()
        AppConfig.resetForTest()
        AppConfig.load(ctx) // ميتكسرش
        println("ROLLBACK corrupt remind=" + Settings(ctx).remindBeforeMinutes + " name=" + AppConfig.appName(ctx))
        assertEquals(30, Settings(ctx).remindBeforeMinutes) // آخر قيمة سليمة
        assertEquals("المُسْلِم", AppConfig.appName(ctx))
    }

    @Test
    fun missingDocumentUsesDefaults() {
        prefs().edit().clear().commit()
        AppConfig.resetForTest()
        AppConfig.load(ctx)
        println("ROLLBACK missing remind=" + Settings(ctx).remindBeforeMinutes + " name=" + AppConfig.appName(ctx) +
            " circles=" + AppConfig.circles(ctx).size + " tabs=" + AppConfig.tabs(ctx).size +
            " reciters=" + AppConfig.reciters(ctx).size + " adhkar=" + com.almuslim.app.data.Adhkar.categories.sumOf { it.items.size } +
            " hadith=" + AppConfig.hadith(ctx).size + " ann=" + AppConfig.announcements(ctx).size)
        assertEquals(10, Settings(ctx).remindBeforeMinutes)
        assertEquals("المُسْلِم", AppConfig.appName(ctx))
        assertEquals(8, AppConfig.circles(ctx).size)
        assertEquals(5, AppConfig.tabs(ctx).size)
        assertEquals(12, AppConfig.reciters(ctx).size)
        assertEquals(76, com.almuslim.app.data.Adhkar.categories.sumOf { it.items.size })
    }

    @Test
    fun corruptDocumentStillRenders() {
        prefs().edit().clear().commit()
        AppConfig.resetForTest()
        prefs().edit().putString("app_config_json", "[]").putInt("app_config_version", 9).commit()
        AppConfig.load(ctx)
        rule.setContent {
            AlMuslimTheme {
                HomeScreen(
                    governorate = Governorates.all.first { it.name == "الغربية" },
                    now = ZonedDateTime.now(PrayerCalc.ZONE),
                    onOpenPrayer = {}, onSelectTab = {}, onOpenSection = {}
                )
            }
        }
        rule.waitForIdle()
        Thread.sleep(200)
        lateinit var bitmap: Bitmap
        rule.runOnIdle {
            val decor = rule.activity.window.decorView
            bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bitmap))
        }
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, "cfg-rollback-corrupt.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(bitmap.width > 0)
        println("ROLLBACK corrupt render ok " + bitmap.width + "x" + bitmap.height)
    }
}
