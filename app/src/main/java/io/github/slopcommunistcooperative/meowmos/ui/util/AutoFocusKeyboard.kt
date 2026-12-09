package io.github.slopcommunistcooperative.meowmos.ui.util

import android.content.res.Configuration
import android.view.InputDevice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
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
    if (configuration.keyboard != Configuration.KEYBOARD_NOKEYS &&
        configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
    ) {
        return true
    }
    return InputDevice.getDeviceIds().any { id ->
        val device = InputDevice.getDevice(id) ?: return@any false
        !device.isVirtual &&
            (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
            device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
    }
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
    val transitionSettled = isContainerTransformSettled()

    LaunchedEffect(key, enabled, transitionSettled, windowInfo.isWindowFocused, physicalKeyboard) {
        if (!enabled || !transitionSettled || !windowInfo.isWindowFocused) return@LaunchedEffect
        delay(50)
        runCatching { focusRequester.requestFocus() }
        if (physicalKeyboard) {
            // Wait for Compose's TextInputServiceAndroid frame callback to flush startInput before hiding IME.
            withFrameNanos { }
            withFrameNanos { }
            keyboardController?.hide()
        } else {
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
