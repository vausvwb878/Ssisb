package com.aikeychat.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

@Composable
fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    val annotated = buildAnnotatedString {
        append(text)
        // Simple bold **text** handling
        val boldRegex = "\\*\\*(.+?)\\*\\*".toRegex()
        val matches = boldRegex.findAll(text)
        var lastEnd = 0
        for (match in matches) {
            if (match.range.first > lastEnd) {
                addStyle(SpanStyle(color = Color.Unspecified), lastEnd..match.range.first)
            }
            addStyle(SpanStyle(fontWeight = androidx.compose.ui.text.FontWeight.Bold), match.range)
            lastEnd = match.range.lastInclusive + 1
        }
        if (lastEnd < text.length) {
            addStyle(SpanStyle(color = Color.Unspecified), lastEnd..text.length)
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium
    )
}
