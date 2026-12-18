package com.almuslim.app

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Khatma
import com.almuslim.app.data.Settings
import com.almuslim.app.radio.radioStations
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import com.almuslim.app.ui.TasmeeScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class Batch3Test {

    @get:Rule val rule = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun has(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun khatmaMath() {
        val s = Settings(context)
        Khatma.reset(s)
        assertEquals(0, Khatma.percent(0))
        assertEquals(5, Khatma.percent(31))
        assertEquals(100, Khatma.percent(604))
        assertEquals(144, Khatma.daysLeft(4, 31))
        Khatma.start(s, daily = 4, page = 1)
        val range = Khatma.todayRange(s, 31)
        println("KHATMA range=" + range + " left=" + Khatma.remaining(31))
        assertEquals(32, range?.first)
        assertEquals(35, range?.last)
        assertEquals(573, Khatma.remaining(31))
        assertTrue(Khatma.started(s))
        Khatma.reset(s)
        assertFalse(Khatma.started(s))
    }

    @Test
    fun bookmarksPersist() {
        val s = Settings(context)
        s.bookmarks = emptySet()
        assertTrue(s.toggleBookmark(31))
        assertTrue(31 in s.bookmarks)
        assertFalse(s.toggleBookmark(31))
        assertTrue(s.bookmarks.isEmpty())
        assertTrue(s.toggleBookmark(5))
        assertTrue(s.toggleBookmark(31))
        assertEquals(setOf(31), Settings(context).bookmarks)
        s.bookmarks = emptySet()
    }

    @Test
    fun tasmeeStartsFromButton() {
        rule.setContent { AlMuslimTheme { TasmeeScreen(onBack = {}) } }
        rule.waitForIdle()
        println("TASMEE setupHasStart=" + has("ابدأ التسميع"))
        assertTrue(has("ابدأ التسميع"))
        assertFalse(has("صح، الكلمة التالية"))
        rule.onAllNodesWithText("ابدأ التسميع").onFirst().performClick()
        rule.waitForIdle()
        println("TASMEE afterStart nextWord=" + has("صح، الكلمة التالية") + " counter=" + has("من الأول"))
        assertTrue(has("صح، الكلمة التالية"))
        assertFalse(has("ابدأ التسميع"))
        rule.onAllNodesWithText("صح، الكلمة التالية").onFirst().performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithText("تم ١ من", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun mushafBottomBarSheets() {
        Settings(context).bookmarks = emptySet()
        rule.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = 31) } }
        rule.waitForIdle()
        println("BAR index=" + has("الفهرس") + " khatma=" + has("الختمة") + " marks=" + has("العلامات"))
        assertTrue(has("الفهرس") && has("الختمة") && has("العلامات"))

        rule.onAllNodesWithText("الختمة").onFirst().performClick()
        rule.waitForIdle()
        assertTrue(has("الورد اليومى"))
        assertTrue(has("الصفحة ٣١ من ٦٠٤"))
        rule.onAllNodesWithText("إغلاق").onFirst().performClick()
        rule.waitForIdle()

        rule.onAllNodesWithText("الفهرس").onFirst().performClick()
        rule.waitForIdle()
        assertTrue(has("الأجزاء"))
        Settings(context).bookmarks = emptySet()
    }

    @Test
    fun adhanNotificationHasStopAction() {
        val intent = android.content.Intent(context, com.almuslim.app.notify.AdhanService::class.java)
            .putExtra(com.almuslim.app.notify.AdhanService.EXTRA_LABEL, "المغرب")
            .putExtra(com.almuslim.app.notify.AdhanService.EXTRA_FULL, true)
        val controller = Robolectric.buildService(com.almuslim.app.notify.AdhanService::class.java, intent).create()
        controller.startCommand(0, 1)
        val notification = shadowOf(controller.get()).lastForegroundNotification
        println("ADHAN notif=" + (notification != null) + " actions=" + notification?.actions?.map { it.title })
        assertTrue(notification != null)
        assertEquals(1, notification!!.actions.size)
        assertEquals("إيقاف", notification.actions[0].title.toString())
        assertTrue(notification.deleteIntent != null)
        com.almuslim.app.notify.AdhanPlayer.playing = true
        com.almuslim.app.notify.AdhanPlayer.stop(context)
        assertFalse(com.almuslim.app.notify.AdhanPlayer.playing)
    }

    @Test
    fun marksSheetShowsOnlyTheSavedPage() {
        Settings(context).bookmarks = setOf(31)
        rule.setContent {
            AlMuslimTheme { com.almuslim.app.ui.MushafBookmarksDialog(settings = Settings(context), currentPage = 31, onGo = {}, onClose = {}) }
        }
        rule.waitForIdle()
        val saved = rule.onAllNodesWithText("الصفحة ٣١", substring = true).fetchSemanticsNodes().isNotEmpty()
        println("MARKS savedRow=" + saved + " addButton=" + has("حط علامة"))
        assertTrue(saved)
        assertFalse(has("حط علامة"))
        assertFalse(has("شيل العلامة"))
        Settings(context).bookmarks = emptySet()
    }

    @Test
    fun radioStationsAreVerifiedHttps() {
        println("RADIO count=" + radioStations.size + " ids=" + radioStations.map { it.id })
        assertTrue(radioStations.size >= 10)
        assertTrue(radioStations.any { it.id == "minshawi" })
        assertTrue(radioStations.any { it.id == "sharjah" })
        assertTrue(radioStations.any { it.id == "ismail" })
        assertTrue(radioStations.any { it.id == "banna" })
        assertTrue(radioStations.any { it.id == "basit" })
        assertTrue(radioStations.any { it.id == "makkah" })
        assertTrue(radioStations.any { it.id == "sunnah" })
        radioStations.forEach { st ->
            assertTrue("station " + st.id + " has no url", st.urls.isNotEmpty())
            st.urls.forEach { url -> assertTrue("insecure url: " + url, url.startsWith("https://")) }
        }
    }
}
