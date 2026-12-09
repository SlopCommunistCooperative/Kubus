package io.github.slopcommunistcooperative.meowmos.data.constant

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SemVerTest {
    @Test
    fun parsesClassicAndCalVerVersions() {
        assertEquals(SemVer(0, 27, 0), SemVer.parseOrNull("0.27.0"))
        assertEquals(SemVer(26, 11, 2), SemVer.parseOrNull("26.11.2"))
        assertEquals(SemVer(26, 10, 0, preRelease = "rc.1"), SemVer.parseOrNull("26.10.0-rc.1"))
        assertNull(SemVer.parseOrNull("invalid"))
        assertNull(SemVer.parseOrNull(""))
    }

    @Test
    fun comparesVersionsIncludingPreRelease() {
        assertTrue(SemVer(0, 27, 0) > SemVer(0, 21, 0))
        assertTrue(SemVer(26, 11, 2) >= MemosVersionSupport.MEMOS_COMMENT_PARENT_MIN_VERSION)
        assertTrue(SemVer(26, 10, 0, preRelease = "rc.1") < SemVer(26, 10, 0))
        assertTrue(SemVer(26, 10, 0, preRelease = "rc.2") < SemVer(26, 10, 0, preRelease = "rc.10"))
    }
}
