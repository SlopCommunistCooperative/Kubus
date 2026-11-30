package io.github.slopcommunistcooperative.meowmos.ui.component

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownBlockQuote
import com.mikepenz.markdown.compose.elements.MarkdownCheckBox
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.compose.elements.highlightedCodeFence
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownDimens
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.rememberMarkdownState
import com.mikepenz.markdown.utils.EntityConverter
import io.github.slopcommunistcooperative.meowmos.util.findCustomTagMatches
import io.github.slopcommunistcooperative.meowmos.util.getCustomTagName
import io.github.slopcommunistcooperative.meowmos.util.hasAncestorOfType
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCodeSurface
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.util.isCustomTagSupportedNode
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.ast.findChildOfType
import org.intellij.markdown.ast.getTextInNode
import com.mikepenz.markdown.m3.Markdown as M3Markdown
import com.mikepenz.markdown.model.State as MarkdownRenderState
import com.mikepenz.markdown.model.parseMarkdown as parseRenderedMarkdown

private val QuoteNodes = setOf(MarkdownElementTypes.BLOCK_QUOTE)

@Composable
fun Markdown(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    imageBaseUrl: String? = null,
    checkboxChange: ((checked: Boolean, startOffset: Int, endOffset: Int) -> Unit)? = null,
    selectable: Boolean = false,
    compact: Boolean = false,
    preparedState: MarkdownRenderState? = null,
    onTagClick: ((tag: String) -> Unit)? = null,
) {
    fun withOptionalTextAlign(style: TextStyle): TextStyle {
        return if (textAlign == null) style else style.copy(textAlign = textAlign)
    }

    val scheme = MaterialTheme.colorScheme
    val bodyTextStyle = withOptionalTextAlign(MaterialTheme.typography.bodyMedium)
    val h1TextStyle = withOptionalTextAlign(
        if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
    )
    val h2TextStyle = withOptionalTextAlign(MaterialTheme.typography.titleMedium)
    val h3TextStyle = withOptionalTextAlign(MaterialTheme.typography.titleMedium)
    val h4TextStyle = withOptionalTextAlign(MaterialTheme.typography.titleLarge)
    val h5TextStyle = withOptionalTextAlign(MaterialTheme.typography.titleMedium)
    val h6TextStyle = withOptionalTextAlign(MaterialTheme.typography.titleSmall)
    val codeTextStyle = MaterialTheme.typography.bodyMedium
    val quoteLineStyle = bodyTextStyle.copy(color = Color.Transparent, fontStyle = FontStyle.Italic)
    val defaultBulletList = remember { markdownComponents().unorderedList }
    val uriHandler = LocalUriHandler.current
    val tagLinkStyle = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        )
    )
    val tagLinkListener = remember(uriHandler, onTagClick) {
        LinkInteractionListener { link ->
            val url = (link as? LinkAnnotation.Url)?.url ?: return@LinkInteractionListener
            if (url.startsWith(TAG_LINK_PREFIX)) {
                onTagClick?.invoke(Uri.decode(url.removePrefix(TAG_LINK_PREFIX)))
                return@LinkInteractionListener
            }
            uriHandler.openUri(url)
        }
    }
    val imageTransformer = remember(imageBaseUrl) {
        object : ImageTransformer {
            @Composable
            override fun transform(link: String): ImageData {
                return Coil3ImageTransformerImpl.transform(resolveMarkdownImageLink(link, imageBaseUrl))
            }

            @Composable
            override fun intrinsicSize(painter: Painter): Size {
                return Coil3ImageTransformerImpl.intrinsicSize(painter)
            }
        }
    }
    val markdownState = preparedState ?: if (compact) {
        // Bounded feed previews must have a body on their first frame after a scope switch.
        remember(text) { parseRenderedMarkdown(text) }
    } else {
        rememberMarkdownState(content = text, retainState = true).state.collectAsState().value
    }

    val markdownContent: @Composable () -> Unit = {
        M3Markdown(
            state = markdownState,
            modifier = modifier,
            imageTransformer = imageTransformer,
            colors = markdownColor(
                codeBackground = KubusCodeSurface,
                inlineCodeBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            dimens = markdownDimens(codeBackgroundCornerSize = 0.dp, blockQuoteThickness = 0.dp, tableCornerSize = 0.dp),
            padding = markdownPadding(
                listItemTop = 1.dp,
                listItemBottom = 1.dp,
                blockQuote = PaddingValues(0.dp),
                blockQuoteText = PaddingValues(0.dp),
                codeBlock = PaddingValues(12.dp),
            ),
            typography = markdownTypography(
                h1 = h1TextStyle,
                h2 = h2TextStyle,
                h3 = h3TextStyle,
                h4 = h4TextStyle,
                h5 = h5TextStyle,
                h6 = h6TextStyle,
                text = bodyTextStyle,
                code = codeTextStyle.copy(color = scheme.tertiary),
                inlineCode = codeTextStyle,
                quote = bodyTextStyle.copy(fontStyle = FontStyle.Italic),
                paragraph = bodyTextStyle,
                ordered = bodyTextStyle,
                bullet = bodyTextStyle,
                list = bodyTextStyle
            ),
            annotator = markdownAnnotator(
                config = markdownAnnotatorConfig(eolAsNewLine = true),
                annotate = { content, child ->
                    if (child.type != MarkdownTokenTypes.TEXT) {
                        return@markdownAnnotator false
                    }
                    if (!isCustomTagSupportedNode(child)) {
                        return@markdownAnnotator false
                    }
                    val source = child.getTextInNode(content).toString()
                    val tags = findCustomTagMatches(source).toList()
                    if (tags.isEmpty()) {
                        return@markdownAnnotator false
                    }

                    var cursor = 0
                    tags.forEach { match ->
                        val start = match.range.first
                        val endInclusive = match.range.last
                        if (start > cursor) {
                            append(
                                EntityConverter.replaceEntities(
                                    source.substring(cursor, start),
                                    processEntities = false,
                                    processEscapes = true
                                )
                            )
                        }
                        val tagRaw = getCustomTagName(match)
                        withLink(
                            LinkAnnotation.Url(
                                url = TAG_LINK_PREFIX + Uri.encode(tagRaw),
                                styles = tagLinkStyle,
                                linkInteractionListener = tagLinkListener
                            )
                        ) {
                            append(match.value)
                        }
                        cursor = endInclusive + 1
                    }
                    if (cursor < source.length) {
                        append(
                            EntityConverter.replaceEntities(
                                source.substring(cursor),
                                processEntities = false,
                                processEscapes = true
                            )
                        )
                    }
                    true
                }
            ),
            components = markdownComponents(
                codeFence = { model ->
                    if (model.node.findChildOfType(MarkdownTokenTypes.FENCE_LANG) == null) {
                        MarkdownCodeFence(model.content, model.node, model.typography.code)
                    } else {
                        highlightedCodeFence(model)
                    }
                },
                paragraph = { model ->
                    val marker = model.node.parent?.takeIf { it.type == MarkdownElementTypes.LIST_ITEM }
                        ?.findChildOfType(GFMTokenTypes.CHECK_BOX)
                    val checked = marker?.getTextInNode(model.content)?.contains("[x]") == true
                    val quoted = hasAncestorOfType(model.node, QuoteNodes)
                    val style = model.typography.paragraph
                    MarkdownParagraph(
                        model.content, model.node, style = when {
                            checked && quoted -> style.copy(fontStyle = FontStyle.Italic, textDecoration = TextDecoration.LineThrough, color = scheme.onSurfaceVariant)
                            checked -> style.copy(textDecoration = TextDecoration.LineThrough, color = scheme.onSurfaceVariant)
                            quoted -> style.copy(fontStyle = FontStyle.Italic)
                            else -> style
                        },
                    )
                },
                unorderedList = { model ->
                    val tasks = model.node.children.any { item -> item.children.any { it.type == GFMTokenTypes.CHECK_BOX } }
                    if (tasks) {
                        Box(Modifier.fillMaxWidth().background(scheme.surfaceContainerLow).padding(horizontal = 12.dp, vertical = 8.dp)) {
                            defaultBulletList(model)
                        }
                    } else {
                        defaultBulletList(model)
                    }
                },
                blockQuote = {
                    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp)) {
                        MarkdownBlockQuote(it.content, it.node, quoteLineStyle)
                    }
                },
                checkbox = {
                    val node = it.node
                    MarkdownCheckBox(
                        content = it.content,
                        node = it.node,
                        style = it.typography.text,
                        checkedIndicator = { checked, modifier ->
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                                Checkbox(
                                    checked = checked,
                                    colors = CheckboxDefaults.colors(checkedColor = KubusCobalt, checkmarkColor = Color.White),
                                    onCheckedChange = if (checkboxChange != null) {
                                        { checkboxChange(!checked, node.startOffset, node.endOffset) }
                                    } else {
                                        null
                                    },
                                    modifier = modifier.scale(0.75f).semantics {
                                        role = Role.Checkbox
                                        stateDescription = if (checked) "Checked" else "Unchecked"
                                    },
                                )
                            }
                        }
                    )
                }
            )
        )
    }

    if (selectable) {
        SelectionContainer {
            markdownContent()
        }
    } else {
        markdownContent()
    }
}

private fun resolveMarkdownImageLink(link: String, imageBaseUrl: String?): String {
    val uri = link.toUri()
    if (uri.scheme != null || imageBaseUrl.isNullOrBlank()) {
        return link
    }
    return imageBaseUrl.toUri().buildUpon().path(link).build().toString()
}

private const val TAG_LINK_PREFIX = "meowmos://tag/"
