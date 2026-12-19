package io.github.slopcommunistcooperative.meowmos.data.model

import io.github.slopcommunistcooperative.meowmos.data.local.entity.SpaceMemoEntity

enum class MemoManagementAction { PIN, UNPIN, ARCHIVE, DELETE_MEMO }

data class MemoCapabilities(
    val canEdit: Boolean,
    val canToggleCheckboxes: Boolean,
    val canPin: Boolean,
    val canArchive: Boolean,
    val canDelete: Boolean,
    val canReply: Boolean,
) {
    fun allows(action: MemoManagementAction): Boolean = when (action) {
        MemoManagementAction.PIN, MemoManagementAction.UNPIN -> canPin
        MemoManagementAction.ARCHIVE -> canArchive
        MemoManagementAction.DELETE_MEMO -> canDelete
    }
}

object MemoPermissions {
    private fun canManageRemote(creatorId: String?, currentUser: User?, account: Account?): Boolean {
        if (currentUser == null) return false
        return creatorId == currentUser.identifier ||
            (account != null && account !is Account.Local && currentUser.role.isInstanceAdmin)
    }

    fun forSpaceMemo(
        memo: SpaceMemoEntity,
        account: Account?,
        currentUser: User? = account?.toUser(),
    ): MemoCapabilities {
        val active = account is Account.MemosV1 && account.accountKey() == memo.accountKey &&
            currentUser?.identifier == account.info.remoteIdentifier && !memo.isDeleted
        return capabilities(
            canManage = active && canManageRemote(memo.creatorId, currentUser, account),
            archived = memo.archived,
            hasConflict = memo.hasConflict,
            canReply = active,
        )
    }

    fun forMemo(
        memo: MemoRepresentable,
        currentUser: User?,
        account: Account?,
        hasConflict: Boolean = false,
    ): MemoCapabilities {
        return capabilities(
            canManage = memo !is Memo || canManageRemote(memo.creator?.identifier, currentUser, account),
            archived = memo.archived,
            hasConflict = hasConflict,
            canReply = memo.remoteId != null && account != null && account !is Account.Local,
        )
    }

    private fun capabilities(
        canManage: Boolean,
        archived: Boolean,
        hasConflict: Boolean,
        canReply: Boolean,
    ): MemoCapabilities {
        val canEdit = canManage && !archived
        return MemoCapabilities(
            canEdit = canEdit,
            canToggleCheckboxes = canEdit && !hasConflict,
            canPin = canEdit && !hasConflict,
            canArchive = canEdit && !hasConflict,
            canDelete = canManage,
            canReply = canReply && !archived,
        )
    }

    fun canEditComment(
        comment: Memo,
        parentArchived: Boolean,
        currentUser: User?,
        account: Account?,
    ): Boolean {
        return !parentArchived && canManageRemote(comment.creator?.identifier, currentUser, account)
    }
}
