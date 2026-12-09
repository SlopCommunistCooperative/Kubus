package io.github.slopcommunistcooperative.meowmos.data.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MemoDestinationStateMachineTest {
    private val family = MemoSpace("spaces/family", "Family")
    private val team = MemoSpace("spaces/team", "Team")

    @Test
    fun blocksWritesUntilResolvedAndReplaysQueuedSubmit() {
        val machine = MemoDestinationStateMachine(accountDefaultVisibility = MemoVisibility.PUBLIC)
        assertFalse(machine.state.canWrite)
        assertFalse(machine.requestSubmit())
        assertFalse(machine.state.canWrite)

        val queued = machine.resolve(rememberedSpace = family, availableSpaces = listOf(family, team))
        assertEquals(QueuedEditorAction.SUBMIT, queued)
        assertTrue(machine.state.canWrite)
        val ready = machine.state as MemoDestinationState.Ready
        assertEquals(family, ready.space)
        assertEquals(MemoVisibility.SPACE, ready.visibility)
    }

    @Test
    fun fallsBackToPrivateWhenRememberedSpaceIsRevokedEvenIfDefaultIsPublic() {
        val machine = MemoDestinationStateMachine(accountDefaultVisibility = MemoVisibility.PUBLIC)
        assertFalse(machine.requestExit())

        val queued = machine.resolve(rememberedSpace = family, availableSpaces = listOf(team))
        assertEquals(QueuedEditorAction.EXIT, queued)
        val ready = machine.state as MemoDestinationState.Ready
        assertNull(ready.space)
        assertEquals(MemoVisibility.PRIVATE, ready.visibility)
    }

    @Test
    fun preservesRememberedSpaceWhenMembershipCheckFailsOffline() {
        val machine = MemoDestinationStateMachine(accountDefaultVisibility = MemoVisibility.PUBLIC)
        val queued = machine.resolve(rememberedSpace = family, availableSpaces = null)
        assertEquals(QueuedEditorAction.NONE, queued)
        val ready = machine.state as MemoDestinationState.Ready
        assertEquals(family, ready.space)
        assertEquals(MemoVisibility.SPACE, ready.visibility)
    }

    @Test
    fun usesAccountDefaultWhenNoSpaceWasRemembered() {
        val machine = MemoDestinationStateMachine(accountDefaultVisibility = MemoVisibility.PROTECTED)
        machine.resolve(rememberedSpace = null, availableSpaces = listOf(family))
        val ready = machine.state as MemoDestinationState.Ready
        assertNull(ready.space)
        assertEquals(MemoVisibility.PROTECTED, ready.visibility)
        assertTrue(machine.requestSubmit())
    }
}
