package io.github.slopcommunistcooperative.meowmos.data.model

import kotlinx.serialization.Serializable

@Serializable
data class MemosAccount(
    val host: String = "",
    val accessToken: String = "",
    val name: String = "",
    val avatarUrl: String = "",
    val startDateEpochSecond: Long = 0L,
    val defaultVisibility: String = MemoVisibility.PRIVATE.name,
    val accountLabel: String = "",
    val remoteIdentifier: String = "",
    val role: String = UserRole.UNKNOWN.name,
)

fun MemosAccount.displayTitle(): String {
    val label = accountLabel.trim()
    if (label.isNotEmpty()) return label
    val n = name.trim()
    if (n.isNotEmpty()) return n
    val h = host.trim()
    if (h.isEmpty()) return ""
    return extractUrlHost(h) ?: h
}

private fun extractUrlHost(rawUrl: String): String? {
    val schemeEnd = rawUrl.indexOf("://")
    if (schemeEnd <= 0) return null
    val afterScheme = rawUrl.substring(schemeEnd + 3)
    val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#')).let { if (it == -1) afterScheme.length else it }
    val authority = afterScheme.substring(0, authorityEnd).substringAfterLast('@')
    if (authority.isEmpty()) return null
    val host = if (authority.startsWith('[')) {
        val closing = authority.indexOf(']')
        if (closing <= 1) return null
        authority.substring(0, closing + 1)
    } else {
        authority.substringBefore(':')
    }
    return host.takeIf { it.isNotEmpty() }
}
