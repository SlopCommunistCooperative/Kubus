package io.github.slopcommunistcooperative.meowmos.data.model

import io.github.slopcommunistcooperative.meowmos.util.SettingsSerializer
import kotlinx.coroutines.test.runTest
import okio.Buffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsTest {
    @Test fun oldSettingsDefaultToStaticKubusColors() = runTest {
        val buffer = Buffer().writeUtf8("""{"currentUser":"local"}""")
        val settings = SettingsSerializer.readFrom(buffer)
        assertFalse(settings.dynamicColorEnabled)
        assertEquals("local", settings.currentUser)
    }

    @Test fun optingInToDynamicColorSurvivesReload() = runTest {
        val settings = Settings(currentUser = "local", appLockEnabled = true, dynamicColorEnabled = true)
        val buffer = Buffer()
        SettingsSerializer.writeTo(settings, buffer)
        assertEquals(settings, SettingsSerializer.readFrom(buffer))
    }
}
