package io.github.slopcommunistcooperative.meowmos.data.model

import kotlin.time.Clock
import kotlin.time.Instant

data class User(
    val identifier: String,
    val name: String,
    val startDate: Instant = Clock.System.now(),
    val defaultVisibility: MemoVisibility = MemoVisibility.PRIVATE,
    val avatarUrl: String? = null,
    val role: UserRole = UserRole.UNKNOWN,
)
