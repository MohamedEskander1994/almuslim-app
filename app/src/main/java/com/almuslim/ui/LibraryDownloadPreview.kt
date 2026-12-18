package com.almuslim.app.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.almuslim.app.data.Library
import com.almuslim.app.data.LibraryBook

/** سهم التنزيل (مادى) — مرسوم هنا عشان المعاينة متعتمدش على أى أيقونة مش موجودة. */
private val downloadGlyph: ImageVector by lazy {
    ImageVector.Builder(
        name = "download", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(19f, 9f); horizontalLineToRelative(-4f); verticalLineTo(3f)
            horizontalLineTo(9f); verticalLineToRelative(6f); horizontalLineTo(5f)
            lineToRelative(7f, 7f); lineToRelative(7f, -7f); close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(5f, 18f); verticalLineToRelative(2f); horizontalLineToRelative(14f)
            verticalLineToRelative(-2f); horizontalLineTo(5f); close()
        }
    }.build()
}

private fun arNum(s: String): String =
    s.map { c -> if (c in '0'..'9') '\u0660' + (c - '0') else c }.joinToString("")

/** حجم مقروء: أقل من ميجا بالكيلوبايت، وأكتر بالميجا. */
internal fun sizeLabel(bytes: Int): String {
    if (bytes < 1048576) {
        val kb = (bytes + 1023) / 1024
        return arNum(kb.toString()) + " ك.ب"
    }
    val mb = bytes / 1048576.0
    val txt = String.format(java.util.Locale.US, "%.1f", mb).replace('.', '٫')
    return arNum(txt) + " م.ب"
}

enum class DlState { Saved, NotSaved, Downloading }

/** شارة التنزيل جنب الكتاب: تلات حالات. */
@Composable
private fun DownloadChip(bytes: Int, state: DlState, progress: Int = 0) {
    when (state) {
        DlState.Saved -> Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AlColors.goldWash)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("✓", fontSize = 12.sp, color = AlColors.gold, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(5.dp))
            Text(sizeLabel(bytes), fontSize = 11.5.sp, color = AlColors.ink, fontWeight = FontWeight.SemiBold)
        }
        DlState.NotSaved -> Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AlColors.card)
                .border(1.dp, AlColors.gold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Icon(
                imageVector = downloadGlyph, contentDescription = null,
                tint = AlColors.gold, modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(sizeLabel(bytes), fontSize = 11.5.sp, color = AlColors.ink, fontWeight = FontWeight.SemiBold)
        }
        DlState.Downloading -> Column(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AlColors.goldWash)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(arNum(progress.toString()) + "٪", fontSize = 11.5.sp, color = AlColors.gold, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Box(Modifier.width(40.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(AlColors.gold.copy(alpha = 0.25f))) {
                Box(Modifier.fillMaxWidth(progress / 100f).height(3.dp).background(AlColors.gold))
            }
        }
    }
}

@Composable
private fun BookRow(b: LibraryBook, state: DlState, progress: Int = 0) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AlColors.card)
            .border(1.dp, AlColors.line, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(AlColors.goldWash),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(com.almuslim.app.R.drawable.ic_obj_library),
                contentDescription = null,
                modifier = Modifier.size(29.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(b.name, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = AlColors.ink)
            Text(
                b.author + " · " + arNum(b.pages.toString()) + " صفحة",
                style = MaterialTheme.typography.labelMedium,
                color = AlColors.ink3
            )
        }
        Spacer(Modifier.width(8.dp))
        DownloadChip(b.bytes, state, progress)
    }
}

/**
 * معاينة شاشة المكتبة بشارة التنزيل جنب كل كتاب — للعرض قبل التنفيذ.
 * البيانات حقيقية من manifest المكتبة.
 */
@Composable
fun LibraryDownloadPreview() {
    val context = LocalContext.current
    val sections = remember { Library.sections(context) }
    CompositionLocalProvider(LocalLayoutDirection provides com.almuslim.app.data.Strings.layoutDirection) {
        Column(
            Modifier
                .fillMaxSize()
                .background(AlColors.bg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp, bottom = 24.dp)
        ) {
            ScreenHead(
                title = com.almuslim.app.data.Strings.t("المكتبة"),
                iconRes = com.almuslim.app.R.drawable.ic_obj_library,
                onBack = {}
            )
            Spacer(Modifier.height(4.dp))
            Text(
                arNum(sections.sumOf { it.books.size }.toString()) + " كتاب في " +
                    arNum(sections.size.toString()) + " أقسام — أوفلاين",
                style = MaterialTheme.typography.labelMedium,
                color = AlColors.ink3
            )
            Spacer(Modifier.height(14.dp))
            sections.take(3).forEach { section ->
                Text(
                    section.name, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = AlColors.gold, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
                section.books.take(4).forEachIndexed { i, b ->
                    val state = when {
                        section.id == "mutun" && i == 1 -> DlState.Downloading
                        section.id == "mutun" && i == 0 -> DlState.Saved
                        section.id == "aqeedah" && i == 2 -> DlState.Saved
                        else -> DlState.NotSaved
                    }
                    BookRow(b, state, progress = 65)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
