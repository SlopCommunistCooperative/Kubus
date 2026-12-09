package io.github.slopcommunistcooperative.meowmos.ui.util

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay

@Composable
internal fun hasActivePhysicalKeyboard(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.keyboard != Configuration.KEYBOARD_NOKEYS &&
        configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
}

@Composable
internal fun AutoFocusAndShowKeyboard(
    focusRequester: FocusRequester,
    key: Any? = Unit,
    enabled: Boolean = true,
) {
    val windowInfo = LocalWindowInfo.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val physicalKeyboard = hasActivePhysicalKeyboard()

    LaunchedEffect(key, enabled, windowInfo.isWindowFocused) {
        if (!enabled || !windowInfo.isWindowFocused) return@LaunchedEffect
        delay(50)
        runCatching { focusRequester.requestFocus() }
        if (!physicalKeyboard) {
            keyboardController?.show()
        }
    }
}

@Composable
internal fun Modifier.autoFocusKeyboard(
    key: Any? = Unit,
    enabled: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
): Modifier {
    AutoFocusAndShowKeyboard(focusRequester = focusRequester, key = key, enabled = enabled)
    return this.focusRequester(focusRequester)
}
