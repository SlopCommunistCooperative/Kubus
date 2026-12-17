package io.github.slopcommunistcooperative.meowmos.ext

import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.NavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName

fun NavController.popBackStackIfLifecycleIsResumed(lifecycleOwner: LifecycleOwner? = null) {
    if (lifecycleOwner?.lifecycle?.currentState === Lifecycle.State.RESUMED) {
        popBackStack()
    }
}

/**
 * Opens the editor for [memoId] unless it is already the current screen. A second editor for the
 * same memo (a quick double tap with the single-tap gesture, or a widget tap while the editor is
 * open) keeps its own copy of the text: after Send you land on the first one, still showing the old
 * text, and leaving or editing it writes that old text back over what you just sent.
 */
fun NavController.navigateToMemoEditor(
    memoId: String,
    fromCard: Boolean = false,
    fromMosaic: Boolean = false,
) {
    val current = currentBackStackEntry
    if (current?.destination?.route?.startsWith(RouteName.EDIT) == true &&
        current.arguments?.getString("id") == memoId
    ) {
        return
    }
    val route = if (fromCard) {
        "${RouteName.EDIT}?memoId=${Uri.encode(memoId)}&fromCard=true&fromMosaic=$fromMosaic"
    } else {
        "${RouteName.EDIT}?memoId=${Uri.encode(memoId)}"
    }
    navigate(route)
}
