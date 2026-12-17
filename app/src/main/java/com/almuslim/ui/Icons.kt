package com.almuslim.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icon paths ported from the web app (Lucide-style), so the native app keeps the same icon set. */
object AlIcons {
    private fun stroke(name: String, vararg parts: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            parts.forEach { p ->
                addPath(
                    pathData = addPathNodes(p),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }.build()

    val bookopen: ImageVector by lazy {
        stroke(
            "bookopen",
            "M10 2v8l3-3 3 3V2",
            "M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H19a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1H6.5a1 1 0 0 1 0-5H20"
        )
    }
    val clock: ImageVector by lazy {
        stroke(
            "clock",
            "M2,12 a10,10 0 1,0 20,0 a10,10 0 1,0 -20,0",
            "M12,6 L12,12 L16,14"
        )
    }
    val flag: ImageVector by lazy {
        stroke(
            "flag",
            "M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z",
            "M4,22 L4,15"
        )
    }
    val gear: ImageVector by lazy {
        stroke(
            "gear",
            "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
            "M9,12 a3,3 0 1,0 6,0 a3,3 0 1,0 -6,0"
        )
    }
    val hadith: ImageVector by lazy {
        stroke(
            "hadith",
            "M15 12h-5",
            "M15 8h-5",
            "M19 17V5a2 2 0 0 0-2-2H4",
            "M8 21h12a2 2 0 0 0 2-2v-1a1 1 0 0 0-1-1H11a1 1 0 0 0-1 1v1a2 2 0 1 1-4 0V5a2 2 0 1 0-4 0v2a1 1 0 0 0 1 1h3"
        )
    }
    val home: ImageVector by lazy {
        stroke(
            "home",
            "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
            "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"
        )
    }
    val layers: ImageVector by lazy {
        stroke(
            "layers",
            "m12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83Z",
            "m22 17.65-9.17 4.16a2 2 0 0 1-1.66 0L2 17.65",
            "m22 12.65-9.17 4.16a2 2 0 0 1-1.66 0L2 12.65"
        )
    }
    val mark: ImageVector by lazy {
        stroke(
            "mark",
            "m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"
        )
    }
    val moon: ImageVector by lazy {
        stroke(
            "moon",
            "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"
        )
    }
    val mosque: ImageVector by lazy {
        stroke(
            "mosque",
            "M3 21h18",
            "M7 21v-6.6a5 5 0 0 1 10 0V21",
            "M10.2 21v-3a1.8 1.8 0 0 1 3.6 0v3",
            "M4.2 21v-5.2",
            "M19.8 21v-5.2",
            "M4.2 15.8a.9.9 0 0 1 0-1.8",
            "M19.8 15.8a.9.9 0 0 0 0-1.8",
            "M12 5.2v1.6"
        )
    }
    val pause: ImageVector by lazy {
        stroke(
            "pause",
            "M14,4 h4 v16 h-4 Z",
            "M6,4 h4 v16 h-4 Z"
        )
    }
    val play: ImageVector by lazy {
        stroke(
            "play",
            "M6,3 L20,12 L6,21 L6,3 Z"
        )
    }
    val quran: ImageVector by lazy {
        stroke(
            "quran",
            "M12 7v14",
            "M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z",
            "M6.6 9.4 7.9 10.7 6.6 12 5.3 10.7Z"
        )
    }
    val search: ImageVector by lazy {
        stroke(
            "search",
            "M11,3 a8,8 0 1,0 0,16 a8,8 0 1,0 0,-16",
            "m21 21-4.3-4.3"
        )
    }
    val qibla: ImageVector by lazy {
        stroke(
            "qibla",
            "M12,2 a10,10 0 1,0 0,20 a10,10 0 1,0 0,-20",
            "M16.24 7.76 14.12 14.12 7.76 16.24 9.88 9.88Z"
        )
    }
    val radio: ImageVector by lazy {
        stroke(
            "radio",
            "M4.9 16.1C1 12.2 1 5.8 4.9 1.9",
            "M7.8 4.7a6.14 6.14 0 0 0-.8 7.5",
            "M10,9 a2,2 0 1,0 4,0 a2,2 0 1,0 -4,0",
            "M16.2 4.8c2 2 2.26 5.11.8 7.47",
            "M19.1 1.9a9.96 9.96 0 0 1 0 14.1",
            "M9.5 18h5",
            "m8 22 4-11 4 11"
        )
    }
    val volume: ImageVector by lazy {
        stroke("volume", "M11 5 6 9H3v6h3l5 4V5Z", "M15 9a4 4 0 0 1 0 6", "M18 6a8 8 0 0 1 0 12")
    }
    val mic: ImageVector by lazy {
        stroke(
            "mic",
            "M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z",
            "M19 10v2a7 7 0 0 1-14 0v-2",
            "M12 19v3"
        )
    }
    val refresh: ImageVector by lazy {
        stroke(
            "refresh",
            "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
            "M3 3v5h5"
        )
    }
    val sun: ImageVector by lazy {
        stroke(
            "sun",
            "M8,12 a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0",
            "M12 2v2",
            "M12 20v2",
            "m4.93 4.93 1.41 1.41",
            "m17.66 17.66 1.41 1.41",
            "M2 12h2",
            "M20 12h2",
            "m6.34 17.66-1.41 1.41",
            "m19.07 4.93-1.41 1.41"
        )
    }
    val sunrise: ImageVector by lazy {
        stroke(
            "sunrise",
            "M12 2v8",
            "m4.93 10.93 1.41 1.41",
            "M2 18h2",
            "M20 18h2",
            "m19.07 10.93-1.41 1.41",
            "M22 22H2",
            "m8 6 4-4 4 4",
            "M16 18a4 4 0 0 0-8 0"
        )
    }
}
