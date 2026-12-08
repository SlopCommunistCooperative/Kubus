package io.github.slopcommunistcooperative.meowmos.ui.component

import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.data.model.User

internal class KubusDiscussionActivity(private val preferences: SharedPreferences) {
    private val seen = mutableStateMapOf<String, Long>()
    private val people = mutableStateMapOf<String, List<User>>()
    private val revisions = mutableStateMapOf<String, Int>()

    fun revision(account: String, parent: String): Int = revisions[key(account, parent)] ?: 0

    fun notifyChange(account: String, parent: String) {
        val key = key(account, parent)
        revisions[key] = (revisions[key] ?: 0) + 1
    }

    private fun key(account: String, parent: String) = "${Uri.encode(account)}/${Uri.encode(parent)}"

    fun seenThrough(account: String, parent: String): Long {
        val key = key(account, parent)
        return seen[key] ?: preferences.getLong(key, Long.MIN_VALUE)
    }

    fun markSeen(account: String, parent: String, comments: List<Memo>) {
        val latest = comments.maxOfOrNull { it.date.toEpochMilliseconds() } ?: return
        val key = key(account, parent)
        if (latest <= seenThrough(account, parent)) return
        seen[key] = latest
        preferences.edit().putLong(key, latest).apply()
    }

    fun observePeople(account: String, comments: List<Memo>) {
        val existing = people[account].orEmpty()
        val added = comments.mapNotNull { it.creator }.filter { it.name.isNotBlank() }
        val updated = (added + existing).distinctBy { it.identifier }
        if (updated != existing) people[account] = updated
    }

    fun peopleInLoadedDiscussions(account: String?): List<User> = account?.let(people::get).orEmpty()
}

internal val LocalKubusDiscussionActivity = staticCompositionLocalOf<KubusDiscussionActivity?> { null }
