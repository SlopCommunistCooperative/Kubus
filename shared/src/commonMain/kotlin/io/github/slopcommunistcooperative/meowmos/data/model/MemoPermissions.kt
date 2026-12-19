package io.github.slopcommunistcooperative.meowmos.data.model

import io.github.slopcommunistcooperative.meowmos.data.local.entity.SpaceMemoEntity

data class MemoCapabilities(
    val canEdit: Boolean,
    val canToggleCheckboxes: Boolean,
    val canPin: Boolean,
    val canArchive: Boolean,
    val canDelete: Boolean,
    val canReply: Boolean,
)

object MemoPermissions {
    private fun canManageRemote(creatorId: String?, currentUser: User?, account: Account?): Boolean {
        if (currentUser == null) return false
        return creatorId == currentUser.identifier ||
            (account != null && account !is Account.Local && currentUser.role.isInstanceAdmin)
    }

    fun canEditSpaceMemo(
        memo: SpaceMemoEntity,
        account: Account?,
        currentUser: User? = account?.toUser(),
    ): Boolean = account is Account.MemosV1 && account.accountKey() == memo.accountKey &&
        currentUser?.identifier == account.info.remoteIdentifier &&
        !memo.isDeleted && !memo.archived && canManageRemote(memo.creatorId, currentUser, account)

    fun forMemo(
        memo: MemoRepresentable,
        currentUser: User?,
        account: Account?,
        hasConflict: Boolean = false,
    ): MemoCapabilities {
        val canManage = memo !is Memo || canManageRemote(memo.creator?.identifier, currentUser, account)
        val canEdit = canManage && !memo.archived
        return MemoCapabilities(
            canEdit = canEdit,
            canToggleCheckboxes = canEdit && !hasConflict,
            canPin = canManage && !memo.archived,
            canArchive = canManage && !memo.archived,
            canDelete = canManage,
            canReply = memo.remoteId != null && !memo.archived && account != null && account !is Account.Local,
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
