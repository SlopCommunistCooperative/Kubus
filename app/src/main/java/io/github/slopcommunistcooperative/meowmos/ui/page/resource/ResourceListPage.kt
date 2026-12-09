package io.github.slopcommunistcooperative.meowmos.ui.page.resource

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.entity.ResourceEntity
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.ext.popBackStackIfLifecycleIsResumed
import io.github.slopcommunistcooperative.meowmos.ui.component.ActionIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.Attachment
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusEmptyState
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusFilterChip
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusPageFilterRail
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusPageTopBar
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSearchButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSearchScaffold
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegments
import io.github.slopcommunistcooperative.meowmos.ui.component.MemoImage
import io.github.slopcommunistcooperative.meowmos.ui.component.isFamilyMemo
import io.github.slopcommunistcooperative.meowmos.ui.page.common.GallerySearchBarBackgroundKey
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.util.LocalFloatingNavBarClearance
import io.github.slopcommunistcooperative.meowmos.util.extractCustomTags
import io.github.slopcommunistcooperative.meowmos.viewmodel.ResourceListViewModel
import java.util.Locale

private enum class GalleryFilter(val label: Int) {
    ALL(R.string.kubus_all_media),
    IMAGES(R.string.kubus_images),
    FILES(R.string.kubus_files),
}

private val ResourceEntity.isImage get() = mimeType?.startsWith("image/") == true

private data class GalleryState(
    val remote: Boolean,
    val owner: String?,
    val tags: List<String>,
    val activeTag: String?,
    val images: List<Pair<ResourceEntity, Set<String>>>,
    val files: List<Pair<ResourceEntity, Set<String>>>,
)

@Composable
private fun rememberGalleryState(
    viewModel: ResourceListViewModel,
    family: Boolean?,
    selectedMedia: GalleryFilter,
    selectedTag: String?,
    query: String,
): GalleryState {
    val userState = LocalUserState.current
    val account by userState.currentAccount.collectAsStateWithLifecycle()
    val currentUser by userState.currentUser.collectAsStateWithLifecycle()
    val accountKey = account?.accountKey()
    val remote = account != null && account !is Account.Local
    val owner = currentUser?.name?.takeIf { remote && it.isNotBlank() }
    val resources by viewModel.resources.collectAsStateWithLifecycle()
    val snapshot by LocalMemos.current.memos.collectAsStateWithLifecycle()
    val scoped = remember(resources, snapshot, accountKey, remote, family) {
        val memos = snapshot.asSequence().filter { it.accountKey == accountKey }.associateBy { it.identifier }
        val tagsByMemo = mutableMapOf<String, Set<String>>()
        resources.asSequence().filter { it.accountKey == accountKey }.mapNotNull { resource ->
            val memo = resource.memoId?.let(memos::get)
            if (remote && family != null && (memo?.isFamilyMemo() == true) != family) return@mapNotNull null
            val tags = memo?.let { tagsByMemo.getOrPut(it.identifier) { extractCustomTags(it.content) } }.orEmpty()
            resource to tags
        }.toList()
    }
    val tags = remember(scoped) { scoped.flatMapTo(sortedSetOf()) { it.second }.toList() }
    val activeTag = selectedTag?.takeIf { it in tags }
    val (images, files) = remember(scoped, selectedMedia, activeTag, query) {
        val search = query.trim()
        scoped.asSequence().filter { (resource, memoTags) ->
            (activeTag == null || memoTags.any { it == activeTag || it.startsWith("$activeTag/") }) &&
                (search.isEmpty() ||
                    resource.filename.contains(search, ignoreCase = true) ||
                    memoTags.any { it.contains(search.removePrefix("#"), ignoreCase = true) }) &&
                when (selectedMedia) {
                    GalleryFilter.ALL -> true
                    GalleryFilter.IMAGES -> resource.isImage
                    GalleryFilter.FILES -> !resource.isImage
                }
        }.partition { it.first.isImage }
    }
    return GalleryState(
        remote = remote,
        owner = owner,
        tags = tags,
        activeTag = activeTag,
        images = images,
        files = files,
    )
}

@Composable
fun ResourceListPage(
    navController: NavHostController,
    showBackButton: Boolean = true,
    viewModel: ResourceListViewModel = hiltViewModel(),
) {
    val lifecycle = LocalLifecycleOwner.current
    val account by LocalUserState.current.currentAccount.collectAsStateWithLifecycle()
    val accountKey = account?.accountKey()
    var family by rememberSaveable(accountKey) { mutableStateOf(true) }
    var selectedMedia by rememberSaveable(accountKey) { mutableStateOf(GalleryFilter.ALL) }
    var selectedTag by rememberSaveable(accountKey) { mutableStateOf<String?>(null) }
    val state = rememberGalleryState(
        viewModel = viewModel,
        family = family,
        selectedMedia = selectedMedia,
        selectedTag = selectedTag,
        query = "",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            KubusPageTopBar(
                title = R.string.kubus_gallery,
                navigationIcon = {
                    if (showBackButton) {
                        ActionIconButton(
                            label = stringResource(R.string.back),
                            onClick = { navController.popBackStackIfLifecycleIsResumed(lifecycle) },
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_arrow_back), contentDescription = null)
                        }
                    }
                },
                actions = {
                    KubusSearchButton(
                        backgroundKey = GallerySearchBarBackgroundKey,
                        onClick = { navController.navigate(RouteName.RESOURCE_SEARCH) },
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
            if (state.remote) {
                KubusSegments(
                    labels = listOf(stringResource(R.string.kubus_family_space), stringResource(R.string.kubus_personal)),
                    selectedIndex = if (family) 0 else 1,
                    onSelect = {
                        family = it == 0
                        selectedTag = null
                    },
                    modifier = Modifier.padding(horizontal = KubusSpacing.PageInset).padding(top = KubusSpacing.Sm),
                )
            }
            GalleryFilterRail(
                selectedMedia = selectedMedia,
                tags = state.tags,
                activeTag = state.activeTag,
                onSelectMedia = { filter ->
                    selectedMedia = filter
                    if (filter == GalleryFilter.ALL) selectedTag = null
                },
                onSelectTag = { name -> selectedTag = name.takeUnless { it == state.activeTag } },
            )
            GalleryResourceGrid(
                images = state.images,
                files = state.files,
                owner = state.owner,
                bottomClearance = LocalFloatingNavBarClearance.current,
            )
        }
    }
}

@Composable
fun ResourceSearchPage(
    navController: NavHostController,
    viewModel: ResourceListViewModel = hiltViewModel(),
) {
    val searchText = rememberTextFieldState()
    val lifecycle = LocalLifecycleOwner.current
    val account by LocalUserState.current.currentAccount.collectAsStateWithLifecycle()
    val accountKey = account?.accountKey()
    var selectedMedia by rememberSaveable(accountKey) { mutableStateOf(GalleryFilter.ALL) }
    var selectedTag by rememberSaveable(accountKey) { mutableStateOf<String?>(null) }
    val state = rememberGalleryState(
        viewModel = viewModel,
        family = null,
        selectedMedia = selectedMedia,
        selectedTag = selectedTag,
        query = searchText.text.toString(),
    )

    KubusSearchScaffold(
        searchText = searchText,
        onBack = { navController.popBackStackIfLifecycleIsResumed(lifecycle) },
        backgroundKey = GallerySearchBarBackgroundKey,
        placeholder = stringResource(R.string.kubus_search_media),
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
            GalleryFilterRail(
                selectedMedia = selectedMedia,
                tags = state.tags,
                activeTag = state.activeTag,
                onSelectMedia = { filter ->
                    selectedMedia = filter
                    if (filter == GalleryFilter.ALL) selectedTag = null
                },
                onSelectTag = { name -> selectedTag = name.takeUnless { it == state.activeTag } },
            )
            GalleryResourceGrid(
                images = state.images,
                files = state.files,
                owner = state.owner,
                bottomClearance = 0.dp,
            )
        }
    }
}

@Composable
private fun GalleryFilterRail(
    selectedMedia: GalleryFilter,
    tags: List<String>,
    activeTag: String?,
    onSelectMedia: (GalleryFilter) -> Unit,
    onSelectTag: (String) -> Unit,
) {
    KubusPageFilterRail {
        items(GalleryFilter.entries, key = { it.name }) { filter ->
            KubusFilterChip(
                label = stringResource(filter.label),
                selected = selectedMedia == filter,
                onClick = { onSelectMedia(filter) },
            )
        }
        items(tags, key = { "#$it" }) { name ->
            KubusFilterChip(
                label = "#$name",
                selected = activeTag == name,
                onClick = { onSelectTag(name) },
            )
        }
    }
}

@Composable
private fun GalleryResourceGrid(
    images: List<Pair<ResourceEntity, Set<String>>>,
    files: List<Pair<ResourceEntity, Set<String>>>,
    owner: String?,
    bottomClearance: Dp,
) {
    val scheme = MaterialTheme.colorScheme
    if (images.isEmpty() && files.isEmpty()) {
        KubusEmptyState(
            icon = ImageVector.vectorResource(R.drawable.symbol_photo_library),
            title = stringResource(R.string.no_resources),
            modifier = Modifier.padding(top = KubusSpacing.Sm),
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                start = KubusSpacing.PageInset,
                end = KubusSpacing.PageInset,
                top = KubusSpacing.Sm,
                bottom = KubusSpacing.Lg + bottomClearance,
            ),
            horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Md),
            verticalArrangement = Arrangement.spacedBy(KubusSpacing.Lg),
        ) {
            item(key = "gallery-summary", span = { GridItemSpan(maxLineSpan) }) {
                val count = images.size + files.size
                Text(
                    pluralStringResource(R.plurals.kubus_attachment_count, count, count).uppercase(Locale.ROOT),
                    Modifier.fillMaxWidth().background(scheme.surfaceContainerLow)
                        .padding(horizontal = KubusSpacing.Md, vertical = KubusSpacing.Sm),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            items(images, key = { it.first.identifier }) { (resource, memoTags) ->
                Surface(
                    color = KubusTheme.colors.cardSurface,
                    shape = KubusCardShape,
                ) {
                    Column(Modifier.padding(KubusSpacing.Sm), verticalArrangement = Arrangement.spacedBy(KubusSpacing.Xs)) {
                        MemoImage(
                            url = resource.localUri ?: resource.uri,
                            resourceIdentifier = resource.identifier,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium)
                                .background(scheme.surfaceContainer),
                        )
                        Text(
                            resource.filename,
                            Modifier.padding(horizontal = KubusSpacing.Xs),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val metadata = galleryMetadata(resource, owner, memoTags)
                        if (metadata.isNotEmpty()) Text(
                            metadata,
                            Modifier.padding(horizontal = KubusSpacing.Xs),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            items(files, key = { it.first.identifier }, span = { GridItemSpan(maxLineSpan) }) { (resource, memoTags) ->
                Attachment(resource, gallery = true, supportingText = galleryMetadata(resource, owner, memoTags))
            }
        }
    }
}

private fun galleryMetadata(resource: ResourceEntity, owner: String?, tags: Set<String>): String =
    (listOfNotNull(owner?.takeIf { resource.memoId != null }) + tags.sorted().take(2).map { "#$it" }).joinToString(" · ")
