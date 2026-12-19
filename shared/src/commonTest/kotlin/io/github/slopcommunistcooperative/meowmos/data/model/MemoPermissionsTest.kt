package io.github.slopcommunistcooperative.meowmos.data.model

import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.local.entity.SpaceMemoEntity
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test
import kotlin.time.Instant

class MemoPermissionsTest {
    private val memosV1Account = Account.MemosV1(
        MemosAccount(host = "https://example.com", remoteIdentifier = "users/admin")
    )
    private val localAccount = Account.Local(LocalAccount())

    @Test fun cachedSpaceEditsRequireTheActiveAccountAndCurrentRole() {
        val admin = Account.MemosV1(memosV1Account.info.copy(role = "ADMIN"))
        val cached = SpaceMemoEntity(
            accountKey = admin.accountKey(), remoteId = "memos/shared", space = "spaces/family",
            content = "Original", creatorId = "users/member", date = Instant.fromEpochSeconds(1),
            visibility = MemoVisibility.SPACE, pinned = false,
        )
        fun assertManagement(expected: Boolean, caps: MemoCapabilities) {
            assertEquals(expected, caps.canEdit)
            MemoManagementAction.entries.forEach { assertEquals(expected, caps.allows(it), it.name) }
        }
        val capabilities = MemoPermissions.forSpaceMemo(cached, admin)
        assertManagement(true, capabilities)
        assertEquals(MemoPermissions.forMemo(cached.toMemo(), admin.toUser(), admin), capabilities)
        assertManagement(true, MemoPermissions.forSpaceMemo(cached, Account.MemosV1(admin.info.copy(role = "HOST"))))
        assertManagement(true, MemoPermissions.forSpaceMemo(cached.copy(creatorId = admin.info.remoteIdentifier), memosV1Account))
        assertManagement(false, MemoPermissions.forSpaceMemo(cached, memosV1Account))
        assertManagement(false, MemoPermissions.forSpaceMemo(cached, admin, admin.toUser().copy(role = UserRole.USER)))
        assertManagement(false, MemoPermissions.forSpaceMemo(cached, admin, admin.toUser().copy(identifier = "users/other")))
        assertManagement(false, MemoPermissions.forSpaceMemo(cached.copy(accountKey = "other"), admin))
        assertManagement(false, MemoPermissions.forSpaceMemo(cached.copy(isDeleted = true), admin))
        assertManagement(false, MemoPermissions.forSpaceMemo(cached, localAccount))
        val archived = MemoPermissions.forSpaceMemo(cached.copy(archived = true), admin)
        assertFalse(archived.canEdit || archived.canPin || archived.canArchive)
        assertTrue(archived.canDelete)
        val conflict = MemoPermissions.forSpaceMemo(cached.copy(hasConflict = true), admin)
        assertTrue(conflict.canEdit)
        assertFalse(conflict.canPin || conflict.canArchive)
    }

    private fun remoteSpaceMemo(
        creatorId: String = "users/other",
        archived: Boolean = false,
    ) = Memo(
        remoteId = "memos/123",
        content = "- [ ] Buy milk",
        date = Instant.fromEpochSeconds(1000),
        pinned = false,
        visibility = MemoVisibility.SPACE,
        resources = emptyList(),
        tags = emptyList(),
        creator = User(identifier = creatorId, name = "Other"),
        archived = archived,
        space = "spaces/family",
    )

    @Test fun userRoleParsingHandlesKnownAndFutureRoles() {
        assertEquals(UserRole.ADMIN, UserRole.fromName("ADMIN"))
        assertEquals(UserRole.HOST, UserRole.fromName("host"))
        assertEquals(UserRole.USER, UserRole.fromName("USER"))
        assertEquals(UserRole.UNKNOWN, UserRole.fromName("MODERATOR"))
        assertEquals(UserRole.UNKNOWN, UserRole.fromName(null))
        assertTrue(UserRole.ADMIN.isInstanceAdmin)
        assertTrue(UserRole.HOST.isInstanceAdmin)
        assertFalse(UserRole.USER.isInstanceAdmin)
        assertFalse(UserRole.UNKNOWN.isInstanceAdmin)
    }

    @Test fun globalAdminCanManageOtherUsersSpaceMemo() {
        val admin = User("users/admin", "Admin", role = UserRole.ADMIN)
        val caps = MemoPermissions.forMemo(remoteSpaceMemo(), admin, memosV1Account)
        assertTrue(caps.canEdit)
        assertTrue(caps.canToggleCheckboxes)
        assertTrue(caps.canPin)
        assertTrue(caps.canArchive)
        assertTrue(caps.canDelete)
        assertTrue(caps.canReply)
    }

    @Test fun legacyHostCanManageOtherUsersSpaceMemo() {
        val host = User("users/host", "Host", role = UserRole.HOST)
        val caps = MemoPermissions.forMemo(remoteSpaceMemo(), host, memosV1Account)
        assertTrue(caps.canEdit)
        assertTrue(caps.canDelete)
    }

    @Test fun regularUserCannotManageOtherUsersSpaceMemo() {
        val regular = User("users/member", "Member", role = UserRole.USER)
        val caps = MemoPermissions.forMemo(remoteSpaceMemo(), regular, memosV1Account)
        assertFalse(caps.canEdit)
        assertFalse(caps.canToggleCheckboxes)
        assertFalse(caps.canPin)
        assertFalse(caps.canArchive)
        assertFalse(caps.canDelete)
        assertTrue(caps.canReply)
    }

    @Test fun conflictDisablesInlineCheckboxToggleUntilResolved() {
        val admin = User("users/admin", "Admin", role = UserRole.ADMIN)
        val caps = MemoPermissions.forMemo(remoteSpaceMemo(), admin, memosV1Account, hasConflict = true)
        assertTrue(caps.canEdit)
        assertFalse(caps.canToggleCheckboxes)
    }

    @Test fun ownerCanManageOwnLocalMemoEntity() {
        val entity = MemoEntity(
            identifier = "local-1",
            remoteId = "memos/1",
            accountKey = memosV1Account.accountKey(),
            content = "Own note",
            date = Instant.fromEpochSeconds(1000),
            visibility = MemoVisibility.PRIVATE,
            pinned = false,
        )
        val regular = User("users/member", "Member", role = UserRole.USER)
        val caps = MemoPermissions.forMemo(entity, regular, memosV1Account)
        assertTrue(caps.canEdit)
        assertTrue(caps.canDelete)
    }

    @Test fun localAccountNeverGrantsAdminOverRemoteMemo() {
        val admin = User("local", "Local", role = UserRole.ADMIN)
        val caps = MemoPermissions.forMemo(remoteSpaceMemo(), admin, localAccount)
        assertFalse(caps.canEdit)
        assertFalse(caps.canReply)
    }

    @Test fun globalAdminCanEditOtherUsersCommentUnlessParentArchived() {
        val admin = User("users/admin", "Admin", role = UserRole.ADMIN)
        val regular = User("users/member", "Member", role = UserRole.USER)
        val comment = remoteSpaceMemo(creatorId = "users/other")
        assertTrue(MemoPermissions.canEditComment(comment, parentArchived = false, admin, memosV1Account))
        assertFalse(MemoPermissions.canEditComment(comment, parentArchived = true, admin, memosV1Account))
        assertFalse(MemoPermissions.canEditComment(comment, parentArchived = false, regular, memosV1Account))
        assertTrue(
            MemoPermissions.canEditComment(
                remoteSpaceMemo(creatorId = "users/member"),
                parentArchived = false,
                regular,
                memosV1Account,
            )
        )
    }
}
