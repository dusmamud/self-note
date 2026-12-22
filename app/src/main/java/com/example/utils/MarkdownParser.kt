package com.example.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object MarkdownParser {
    fun parseMarkdown(text: String): AnnotatedString {
        return buildAnnotatedString {
            val lines = text.split("\n")
            lines.forEachIndexed { index, line ->
                when {
                    line.startsWith("# ") -> {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp))
                        appendFormattedInline(line.substring(2))
                        pop()
                    }
                    line.startsWith("## ") -> {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp))
                        appendFormattedInline(line.substring(3))
                        pop()
                    }
                    line.startsWith("* ") -> {
                        append("• ")
                        appendFormattedInline(line.substring(2))
                    }
                    line.startsWith("- ") -> {
                        append("• ")
                        appendFormattedInline(line.substring(2))
                    }
                    else -> {
                        appendFormattedInline(line)
                    }
                }
                if (index < lines.lastIndex) {
                    append("\n")
                }
            }
        }
    }

    private fun AnnotatedString.Builder.appendFormattedInline(inlineText: String) {
        var i = 0
        while (i < inlineText.length) {
            val remaining = inlineText.substring(i)
            when {
                remaining.startsWith("**") && remaining.length > 2 -> {
                    val endIdx = remaining.indexOf("**", 2)
                    if (endIdx != -1) {
                        val content = remaining.substring(2, endIdx)
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        appendFormattedInline(content)
                        pop()
                        i += endIdx + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                remaining.startsWith("*") && remaining.length > 1 -> {
                    val endIdx = remaining.indexOf("*", 1)
                    if (endIdx != -1) {
                        val content = remaining.substring(1, endIdx)
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        appendFormattedInline(content)
                        pop()
                        i += endIdx + 1
                    } else {
                        append("*")
                        i += 1
                    }
                }
                remaining.startsWith("`") && remaining.length > 1 -> {
                    val endIdx = remaining.indexOf("`", 1)
                    if (endIdx != -1) {
                        val content = remaining.substring(1, endIdx)
                        pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp))
                        append(content)
                        pop()
                        i += endIdx + 1
                    } else {
                        append("`")
                        i += 1
                    }
                }
                else -> {
                    append(inlineText[i].toString())
                    i++
                }
            }
        }
    }
}
