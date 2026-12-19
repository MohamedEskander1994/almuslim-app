package com.almuslim.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.withStyle

fun String.toArabicDigits(): String {
    // بره العربي بنسيب الأرقام لاتينية (7:11 PM مش ٧:١١)
    if (!com.almuslim.app.data.Strings.rtl) return this
    if (none { it in '0'..'9' }) return this
    return map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")
}

private const val SALAWAT = '\uFDFA'

/**
 * علامة ﷺ بترسم طويلة وبتطلع فوق السطر وبتلمس اللى فوقها،
 * فبنصغّرها جوّه النص (٧٠٪ من حجم الخط) من غير ما نغيّر الكلام.
 */
fun salawatAnnotated(text: String, scale: Float = 0.7f): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        // withStyle عضو فى الـBuilder
        for (c in text) {
            if (c == SALAWAT) {
                withStyle(androidx.compose.ui.text.SpanStyle(fontSize = scale.em)) { append(c) }
            } else append(c)
        }
    }

/** كل نص فى التطبيق يمر من هنا لتوحيد الأرقام على الأرقام العربية (٠-٩) وتصغير علامة ﷺ. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current
) {
    val shown = com.almuslim.app.data.Strings.t(text).toArabicDigits()
    if (shown.indexOf(SALAWAT) >= 0) {
        androidx.compose.material3.Text(
            text = salawatAnnotated(shown), modifier = modifier, color = color, fontSize = fontSize,
            fontStyle = fontStyle, fontWeight = fontWeight, fontFamily = fontFamily, letterSpacing = letterSpacing,
            textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
            softWrap = softWrap, maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout ?: {}, style = style
        )
    } else {
        androidx.compose.material3.Text(
            shown, modifier, color, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing,
            textDecoration, textAlign, lineHeight, overflow, softWrap, maxLines, minLines, onTextLayout, style
        )
    }
}
