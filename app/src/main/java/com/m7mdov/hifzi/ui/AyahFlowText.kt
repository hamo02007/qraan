package com.m7mdov.hifzi.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** آية واحدة كما هي في قاعدة البيانات، بنصها العثماني وتشكيلها دون أي تعديل. */
@Immutable
data class AyahItem(val surah: Int, val number: Int, val text: String) {
    val key: Long get() = surah * 1000L + number
}

private const val AYAH_TAG = "ayah"

/** تحويل الرقم إلى الأرقام العربية: ١٢٣ */
fun Int.toArabicDigits(): String {
    val s = toString()
    val sb = StringBuilder(s.length)
    for (c in s) sb.append(if (c in '0'..'9') '\u0660' + (c - '0') else c)
    return sb.toString()
}

/**
 * صفحة المصحف كنص واحد متدفق.
 * رقم الآية جزء من سطر النص نفسه (وليس عنصرًا مرسومًا فوقه)، لذلك يستحيل أن يغطي الكلام.
 * - مسافة غير قابلة للكسر قبل الرقم: الرقم لا ينفصل عن آخر كلمة في الآية.
 * - ارتفاع سطر واسع مع إبقاء حشوة الخط: التشكيل لا يُقص من الأعلى أو الأسفل.
 * - لا يوجد InlineTextContent ولا appendInlineContent؛ أخف على المعالج.
 */
@Composable
fun AyahFlowText(
    ayat: List<AyahItem>,
    fontFamily: FontFamily,
    textColor: Color,
    markerColor: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
    highlightedKey: Long? = null,
    highlightColor: Color = Color.Transparent,
    onAyahTap: ((AyahItem) -> Unit)? = null,
    onAyahLongPress: ((AyahItem) -> Unit)? = null,
) {
    val byKey = remember(ayat) { ayat.associateBy { it.key } }

    val annotated: AnnotatedString = remember(ayat, markerColor, highlightedKey, highlightColor, fontSize) {
        buildAnnotatedString {
            ayat.forEachIndexed { i, a ->
                val start = length
                val hl = highlightedKey == a.key
                if (hl) pushStyle(SpanStyle(background = highlightColor))
                append(a.text.trim())
                append('\u00A0')
                withStyle(SpanStyle(color = markerColor, fontSize = fontSize * 0.8f)) {
                    append('\uFD3F')
                    append(a.number.toArabicDigits())
                    append('\uFD3E')
                }
                if (hl) pop()
                addStringAnnotation(AYAH_TAG, a.key.toString(), start, length)
                if (i != ayat.lastIndex) append(' ')
            }
        }
    }

    val style = remember(fontFamily, fontSize, textColor) {
        TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            color = textColor,
            textAlign = TextAlign.Justify,
            textDirection = TextDirection.Rtl,
            lineHeight = fontSize * 2.05f,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None,
            ),
            platformStyle = PlatformTextStyle(includeFontPadding = true),
        )
    }

    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val tap by rememberUpdatedState(onAyahTap)
    val longPress by rememberUpdatedState(onAyahLongPress)

    fun ayahAt(pos: Offset): AyahItem? {
        val l = layout ?: return null
        val offset = l.getOffsetForPosition(pos)
        val key = annotated.getStringAnnotations(AYAH_TAG, offset, offset).firstOrNull()?.item
        return key?.toLongOrNull()?.let { byKey[it] }
    }

    val gestures = if (onAyahTap == null && onAyahLongPress == null) Modifier
    else Modifier.pointerInput(annotated) {
        detectTapGestures(
            onTap = { p -> tap?.let { cb -> ayahAt(p)?.let(cb) } },
            onLongPress = { p -> longPress?.let { cb -> ayahAt(p)?.let(cb) } },
        )
    }

    Text(
        text = annotated,
        style = style,
        modifier = modifier.then(gestures),
        onTextLayout = { layout = it },
    )
}
