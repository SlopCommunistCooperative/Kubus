package io.github.slopcommunistcooperative.meowmos.ui

import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.memoFeedColumns
import org.junit.Assert.assertEquals
import org.junit.Test

class MemoFeedColumnsTest {
    @Test fun landscapePhoneUsesTwoColumnsWhenThereIsRoom() {
        assertEquals(1, memoFeedColumns(479.dp, landscape = true))
        assertEquals(2, memoFeedColumns(480.dp, landscape = true))
        assertEquals(2, memoFeedColumns(640.dp, landscape = true))
    }

    @Test fun portraitAndWideWindowsAdaptToTheirAvailableWidth() {
        assertEquals(1, memoFeedColumns(599.dp, landscape = false))
        assertEquals(2, memoFeedColumns(600.dp, landscape = false))
        assertEquals(3, memoFeedColumns(960.dp, landscape = false))
        assertEquals(4, memoFeedColumns(1280.dp, landscape = true))
    }
}
