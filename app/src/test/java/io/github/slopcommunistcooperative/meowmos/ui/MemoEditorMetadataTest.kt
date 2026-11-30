package io.github.slopcommunistcooperative.meowmos.ui

import androidx.compose.ui.text.input.TextFieldValue
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.editorMetadata
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.splitMemoTitle
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.toggleEditorTag
import org.junit.Assert.assertEquals
import org.junit.Test

class MemoEditorMetadataTest {
    @Test fun taskCountAndTagSelectionIgnoreCodeSamples() {
        val content = "- [ ] First #schedule\n- [x] Second\n\n```md\n- [ ] Not a task #example\n```"
        val metadata = editorMetadata(content)
        assertEquals(2, metadata.tasks)
        assertEquals(setOf("schedule"), metadata.tags)
    }

    @Test fun deselectingATagDoesNotEraseItsLiteralUsesOrDescendants() {
        val content = "#home and `#home` and #home/repair"
        val result = toggleEditorTag(TextFieldValue(content), "home", selected = true)
        assertEquals(" and `#home` and #home/repair", result.text)
    }

    @Test fun compactMarkdownHeadingsRemainInTheBodyInsteadOfBeingRewritten() {
        val content = "# Existing heading\nText follows directly."
        assertEquals("" to content, splitMemoTitle(content))
        assertEquals("Trip" to "Bring two bags.\n", splitMemoTitle("# Trip\n\nBring two bags.\n"))
    }
}
