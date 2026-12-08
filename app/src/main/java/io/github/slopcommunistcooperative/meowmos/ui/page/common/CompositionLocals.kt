package io.github.slopcommunistcooperative.meowmos.ui.page.common

import androidx.compose.runtime.compositionLocalOf
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.viewmodel.ArchivedMemoListViewModel
import io.github.slopcommunistcooperative.meowmos.viewmodel.MemosViewModel
import io.github.slopcommunistcooperative.meowmos.viewmodel.UserStateViewModel

val LocalMemos =
    compositionLocalOf<MemosViewModel> { error(R.string.memos_view_model_not_found.string) }

val LocalUserState =
    compositionLocalOf<UserStateViewModel> { error(R.string.user_state_not_found.string) }

val LocalArchivedMemos =
    compositionLocalOf<ArchivedMemoListViewModel> { error(R.string.archived_memo_list_view_model_not_found.string) }
