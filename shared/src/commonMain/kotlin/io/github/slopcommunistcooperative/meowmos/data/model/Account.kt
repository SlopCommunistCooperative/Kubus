package io.github.slopcommunistcooperative.meowmos.data.model

import kotlin.time.Clock
import kotlin.time.Instant

sealed class Account {
    fun accountKey(): String = when (this) {
        is MemosV0 -> "memos:${this.info.host}:${this.info.remoteIdentifier}"
        is MemosV1 -> "memos:${this.info.host}:${this.info.remoteIdentifier}"
        is Local -> "local"
    }

    fun getAccountInfo(): MemosAccount? = when (this) {
        is MemosV0 -> this.info
        is MemosV1 -> this.info
        else -> null
    }

    fun toUser(): User = when (this) {
        is MemosV0 -> info.toUser()
        is MemosV1 -> info.toUser()
        is Local -> info.toUser()
    }

    fun withUser(user: User): Account = when (this) {
        is MemosV0 -> MemosV0(info.withUser(user))
        is MemosV1 -> MemosV1(info.withUser(user))
        is Local -> Local(info.withUser(user))
    }

    companion object {
        fun parseUserData(userData: UserData): Account? = when (userData.accountCase) {
            UserData.AccountCase.MEMOS_V0 -> userData.memosV0?.let { MemosV0(it) }
            UserData.AccountCase.MEMOS_V1 -> userData.memosV1?.let { MemosV1(it) }
            UserData.AccountCase.LOCAL -> Local(userData.local ?: LocalAccount())
            else -> null
        }
    }

    class MemosV0(val info: MemosAccount) : Account()
    class MemosV1(val info: MemosAccount) : Account()
    class Local(val info: LocalAccount = LocalAccount()) : Account()
}

private fun MemosAccount.toUser(): User {
    val visibility = MemoVisibility.entries.firstOrNull { it.name == defaultVisibility }
        ?: MemoVisibility.PRIVATE
    val startDate = if (startDateEpochSecond > 0L) {
        Instant.fromEpochSeconds(startDateEpochSecond)
    } else {
        Clock.System.now()
    }
    return User(
        identifier = remoteIdentifier,
        name = name,
        startDate = startDate,
        defaultVisibility = visibility,
        avatarUrl = avatarUrl.ifBlank { null },
        role = UserRole.fromName(role),
    )
}

private fun MemosAccount.withUser(user: User): MemosAccount {
    return copy(
        name = user.name,
        startDateEpochSecond = user.startDate.epochSeconds,
        defaultVisibility = user.defaultVisibility.name,
        avatarUrl = user.avatarUrl ?: "",
        role = if (user.role != UserRole.UNKNOWN) user.role.name else role,
    )
}

private fun LocalAccount.toUser(): User {
    val startDate = Instant.fromEpochSeconds(startDateEpochSecond.coerceAtLeast(0L))
    return User(
        identifier = "local",
        name = "Local Account",
        startDate = startDate
    )
}

private fun LocalAccount.withUser(user: User): LocalAccount {
    return copy(
        startDateEpochSecond = user.startDate.epochSeconds
    )
}
