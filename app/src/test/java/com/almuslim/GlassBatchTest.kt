package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.GlassBackdrop
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.ZonedDateTime

/** رندر الزجاج الحقيقي على الرئيسية + كارت الأذكار (قبل/بعد) + أيقونتين مقترحتين للشريط. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class GlassBatchTest {

    private fun shot(activity: androidx.activity.ComponentActivity, name: String) {
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun markMorningDone(done: Boolean) {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        val date = ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE).toLocalDate().toString()
        ctx.getSharedPreferences("adhkar_state", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("done_morning_$date", done).putBoolean("done_evening_$date", done).commit()
    }

    private fun home(name: String, dark: Boolean, adhkarDone: Boolean) {
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).darkMode = dark
        AlColors.dark = dark
        markMorningDone(adhkarDone)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shot(activity, name)
    }

    @Test fun homeDay() = home("glass-real-day.png", false, false)

    @Test fun homeNight() = home("glass-real-night.png", true, false)

    @Test fun homeDayDone() = home("glass-real-day-done.png", false, true)

    @Test fun homeNightDone() = home("glass-real-night-done.png", true, true)

    @Test fun boardA() = board("icon-a-board.png", false, 0)

    @Test fun boardB() = board("icon-b-board.png", false, 1)

    @Test fun boardANight() = board("icon-a-board-night.png", true, 0)

    @Test fun boardBNight() = board("icon-b-board-night.png", true, 1)

    private fun board(name: String, dark: Boolean, candidate: Int) {
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).darkMode = dark
        AlColors.dark = dark
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                Box(Modifier.fillMaxSize()) {
                    GlassBackdrop(Modifier.fillMaxSize())
                    IconBoard(candidate)
                }
            }
        }
        shot(activity, name)
    }

    @Test fun barCandidateA() = bar("bar-icon-a.png", false, 0)

    @Test fun barCandidateANight() = bar("bar-icon-a-night.png", true, 0)

    @Test fun barCandidateB() = bar("bar-icon-b.png", false, 1)

    @Test fun barCandidateBNight() = bar("bar-icon-b-night.png", true, 1)

    private fun bar(name: String, dark: Boolean, candidate: Int) {
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).darkMode = dark
        AlColors.dark = dark
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                Box(Modifier.fillMaxSize()) {
                    GlassBackdrop(Modifier.fillMaxSize())
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                        Text(
                            if (candidate == 0) "المقترح (أ): أيدٍ مرفوعة بالدعاء" else "المقترح (ب): ﷲ بالذهب",
                            fontSize = 14.sp, color = AlColors.ink,
                            modifier = Modifier.padding(16.dp)
                        )
                        Spacer(Modifier.height(120.dp))
                        FakeBar(candidate)
                    }
                }
            }
        }
        shot(activity, name)
    }
}

@Composable
private fun FakeBar(candidate: Int) {
    val items = listOf("الرئيسية", "الصلاة", "القرآن", null, "الإذاعة")
    val icons = listOf(
        com.almuslim.app.R.drawable.ic_bar_home,
        com.almuslim.app.R.drawable.ic_bar_prayer,
        com.almuslim.app.R.drawable.ic_bar_quran,
        0,
        com.almuslim.app.R.drawable.ic_bar_radio
    )
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0x8CFFFFFF), Color(0x33FFFFFF))))
            .border(1.dp, Color(0xCCFFFFFF), RoundedCornerShape(24.dp))
            .padding(vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            items.forEachIndexed { i, label ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (i == 3) {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            AdhkarIconCandidate(candidate, 23.dp)
                        }
                    } else {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(icons[i]),
                            contentDescription = null,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label ?: "الأذكار", fontSize = 10.sp,
                        color = if (i == 3) AlColors.gold else AlColors.ink2,
                        maxLines = 1, softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun AdhkarIconCandidate(which: Int, size: androidx.compose.ui.unit.Dp = 23.dp) {
    if (which == 0) {
        // أيدٍ مرفوعة بالدعاء: كفّين + أصابع، بتدرّج ذهبي
        ComposeCanvas(Modifier.size(size)) {
            val w = this.size.width
            val gold = Brush.verticalGradient(listOf(Color(0xFFFFE9B8), Color(0xFFE0B457), Color(0xFFA9761F)))
            val shade = Brush.verticalGradient(listOf(Color(0x00000000), Color(0x33000000)))
            fun hand(mirror: Boolean) {
                val dir = if (mirror) -1f else 1f
                val baseX = if (mirror) w * 0.86f else w * 0.14f
                // الكف
                drawOval(
                    brush = gold,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        if (mirror) baseX - w * 0.30f else baseX - w * 0.02f, w * 0.46f
                    ),
                    size = androidx.compose.ui.geometry.Size(w * 0.32f, w * 0.44f)
                )
                // الأصابع
                for (i in 0 until 4) {
                    val len = w * (0.34f - i * 0.03f)
                    val fx = baseX + dir * (w * (0.02f + i * 0.055f))
                    drawRoundRect(
                        brush = gold,
                        topLeft = androidx.compose.ui.geometry.Offset(fx - w * 0.028f, w * 0.50f - len),
                        size = androidx.compose.ui.geometry.Size(w * 0.056f, len + w * 0.12f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.03f, w * 0.03f)
                    )
                }
                // ظل خفيف على الحرف
                drawOval(
                    brush = shade,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        if (mirror) baseX - w * 0.30f else baseX - w * 0.02f, w * 0.72f
                    ),
                    size = androidx.compose.ui.geometry.Size(w * 0.32f, w * 0.18f)
                )
            }
            hand(false); hand(true)
        }
    } else {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val naskh = androidx.compose.runtime.remember(ctx) {
            FontFamily(androidx.compose.ui.text.font.Font("fonts/amiri-regular.ttf", assetManager = ctx.assets))
        }
        Text(
            "ﷲ",
            style = TextStyle(
                fontFamily = naskh,
                fontSize = (size.value * 0.95f).sp,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFE9B8), Color(0xFFE0B457), Color(0xFFA9761F)))
            )
        )
    }
}

@Composable
private fun IconBoard(which: Int) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AdhkarIconCandidate(which, 140.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                if (which == 0) "المقترح (أ): أيدٍ مرفوعة بالدعاء" else "المقترح (ب): ﷲ بالخط الذهبي",
                fontSize = 15.sp, color = AlColors.ink
            )
            Spacer(Modifier.height(30.dp))
            FakeBar(which)
        }
    }
}
