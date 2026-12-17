package com.almuslim.app.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.almuslim.app.prayer.PrayerCalc
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * شاشة القبلة: اتجاه الكعبة من إحداثيات المحافظة المختارة، مع بوصلة حقيقية من حسّاس الجهاز.
 * لو الجهاز مفيهوش بوصلة، بنعرض الزاوية من الشمال الحقيقي وبس.
 */
@Composable
fun QiblaScreen(
    lat: Double,
    lng: Double,
    placeName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        val context = LocalContext.current
        var azimuth by remember { mutableStateOf<Float?>(null) }

        DisposableEffect(Unit) {
            val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            if (manager == null) return@DisposableEffect onDispose { }
            var gravity: FloatArray? = null
            var geomag: FloatArray? = null
            var smoothed: Double? = null
            // مرشّح تمرير منخفض على الزاوية: ألفا صغيرة = ناعم، كبيرة = سريع.
            // بنزوّد ألفا لما الحركة تبقى كبيرة عشان المؤشر يلحق اللف السريع بدون تأخير محسوس.
            fun push(raw: Double) {
                val prev = smoothed
                smoothed = if (prev == null) raw else {
                    val diff = ((raw - prev + 540.0) % 360.0) - 180.0
                    val alpha = if (kotlin.math.abs(diff) > 20.0) 0.65 else 0.28
                    (prev + alpha * diff + 360.0) % 360.0
                }
                azimuth = smoothed!!.toFloat()
            }
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            val rotation = FloatArray(9)
                            SensorManager.getRotationMatrixFromVector(rotation, event.values)
                            val orientation = FloatArray(3)
                            SensorManager.getOrientation(rotation, orientation)
                            push((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0)
                        }
                        Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                        Sensor.TYPE_MAGNETIC_FIELD -> geomag = event.values.clone()
                    }
                    val g = gravity
                    val m = geomag
                    if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR && g != null && m != null) {
                        val rotation = FloatArray(9)
                        val inclination = FloatArray(9)
                        if (SensorManager.getRotationMatrix(rotation, inclination, g, m)) {
                            val orientation = FloatArray(3)
                            SensorManager.getOrientation(rotation, orientation)
                            push((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0)
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            val vector = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            if (vector != null) {
                manager.registerListener(listener, vector, SensorManager.SENSOR_DELAY_GAME)
            } else {
                manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                    manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
                }
                manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                    manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
                }
            }
            onDispose { manager.unregisterListener(listener) }
        }

        val bearing = remember(lat, lng) { PrayerCalc.qiblaBearing(lat, lng) }
        val distance = remember(lat, lng) { distanceToKaaba(lat, lng) }
        val heading = azimuth
        val needle = if (heading != null) (bearing - heading + 360.0) % 360.0 else bearing

        Box(modifier = modifier.fillMaxSize().background(AlColors.bg)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 18.dp, bottom = 32.dp)
            ) {
                ScreenHead(title = com.almuslim.app.data.Strings.t("القبلة"), iconRes = com.almuslim.app.R.drawable.ic_obj_qibla, onBack = onBack)
                Spacer(Modifier.height(2.dp))
                Text(com.almuslim.app.data.Strings.t("اتجاه الكعبة من موقعك"), style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = AlColors.ink3)
                Spacer(Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(AlColors.card)
                        .border(1.dp, AlColors.line, RoundedCornerShape(24.dp))
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompassDial(needleDegrees = needle, hasSensor = heading != null)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "القبلة على " + bearing.roundToInt().toString() + "° من الشمال",
                        fontWeight = FontWeight.Bold,
                        color = AlColors.ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (heading != null) "لف الموبايل على الأرض لحد ما رمز الكعبة يطلع لفوق"
                        else com.almuslim.app.data.Strings.t("مفيش بوصلة في الجهاز — الزاوية محسوبة من الشمال الحقيقي"),
                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                        color = AlColors.ink3
                    )
                }

                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(AlColors.card2)
                        .border(1.dp, AlColors.line, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    InfoLine(com.almuslim.app.data.Strings.t("المكان"), placeName)
                    Spacer(Modifier.height(8.dp))
                    InfoLine(com.almuslim.app.data.Strings.t("المسافة للكعبة"), distance.roundToInt().toString() + " كم")
                    if (heading != null) {
                        Spacer(Modifier.height(8.dp))
                        InfoLine(com.almuslim.app.data.Strings.t("اتجاه الجهاز الآن"), heading.roundToInt().toString() + "°")
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = AlColors.ink3)
        Text(value, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
    }
}

@Composable
internal fun CompassDial(needleDegrees: Double, hasSensor: Boolean) {
    Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 10f
            val bezel = radius * 0.085f
            val faceR = radius - bezel * 0.85f

            // ظل نازل تحت القرص — بيدّى إحساس إنه جسم مرفوع
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(androidx.compose.ui.graphics.Color(0x40101828), androidx.compose.ui.graphics.Color(0x00000000)),
                    center = Offset(center.x, center.y + radius * 0.10f),
                    radius = radius * 1.10f
                ),
                radius = radius * 1.10f,
                center = Offset(center.x, center.y + radius * 0.10f)
            )
            // هالة ذهبية خفيفة
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(
                        AlColors.gold.copy(alpha = 0.20f),
                        AlColors.gold.copy(alpha = 0.05f),
                        androidx.compose.ui.graphics.Color(0x00000000)
                    ),
                    center = center,
                    radius = radius * 1.04f
                ),
                radius = radius * 1.04f,
                center = center
            )
            // الإطار المعدنى (bezel) بلمعة من أعلى الشمال لظل تحت اليمين
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color(0xFFFFF8E2),
                        AlColors.gold,
                        androidx.compose.ui.graphics.Color(0xFF9A6B22),
                        androidx.compose.ui.graphics.Color(0xFF6E4A14)
                    ),
                    start = Offset(center.x - radius * 0.75f, center.y - radius * 0.75f),
                    end = Offset(center.x + radius * 0.75f, center.y + radius * 0.75f)
                ),
                radius = radius - bezel / 2f,
                center = center,
                style = Stroke(width = bezel)
            )
            // حد فاصل بين الإطار والزجاج
            drawCircle(
                color = androidx.compose.ui.graphics.Color(0x33000000),
                radius = faceR + bezel * 0.28f,
                center = center,
                style = Stroke(width = 2f)
            )
            // الوجه الزجاجى: تدرّج من أعلى الشمال لأسفل اليمين
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(AlColors.card2, AlColors.card, AlColors.bg2),
                    center = Offset(center.x - faceR * 0.28f, center.y - faceR * 0.32f),
                    radius = faceR * 1.65f
                ),
                radius = faceR,
                center = center
            )
            // ظل داخلى من أعلى (inner shadow)
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(androidx.compose.ui.graphics.Color(0x26070D18), androidx.compose.ui.graphics.Color(0x00000000)),
                    start = Offset(center.x, center.y - faceR),
                    end = Offset(center.x, center.y + faceR * 0.15f)
                ),
                radius = faceR - faceR * 0.07f,
                center = center,
                style = Stroke(width = faceR * 0.14f)
            )
            // لمعة زجاج واحدة من مصدر ضوء واحد (أعلى الشمال) — رقيقة وبتخفت تدريجيًا
            drawArc(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color(0x00FFFFFF),
                        androidx.compose.ui.graphics.Color(0x2AFFFFFF),
                        androidx.compose.ui.graphics.Color(0x08FFFFFF),
                        androidx.compose.ui.graphics.Color(0x00FFFFFF)
                    ),
                    start = Offset(center.x - faceR * 0.9f, center.y - faceR * 0.35f),
                    end = Offset(center.x - faceR * 0.15f, center.y - faceR * 0.95f)
                ),
                startAngle = 208f,
                sweepAngle = 52f,
                useCenter = false,
                topLeft = Offset(center.x - faceR * 0.90f, center.y - faceR * 0.90f),
                size = androidx.compose.ui.geometry.Size(faceR * 1.80f, faceR * 1.80f),
                style = Stroke(width = faceR * 0.028f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
            // دايرة داخلية رقيقة + شرطات القرص
            drawCircle(color = AlColors.line, radius = faceR * 0.80f, center = center, style = Stroke(width = 1f))
            for (i in 0 until 72) {
                val angle = i * 5.0
                val long = i % 18 == 0
                val inner = faceR * if (long) 0.85f else 0.92f
                val rad = Math.toRadians(angle - 90.0)
                val startP = Offset(
                    center.x + (inner * cos(rad)).toFloat(),
                    center.y + (inner * sin(rad)).toFloat()
                )
                val endP = Offset(
                    center.x + (faceR * 0.985f * cos(rad)).toFloat(),
                    center.y + (faceR * 0.985f * sin(rad)).toFloat()
                )
                drawLine(
                    color = if (long) AlColors.ink3 else AlColors.line2,
                    start = startP,
                    end = endP,
                    strokeWidth = if (long) 3f else 1.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }

            // إبرة ذهبية واضحة فوق الزجاج: ظل + جسم + سن + ثقل موازن فى المركز
            rotate(degrees = needleDegrees.toFloat(), pivot = center) {
                val tipY = center.y - faceR * 0.52f
                val tailY = center.y + faceR * 0.16f
                // ظل الإبرة على الزجاج
                drawLine(
                    color = androidx.compose.ui.graphics.Color(0x33101828),
                    start = Offset(center.x + 2.5f, center.y + 3f),
                    end = Offset(center.x + 2.5f, tailY + 3f),
                    strokeWidth = 5.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                // جسم الإبرة بتدرّج ذهبى
                drawLine(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color(0xFFFFF3CF),
                            AlColors.gold,
                            androidx.compose.ui.graphics.Color(0xFF8A5F1C)
                        ),
                        start = Offset(center.x, tipY),
                        end = Offset(center.x, tailY)
                    ),
                    start = Offset(center.x, center.y),
                    end = Offset(center.x, tailY),
                    strokeWidth = 4.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                // سن الإبرة (مثلث رفيع)
                val tip = Path().apply {
                    moveTo(center.x, tipY)
                    lineTo(center.x - faceR * 0.035f, center.y - faceR * 0.30f)
                    lineTo(center.x + faceR * 0.035f, center.y - faceR * 0.30f)
                    close()
                }
                drawPath(tip, color = AlColors.gold)
                drawPath(tip, color = androidx.compose.ui.graphics.Color(0x661E1708), style = Stroke(width = 1.5f))
                // لمعة على نص الإبرة
                drawLine(
                    color = androidx.compose.ui.graphics.Color(0x88FFFFFF),
                    start = Offset(center.x - 1f, center.y - faceR * 0.06f),
                    end = Offset(center.x - 1f, center.y - faceR * 0.44f),
                    strokeWidth = 1.2f
                )
                // الثقل الموازن فى المركز
                drawCircle(color = androidx.compose.ui.graphics.Color(0x33101828), radius = faceR * 0.075f, center = Offset(center.x + 2f, center.y + 3f))
                drawCircle(color = AlColors.gold, radius = faceR * 0.07f, center = center)
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(androidx.compose.ui.graphics.Color(0xFFFFF7DF), AlColors.gold),
                        center = Offset(center.x - faceR * 0.02f, center.y - faceR * 0.02f),
                        radius = faceR * 0.07f
                    ),
                    radius = faceR * 0.05f,
                    center = center
                )
            }

            // علامة الكعبة: مرفوعة فوق الزجاج بظل تحتها ولمعة عليها
            rotate(degrees = needleDegrees.toFloat(), pivot = center) {
                val k = faceR * 0.30f
                val ky = center.y - faceR * 0.60f
                val kx = center.x
                // ظل الكعبة على الزجاج
                drawOval(
                    color = androidx.compose.ui.graphics.Color(0x45101828),
                    topLeft = Offset(kx - k * 0.62f, ky + k * 0.42f),
                    size = androidx.compose.ui.geometry.Size(k * 1.24f, k * 0.42f)
                )
                // هالة ذهبية تحت العلامة
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(AlColors.gold.copy(alpha = 0.32f), androidx.compose.ui.graphics.Color(0x00000000)),
                        center = Offset(kx, ky),
                        radius = k * 1.55f
                    ),
                    radius = k * 1.55f,
                    center = Offset(kx, ky)
                )
                val cube = androidx.compose.ui.geometry.Rect(kx - k / 2f, ky - k / 2f, kx + k / 2f, ky + k / 2f)
                // جسم الكعبة بتدرّج بسيط
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(androidx.compose.ui.graphics.Color(0xFF2B2418), androidx.compose.ui.graphics.Color(0xFF100D08)),
                        start = cube.topLeft,
                        end = cube.bottomRight
                    ),
                    topLeft = cube.topLeft,
                    size = cube.size
                )
                // الحزام الذهبى
                drawRect(
                    color = AlColors.gold,
                    topLeft = Offset(cube.left, cube.top + k * 0.30f),
                    size = androidx.compose.ui.geometry.Size(k, k * 0.15f)
                )
                // الباب
                drawRect(
                    color = androidx.compose.ui.graphics.Color(0xFFE8C46A),
                    topLeft = Offset(cube.left + k * 0.40f, cube.top + k * 0.58f),
                    size = androidx.compose.ui.geometry.Size(k * 0.22f, k * 0.34f)
                )
                // إطار + لمعة على الحرف العلوى
                drawRect(color = AlColors.gold, topLeft = cube.topLeft, size = cube.size, style = Stroke(width = 2.5f))
                drawLine(
                    color = androidx.compose.ui.graphics.Color(0x66FFFFFF),
                    start = Offset(cube.left + 2f, cube.top + 2f),
                    end = Offset(cube.right - 2f, cube.top + 2f),
                    strokeWidth = 2f
                )
            }

        }
    }
}

private fun distanceToKaaba(lat: Double, lng: Double): Double {
    val kaabaLat = 21.4225
    val kaabaLng = 39.8262
    val r = 6371.0
    val dLat = Math.toRadians(kaabaLat - lat)
    val dLng = Math.toRadians(kaabaLng - lng)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat)) * cos(Math.toRadians(kaabaLat)) * sin(dLng / 2) * sin(dLng / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}
