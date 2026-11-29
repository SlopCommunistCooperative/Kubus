package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.ui.component.ExploreMemoCard
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusEmptyState
import io.github.slopcommunistcooperative.meowmos.ui.util.edgeToEdgeContentPadding
import io.github.slopcommunistcooperative.meowmos.viewmodel.ExploreViewModel

@Composable
fun ExploreList(
    viewModel: ExploreViewModel = hiltViewModel(),
    contentPadding: PaddingValues,
) {
    ExploreListContent(viewModel.exploreMemos.collectAsLazyPagingItems(), contentPadding)
}

@Composable
internal fun ExploreListContent(memos: LazyPagingItems<Memo>, contentPadding: PaddingValues) {
    LazyColumn(
        modifier = Modifier.consumeWindowInsets(contentPadding).imePadding(),
        contentPadding = edgeToEdgeContentPadding(contentPadding),
    ) {
        if (memos.loadState.refresh is LoadState.Loading || memos.loadState.refresh is LoadState.Error) {
            item(key = "refresh") {
                PagingStatus(memos.loadState.refresh, memos::retry)
            }
        } else if (memos.itemCount == 0) {
            item(key = "empty") {
                KubusEmptyState(
                    icon = ImageVector.vectorResource(R.drawable.symbol_explore),
                    title = stringResource(R.string.no_memos),
                )
            }
        }
        items(
            count = memos.itemCount,
            key = memos.itemKey { "memo:${it.remoteId}" },
            contentType = { "memo" },
        ) { index ->
            memos[index]?.let { ExploreMemoCard(it) }
        }
        item(key = "append") {
            PagingStatus(memos.loadState.append, memos::retry)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PagingStatus(loadState: LoadState, onRetry: () -> Unit) {
    if (loadState is LoadState.NotLoading) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (loadState) {
            is LoadState.Loading -> {
                LoadingIndicator()
                Text(stringResource(R.string.loading))
            }
            is LoadState.Error -> {
                Text(stringResource(R.string.failed_to_load_memos))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            is LoadState.NotLoading -> Unit
        }
    }
}
