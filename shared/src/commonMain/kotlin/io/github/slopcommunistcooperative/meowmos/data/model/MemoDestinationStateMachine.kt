package io.github.slopcommunistcooperative.meowmos.data.model

/**
 * Shared posting-destination readiness state machine for new memo editors.
 *
 * Enforces the Kubus safety invariant (`verify-memo-destination`): a new editor with content must
 * never write a note before its remembered Space membership is resolved, preventing an early save
 * from accidentally posting to the account's public default instead of a remembered Space.
 */
enum class QueuedEditorAction {
    NONE,
    SUBMIT,
    EXIT,
}

sealed interface MemoDestinationState {
    val canWrite: Boolean

    data class Resolving(
        val queuedAction: QueuedEditorAction = QueuedEditorAction.NONE,
    ) : MemoDestinationState {
        override val canWrite: Boolean get() = false
    }

    data class Ready(
        val space: MemoSpace?,
        val visibility: MemoVisibility,
    ) : MemoDestinationState {
        override val canWrite: Boolean get() = true
    }
}

class MemoDestinationStateMachine(
    private val accountDefaultVisibility: MemoVisibility,
) {
    var state: MemoDestinationState = MemoDestinationState.Resolving()
        private set

    fun requestSubmit(): Boolean {
        val current = state
        return when (current) {
            is MemoDestinationState.Ready -> true
            is MemoDestinationState.Resolving -> {
                if (current.queuedAction == QueuedEditorAction.NONE) {
                    state = current.copy(queuedAction = QueuedEditorAction.SUBMIT)
                }
                false
            }
        }
    }

    fun requestExit(): Boolean {
        val current = state
        return when (current) {
            is MemoDestinationState.Ready -> true
            is MemoDestinationState.Resolving -> {
                if (current.queuedAction == QueuedEditorAction.NONE) {
                    state = current.copy(queuedAction = QueuedEditorAction.EXIT)
                }
                false
            }
        }
    }

    /**
     * Completes destination resolution for a new memo editor and returns any queued action
     * ([QueuedEditorAction.SUBMIT] or [QueuedEditorAction.EXIT]) that arrived while resolving.
     *
     * - If [rememberedSpace] is null, uses the account's default visibility with no Space.
     * - If [availableSpaces] is null (network/cache failure), preserves [rememberedSpace].
     * - If [availableSpaces] confirms [rememberedSpace] is still accessible, keeps it with [MemoVisibility.SPACE].
     * - If [availableSpaces] confirms [rememberedSpace] is no longer available, falls back to a
     *   [MemoVisibility.PRIVATE] personal note (never the account's public default).
     */
    fun resolve(
        rememberedSpace: MemoSpace?,
        availableSpaces: List<MemoSpace>?,
    ): QueuedEditorAction {
        val queued = (state as? MemoDestinationState.Resolving)?.queuedAction ?: QueuedEditorAction.NONE
        val resolvedSpace: MemoSpace?
        val resolvedVisibility: MemoVisibility
        if (rememberedSpace == null) {
            resolvedSpace = null
            resolvedVisibility = accountDefaultVisibility.takeUnless { it == MemoVisibility.SPACE }
                ?: MemoVisibility.PRIVATE
        } else if (availableSpaces == null) {
            resolvedSpace = rememberedSpace
            resolvedVisibility = MemoVisibility.SPACE
        } else {
            val matched = availableSpaces.firstOrNull { it.name == rememberedSpace.name }
            if (matched != null) {
                resolvedSpace = matched
                resolvedVisibility = MemoVisibility.SPACE
            } else {
                resolvedSpace = null
                resolvedVisibility = MemoVisibility.PRIVATE
            }
        }
        state = MemoDestinationState.Ready(
            space = resolvedSpace,
            visibility = resolvedVisibility,
        )
        return queued
    }
}
