package com.sepehrirl.phonexray.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Renders the small, safe Markdown subset used by PhoneXray AI. */
internal fun formatAiMessage(content: String): AnnotatedString {
    val markerPattern = Regex("""(\\*\\*|__|`)(.+?)\\1""")
    return buildAnnotatedString {
        var cursor = 0
        markerPattern.findAll(content).forEach { match ->
            append(content.substring(cursor, match.range.first))
            val start = length
            append(match.groupValues[2])
            val style = if (match.groupValues[1] == "`") {
                SpanStyle(fontFamily = FontFamily.Monospace)
            } else {
                SpanStyle(fontWeight = FontWeight.Bold)
            }
            addStyle(style, start, length)
            cursor = match.range.last + 1
        }
        append(content.substring(cursor))
    }
}

internal fun shouldShowAiIntro(hasSeenIntro: Boolean, messageCount: Int): Boolean =
    !hasSeenIntro && messageCount == 0
