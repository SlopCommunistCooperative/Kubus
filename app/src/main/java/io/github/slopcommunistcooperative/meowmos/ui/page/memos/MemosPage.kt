package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape

internal enum class KubusDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val selectedIcon: Int,
    @param:DrawableRes val unselectedIcon: Int,
) {
    MEMOS(
        route = RouteName.MEMOS,
        labelRes = R.string.memos,
        selectedIcon = R.drawable.symbol_view_agenda,
        unselectedIcon = R.drawable.symbol_view_agenda,
    ),
    RESOURCES(
        route = RouteName.RESOURCE,
        labelRes = R.string.kubus_gallery,
        selectedIcon = R.drawable.symbol_photo_library_fill1,
        unselectedIcon = R.drawable.symbol_photo_library,
    ),
    ME(
        route = RouteName.ME,
        labelRes = R.string.nav_me,
        selectedIcon = R.drawable.symbol_person_fill1,
        unselectedIcon = R.drawable.symbol_person,
    ),
}

@Composable
fun MemosPage() {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val useRail = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    // Don't restore a tab back stack saved with the removed Explore destination.
    val memosNavController = key("memos-tabs-v2") { rememberNavController() }
    val rootNavController = LocalRootNavController.current
    val navBackStackEntry by memosNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val selectedRoute = KubusDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.route == destination.route } == true
    }?.route ?: RouteName.MEMOS

    MemosNavigationScaffold(
        useRail = useRail,
        destinations = KubusDestination.entries,
        selectedRoute = selectedRoute,
        onSelectDestination = { memosNavController.navigateToMemoTab(it.route) },
        onCompose = {
            rootNavController.navigate(RouteName.INPUT)
        },
    ) { inRailLayout ->
        MemosNavigation(
            navController = memosNavController,
            selectedRoute = selectedRoute,
            showHomeComposeFab = !inRailLayout,
        )
    }
}

internal fun NavHostController.navigateToMemoTab(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Adaptive Material 3 navigation shell:
 * - Compact width: Material 3 [ShortNavigationBar] at bottom.
 * - Medium / expanded width: persistent [NavigationRail] on the start edge with compose FAB.
 * Uses [movableContentOf] so list/detail selection and scroll state survive crossing the breakpoint.
 */
@Composable
internal fun MemosNavigationScaffold(
    useRail: Boolean,
    destinations: List<KubusDestination>,
    selectedRoute: String,
    onSelectDestination: (KubusDestination) -> Unit,
    onCompose: () -> Unit,
    content: @Composable (useRail: Boolean) -> Unit,
) {
    val currentContent = rememberUpdatedState(content)
    val movableBody = remember {
        movableContentOf<Boolean> { rail -> currentContent.value(rail) }
    }
    val scheme = MaterialTheme.colorScheme

    if (useRail) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(
                containerColor = KubusTheme.colors.cardSurface,
                contentColor = scheme.onSurface,
                header = if (selectedRoute != RouteName.MEMOS) null else ({
                    Spacer(Modifier.height(8.dp))
                    val interactionSource = remember { MutableInteractionSource() }
                    FloatingActionButton(
                        onClick = onCompose,
                        shape = rememberPressedShape(interactionSource, KubusPillShape),
                        interactionSource = interactionSource,
                        containerColor = scheme.tertiaryContainer,
                        contentColor = scheme.onTertiaryContainer,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp,
                            focusedElevation = 0.dp,
                            hoveredElevation = 0.dp,
                        ),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.symbol_edit),
                            contentDescription = stringResource(R.string.new_memo),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }),
            ) {
                destinations.forEach { destination ->
                    val selected = destination.route == selectedRoute
                    val label = stringResource(destination.labelRes)
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onSelectDestination(destination) },
                        icon = {
                            Icon(
                                imageVector = ImageVector.vectorResource(if (selected) destination.selectedIcon else destination.unselectedIcon),
                                contentDescription = label,
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = scheme.primary,
                            indicatorColor = KubusCobalt,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                movableBody(true)
            }
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.surface,
            bottomBar = {
                ShortNavigationBar(
                    containerColor = KubusTheme.colors.cardSurface,
                    contentColor = scheme.onSurface,
                ) {
                    destinations.forEach { destination ->
                        val selected = destination.route == selectedRoute
                        val label = stringResource(destination.labelRes)
                        ShortNavigationBarItem(
                            selected = selected,
                            onClick = { onSelectDestination(destination) },
                            icon = {
                                Icon(
                                    imageVector = ImageVector.vectorResource(if (selected) destination.selectedIcon else destination.unselectedIcon),
                                    contentDescription = null,
                                )
                            },
                            label = {
                                Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            colors = ShortNavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColorTopIconPosition = scheme.primary,
                                selectedIndicatorColor = KubusCobalt,
                                unselectedIconColor = scheme.onSurfaceVariant,
                                unselectedTextColor = scheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .consumeWindowInsets(innerPadding),
            ) {
                movableBody(false)
            }
        }
    }
}
