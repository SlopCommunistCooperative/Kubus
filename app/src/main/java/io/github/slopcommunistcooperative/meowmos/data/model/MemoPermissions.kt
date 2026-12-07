package io.github.slopcommunistcooperative.meowmos.data.model

import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity

data class MemoCapabilities(
    val canEdit: Boolean,
    val canToggleCheckboxes: Boolean,
    val canPin: Boolean,
    val canArchive: Boolean,
    val canDelete: Boolean,
    val canReply: Boolean,
)

object MemoPermissions {
    fun forMemo(
        memo: MemoRepresentable,
        currentUser: User?,
        account: Account?,
        hasConflict: Boolean = false,
    ): MemoCapabilities {
        val isOwner = memo is MemoEntity ||
            (currentUser != null && (memo as? Memo)?.creator?.identifier == currentUser.identifier)
        val isGlobalAdmin = account != null && account !is Account.Local &&
            currentUser?.role?.isInstanceAdmin == true
        val canManage = isOwner || isGlobalAdmin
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
        if (parentArchived || currentUser == null) return false
        val isOwner = comment.creator?.identifier == currentUser.identifier
        val isGlobalAdmin = account != null && account !is Account.Local && currentUser.role.isInstanceAdmin
        return isOwner || isGlobalAdmin
    }
}
