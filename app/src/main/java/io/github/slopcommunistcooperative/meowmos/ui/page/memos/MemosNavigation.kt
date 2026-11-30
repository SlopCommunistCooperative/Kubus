package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.page.resource.ResourceListPage

private val TabSpring = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 550f,
    visibilityThreshold = 0.01f,
)
private val TabFadeIn = fadeIn(TabSpring)
private val TabFadeOut = fadeOut(TabSpring)

@Composable
fun MemosNavigation(
    navController: NavHostController,
    selectedRoute: String,
    showHomeComposeFab: Boolean = true,
) {
    val rootNavController = LocalRootNavController.current

    MemoTabNavHost(navController, selectedRoute) { destination ->
        when (destination) {
            KubusDestination.MEMOS -> MemosHomePage(showComposeFab = showHomeComposeFab)
            KubusDestination.RESOURCES -> ResourceListPage(
                navController = rootNavController,
                showBackButton = false,
            )
            KubusDestination.ME -> MePage()
        }
    }
}

@Composable
internal fun MemoTabNavHost(
    navController: NavHostController,
    selectedRoute: String,
    content: @Composable (KubusDestination) -> Unit,
) {
    val target = KubusDestination.entries.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0).toFloat()
    // Keep one spring in tab coordinates so a new tap inherits position and velocity.
    val position = animateFloatAsState(
        targetValue = target,
        animationSpec = TabSpring,
        label = "Memo tab position",
    )
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val activeRoute = rememberUpdatedState(selectedRoute)
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    val activeContent = rememberUpdatedState(content)
    val surface = MaterialTheme.colorScheme.surface
    Box(Modifier.fillMaxSize().background(surface).clipToBounds()) {
        NavHost(
            navController = navController,
            startDestination = RouteName.MEMOS,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { if (motionScale?.scaleFactor == 0f) EnterTransition.None else TabFadeIn },
            exitTransition = { if (motionScale?.scaleFactor == 0f) ExitTransition.None else TabFadeOut },
        ) {
            KubusDestination.entries.forEach { destination ->
                composable(destination.route) {
                    val interaction = if (activeRoute.value == destination.route) Modifier else Modifier
                        .clearAndSetSemantics { }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.fastForEach { it.consume() }
                                }
                            }
                        }
                    Box(Modifier.fillMaxSize().background(surface)) {
                        Box(interaction.fillMaxSize().graphicsLayer {
                            translationX = if (motionScale?.scaleFactor == 0f) 0f
                            else (destination.ordinal - position.value) * 12.dp.toPx() * direction
                        }) {
                            activeContent.value(destination)
                        }
                    }
                }
            }
        }
    }
}
