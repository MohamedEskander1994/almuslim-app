package com.almuslim.app

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.almuslim.app.speech.OfflineModel
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasmeeScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class TasmeeOfflineUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun show(state: OfflineModel.State?, said: String = "") {
        rule.activity.setContent {
            AlMuslimTheme {
                TasmeeScreen(onBack = {}, initialPage = 31, previewSaid = said, previewModel = state)
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun exists(text: String): Boolean =
        rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun absentModelShowsDownloadButtonAndSize() {
        show(OfflineModel.State.Absent)
        assertTrue(exists("التسميع أوفلاين"))
        assertTrue(exists("مش متحمّل"))
        assertTrue(exists("٦٠ م.ب"))
        assertTrue(exists("حمّل النموذج"))
    }

    @Test
    fun downloadingShowsPercentAndProgress() {
        show(OfflineModel.State.Downloading(44_000_000L, 104_351_896L))
        assertTrue(exists("٤٢٪"))
    }

    @Test
    fun readyShowsOfflineReadyAndDelete() {
        show(OfflineModel.State.Ready)
        assertTrue(exists("جاهز"))
        assertTrue(exists("امسح النموذج"))
    }

    @Test
    fun voiceSessionShowsTranscriptAndCounters() {
        show(OfflineModel.State.Ready, "الحج أشهر معلومات فمن فرض الحج فلا رفث")
        assertTrue(exists("التسميع بالصوت"))
        assertTrue(exists("الحج أشهر معلومات"))
        assertTrue(exists("صح"))
    }
}
