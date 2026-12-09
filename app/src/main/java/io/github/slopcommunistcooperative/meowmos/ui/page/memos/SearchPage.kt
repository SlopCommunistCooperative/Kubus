package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.ext.popBackStackIfLifecycleIsResumed
import io.github.slopcommunistcooperative.meowmos.ext.settingsDataStore
import io.github.slopcommunistcooperative.meowmos.ui.component.ActionIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.WayfindingBadge
import io.github.slopcommunistcooperative.meowmos.ui.component.WayfindingTone
import io.github.slopcommunistcooperative.meowmos.ui.component.kubusCardColors
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.ui.util.AutoFocusAndShowKeyboard
import io.github.slopcommunistcooperative.meowmos.util.archivedSearchResults
import io.github.slopcommunistcooperative.meowmos.viewmodel.ArchivedMemoListViewModel
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalArchivedMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import androidx.navigation.NavHostController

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
            Scaffold(
                containerColor = MaterialTheme.colorScheme.surface,
                topBar = {
                    MemoSearchBar(searchText) {
                        navController.popBackStackIfLifecycleIsResumed(lifecycleOwner)
                    }
                },
            ) { innerPadding ->
                MemosList(
                    contentPadding = innerPadding,
                    searchString = query,
                    onMemoClick = onMemoClick,
                    onTagClick = openTag,
                    archivedResults = archivedResults,
                    headerContent = {
                        if (matchingTags.isNotEmpty() || normalizedQuery.isEmpty()) {
                            item(key = "search-tags-panel") {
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
                            shape = rememberPressedShape(interactionSource, MaterialTheme.shapes.small,
                                MaterialTheme.shapes.extraSmall.topStart),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MemoSearchBar(searchText: TextFieldState, onBack: () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scheme = MaterialTheme.colorScheme
    val leadingInteractionSource = remember { MutableInteractionSource() }
    val trailingInteractionSource = remember { MutableInteractionSource() }
    val leadingPressed by leadingInteractionSource.collectIsPressedAsState()
    val trailingPressed by trailingInteractionSource.collectIsPressedAsState()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Dp>()
    val startCornerRadius by animateDpAsState(
        targetValue = if (leadingPressed) 20.dp else 28.dp,
        animationSpec = effectsSpec,
        label = "SearchBarStartCorner",
    )
    val endCornerRadius by animateDpAsState(
        targetValue = if (trailingPressed) 20.dp else 28.dp,
        animationSpec = effectsSpec,
        label = "SearchBarEndCorner",
    )
    val searchBarShape = remember(startCornerRadius, endCornerRadius) {
        RoundedCornerShape(
            topStart = startCornerRadius,
            bottomStart = startCornerRadius,
            topEnd = endCornerRadius,
            bottomEnd = endCornerRadius,
        )
    }
    Surface(
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(56.dp),
        shape = searchBarShape,
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionIconButton(
                label = stringResource(R.string.back),
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onBack()
                },
                interactionSource = leadingInteractionSource,
            ) {
                Icon(ImageVector.vectorResource(R.drawable.symbol_arrow_back), contentDescription = null)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchText.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    state = searchText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { focusManager.clearFocus() },
                )
            }
            if (searchText.text.isNotEmpty()) {
                ActionIconButton(
                    label = stringResource(R.string.clear_search),
                    onClick = {
                        searchText.edit { replace(0, length, "") }
                        focusRequester.requestFocus()
                    },
                    interactionSource = trailingInteractionSource,
                ) {
                    Icon(ImageVector.vectorResource(R.drawable.symbol_close), contentDescription = null)
                }
            }
        }
    }
    AutoFocusAndShowKeyboard(focusRequester)
}
