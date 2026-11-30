package io.github.slopcommunistcooperative.meowmos.ui.util

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun edgeToEdgeContentPadding(
    contentPadding: PaddingValues,
    additionalBottomPadding: Dp = 0.dp,
): PaddingValues {
    if (additionalBottomPadding == 0.dp) return contentPadding
    // Scaffold updates its values during measure. Forward them instead of copying them during composition.
    return remember(contentPadding, additionalBottomPadding) {
        object : PaddingValues by contentPadding {
            override fun calculateBottomPadding(): Dp =
                contentPadding.calculateBottomPadding() + additionalBottomPadding
        }
    }
}
