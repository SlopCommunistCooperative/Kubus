package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.vectorResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.ui.util.edgeToEdgeContentPadding
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusEmptyState
import io.github.slopcommunistcooperative.meowmos.ui.component.ArchivedMemoCard
import io.github.slopcommunistcooperative.meowmos.viewmodel.ArchivedMemoListViewModel
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalArchivedMemos

@Composable
fun ArchivedMemoList(
    viewModel: ArchivedMemoListViewModel = hiltViewModel(),
    contentPadding: PaddingValues
) {
    val listContentPadding = edgeToEdgeContentPadding(contentPadding)
    val memos by viewModel.memos.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalArchivedMemos provides viewModel) {
        LazyColumn(
            modifier = Modifier.consumeWindowInsets(contentPadding),
            contentPadding = listContentPadding
        ) {
            if (memos.isEmpty()) {
                item(key = "empty") {
                    KubusEmptyState(
                        icon = ImageVector.vectorResource(R.drawable.symbol_inventory_2),
                        title = stringResource(R.string.no_archived_memos),
                    )
                }
            }
            items(memos, key = { it.identifier }) { memo ->
                ArchivedMemoCard(memo)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadMemos()
    }
}