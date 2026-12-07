package ru.shelf.client.android.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import java.util.EnumMap
import java.util.Locale

private val urlRegex = Regex("""(https?://[^\s<>"]+|www\.[^\s<>"]+)""", RegexOption.IGNORE_CASE)
private val formatTagRegex = Regex("""</?(b|strong|i|em|u)>""", RegexOption.IGNORE_CASE)

private enum class TextFormatEffect {
    BOLD,
    ITALIC,
    UNDERLINE
}

private data class FormatTagToken(
    val range: IntRange,
    val effect: TextFormatEffect,
    val isClosing: Boolean
)

private data class FormattedTextSpan(
    val start: Int,
    val end: Int,
    val effect: TextFormatEffect
)

private fun parseTagEffect(tagName: String): TextFormatEffect = when (tagName.lowercase(Locale.ROOT)) {
    "b", "strong" -> TextFormatEffect.BOLD
    "i", "em" -> TextFormatEffect.ITALIC
    else -> TextFormatEffect.UNDERLINE
}

internal fun buildFormattedPublicationText(rawText: String): AnnotatedString {
    val tokens = formatTagRegex.findAll(rawText).map { match ->
        val fullTag = match.value
        val isClosing = fullTag.startsWith("</")
        val tagName = match.groupValues[1]
        FormatTagToken(
            range = match.range,
            effect = parseTagEffect(tagName),
            isClosing = isClosing
        )
    }.toList()

    val matched = BooleanArray(tokens.size)
    if (tokens.isNotEmpty()) {
        val openStacks = EnumMap<TextFormatEffect, ArrayDeque<Int>>(TextFormatEffect::class.java)
        TextFormatEffect.entries.forEach { openStacks[it] = ArrayDeque() }

        tokens.forEachIndexed { index, token ->
            val stack = openStacks[token.effect]!!
            if (!token.isClosing) {
                stack.addLast(index)
            } else if (stack.isNotEmpty()) {
                val openIndex = stack.removeLast()
                matched[openIndex] = true
                matched[index] = true
            }
        }
    }

    val displayBuilder = StringBuilder(rawText.length)
    val styleSpans = mutableListOf<FormattedTextSpan>()
    val activeStarts = EnumMap<TextFormatEffect, ArrayDeque<Int>>(TextFormatEffect::class.java)
    TextFormatEffect.entries.forEach { activeStarts[it] = ArrayDeque() }

    var cursor = 0
    tokens.forEachIndexed { index, token ->
        if (token.range.first > cursor) {
            displayBuilder.append(rawText, cursor, token.range.first)
        }
        if (matched[index]) {
            val starts = activeStarts[token.effect]!!
            if (!token.isClosing) {
                starts.addLast(displayBuilder.length)
            } else if (starts.isNotEmpty()) {
                val start = starts.removeLast()
                val end = displayBuilder.length
                if (start < end) {
                    styleSpans.add(FormattedTextSpan(start = start, end = end, effect = token.effect))
                }
            }
        } else {
            displayBuilder.append(rawText, token.range.first, token.range.last + 1)
        }
        cursor = token.range.last + 1
    }
    if (cursor < rawText.length) {
        displayBuilder.append(rawText, cursor, rawText.length)
    }

    val displayText = displayBuilder.toString()
    return buildAnnotatedString {
        append(displayText)

        styleSpans.forEach { span ->
            val style = when (span.effect) {
                TextFormatEffect.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                TextFormatEffect.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                TextFormatEffect.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
            }
            addStyle(style = style, start = span.start, end = span.end)
        }

        val linkStyle = TextLinkStyles(
            style = SpanStyle(
                color = Color(0xFFA54E32),
                textDecoration = TextDecoration.Underline
            )
        )
        urlRegex.findAll(displayText).forEach { match ->
            var end = match.range.last + 1
            while (end > match.range.first && displayText[end - 1] in charArrayOf('.', ',', ')', ';', '!', '?')) {
                end--
            }
            if (end > match.range.first) {
                val matchedUrl = displayText.substring(match.range.first, end)
                val normalizedUrl = if (matchedUrl.startsWith("www.", ignoreCase = true)) {
                    "https://$matchedUrl"
                } else {
                    matchedUrl
                }
                addLink(
                    url = LinkAnnotation.Url(url = normalizedUrl, styles = linkStyle),
                    start = match.range.first,
                    end = end
                )
            }
        }
    }
}
