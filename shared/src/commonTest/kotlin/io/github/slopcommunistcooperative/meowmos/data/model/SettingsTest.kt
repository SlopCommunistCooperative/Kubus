package io.github.slopcommunistcooperative.meowmos.data.model

import io.github.slopcommunistcooperative.meowmos.util.SettingsSerializer
import kotlinx.coroutines.test.runTest
import okio.Buffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsTest {
    @Test fun oldSettingsKeepFollowingSystemColors() = runTest {
        val buffer = Buffer().writeUtf8("""{"currentUser":"local"}""")
        val settings = SettingsSerializer.readFrom(buffer)
        assertTrue(settings.dynamicColorEnabled)
        assertEquals("local", settings.currentUser)
    }

    @Test fun optingOutOfDynamicColorSurvivesReload() = runTest {
        val settings = Settings(currentUser = "local", appLockEnabled = true, dynamicColorEnabled = false)
        val buffer = Buffer()
        SettingsSerializer.writeTo(settings, buffer)
        assertEquals(settings, SettingsSerializer.readFrom(buffer))
    }
}
