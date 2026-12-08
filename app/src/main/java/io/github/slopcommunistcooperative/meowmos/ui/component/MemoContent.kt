package io.github.slopcommunistcooperative.meowmos.ui.component

import android.content.Intent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.entity.ResourceEntity
import io.github.slopcommunistcooperative.meowmos.data.model.MemoRepresentable
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.media.MediaViewerActivity
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.splitMemoTitle
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.util.extractCustomTags
import io.github.slopcommunistcooperative.meowmos.util.extractPreviewContent
import io.github.slopcommunistcooperative.meowmos.util.parseMarkdown
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import java.net.URLEncoder
import kotlin.math.ceil
import java.util.Locale
import org.intellij.markdown.MarkdownElementTypes
import com.mikepenz.markdown.model.parseMarkdown as parseRenderedMarkdown

internal class PreparedMemoDetail(val source: String) {
    val tags = extractCustomTags(source)
    val text = withoutTrailingTagParagraph(source, tags)
    val body: String
    val bodyOffset: Int
    val title: String

    init {
        val (heading, bodyText) = splitMemoTitle(text)
        body = bodyText
        bodyOffset = text.length - bodyText.length
        title = if (heading.isEmpty()) "" else text.substring(0, bodyOffset - 2)
    }

    val titleState = title.takeIf(String::isNotEmpty)?.let { parseRenderedMarkdown(it) }
    val bodyState = body.takeIf(String::isNotBlank)?.let { parseRenderedMarkdown(it) }
}

internal val LocalPreparedMemoDetail = compositionLocalOf<MutableState<PreparedMemoDetail?>?> { null }

@Composable
fun MemoContent(
    memo: MemoRepresentable,
    previewMode: Boolean = false,
    checkboxChange: ((checked: Boolean, startOffset: Int, endOffset: Int) -> Unit)? = null,
    onViewMore: (() -> Unit)? = null,
    selectable: Boolean = false,
    onTagClick: ((String) -> Unit)? = null,
    detail: Boolean = false,
    displayedTags: Set<String> = emptySet(),
) {
    val rootNavController = LocalRootNavController.current
    val prepared = if (detail) LocalPreparedMemoDetail.current?.value?.takeIf { it.source == memo.content } else null
    val tags = prepared?.tags ?: remember(memo.content, detail, displayedTags) {
        if (detail) extractCustomTags(memo.content) else displayedTags
    }
    val (text, previewed) = remember(memo.content, previewMode, tags) {
        val body = prepared?.text ?: withoutTrailingTagParagraph(memo.content, tags)
        if (previewMode) extractPreviewContent(markdownText = body)
        else body to false
    }
    val handleTagClick = remember(rootNavController, onTagClick) {
        onTagClick ?: { tag ->
            rootNavController.navigate("${RouteName.TAG}/${URLEncoder.encode(tag, "UTF-8")}") {
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val split = if (detail && prepared == null) remember(text) { splitMemoTitle(text) } else null
    val body = prepared?.body ?: split?.second ?: text
    val bodyOffset = prepared?.bodyOffset ?: text.length - body.length
    val title = prepared?.title ?: if (split?.first.isNullOrEmpty()) "" else text.substring(0, bodyOffset - 2)
    val imageBaseUrl by LocalUserState.current.host.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = if (detail) 16.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (detail) 12.dp else 8.dp),
    ) {
        if (title.isNotEmpty()) Markdown(
            title,
            imageBaseUrl = imageBaseUrl,
            selectable = selectable,
            preparedState = prepared?.titleState,
            onTagClick = handleTagClick,
        )
        if (detail && tags.isNotEmpty()) FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tags.forEachIndexed { index, tag ->
                val scheme = MaterialTheme.colorScheme
                val interactionSource = remember { MutableInteractionSource() }
                Surface(
                    onClick = { handleTagClick(tag) },
                    shape = rememberPressedShape(interactionSource, KubusPillShape, MaterialTheme.shapes.small.topStart),
                    interactionSource = interactionSource,
                    color = if (index == 0) scheme.tertiary else scheme.surfaceContainerLow,
                    contentColor = if (index == 0) scheme.onTertiary else scheme.onSurface,
                ) {
                    Text("#$tag", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (body.isNotBlank()) Markdown(
            body,
            imageBaseUrl = imageBaseUrl,
            checkboxChange = checkboxChange?.let { callback ->
                { checked, start, end -> callback(checked, bodyOffset + start, bodyOffset + end) }
            },
            selectable = selectable,
            compact = previewMode,
            preparedState = prepared?.bodyState,
            onTagClick = handleTagClick,
        )

        if (memo.resources.isNotEmpty()) {
            if (detail) Text(
                stringResource(R.string.kubus_attachments).uppercase(Locale.ROOT),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
            MemoResourceContent(memo, wide = detail)
        }
        memo.location?.let { MemoLocationRow(it) }

        if (previewed && onViewMore != null) {
            Row {
                Text(
                    text = R.string.view_more.string,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                    modifier = Modifier.clickable(onClick = onViewMore)
                )
            }
        }
    }
}

private fun withoutTrailingTagParagraph(content: String, tags: Set<String>): String {
    if (tags.isEmpty()) return content
    val end = content.indexOfLast { !it.isWhitespace() } + 1
    val start = content.lastIndexOf('\n', end - 1) + 1
    if (start == 0 || start >= end || content[start] != '#') return content
    val words = content.substring(start, end).split(' ', '\t')
    if (words.any { it.isNotEmpty() && (!it.startsWith('#') || it.drop(1) !in tags) }) return content
    val lastBlock = parseMarkdown(content).children.lastOrNull { it.endOffset == end }
    return if (lastBlock?.type == MarkdownElementTypes.PARAGRAPH && lastBlock.startOffset == start) {
        content.substring(0, start).trimEnd()
    } else {
        content
    }
}

@Composable
private fun MemoResourceContent(memo: MemoRepresentable, wide: Boolean) {
    val cols = if (wide) 1 else 3
    val context = LocalContext.current
    val imageList = memo.resources.filter { it.mimeType?.startsWith("image/") == true }
    val imageUrls = remember(imageList) {
        imageList.map { resource -> resource.localUri ?: resource.uri }
    }
    if (imageList.isNotEmpty()) {
        val rows = ceil(imageList.size.toFloat() / cols).toInt()
        for (rowIndex in 0 until rows) {
            Row {
                for (colIndex in 0 until cols) {
                    val index = rowIndex * cols + colIndex
                    if (index < imageList.size) {
                        Box(modifier = Modifier.fillMaxWidth(1f / (cols - colIndex))) {
                            MemoImage(
                                url = imageList[index].localUri ?: imageList[index].uri,
                                modifier = Modifier
                                    .aspectRatio(if (wide) 2f else 1f)
                                    .padding(vertical = 2.dp, horizontal = if (wide) 0.dp else 2.dp)
                                    .clip(if (wide) MaterialTheme.shapes.medium else MaterialTheme.shapes.extraSmall),
                                resourceIdentifier = (imageList[index] as? ResourceEntity)?.identifier,
                                onClick = {
                                    context.startActivity(
                                        Intent(context, MediaViewerActivity::class.java).apply {
                                            putExtra(MediaViewerActivity.EXTRA_IMAGE_URLS, imageUrls.toTypedArray())
                                            putExtra(MediaViewerActivity.EXTRA_INITIAL_INDEX, index)
                                            putExtra(MediaViewerActivity.EXTRA_CAPTION, memo.content)
                                        }
                                    )
                                }
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.fillMaxWidth(1f / cols))
                    }
                }
            }
        }
    }
    val files = memo.resources.filterNot { it.mimeType?.startsWith("image/") == true }
    if (files.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        files.forEach { resource -> Attachment(resource) }
    }
}
