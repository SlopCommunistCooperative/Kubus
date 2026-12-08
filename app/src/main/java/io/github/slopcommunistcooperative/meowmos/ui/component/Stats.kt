package io.github.slopcommunistcooperative.meowmos.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Composable
fun Stats() {
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val memos by memosViewModel.memos.collectAsStateWithLifecycle()
    val tags by memosViewModel.tags.collectAsStateWithLifecycle()
    val currentUser by userStateViewModel.currentUser.collectAsStateWithLifecycle()
    val timeZone = TimeZone.currentSystemDefault()
    val today = Clock.System.now().toLocalDateTime(timeZone).date
    val days = remember(currentUser, today) {
        currentUser?.let { user ->
            user.startDate.toLocalDateTime(timeZone).date
                .daysUntil(today)
                .coerceAtLeast(0)
        } ?: 0
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        StatColumn(
            value = memos.count().toString(),
            label = R.string.memo.string,
            modifier = Modifier.weight(1f),
        )
        StatColumn(
            value = tags.count().toString(),
            label = R.string.tag.string,
            modifier = Modifier.weight(1f),
        )
        StatColumn(
            value = days.toString(),
            label = R.string.day.string,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
