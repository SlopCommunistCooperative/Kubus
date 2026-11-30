package io.github.slopcommunistcooperative.meowmos.ui.page.memoinput

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.github.slopcommunistcooperative.meowmos.data.constant.LIST_ITEM_SYMBOL_LIST
import io.github.slopcommunistcooperative.meowmos.util.findCustomTagMatches
import io.github.slopcommunistcooperative.meowmos.util.findNodeAtPosition
import io.github.slopcommunistcooperative.meowmos.util.getCustomTagName
import io.github.slopcommunistcooperative.meowmos.util.isCustomTagSupportedNode
import io.github.slopcommunistcooperative.meowmos.util.parseMarkdown
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

internal enum class MarkdownFormat(
    val label: String,
    val prefix: String,
    val suffix: String = "",
    val isLinePrefix: Boolean = false
) {
    H1("H1", "# ", isLinePrefix = true),
    H2("H2", "## ", isLinePrefix = true),
    H3("H3", "### ", isLinePrefix = true),
    BOLD("B", "**", "**"),
    ITALIC("I", "*", "*"),
    CHECKLIST("Checklist", ""),
    CODE("Code", "`", "`"),
    QUOTE("Quote", "> ", isLinePrefix = true),
    TABLE("Table", ""),
    STRIKETHROUGH("S", "~~", "~~"),
    BULLET("•", "- ", isLinePrefix = true),
    NUMBERED("1.", "1. ", isLinePrefix = true)
}

internal fun toggleTodoItemInText(text: TextFieldValue): TextFieldValue {
    val contentBefore = text.text.substring(0, text.selection.min)
    val lastLineBreak = contentBefore.indexOfLast { it == '\n' }
    val nextLineBreak = text.text.indexOf('\n', lastLineBreak + 1)
    val currentLine = text.text.substring(
        lastLineBreak + 1,
        if (nextLineBreak == -1) text.text.length else nextLineBreak
    )
    val contentBeforeCurrentLine = contentBefore.take(lastLineBreak + 1)
    val contentAfterCurrentLine = if (nextLineBreak == -1) "" else text.text.substring(nextLineBreak)

    for (prefix in LIST_ITEM_SYMBOL_LIST) {
        if (!currentLine.startsWith(prefix)) {
            continue
        }

        if (prefix == "- [ ] ") {
            return text.copy(contentBeforeCurrentLine + "- [x] " + currentLine.substring(prefix.length) + contentAfterCurrentLine)
        }

        val offset = "- [ ] ".length - prefix.length
        return text.copy(
            contentBeforeCurrentLine + "- [ ] " + currentLine.substring(prefix.length) + contentAfterCurrentLine,
            TextRange(text.selection.start + offset, text.selection.end + offset)
        )
    }

    return text.copy(
        "$contentBeforeCurrentLine- [ ] $currentLine$contentAfterCurrentLine",
        TextRange(text.selection.start + "- [ ] ".length, text.selection.end + "- [ ] ".length)
    )
}

internal fun handleEnterInText(text: TextFieldValue): TextFieldValue? {
    val contentBefore = text.text.substring(0, text.selection.min)
    val lastLineBreak = contentBefore.indexOfLast { it == '\n' }
    val nextLineBreak = text.text.indexOf('\n', lastLineBreak + 1)
    val currentLine = text.text.substring(
        lastLineBreak + 1,
        if (nextLineBreak == -1) text.text.length else nextLineBreak
    )

    for (prefix in LIST_ITEM_SYMBOL_LIST) {
        if (!currentLine.startsWith(prefix)) {
            continue
        }

        if (currentLine.length <= prefix.length || text.selection.min - lastLineBreak <= prefix.length) {
            break
        }

        return text.copy(
            text.text.substring(0, text.selection.min) + "\n" + prefix + text.text.substring(text.selection.max),
            TextRange(text.selection.min + 1 + prefix.length, text.selection.min + 1 + prefix.length)
        )
    }

    return null
}

internal fun applyMarkdownFormatToText(text: TextFieldValue, format: MarkdownFormat): TextFieldValue {
    if (format == MarkdownFormat.CHECKLIST) return toggleTodoItemInText(text)
    if (format == MarkdownFormat.TABLE) {
        val cursor = text.selection.max
        val lineEnd = text.text.indexOf('\n', cursor).let { if (it == -1) text.text.length else it }
        val insert = if (lineEnd == 0) "" else "\n\n"
        val table = "$insert| Column 1 | Column 2 |\n| --- | --- |\n|  |  |\n\n"
        return replaceSelection(text.copy(selection = TextRange(lineEnd)), table)
    }
    if (format.isLinePrefix) {
        val contentBefore = text.text.substring(0, text.selection.min)
        val lastLineBreak = contentBefore.indexOfLast { it == '\n' }
        val nextLineBreak = text.text.indexOf('\n', lastLineBreak + 1)
        val currentLine = text.text.substring(
            lastLineBreak + 1,
            if (nextLineBreak == -1) text.text.length else nextLineBreak
        )
        val contentBeforeCurrentLine = contentBefore.take(lastLineBreak + 1)
        val contentAfterCurrentLine = if (nextLineBreak == -1) "" else text.text.substring(nextLineBreak)
        val linePrefixCandidates = (
            MarkdownFormat.entries
                .filter { it.isLinePrefix }
                .map { it.prefix } + LIST_ITEM_SYMBOL_LIST
            )
            .distinct()
            .sortedByDescending { it.length }
        val existingPrefix = linePrefixCandidates.firstOrNull { currentLine.startsWith(it) }
        val lineWithoutPrefix = if (existingPrefix != null) {
            currentLine.substring(existingPrefix.length)
        } else {
            currentLine
        }
        val nextPrefix = if (existingPrefix == format.prefix) "" else format.prefix
        val newLine = nextPrefix + lineWithoutPrefix
        val newText = contentBeforeCurrentLine + newLine + contentAfterCurrentLine
        val offset = nextPrefix.length - (existingPrefix?.length ?: 0)

        return text.copy(
            newText,
            TextRange(
                (text.selection.start + offset).coerceIn(0, newText.length),
                (text.selection.end + offset).coerceIn(0, newText.length)
            )
        )
    }

    if (text.selection.min != text.selection.max) {
        val selectedText = text.text.substring(text.selection.min, text.selection.max)
        val newText = text.text.substring(0, text.selection.min) +
            format.prefix + selectedText + format.suffix +
            text.text.substring(text.selection.max)
        val newPosition = text.selection.max + format.prefix.length + format.suffix.length
        return text.copy(
            newText,
            TextRange(newPosition, newPosition)
        )
    }

    val newText = text.text.substring(0, text.selection.min) +
        format.prefix + format.suffix +
        text.text.substring(text.selection.min)
    val cursorPosition = text.selection.min + format.prefix.length
    return text.copy(
        newText,
        TextRange(cursorPosition, cursorPosition)
    )
}

internal fun replaceSelection(text: TextFieldValue, replacement: String): TextFieldValue {
    val start = text.selection.min
    val end = text.selection.max
    val updated = text.text.replaceRange(start, end, replacement)
    return text.copy(updated, TextRange(start + replacement.length))
}

internal fun splitMemoTitle(content: String): Pair<String, String> {
    val end = content.indexOf('\n')
    return if (content.startsWith("# ") && end > 2 &&
        content.getOrNull(end + 1) == '\n' && content[end - 1] != '\r'
    ) {
        content.substring(2, end) to content.substring(end + 2)
    } else {
        "" to content
    }
}

internal fun toggleEditorTag(text: TextFieldValue, tag: String, selected: Boolean): TextFieldValue {
    if (!selected) {
        val space = if (text.text.isBlank()) "" else "\n\n"
        val updated = text.text + space + "#$tag"
        return TextFieldValue(updated, TextRange(updated.length))
    }
    val parsed = parseMarkdown(text.text)
    val matches = parsed.editorTags(text.text).filter { getCustomTagName(it) == tag }.toList()
    val updated = StringBuilder(text.text)
    for (match in matches.asReversed()) updated.delete(match.range.first, match.range.last + 1)
    return TextFieldValue(updated.toString(), TextRange(text.selection.end.coerceAtMost(updated.length)))
}

internal data class EditorMetadata(val tags: Set<String>, val tasks: Int)

internal fun editorMetadata(content: String): EditorMetadata {
    val parsed = parseMarkdown(content)
    return EditorMetadata(
        tags = parsed.editorTags(content).mapTo(HashSet(), ::getCustomTagName),
        tasks = parsed.countTasks(),
    )
}

private fun ASTNode.editorTags(content: String) = findCustomTagMatches(content).filter {
    findNodeAtPosition(it.range.first)?.let(::isCustomTagSupportedNode) == true
}

private fun ASTNode.countTasks(): Int =
    if (type == GFMTokenTypes.CHECK_BOX) 1 else children.sumOf { it.countTasks() }
