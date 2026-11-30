package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.net.Uri
import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.skydoves.sandwich.ApiResponse
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.User
import io.github.slopcommunistcooperative.meowmos.data.model.displayTitle
import io.github.slopcommunistcooperative.meowmos.ui.component.Heatmap
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusMark
import io.github.slopcommunistcooperative.meowmos.ui.component.LocalKubusDiscussionActivity
import io.github.slopcommunistcooperative.meowmos.ui.component.Stats
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusMono
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.util.edgeToEdgeContentPadding
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalMemos
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalUserState
import io.github.slopcommunistcooperative.meowmos.viewmodel.ManualSyncResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MePage() {
    val nav = LocalRootNavController.current
    val memos = LocalMemos.current
    val userState = LocalUserState.current
    val account by userState.currentAccount.collectAsStateWithLifecycle()
    val accounts by userState.accounts.collectAsStateWithLifecycle()
    val accountKey = account?.accountKey()
    val remote = account?.getAccountInfo()
    val user = userState.currentUser
    val status by memos.syncStatus.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var action by rememberSaveable(accountKey) { mutableStateOf<ProfileDialog?>(null) }
    var compatibility by remember { mutableStateOf<ManualSyncResult?>(null) }
    var syncing by remember { mutableStateOf(false) }
    val switchFailed = stringResource(R.string.kubus_server_switch_failed)
    val family = LocalKubusDiscussionActivity.current?.peopleInLoadedDiscussions(accountKey).orEmpty()
    val scheme = MaterialTheme.colorScheme
    val connected = user != null && status.errorMessage == null
    val openAccount = {
        if (accountKey == null) nav.navigate(RouteName.ADD_ACCOUNT)
        else nav.navigate("${RouteName.ACCOUNT}?accountKey=${Uri.encode(accountKey)}")
    }
    val lastMemoSync = memos.memos.asSequence().filter { it.accountKey == accountKey }.mapNotNull { it.lastSyncedAt }.maxOrNull()

    fun sync(version: String? = null) {
        if (syncing || memos.syncStatus.value.syncing) return
        syncing = true
        scope.launch {
            val result = try {
                memos.refreshMemos(version)
            } finally {
                syncing = false
            }
            when (result) {
                ManualSyncResult.Completed -> Unit
                is ManualSyncResult.Failed -> snackbar.showSnackbar(result.message)
                is ManualSyncResult.Blocked, is ManualSyncResult.RequiresConfirmation -> compatibility = result
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KubusMark()
                        Text(stringResource(R.string.nav_me), style = MaterialTheme.typography.headlineMedium)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().consumeWindowInsets(padding).padding(horizontal = 16.dp),
            contentPadding = edgeToEdgeContentPadding(padding, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "profile") {
                Column(
                    Modifier.fillParentMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ProfilePanel {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ProfileIdentity(account, user, openAccount)
                        }
                    }
                    if (remote != null) ProfilePanel {
                        Row(
                            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.kubus_memos_backend).uppercase(Locale.ROOT),
                                Modifier.weight(1f),
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Surface(
                                color = if (connected) scheme.tertiary else scheme.surfaceContainerLow,
                                contentColor = if (connected) scheme.onTertiary else scheme.onSurfaceVariant,
                            ) {
                                Text(
                                    stringResource(if (connected) R.string.kubus_connected else R.string.kubus_not_connected).uppercase(Locale.ROOT),
                                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                        Column(Modifier.fillMaxWidth().background(scheme.surfaceContainerLow).padding(12.dp)) {
                            Text(
                                remote.host, style = MaterialTheme.typography.titleMedium.copy(fontFamily = KubusMono),
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            if (lastMemoSync != null) Text(
                                stringResource(
                                    R.string.kubus_last_memo_sync,
                                    DateUtils.getRelativeTimeSpanString(lastMemoSync.toEpochMilli()),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                            if (status.unsyncedCount > 0) Text(
                                "${stringResource(R.string.sync_status_unsynced)}: ${status.unsyncedCount}",
                                style = MaterialTheme.typography.labelSmall,
                            )
                            status.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { sync() },
                                enabled = !syncing && !status.syncing,
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(containerColor = KubusCobalt, contentColor = Color.White),
                            ) {
                                Icon(ImageVector.vectorResource(R.drawable.symbol_sync), null, Modifier.size(16.dp))
                                Text(stringResource(if (syncing || status.syncing) R.string.loading else R.string.sync_status_sync_now), Modifier.padding(start = 4.dp))
                            }
                            FilledTonalButton(
                                onClick = { action = ProfileDialog.Switch },
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = scheme.surfaceContainerLow, contentColor = scheme.onSurface),
                            ) {
                                Icon(ImageVector.vectorResource(R.drawable.symbol_swap_horiz), null, Modifier.size(16.dp))
                                Text(stringResource(R.string.kubus_switch_server), Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                    Surface(
                        Modifier.fillMaxWidth(), shape = KubusCardShape,
                        color = scheme.surfaceContainerLowest,
                    ) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            ProfileAction(R.string.settings, R.drawable.symbol_settings, stringResource(R.string.kubus_settings_description)) {
                                nav.navigate(RouteName.SETTINGS)
                            }
                            ProfileAction(R.string.kubus_account_management, R.drawable.symbol_account_circle, stringResource(R.string.kubus_account_description), openAccount)
                            if (remote == null) {
                                ProfileAction(R.string.kubus_switch_server, R.drawable.symbol_swap_horiz) { action = ProfileDialog.Switch }
                            } else {
                                ProfileAction(
                                    R.string.kubus_family_members, R.drawable.symbol_group,
                                    family.take(3).joinToString(", ") { it.name }.ifBlank { stringResource(R.string.kubus_no_family_activity) },
                                ) { action = ProfileDialog.Family }
                            }
                        }
                    }
                    if (remote != null) FilledTonalButton(
                        onClick = { action = ProfileDialog.SignOut },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = KubusPillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = scheme.surfaceContainerLowest, contentColor = scheme.onSurface),
                    ) {
                        Icon(ImageVector.vectorResource(R.drawable.symbol_logout), null, Modifier.size(18.dp))
                        Text(stringResource(R.string.sign_out), Modifier.padding(start = 8.dp))
                    }
                }
            }
            item(key = "archive") {
                ProfilePanel(Modifier.padding(top = 16.dp)) {
                    ProfileAction(R.string.archived, R.drawable.symbol_inventory_2) { nav.navigate(RouteName.ARCHIVED) }
                }
            }
            item(key = "stats") { ProfilePanel { Stats() } }
            item(key = "activity") { ProfilePanel { ProfileHeatmap() } }
        }
    }

    when (action) {
        ProfileDialog.Switch -> AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(stringResource(R.string.kubus_switch_server)) },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    accounts.forEach { target ->
                        if (target.accountKey() != accountKey) {
                            TextButton(onClick = {
                                action = null
                                scope.launch {
                                    if (userState.switchAccount(target.accountKey()) !is ApiResponse.Success) {
                                        snackbar.showSnackbar(switchFailed)
                                    }
                                }
                            }) {
                                Text(target.getAccountInfo()?.displayTitle() ?: stringResource(R.string.local_account))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { action = null; nav.navigate(RouteName.ADD_ACCOUNT) }) {
                    Text(stringResource(R.string.add_account))
                }
            },
            dismissButton = { TextButton(onClick = { action = null }) { Text(stringResource(R.string.cancel)) } },
        )
        ProfileDialog.SignOut -> if (accountKey != null) {
            AlertDialog(
                onDismissRequest = { action = null },
                title = { Text(stringResource(R.string.sign_out)) },
                confirmButton = {
                    TextButton(onClick = {
                        action = null
                        scope.launch {
                            userState.logout(accountKey)
                            if (userState.currentAccount.first() == null) {
                                nav.navigate(RouteName.ADD_ACCOUNT) {
                                    popUpTo(nav.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }) { Text(stringResource(R.string.sign_out)) }
                },
                dismissButton = { TextButton(onClick = { action = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }
        ProfileDialog.Family -> AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(stringResource(R.string.kubus_family_members)) },
            text = {
                Column(
                    Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.kubus_family_members_scope))
                    if (family.isEmpty()) Text(stringResource(R.string.kubus_no_family_activity))
                    family.forEach { person -> Text(person.name, style = MaterialTheme.typography.titleSmall) }
                }
            },
            confirmButton = { TextButton(onClick = { action = null }) { Text(stringResource(R.string.close)) } },
        )
        null -> Unit
    }
    val alert = compatibility
    if (alert is ManualSyncResult.Blocked || alert is ManualSyncResult.RequiresConfirmation) {
        val confirmation = alert as? ManualSyncResult.RequiresConfirmation
        AlertDialog(
            onDismissRequest = { compatibility = null },
            title = { Text(stringResource(R.string.unsupported_memos_version_title)) },
            text = { Text(confirmation?.message ?: (alert as ManualSyncResult.Blocked).message) },
            confirmButton = {
                TextButton(onClick = {
                    compatibility = null
                    if (confirmation != null) sync(confirmation.version)
                }) { Text(stringResource(if (confirmation == null) R.string.close else R.string.still_sync)) }
            },
            dismissButton = {
                if (confirmation != null) {
                    TextButton(onClick = { compatibility = null }) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
}

private enum class ProfileDialog { Switch, SignOut, Family }

@OptIn(ExperimentalCoilApi::class)
@Composable
private fun androidx.compose.foundation.layout.RowScope.ProfileIdentity(account: Account?, user: User?, onEdit: () -> Unit) {
    val remote = account?.getAccountInfo()
    val title = when {
        account is Account.Local -> stringResource(R.string.local_account)
        user?.name?.isNotBlank() == true -> user.name
        remote != null -> remote.displayTitle()
        else -> stringResource(R.string.app_name)
    }
    val remoteAvatar = user?.avatarUrl?.takeIf { it.isNotBlank() } ?: remote?.avatarUrl
    val avatar = remember(remote?.host, remoteAvatar) {
        remoteAvatar?.takeIf { it.isNotBlank() }?.let {
            it.toHttpUrlOrNull() ?: remote?.host?.toHttpUrlOrNull()?.resolve(it)
        }
    }
    Surface(
        Modifier.size(64.dp),
        color = KubusCobalt,
        contentColor = Color.White,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val initials = remember(title) { title.split(' ').asSequence().filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.uppercase() }
            Text(initials, style = MaterialTheme.typography.headlineMedium)
            if (avatar == null) Box(Modifier.align(Alignment.BottomEnd).size(14.dp).background(MaterialTheme.colorScheme.tertiary))
            if (avatar != null) {
                val context = LocalContext.current
                val userState = LocalUserState.current
                val loader = remember(context, userState) {
                    ImageLoader.Builder(context).components {
                        add(OkHttpNetworkFetcherFactory(callFactory = { userState.okHttpClient }))
                    }.build()
                }
                AsyncImage(
                    model = avatar.toString(), imageLoader = loader, contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        val handle = remote?.remoteIdentifier?.takeIf { it.startsWith("users/") }
            ?.substringAfter("users/")?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
        if (handle != null) Text("@$handle", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    FilledTonalButton(
        onClick = onEdit, shape = KubusPillShape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) { Text(stringResource(R.string.edit), style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun ProfilePanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = KubusCardShape,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

@Composable
private fun ProfileAction(label: Int, @DrawableRes icon: Int, supporting: String? = null, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        ListItem(
            leadingContent = {
                Box(
                    Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceContainerLow, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ImageVector.vectorResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
                }
            },
            supportingContent = supporting?.let { { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
            trailingContent = { Icon(ImageVector.vectorResource(R.drawable.symbol_keyboard_arrow_right), contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        ) { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun ProfileHeatmap() {
    val firstDay = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val colors = KubusTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.activity), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.heatmap_less), style = MaterialTheme.typography.labelSmall)
            listOf(colors.heatmapEmpty, colors.heatmapLevel1, colors.heatmapLevel2, colors.heatmapLevel3, colors.heatmapLevel4)
                .forEach { Box(Modifier.size(10.dp).background(it)) }
            Text(stringResource(R.string.heatmap_more), style = MaterialTheme.typography.labelSmall)
        }
    }
    Row(Modifier.fillMaxWidth().height(112.dp)) {
        Column(Modifier.fillMaxHeight().padding(end = 8.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf(0L, 3L, 6L).forEach { offset ->
                Text(
                    firstDay.plus(offset).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Heatmap()
    }
}
