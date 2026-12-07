package io.github.slopcommunistcooperative.meowmos.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpaceMemoConflictMergerTest {
    @Test fun independentCheckboxesAutoMergeCleanly() {
        val base = """
            # Groceries
            - [ ] Milk
            - [ ] Bread
            - [ ] Eggs
        """.trimIndent()
        val local = """
            # Groceries
            - [x] Milk
            - [ ] Bread
            - [ ] Eggs
        """.trimIndent()
        val remote = """
            # Groceries
            - [ ] Milk
            - [ ] Bread
            - [x] Eggs
        """.trimIndent()

        val result = SpaceMemoConflictMerger.merge(base, local, remote)
        assertTrue(result.isClean)
        assertEquals(0, result.conflictCount)
        assertEquals(
            """
            # Groceries
            - [x] Milk
            - [ ] Bread
            - [x] Eggs
            """.trimIndent(),
            result.cleanContent(),
        )
    }

    @Test fun identicalEditsMergeCleanly() {
        val base = "Line 1\nLine 2"
        val edited = "Line 1 updated\nLine 2"
        val result = SpaceMemoConflictMerger.merge(base, edited, edited)
        assertTrue(result.isClean)
        assertEquals(edited, result.cleanContent())
    }

    @Test fun overlappingEditsProduceConflictHunkWithPerHunkResolution() {
        val base = """
            Header
            Line A
            Shared middle
            Line B
            Footer
        """.trimIndent()
        val local = """
            Header
            Line A (admin)
            Shared middle
            Line B (admin)
            Footer
        """.trimIndent()
        val remote = """
            Header
            Line A (author)
            Shared middle
            Line B (author)
            Footer
        """.trimIndent()

        val result = SpaceMemoConflictMerger.merge(base, local, remote)
        assertFalse(result.isClean)
        assertEquals(2, result.conflictCount)

        // Keep both (remote then local) across all hunks
        assertEquals(
            """
            Header
            Line A (author)
            Line A (admin)
            Shared middle
            Line B (author)
            Line B (admin)
            Footer
            """.trimIndent(),
            result.resolve(emptyMap(), HunkChoice.BOTH_REMOTE_FIRST),
        )

        // Mixed per-hunk: hunk 0 keeps REMOTE, hunk 1 keeps LOCAL
        assertEquals(
            """
            Header
            Line A (author)
            Shared middle
            Line B (admin)
            Footer
            """.trimIndent(),
            result.resolve(mapOf(0 to HunkChoice.REMOTE, 1 to HunkChoice.LOCAL)),
        )
    }

    @Test fun nullBaseProducesSingleConflictHunk() {
        val result = SpaceMemoConflictMerger.merge(null, "Local text", "Remote text")
        assertFalse(result.isClean)
        assertEquals(1, result.conflictCount)
        assertEquals("Remote text\nLocal text", result.resolve(emptyMap(), HunkChoice.BOTH_REMOTE_FIRST))
        assertEquals("Local text\nRemote text", result.resolve(emptyMap(), HunkChoice.BOTH_LOCAL_FIRST))
    }
}
