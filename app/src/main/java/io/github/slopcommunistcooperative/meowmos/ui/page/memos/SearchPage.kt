package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.net.Uri
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.ext.popBackStackIfLifecycleIsResumed
import io.github.slopcommunistcooperative.meowmos.ext.settingsDataStore
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSearchBar
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSearchScaffold
import io.github.slopcommunistcooperative.meowmos.ui.component.WayfindingBadge
import io.github.slopcommunistcooperative.meowmos.ui.component.WayfindingTone
import io.github.slopcommunistcooperative.meowmos.ui.component.kubusCardColors
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalArchivedMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.page.common.SearchBarBackgroundKey
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.util.archivedSearchResults
import io.github.slopcommunistcooperative.meowmos.viewmodel.ArchivedMemoListViewModel

@Composable
fun SearchPage(
    navController: NavHostController,
    archivedViewModel: ArchivedMemoListViewModel = hiltViewModel(),
) {
    val searchText = rememberTextFieldState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val memosViewModel = LocalMemos.current
    val settings by context.settingsDataStore.data.collectAsStateWithLifecycle(initialValue = Settings())
    val includeArchived = settings.usersList
        .firstOrNull { it.accountKey == settings.currentUser }
        ?.settings
        ?.searchIncludesArchived
        ?: false

    LaunchedEffect(includeArchived) {
        if (includeArchived) archivedViewModel.loadMemos()
    }

    val query = searchText.text.toString()
    val normalizedQuery = remember(query) { query.trim().removePrefix("#") }
    val allTags by memosViewModel.tags.collectAsStateWithLifecycle()
    val archivedMemos by archivedViewModel.memos.collectAsStateWithLifecycle()
    val matchingTags = remember(allTags, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            allTags
        } else {
            allTags.filter { it.contains(normalizedQuery, ignoreCase = true) }
        }
    }
    val archivedResults = remember(archivedMemos, query, includeArchived) {
        archivedSearchResults(archivedMemos, query, includeArchived)
    }

    val openTag: (String) -> Unit = { tag ->
        navController.navigate("${RouteName.TAG}/${Uri.encode(tag)}") {
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalArchivedMemos provides archivedViewModel) {
        MemoBrowser { onMemoClick ->
            KubusSearchScaffold(
                searchText = searchText,
                onBack = { navController.popBackStackIfLifecycleIsResumed(lifecycleOwner) },
                backgroundKey = SearchBarBackgroundKey,
            ) { innerPadding ->
                MemosList(
                    contentPadding = innerPadding,
                    searchString = query,
                    onMemoClick = onMemoClick,
                    onTagClick = openTag,
                    archivedResults = archivedResults,
                    headerContent = {
                        if (matchingTags.isNotEmpty() || normalizedQuery.isEmpty()) {
                            item(key = "search-tags-panel", span = StaggeredGridItemSpan.FullLine) {
                                SearchTagsPanel(
                                    tags = matchingTags,
                                    isFiltered = normalizedQuery.isNotEmpty(),
                                    onTagClick = openTag,
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchTagsPanel(
    tags: List<String>,
    isFiltered: Boolean,
    onTagClick: (String) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.medium,
        colors = kubusCardColors(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(if (isFiltered) R.string.tags else R.string.all_tags),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                WayfindingBadge(
                    text = tags.size.toString(),
                    tone = if (tags.isNotEmpty()) WayfindingTone.Signal else WayfindingTone.Muted,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (tags.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_tags),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tags.forEach { tag ->
                        val interactionSource = remember { MutableInteractionSource() }
                        AssistChip(
                            onClick = { onTagClick(tag) },
                            label = {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.symbol_tag),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            shape = rememberPressedShape(
                                interactionSource,
                                MaterialTheme.shapes.small,
                                MaterialTheme.shapes.extraSmall.topStart,
                            ),
                            interactionSource = interactionSource,
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                leadingIconContentColor = MaterialTheme.colorScheme.primary,
                            ),
                            border = AssistChipDefaults.assistChipBorder(
                                enabled = true,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MemoSearchBar(searchText: TextFieldState, onBack: () -> Unit) {
    KubusSearchBar(
        searchText = searchText,
        onBack = onBack,
        backgroundKey = SearchBarBackgroundKey,
    )
}
