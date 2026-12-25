package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.markdown.MarkdownBlock
import com.example.data.markdown.MarkdownInline
import com.example.data.markdown.MarkdownParser
import com.example.ui.theme.FrauncesFontFamily

/**
 * Renders rich Markdown natively in Jetpack Compose using Sonder's Material 3 tokens
 * and typography (Fraunces for headings, Plus Jakarta Sans for body, Monospace for code).
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    baseStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    codeBackground: Color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
    quoteBarColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
    quoteBackground: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
    dividerColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    val blocks = remember(markdown) { MarkdownParser.parse(markdown) }
    if (blocks.isEmpty()) return

    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            MarkdownBlockView(
                block = block,
                baseStyle = baseStyle,
                textColor = textColor,
                accentColor = accentColor,
                codeBackground = codeBackground,
                quoteBarColor = quoteBarColor,
                quoteBackground = quoteBackground,
                dividerColor = dividerColor,
                onOpenUrl = { url ->
                    if (MarkdownParser.isSafeWebUrl(url)) {
                        runCatching { uriHandler.openUri(url) }
                    }
                }
            )
        }
    }
}

@Composable
private fun MarkdownBlockView(
    block: MarkdownBlock,
    baseStyle: TextStyle,
    textColor: Color,
    accentColor: Color,
    codeBackground: Color,
    quoteBarColor: Color,
    quoteBackground: Color,
    dividerColor: Color,
    onOpenUrl: (String) -> Unit
) {
    when (block) {
        is MarkdownBlock.Heading -> {
            val headingStyle = when (block.level) {
                1 -> baseStyle.copy(
                    fontFamily = FrauncesFontFamily,
                    fontSize = (baseStyle.fontSize.value + 6f).sp,
                    lineHeight = (baseStyle.lineHeight.value + 6f).sp,
                    fontWeight = FontWeight.SemiBold
                )
                2 -> baseStyle.copy(
                    fontFamily = FrauncesFontFamily,
                    fontSize = (baseStyle.fontSize.value + 4f).sp,
                    lineHeight = (baseStyle.lineHeight.value + 4f).sp,
                    fontWeight = FontWeight.SemiBold
                )
                3 -> baseStyle.copy(
                    fontFamily = FrauncesFontFamily,
                    fontSize = (baseStyle.fontSize.value + 2f).sp,
                    lineHeight = (baseStyle.lineHeight.value + 3f).sp,
                    fontWeight = FontWeight.Medium
                )
                else -> baseStyle.copy(
                    fontSize = (baseStyle.fontSize.value + 1f).sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            val annotated = remember(block.inlines, accentColor, codeBackground) {
                buildMarkdownAnnotatedString(
                    inlines = block.inlines,
                    linkColor = accentColor,
                    codeBackground = codeBackground,
                    codeTextColor = textColor,
                    onOpenUrl = onOpenUrl
                )
            }
            Text(
                text = annotated,
                style = headingStyle,
                color = textColor
            )
        }

        is MarkdownBlock.Paragraph -> {
            val annotated = remember(block.inlines, accentColor, codeBackground, textColor) {
                buildMarkdownAnnotatedString(
                    inlines = block.inlines,
                    linkColor = accentColor,
                    codeBackground = codeBackground,
                    codeTextColor = textColor,
                    onOpenUrl = onOpenUrl
                )
            }
            Text(
                text = annotated,
                style = baseStyle,
                color = textColor
            )
        }

        is MarkdownBlock.UnorderedList -> {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                block.items.forEach { itemInlines ->
                    val annotated = remember(itemInlines, accentColor, codeBackground, textColor) {
                        buildMarkdownAnnotatedString(
                            inlines = itemInlines,
                            linkColor = accentColor,
                            codeBackground = codeBackground,
                            codeTextColor = textColor,
                            onOpenUrl = onOpenUrl
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = baseStyle.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Text(
                            text = annotated,
                            style = baseStyle,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        is MarkdownBlock.OrderedList -> {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                block.items.forEach { item ->
                    val annotated = remember(item.inlines, accentColor, codeBackground, textColor) {
                        buildMarkdownAnnotatedString(
                            inlines = item.inlines,
                            linkColor = accentColor,
                            codeBackground = codeBackground,
                            codeTextColor = textColor,
                            onOpenUrl = onOpenUrl
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${item.number}.",
                            style = baseStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor
                        )
                        Text(
                            text = annotated,
                            style = baseStyle,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        is MarkdownBlock.Blockquote -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                    .background(quoteBackground)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .fillMaxHeight()
                        .background(quoteBarColor)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    block.blocks.forEach { inner ->
                        MarkdownBlockView(
                            block = inner,
                            baseStyle = baseStyle.copy(fontStyle = FontStyle.Italic),
                            textColor = textColor.copy(alpha = 0.9f),
                            accentColor = accentColor,
                            codeBackground = codeBackground,
                            quoteBarColor = quoteBarColor,
                            quoteBackground = quoteBackground,
                            dividerColor = dividerColor,
                            onOpenUrl = onOpenUrl
                        )
                    }
                }
            }
        }

        is MarkdownBlock.CodeBlock -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = codeBackground,
                border = BorderStroke(1.dp, dividerColor.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (block.language.isNotBlank()) {
                        Text(
                            text = block.language.lowercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = textColor.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Text(
                            text = block.code,
                            style = baseStyle.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = (baseStyle.fontSize.value - 1f).coerceAtLeast(11f).sp,
                                lineHeight = (baseStyle.lineHeight.value - 1f).coerceAtLeast(16f).sp
                            ),
                            color = textColor
                        )
                    }
                }
            }
        }

        MarkdownBlock.HorizontalRule -> {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = dividerColor
            )
        }
    }
}

private fun buildMarkdownAnnotatedString(
    inlines: List<MarkdownInline>,
    linkColor: Color,
    codeBackground: Color,
    codeTextColor: Color,
    onOpenUrl: (String) -> Unit
): AnnotatedString = buildAnnotatedString {
    appendInlines(
        inlines = inlines,
        linkColor = linkColor,
        codeBackground = codeBackground,
        codeTextColor = codeTextColor,
        onOpenUrl = onOpenUrl
    )
}

private fun AnnotatedString.Builder.appendInlines(
    inlines: List<MarkdownInline>,
    linkColor: Color,
    codeBackground: Color,
    codeTextColor: Color,
    onOpenUrl: (String) -> Unit
) {
    inlines.forEach { span ->
        when (span) {
            is MarkdownInline.Text -> append(span.value)

            is MarkdownInline.Bold -> {
                val start = length
                appendInlines(span.children, linkColor, codeBackground, codeTextColor, onOpenUrl)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }

            is MarkdownInline.Italic -> {
                val start = length
                appendInlines(span.children, linkColor, codeBackground, codeTextColor, onOpenUrl)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }

            is MarkdownInline.BoldItalic -> {
                val start = length
                appendInlines(span.children, linkColor, codeBackground, codeTextColor, onOpenUrl)
                addStyle(
                    SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
                    start,
                    length
                )
            }

            is MarkdownInline.InlineCode -> {
                val start = length
                append("\u200A")
                append(span.code)
                append("\u200A")
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBackground,
                        color = codeTextColor
                    ),
                    start,
                    length
                )
            }

            is MarkdownInline.Link -> {
                val start = length
                pushLink(
                    LinkAnnotation.Clickable(
                        tag = "md_link",
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            )
                        ),
                        linkInteractionListener = { onOpenUrl(span.url) }
                    )
                )
                appendInlines(span.label, linkColor, codeBackground, codeTextColor, onOpenUrl)
                pop()
                if (length == start) {
                    append(span.url)
                }
            }
        }
    }
}
