package io.github.slopcommunistcooperative.meowmos.ui.util

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalFloatingNavBarClearance = compositionLocalOf { 0.dp }

@Composable
fun edgeToEdgeContentPadding(
    contentPadding: PaddingValues,
    additionalBottomPadding: Dp = 0.dp,
): PaddingValues {
    val totalBottom = additionalBottomPadding + LocalFloatingNavBarClearance.current
    if (totalBottom == 0.dp) return contentPadding
    // Scaffold updates its values during measure. Forward them instead of copying them during composition.
    return remember(contentPadding, totalBottom) {
        object : PaddingValues by contentPadding {
            override fun calculateBottomPadding(): Dp =
                contentPadding.calculateBottomPadding() + totalBottom
        }
    }
}
