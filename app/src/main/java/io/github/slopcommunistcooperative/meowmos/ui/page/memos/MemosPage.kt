package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import io.github.slopcommunistcooperative.meowmos.KubusFeatureFlags
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.page.common.NewMemoBackgroundKey
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackground
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackgroundDefaults
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.ui.util.LocalFloatingNavBarClearance

internal enum class KubusDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val selectedIcon: Int,
    @param:DrawableRes val unselectedIcon: Int,
) {
    MEMOS(
        route = RouteName.MEMOS,
        labelRes = R.string.memos,
        selectedIcon = R.drawable.symbol_view_agenda_fill1,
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
    // The restored tab's back-stack entry arrives after the first frame of a return from Settings.
    var lastTab by rememberSaveable { mutableStateOf(RouteName.MEMOS) }
    val selectedRoute = KubusDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.route == destination.route } == true
    }?.route ?: lastTab
    SideEffect { lastTab = selectedRoute }

    MemosNavigationScaffold(
        useRail = useRail,
        destinations = KubusDestination.entries,
        selectedRoute = selectedRoute,
        onSelectDestination = { memosNavController.navigateToMemoTab(it.route) },
        onCompose = {
            rootNavController.navigate(RouteName.INPUT_FROM_FAB)
        },
        useExpressiveFlexibleNavBar = KubusFeatureFlags.EXPRESSIVE_FLEXIBLE_NAV_BAR,
    ) { inRailLayout ->
        MemosNavigation(
            navController = memosNavController,
            selectedRoute = selectedRoute,
            showHomeComposeFab = !inRailLayout && !KubusFeatureFlags.EXPRESSIVE_FLEXIBLE_NAV_BAR,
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
 * - Compact width: either Material 3 Expressive floating capsule nav bar with paired compose FAB
 *   ([useExpressiveFlexibleNavBar] = true) or docked baseline [ShortNavigationBar] at bottom.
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
    useExpressiveFlexibleNavBar: Boolean = KubusFeatureFlags.EXPRESSIVE_FLEXIBLE_NAV_BAR,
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
                    val fabShape = rememberPressedShape(interactionSource, KubusPillShape)
                    SharedBackground(NewMemoBackgroundKey, fabShape, scheme.tertiaryContainer, spec = SharedBackgroundDefaults.NewMemoSpec) {
                        FloatingActionButton(
                            onClick = onCompose,
                            shape = fabShape,
                            interactionSource = interactionSource,
                            containerColor = Color.Transparent,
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
    } else if (useExpressiveFlexibleNavBar) {
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalFloatingNavBarClearance provides 96.dp) {
                Box(Modifier.fillMaxSize()) {
                    movableBody(false)
                }
            }
            ExpressiveFloatingNavigationBar(
                destinations = destinations,
                selectedRoute = selectedRoute,
                onSelectDestination = onSelectDestination,
                onCompose = onCompose,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = KubusSpacing.PageInset, vertical = KubusSpacing.Md),
            )
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.surface,
            bottomBar = {
                BaselineBottomNavigationBar(
                    destinations = destinations,
                    selectedRoute = selectedRoute,
                    onSelectDestination = onSelectDestination,
                )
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

@Composable
private fun BaselineBottomNavigationBar(
    destinations: List<KubusDestination>,
    selectedRoute: String,
    onSelectDestination: (KubusDestination) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveFloatingNavigationBar(
    destinations: List<KubusDestination>,
    selectedRoute: String,
    onSelectDestination: (KubusDestination) -> Unit,
    onCompose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSources = remember(destinations.size) {
        List(destinations.size) { MutableInteractionSource() }
    }
    val startPressed = interactionSources.firstOrNull()?.collectIsPressedAsState()?.value ?: false
    val endPressed = interactionSources.lastOrNull()?.collectIsPressedAsState()?.value ?: false
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<androidx.compose.ui.unit.Dp>()
    val startCornerRadius by animateDpAsState(
        targetValue = if (startPressed) 18.dp else 32.dp,
        animationSpec = effectsSpec,
        label = "FloatingNavStartCorner",
    )
    val endCornerRadius by animateDpAsState(
        targetValue = if (endPressed) 18.dp else 32.dp,
        animationSpec = effectsSpec,
        label = "FloatingNavEndCorner",
    )
    val capsuleShape = remember(startCornerRadius, endCornerRadius) {
        RoundedCornerShape(
            topStart = startCornerRadius,
            bottomStart = startCornerRadius,
            topEnd = endCornerRadius,
            bottomEnd = endCornerRadius,
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.zIndex(1f),
            shape = capsuleShape,
            color = KubusTheme.colors.menuSurface,
            contentColor = scheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .height(64.dp)
                    .padding(4.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = destination.route == selectedRoute
                    val label = stringResource(destination.labelRes)
                    val interactionSource = interactionSources[index]
                    val itemShape = rememberPressedShape(
                        interactionSource = interactionSource,
                        shape = CircleShape,
                        pressedCorner = CornerSize(14.dp),
                    )
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) KubusCobalt else Color.Transparent,
                        label = "FloatingNavItemContainer",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) Color.White else scheme.onSurfaceVariant,
                        label = "FloatingNavItemContent",
                    )

                    Column(
                        modifier = Modifier
                            .height(56.dp)
                            .widthIn(min = 68.dp)
                            .clip(itemShape)
                            .background(containerColor)
                            .selectable(
                                selected = selected,
                                onClick = { onSelectDestination(destination) },
                                role = Role.Tab,
                                interactionSource = interactionSource,
                                indication = null,
                            )
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(if (selected) destination.selectedIcon else destination.unselectedIcon),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedRoute == RouteName.MEMOS,
            modifier = Modifier.zIndex(0f),
            enter = expandHorizontally(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                expandFrom = Alignment.Start,
                clip = false,
            ) + fadeIn(
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            ) + scaleIn(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                initialScale = 0.6f,
                transformOrigin = TransformOrigin(0.25f, 0.5f),
            ),
            exit = shrinkHorizontally(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                shrinkTowards = Alignment.Start,
                clip = false,
            ) + fadeOut(
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            ) + scaleOut(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                targetScale = 0.6f,
                transformOrigin = TransformOrigin(0.25f, 0.5f),
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(12.dp))
                val fabInteractionSource = remember { MutableInteractionSource() }
                val fabShape = rememberPressedShape(
                    interactionSource = fabInteractionSource,
                    shape = CircleShape,
                    pressedCorner = CornerSize(18.dp),
                )
                SharedBackground(NewMemoBackgroundKey, fabShape, KubusTheme.colors.wayfindingContainer, spec = SharedBackgroundDefaults.NewMemoSpec) {
                    FloatingActionButton(
                        onClick = onCompose,
                        modifier = Modifier.size(64.dp),
                        shape = fabShape,
                        interactionSource = fabInteractionSource,
                        containerColor = Color.Transparent,
                        contentColor = KubusTheme.colors.onWayfindingContainer,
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
                }
            }
        }
    }
}
