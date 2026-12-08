package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.entity.SpaceMemoEntity
import io.github.slopcommunistcooperative.meowmos.data.repository.HunkChoice
import io.github.slopcommunistcooperative.meowmos.data.repository.MergeHunk
import io.github.slopcommunistcooperative.meowmos.data.repository.SpaceMemoConflictMerger
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegments
import io.github.slopcommunistcooperative.meowmos.ui.component.Markdown
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.kubusButtonShapes
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import io.github.slopcommunistcooperative.meowmos.viewmodel.PendingConflictDraft
import io.github.slopcommunistcooperative.meowmos.viewmodel.spaceMemoIdentifier
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SpaceConflictResolverSheet(
    entity: SpaceMemoEntity,
    onEditMerged: (String) -> Unit,
    onClose: () -> Unit,
) {
    val memosViewModel = LocalMemos.current
    val host by LocalUserState.current.host.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    val remoteContent = entity.conflictRemoteContent ?: entity.content
    val mergeResult = remember(entity.baseContent, entity.content, remoteContent) {
        SpaceMemoConflictMerger.merge(entity.baseContent, entity.content, remoteContent)
    }
    val choices = remember(entity.remoteId, entity.conflictRemoteUpdatedAt) {
        mutableStateMapOf<Int, HunkChoice>()
    }
    var defaultChoice by remember(entity.remoteId, entity.conflictRemoteUpdatedAt) {
        mutableStateOf(HunkChoice.BOTH_REMOTE_FIRST)
    }
    var previewResult by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var useRemotePinned by remember(entity.remoteId, entity.conflictRemotePinned) {
        mutableStateOf(entity.conflictRemotePinned ?: entity.pinned)
    }

    val resolvedContent = mergeResult.resolve(choices, defaultChoice)
    val resolvedVisibility = entity.parsedConflictVisibility ?: entity.visibility
    val serverTime = entity.conflictRemoteUpdatedAt?.let {
        DateUtils.getRelativeTimeSpanString(
            it.toEpochMilliseconds(), System.currentTimeMillis(), DateUtils.SECOND_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
    }
    val serverLabel = listOfNotNull(
        entity.creatorName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.kubus_conflict_server),
        serverTime,
    ).joinToString(" · ")

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = { !saving || it != SheetValue.Hidden },
    )
    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.82f

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onClose() },
        sheetState = sheetState,
        dragHandle = null,
        shape = RectangleShape,
        containerColor = Color.Transparent,
        contentColor = scheme.onSurface,
        scrimColor = scheme.scrim.copy(alpha = 0.5f),
        tonalElevation = 0.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = KubusSpacing.PageInset, end = KubusSpacing.PageInset, bottom = KubusSpacing.PageInset)
                .clip(KubusCardShape)
                .background(KubusTheme.colors.cardSurface)
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(KubusSpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(KubusSpacing.Md),
        ) {
            // Bauhaus geometric header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
            ) {
                Box(Modifier.size(12.dp).background(scheme.error))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.kubus_conflict_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(R.string.kubus_conflict_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                KubusIconButton(onClose, tonal = true, enabled = !saving) {
                    Icon(
                        ImageVector.vectorResource(R.drawable.symbol_close),
                        contentDescription = stringResource(R.string.close),
                    )
                }
            }

            // Whole-memo quick preset + Changes/Preview mode toggle
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KubusSegments(
                    labels = listOf(
                        stringResource(R.string.kubus_conflict_hunks_tab),
                        stringResource(R.string.kubus_conflict_preview_result),
                    ),
                    selectedIndex = if (previewResult) 1 else 0,
                    onSelect = { previewResult = it == 1 },
                    compact = true,
                )
            }

            if (!previewResult) {
                // Global shortcut presets
                val globalIndex = when {
                    choices.isNotEmpty() -> -1
                    defaultChoice == HunkChoice.BOTH_REMOTE_FIRST || defaultChoice == HunkChoice.BOTH_LOCAL_FIRST -> 0
                    defaultChoice == HunkChoice.REMOTE -> 1
                    defaultChoice == HunkChoice.LOCAL -> 2
                    else -> 0
                }
                KubusSegments(
                    labels = listOf(
                        stringResource(R.string.kubus_conflict_keep_both),
                        stringResource(R.string.kubus_conflict_keep_server),
                        stringResource(R.string.kubus_conflict_keep_mine),
                    ),
                    selectedIndex = globalIndex.coerceAtLeast(0),
                    onSelect = { idx ->
                        choices.clear()
                        defaultChoice = when (idx) {
                            1 -> HunkChoice.REMOTE
                            2 -> HunkChoice.LOCAL
                            else -> HunkChoice.BOTH_REMOTE_FIRST
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                var conflictIdx = 0
                val totalConflicts = mergeResult.conflictCount
                mergeResult.hunks.forEach { hunk ->
                    when (hunk) {
                        is MergeHunk.Clean -> {
                            val snippet = hunk.lines.joinToString("\n").trim()
                            if (snippet.isNotEmpty()) {
                                Surface(
                                    color = scheme.surfaceContainerLow,
                                    contentColor = scheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        snippet,
                                        modifier = Modifier.padding(KubusSpacing.Md),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        is MergeHunk.Conflict -> {
                            val index = conflictIdx++
                            val selected = choices[index] ?: defaultChoice
                            val selectedSeg = when (selected) {
                                HunkChoice.REMOTE -> 0
                                HunkChoice.LOCAL -> 1
                                HunkChoice.BOTH_REMOTE_FIRST, HunkChoice.BOTH_LOCAL_FIRST -> 2
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(scheme.surfaceContainer)
                                    .padding(KubusSpacing.Md),
                                verticalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                            ) {
                                Text(
                                    stringResource(R.string.kubus_conflict_section_count, index + 1, totalConflicts)
                                        .uppercase(Locale.ROOT),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.error,
                                )
                                // Server version block
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .background(scheme.primaryContainer)
                                        .padding(KubusSpacing.Sm),
                                    verticalArrangement = Arrangement.spacedBy(KubusSpacing.Xs),
                                ) {
                                    Text(
                                        serverLabel.uppercase(Locale.ROOT),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onPrimaryContainer,
                                    )
                                    Text(
                                        hunk.remoteLines.joinToString("\n").ifEmpty {
                                            stringResource(R.string.kubus_conflict_empty_lines)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onPrimaryContainer,
                                    )
                                }
                                // Local version block
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .background(scheme.secondaryContainer)
                                        .padding(KubusSpacing.Sm),
                                    verticalArrangement = Arrangement.spacedBy(KubusSpacing.Xs),
                                ) {
                                    Text(
                                        stringResource(R.string.kubus_conflict_mine).uppercase(Locale.ROOT),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSecondaryContainer,
                                    )
                                    Text(
                                        hunk.localLines.joinToString("\n").ifEmpty {
                                            stringResource(R.string.kubus_conflict_empty_lines)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSecondaryContainer,
                                    )
                                }
                                // Per-hunk resolution control
                                KubusSegments(
                                    labels = listOf(
                                        stringResource(R.string.kubus_conflict_server),
                                        stringResource(R.string.kubus_conflict_mine),
                                        stringResource(R.string.kubus_conflict_both),
                                    ),
                                    selectedIndex = selectedSeg,
                                    onSelect = { seg ->
                                        choices[index] = when (seg) {
                                            0 -> HunkChoice.REMOTE
                                            1 -> HunkChoice.LOCAL
                                            else -> HunkChoice.BOTH_REMOTE_FIRST
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                if (entity.conflictRemotePinned != null && entity.conflictRemotePinned != entity.pinned) {
                    val serverPinText = stringResource(if (entity.conflictRemotePinned) R.string.pinned else R.string.unpin)
                    val localPinText = stringResource(if (entity.pinned) R.string.pinned else R.string.unpin)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(scheme.surfaceContainerLow)
                            .padding(KubusSpacing.Md),
                        verticalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                    ) {
                        Text(
                            stringResource(R.string.kubus_conflict_metadata_pinned, serverPinText, localPinText),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                        KubusSegments(
                            labels = listOf(
                                "${stringResource(R.string.kubus_conflict_server)}: $serverPinText",
                                "${stringResource(R.string.kubus_conflict_mine)}: $localPinText",
                            ),
                            selectedIndex = if (useRemotePinned == entity.conflictRemotePinned) 0 else 1,
                            onSelect = { idx ->
                                useRemotePinned = if (idx == 0) entity.conflictRemotePinned else entity.pinned
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Surface(
                    color = scheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                ) {
                    Box(Modifier.padding(KubusSpacing.Md)) {
                        Markdown(resolvedContent, imageBaseUrl = host)
                    }
                }
            }

            // Primary / Secondary actions (>= 48dp touch targets)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = {
                        val id = spaceMemoIdentifier(entity.remoteId)
                        memosViewModel.setPendingConflictDraft(
                            PendingConflictDraft(
                                identifier = id,
                                content = resolvedContent,
                                visibility = resolvedVisibility,
                                pinned = useRemotePinned,
                            )
                        )
                        onClose()
                        onEditMerged(id)
                    },
                    enabled = !saving,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shapes = kubusButtonShapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = scheme.surfaceContainerLow,
                        contentColor = scheme.onSurface,
                    ),
                ) {
                    Icon(ImageVector.vectorResource(R.drawable.symbol_edit), null, Modifier.size(16.dp))
                    Text(
                        stringResource(R.string.kubus_conflict_edit_merged),
                        Modifier.padding(start = KubusSpacing.Xs),
                    )
                }
                Button(
                    onClick = {
                        if (saving) return@Button
                        saving = true
                        scope.launch {
                            val result = memosViewModel.resolveSpaceMemoConflict(
                                remoteId = entity.remoteId,
                                resolvedContent = resolvedContent,
                                visibility = resolvedVisibility,
                                pinned = useRemotePinned,
                            )
                            saving = false
                            if (result is ApiResult.Success) {
                                onClose()
                            }
                        }
                    },
                    enabled = !saving,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shapes = kubusButtonShapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.tertiary,
                        contentColor = scheme.onTertiary,
                    ),
                ) {
                    Icon(ImageVector.vectorResource(R.drawable.symbol_check), null, Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.kubus_conflict_save_sync),
                        Modifier.padding(start = KubusSpacing.Sm),
                    )
                }
            }
        }
    }
}
