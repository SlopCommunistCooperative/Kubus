package io.github.slopcommunistcooperative.meowmos.ui

import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.text.TextRunShaper
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import java.util.Locale
import androidx.compose.animation.EnterTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.material3.Card
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusAlertDialog
import io.github.slopcommunistcooperative.meowmos.ui.component.kubusCardColors
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.ext.titleResource
import io.github.slopcommunistcooperative.meowmos.ui.component.Markdown
import io.github.slopcommunistcooperative.meowmos.ui.component.MemoMenuAction
import io.github.slopcommunistcooperative.meowmos.ui.component.MemoOverflowMenu
import io.github.slopcommunistcooperative.meowmos.ui.component.SyncStatusBadge
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.MemoInputTopBar
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.MemoSpacePicker
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.MemoVisibilityPicker
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.MemoFeedPlaceholder
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.MemoListDetailLayout
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.page.common.AccountDestination
import io.github.slopcommunistcooperative.meowmos.ui.page.common.isMePageTransition
import io.github.slopcommunistcooperative.meowmos.ui.page.common.mePageScrim
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.HomeSpaceTabs
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.KubusDestination
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.MemosNavigationScaffold
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.MemoSearchBar
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.MemoTabNavHost
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.ProfileActivityReveal
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.navigateToMemoTab
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.memoArrival
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.memoPlaceholderExit
import io.github.slopcommunistcooperative.meowmos.ui.page.memos.rememberMemoFeedReveal
import io.github.slopcommunistcooperative.meowmos.ui.page.settings.SettingSwitchItem
import io.github.slopcommunistcooperative.meowmos.ui.util.edgeToEdgeContentPadding
import io.github.slopcommunistcooperative.meowmos.ui.util.ContainerSceneExit
import io.github.slopcommunistcooperative.meowmos.ui.util.ContainerTransformNavHost
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackgroundDefaults
import io.github.slopcommunistcooperative.meowmos.ui.util.LocalContainerTransformScene
import io.github.slopcommunistcooperative.meowmos.ui.util.ProvideContainerTransform
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackground
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSquircle
import io.github.slopcommunistcooperative.meowmos.ui.util.rememberContainerChromeOpacity
import io.github.slopcommunistcooperative.meowmos.ui.util.rememberContainerEnterReveal
import io.github.slopcommunistcooperative.meowmos.ui.util.rememberContainerTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UiComponentsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dialogMatchesTheRenderedMemoCardInEachPalette() {
        var dark by mutableStateOf(false)
        var dynamic by mutableStateOf(false)
        var showDialog by mutableStateOf(false)
        compose.setContent {
            KubusTheme(darkTheme = dark, dynamicColor = dynamic) {
                Card(colors = kubusCardColors()) {
                    Box(Modifier.size(64.dp).testTag("card-fill"))
                }
                if (showDialog) KubusAlertDialog(
                    onDismissRequest = {},
                    confirmButton = {},
                    text = { Box(Modifier.size(64.dp).testTag("dialog-fill")) },
                )
            }
        }
        fun center(tag: String) = compose.onNodeWithTag(tag).captureToImage().toPixelMap().let {
            it[it.width / 2, it.height / 2]
        }
        for (darkMode in listOf(false, true)) {
            for (dynamicColor in listOf(false, true)) {
                compose.runOnIdle { dark = darkMode; dynamic = dynamicColor; showDialog = false }
                val card = center("card-fill")
                compose.runOnIdle { showDialog = true }
                assertEquals(card, center("dialog-fill"))
            }
        }
    }

    @Test fun activityRevealsAtTheBottomAndDismissesAtTheTopOrWithBack() {
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                ProfileActivityReveal(
                    modifier = Modifier.size(width = 300.dp, height = 340.dp).testTag("me-page"),
                    activity = { Text("Calendar") },
                ) {
                    Text("Profile start")
                    Spacer(Modifier.height(500.dp))
                    Text("Profile")
                }
            }
        }

        val page = compose.onNodeWithTag("me-page")
        compose.onNodeWithText("Calendar").assertDoesNotExist()
        page.performTouchInput {
            swipe(Offset(center.x, height * 0.15f), Offset(center.x, height * 0.9f))
        }
        compose.onNodeWithText("Calendar").assertDoesNotExist()

        page.performTouchInput {
            swipe(Offset(center.x, height * 0.9f), Offset(center.x, height * 0.15f))
        }
        compose.onNodeWithText("Profile").assertIsDisplayed()
        compose.onNodeWithText("Calendar").assertDoesNotExist()

        page.performTouchInput {
            swipe(Offset(center.x, height * 0.9f), Offset(center.x, height * 0.7f))
        }
        compose.onNodeWithText("Calendar").assertDoesNotExist()

        page.performTouchInput {
            swipe(Offset(center.x, height * 0.9f), Offset(center.x, height * 0.15f))
        }
        compose.onNodeWithText("Calendar").assertIsDisplayed()
        val profileBounds = compose.onNodeWithText("Profile").getUnclippedBoundsInRoot()
        val activityBounds = compose.onNodeWithText(context.getString(R.string.activity)).getUnclippedBoundsInRoot()
        assertTrue(activityBounds.top - profileBounds.bottom >= 16.dp)

        page.performTouchInput {
            swipe(Offset(center.x, height * 0.15f), Offset(center.x, height * 0.9f))
        }
        compose.onNodeWithText("Calendar").assertIsNotDisplayed()
        compose.onNodeWithText("Calendar").assertExists()
        page.performTouchInput {
            swipe(Offset(center.x, height * 0.9f), Offset(center.x, height * 0.15f))
        }
        compose.onNodeWithText("Calendar").assertIsDisplayed()

        Espresso.pressBack()
        compose.onNodeWithText("Calendar").assertDoesNotExist()
        compose.onNodeWithText("Profile").assertIsDisplayed()

        page.performTouchInput {
            swipe(Offset(center.x, height * 0.9f), Offset(center.x, height * 0.15f))
        }
        compose.onNodeWithText("Calendar").assertIsDisplayed()
        val scrollable = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy))
        scrollable.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -1000f) }
        scrollable.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 64f) }
        page.performTouchInput {
            swipe(Offset(center.x, height * 0.10f), Offset(center.x, height * 0.93f))
        }
        compose.onNodeWithText("Profile start").assertIsDisplayed()
        compose.onNodeWithText("Calendar").assertExists()

        page.performTouchInput {
            swipe(Offset(center.x, height * 0.15f), Offset(center.x, height * 0.35f))
        }
        compose.onNodeWithText("Calendar").assertExists()
        compose.onNodeWithText("Profile start").assertIsDisplayed()

        val profileStart = compose.onNodeWithText("Profile start")
        val restingTop = profileStart.getUnclippedBoundsInRoot().top
        page.performTouchInput {
            down(Offset(center.x, height * 0.10f))
            moveTo(Offset(center.x, height * 0.64f))
        }
        val armedTop = profileStart.getUnclippedBoundsInRoot().top
        page.performTouchInput { moveTo(Offset(center.x, height * 0.93f)) }
        val extendedTop = profileStart.getUnclippedBoundsInRoot().top
        assertTrue("The page follows the pull up to the threshold", armedTop - restingTop > 24.dp)
        assertTrue("The preview keeps moving with resistance past the threshold", extendedTop - armedTop in 3.dp..10.dp)
        compose.onNodeWithText("Calendar").assertExists()

        page.performTouchInput { up() }
        compose.onNodeWithText("Calendar").assertDoesNotExist()
        compose.onNodeWithText("Profile start").assertIsDisplayed()
    }

    @Test fun activityRisesFromTheBottomBeforeJoiningAShortMePage() {
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                ProfileActivityReveal(
                    modifier = Modifier.size(width = 300.dp, height = 340.dp).testTag("short-me-page"),
                    activity = { Text("Calendar") },
                ) {
                    Text("Profile")
                }
            }
        }

        val page = compose.onNodeWithTag("short-me-page")
        val heading = compose.onNodeWithText(context.getString(R.string.activity))
        compose.mainClock.autoAdvance = false
        try {
            page.performTouchInput {
                swipe(Offset(center.x, height * 0.9f), Offset(center.x, height * 0.15f))
            }
            compose.mainClock.advanceTimeBy(64)
            val enteringTop = heading.getUnclippedBoundsInRoot().top
            compose.mainClock.advanceTimeBy(600)
            val settledTop = heading.getUnclippedBoundsInRoot().top
            assertTrue(enteringTop - settledTop > 32.dp)
            heading.assertIsDisplayed()
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun sharedBackgroundMovesAndScalesForegroundWithFastCrossfade() {
        lateinit var nav: NavHostController
        compose.setContent {
            nav = rememberNavController()
            ContainerTransformNavHost(nav, "home", Modifier.fillMaxSize().background(Color.Black),
                crossfadeBetween = { true }) { shared ->
                for (route in listOf("home", "editor")) {
                    composable(route) {
                        ProvideContainerTransform(shared, this) {
                            val editor = route == "editor"
                            Box(Modifier.fillMaxSize()) {
                                SharedBackground(
                                    key = "compose",
                                    isDestination = editor,
                                    color = if (editor) Color.Blue else Color.Red,
                                    shape = KubusSquircle(if (editor) 12.dp else 24.dp),
                                    spec = SharedBackgroundDefaults.NewMemoSpec,
                                    modifier = Modifier
                                        .offset(if (editor) 16.dp else 208.dp, if (editor) 24.dp else 244.dp)
                                        .size(if (editor) 240.dp else 48.dp, if (editor) 112.dp else 48.dp),
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Box(Modifier.size(12.dp).background(Color.Green))
                                    }
                                }
                                if (editor) {
                                    Box(Modifier.size(8.dp).background(Color.White))
                                    val barsReveal = rememberContainerEnterReveal(
                                        SharedBackgroundDefaults.NewMemoSpec.openDurationMillis,
                                        0.6f,
                                    )
                                    Box(Modifier.offset(x = 8.dp).size(8.dp).then(barsReveal).background(Color.White))
                                    Box(
                                        Modifier.align(Alignment.BottomStart).size(8.dp)
                                            .then(barsReveal)
                                            .background(Color.White),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        fun px(dp: Int) = with(compose.density) { dp.dp.roundToPx() }
        fun frame() = compose.onRoot().captureToImage().toPixelMap()
        fun assertCurvedPath(pixels: androidx.compose.ui.graphics.PixelMap, expectRightBow: Boolean = false) {
            var left = 280
            var right = 0
            var top = 300
            var bottom = 0
            for (y in 12..300 step 2) for (x in 4..280 step 2) {
                val pixel = pixels[px(x), px(y)]
                if (maxOf(pixel.red, pixel.blue) > 0.35f && pixel.green < maxOf(pixel.red, pixel.blue)) {
                    left = minOf(left, x)
                    right = maxOf(right, x)
                    top = minOf(top, y)
                    bottom = maxOf(bottom, y)
                }
            }
            val centerX = (left + right) / 2f
            val centerY = (top + bottom) / 2f
            val straightX = 136f + (centerY - 80f) * (232f - 136f) / (268f - 80f)
            val bow = if (expectRightBow) centerX - straightX else straightX - centerX
            assertTrue("Surface center should bow away from the straight path (right=$expectRightBow): $centerX vs $straightX",
                right > left && bow > 8f)
        }
        assertEquals(Color.Green, frame()[px(232), px(268)])
        compose.mainClock.autoAdvance = false
        try {
            compose.runOnIdle { nav.navigate("editor") }
            // Early open: color is blending and the path bows left-then-up.
            compose.mainClock.advanceTimeBy(80)
            val earlyOpen = frame()
            assertCurvedPath(earlyOpen, expectRightBow = false)
            val chrome = earlyOpen[px(4), px(4)].red
            assertTrue("The editor chrome should be partway through its fade: $chrome", chrome in 0.01f..0.99f)

            // Past the first 40%: color has reached destination Blue while the shape settles.
            compose.mainClock.advanceTimeBy(120)
            val midOpen = frame()
            val laterOpacity = midOpen[px(4), px(4)].red
            assertTrue("Crossfade should progress: $laterOpacity vs $chrome", laterOpacity > chrome)
            assertEquals(Color.Black, midOpen[px(4), midOpen.height - px(4)])
            assertEquals(Color.Black, midOpen[px(12), px(4)])

            compose.mainClock.advanceTimeBy(144)
            val lateOpen = frame()
            val footerAlpha = lateOpen[px(4), lateOpen.height - px(4)].red
            assertTrue("The editor footer should fade in before the shared background settles: $footerAlpha",
                footerAlpha in 0.01f..0.99f)
            assertEquals(footerAlpha, lateOpen[px(12), px(4)].red, 0.01f)

            // Let the open animation settle.
            compose.mainClock.advanceTimeBy(SharedBackgroundDefaults.NewMemoSpec.openDurationMillis.toLong())
            val settledOpen = frame()
            assertEquals(Color.Green, settledOpen[px(136), px(80)])
            assertEquals(Color.White, settledOpen[px(4), settledOpen.height - px(4)])
            assertEquals(Color.White, settledOpen[px(12), px(4)])

            // Return bows right-then-down and the returning FAB content stays hidden until the last 30%.
            compose.runOnIdle { nav.popBackStack() }
            compose.mainClock.advanceTimeBy(SharedBackgroundDefaults.NewMemoSpec.returnDurationMillis * 3L / 10)
            val earlyReturn = frame()
            assertCurvedPath(earlyReturn, expectRightBow = true)
            val earlyReturnDestGreen = earlyReturn[px(232), px(268)].green
            assertTrue("Returning destination content should not appear before the last 30%: $earlyReturnDestGreen",
                earlyReturnDestGreen < 0.1f)

            compose.mainClock.advanceTimeBy(650)
            assertEquals(Color.Green, frame()[px(232), px(268)])
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun mePagesSlideOverADimmingParentAndSeekOnBack() {
        lateinit var nav: NavHostController
        val back = DirectNavigationEventInput()
        val destinations = listOf(RouteName.SETTINGS, RouteName.ARCHIVED, AccountDestination, RouteName.ADD_ACCOUNT)
        compose.setContent {
            nav = rememberNavController()
            val dispatcher = requireNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher.addInput(back)
                onDispose { dispatcher.removeInput(back) }
            }
            ContainerTransformNavHost(
                nav, RouteName.MEMOS, Modifier.fillMaxSize(),
                slideBetween = { isMePageTransition(initialState.destination.route, targetState.destination.route) },
            ) {
                composable(RouteName.MEMOS) { Box(Modifier.fillMaxSize().then(mePageScrim()).background(Color.Blue)) }
                destinations.forEach { route ->
                    composable(route) { Box(Modifier.fillMaxSize().background(Color.Red)) }
                }
            }
        }
        fun frame() = compose.onRoot().captureToImage().toPixelMap()
        fun exposedBlue(): Float {
            val image = frame()
            return image[2, image.height / 2].blue
        }
        fun assertSplit(route: String) {
            val image = frame()
            val parent = image[2, image.height / 2]
            assertTrue("Expected dimmed Me at left for $route, got $parent", parent.blue in 0.65f..0.99f && parent.red == 0f)
            assertEquals(Color.Red, image[image.width - 2, image.height / 2])
        }
        fun dragTo(progress: Float) {
            compose.runOnIdle { back.backProgressed(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = progress)) }
            compose.mainClock.advanceTimeBy(80)
        }
        compose.mainClock.autoAdvance = false
        try {
            for (route in destinations) {
                compose.runOnIdle { nav.navigate(route.replace("{accountKey}", "local")) }
                compose.mainClock.advanceTimeBy(96)
                assertSplit(route)
                compose.mainClock.advanceTimeBy(480)
                assertEquals(Color.Red, frame()[2, 2])
                compose.runOnIdle { nav.popBackStack() }
                compose.mainClock.advanceTimeBy(96)
                assertSplit(route)
                compose.mainClock.advanceTimeBy(480)
                assertEquals(Color.Blue, frame()[2, 2])
            }
            compose.runOnIdle { nav.navigate(RouteName.SETTINGS) }
            compose.mainClock.advanceTimeBy(480)
            compose.runOnIdle { back.backStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT)) }
            dragTo(0.25f)
            val early = exposedBlue()
            dragTo(0.65f)
            val late = exposedBlue()
            assertTrue("Me should brighten during back: $early -> $late", early > 0.6f && late > early && late < 1f)
            dragTo(0.25f)
            assertEquals(early, exposedBlue(), 0.01f)
            compose.runOnIdle { back.backCancelled() }
            compose.mainClock.advanceTimeBy(560)
            assertEquals(Color.Red, frame()[2, 2])
            compose.runOnIdle { back.backStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT)) }
            dragTo(0.65f)
            compose.runOnIdle { back.backCompleted() }
            compose.mainClock.advanceTimeBy(560)
            assertEquals(Color.Blue, frame()[2, 2])
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun sharedContainerMovesAndResizesBeforeChromeFadesIn() {
        lateinit var nav: NavHostController
        lateinit var open: () -> Unit
        val backInput = DirectNavigationEventInput()
        compose.setContent {
            nav = rememberNavController()
            val dispatcher = requireNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher.addInput(backInput)
                onDispose { dispatcher.removeInput(backInput) }
            }
            ContainerTransformNavHost(
                nav, "feed", Modifier.fillMaxSize().background(Color.Black),
                crossfadeOnBack = { initialState.destination.route == "detail" },
            ) { shared ->
                for (route in listOf("feed", "detail")) {
                    composable(
                        route,
                        enterTransition = { EnterTransition.None.takeIf { route == "detail" } },
                        exitTransition = { ContainerSceneExit.takeIf { route == "feed" } },
                    ) {
                        ProvideContainerTransform(shared, this) {
                            val detail = route == "detail"
                            val container = requireNotNull(rememberContainerTransform("memo-42"))
                            val departure = if (detail) Modifier else {
                                val scene = requireNotNull(LocalContainerTransformScene.current)
                                val scope = rememberCoroutineScope()
                                SideEffect {
                                    open = {
                                        scope.launch {
                                            scene.openFrom("memo-42") {
                                                nav.navigate("detail")
                                                true
                                            }
                                        }
                                    }
                                }
                                scene.departure()
                            }
                            val chromeOpacity = if (detail) rememberContainerChromeOpacity() else null
                            Box(Modifier.fillMaxSize().then(departure).drawBehind {
                                if (detail) drawRect(Color.DarkGray, alpha = chromeOpacity?.value ?: 1f)
                            }) {
                                Box(
                                    Modifier.offset(x = if (detail) 24.dp else 132.dp, y = if (detail) 64.dp else 250.dp)
                                        .size(width = if (detail) 236.dp else 90.dp, height = if (detail) 170.dp else 56.dp)
                                        .then(container.bounds(RectangleShape))
                                        .background(Color.Red),
                                )
                                if (detail) {
                                    Box(Modifier.offset(x = 8.dp, y = 8.dp).size(24.dp)
                                        .graphicsLayer { alpha = chromeOpacity?.value ?: 1f }.background(Color.Green))
                                } else {
                                    Box(Modifier.offset(x = 8.dp, y = 56.dp).size(24.dp).background(Color.Blue))
                                }
                            }
                        }
                    }
                }
            }
        }
        fun frame() = compose.onRoot().captureToImage().toPixelMap()
        fun px(dp: Int) = with(compose.density) { dp.dp.roundToPx() }
        val source = frame()
        assertEquals(Color.Red, source[px(150), px(263)])
        assertEquals(Color.Black, source[px(120), px(192)])

        compose.mainClock.autoAdvance = false
        try {
            compose.runOnIdle { open() }
            compose.mainClock.advanceTimeBy(80)
            val departing = frame()
            assertTrue("Feed content must fade rather than cut", departing[px(18), px(66)].blue in 0.05f..0.9f)
            assertEquals(Color.Red, departing[px(150), px(263)])
            compose.mainClock.advanceTimeBy(224)
            val moving = frame()
            assertTrue("The expanding card must cover the area between its start and end", moving[px(120), px(192)].red > 0.5f)
            assertEquals(Color.Black, moving[px(50), px(78)])
            assertEquals(Color.Black, moving[px(18), px(18)])

            compose.mainClock.advanceTimeBy(160)
            assertEquals(Color.Black, frame()[px(18), px(18)])
            val reveal = (1..8).map {
                compose.mainClock.advanceTimeBy(48)
                val frame = frame()
                val opacity = frame[px(18), px(18)].green
                if (opacity > 0f) assertEquals(Color.Red, frame[px(50), px(78)])
                opacity
            }
            val intermediate = reveal.filter { it > 0.05f && it < 0.95f }
            assertTrue("Detail chrome must gradually reveal after the card lands: $reveal", intermediate.distinct().size >= 2)
            compose.mainClock.advanceTimeBy(192)
            val opened = frame()
            assertEquals(Color.Red, opened[px(50), px(78)])
            assertEquals(Color.DarkGray, opened[px(150), px(263)])
            assertEquals(Color.Green, opened[px(18), px(18)])

            fun seekBack(progress: Float) {
                compose.runOnIdle {
                    backInput.backStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT))
                    backInput.backProgressed(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = progress))
                }
                compose.mainClock.advanceTimeBy(80)
            }

            seekBack(0.5f)
            val preview = frame()
            val canvas = preview[px(18), px(180)].red
            val controls = preview[px(18), px(18)].green
            val feed = preview[px(18), px(66)].blue
            assertTrue("Detail canvas and controls must fade to the feed during the gesture: $canvas / $controls / $feed",
                canvas in 0.03f..0.23f && controls in 0.08f..0.92f && feed in 0.15f..0.95f)
            assertTrue("The shared card must move during the gesture", preview[px(50), px(78)].red < 0.9f)

            compose.runOnIdle {
                backInput.backProgressed(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = 0.75f))
            }
            compose.mainClock.advanceTimeBy(64)
            val deeper = frame()
            assertTrue(deeper[px(18), px(18)].green < controls && deeper[px(18), px(66)].blue > feed)

            compose.runOnIdle { backInput.backCancelled() }
            compose.mainClock.advanceTimeBy(480)
            val cancelled = frame()
            assertEquals(Color.DarkGray, cancelled[px(18), px(180)])
            assertEquals(Color.Green, cancelled[px(18), px(18)])
            assertEquals(Color.Red, cancelled[px(50), px(78)])

            seekBack(0.65f)
            compose.runOnIdle { backInput.backCompleted() }
            compose.mainClock.advanceTimeBy(480)
            val closed = frame()
            assertEquals(Color.Red, closed[px(150), px(263)])
            assertEquals(Color.Black, closed[px(50), px(78)])
            assertEquals(Color.Black, closed[px(18), px(18)])

            compose.runOnIdle { open() }
            compose.mainClock.advanceTimeBy(304)
            val opening = frame()
            assertEquals(Color.Black, opening[px(18), px(18)])
            assertTrue("Back must interrupt the shared card before it lands", opening[px(120), px(192)].red > 0.5f)
            assertEquals(Color.Black, opening[px(50), px(78)])

            seekBack(0.45f)
            compose.mainClock.advanceTimeBy(384)
            assertEquals(Color.Black, frame()[px(18), px(18)])
            for (progress in listOf(0.30f, 0.18f, 0.06f)) {
                compose.runOnIdle {
                    backInput.backProgressed(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = progress))
                }
                compose.mainClock.advanceTimeBy(48)
            }
            compose.runOnIdle { backInput.backCancelled() }
            val resumedReveal = (1..14).map {
                compose.mainClock.advanceTimeBy(48)
                frame()[px(18), px(18)].green
            }
            assertTrue("Detail controls must fade in after an interrupted opening resumes: $resumedReveal",
                resumedReveal.any { it in 0.05f..0.95f })
            val resumed = frame()
            assertEquals(Color.Red, resumed[px(50), px(78)])
            assertEquals(Color.DarkGray, resumed[px(18), px(180)])
            assertEquals(Color.Green, resumed[px(18), px(18)])
            compose.runOnIdle { nav.popBackStack() }
            compose.mainClock.advanceTimeBy(144)
            val ordinaryBack = frame()
            assertTrue("Ordinary Back must also fade the detail controls",
                ordinaryBack[px(18), px(18)].green in 0.05f..0.95f)
            compose.mainClock.advanceTimeBy(384)
            assertEquals(Color.Blue, frame()[px(18), px(66)])
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun resizingToSplitPaneDuringDepartureRestoresFeedOpacity() {
        var width by mutableStateOf(240.dp)
        lateinit var open: () -> Unit
        lateinit var nav: NavHostController
        compose.setContent {
            nav = rememberNavController()
            ContainerTransformNavHost(nav, "feed", Modifier.fillMaxSize().background(Color.Black)) { shared ->
                composable("feed") {
                    ProvideContainerTransform(shared, this) {
                        val scene = requireNotNull(LocalContainerTransformScene.current)
                        BoxWithConstraints(
                            Modifier.wrapContentWidth(Alignment.Start).width(width).fillMaxHeight().then(scene.departure()),
                        ) {
                            if (maxWidth < 300.dp) {
                                val scope = rememberCoroutineScope()
                                SideEffect {
                                    open = {
                                        scope.launch {
                                            scene.openFrom("memo-42") {
                                                nav.navigate("detail")
                                                true
                                            }
                                        }
                                    }
                                }
                            }
                            Box(Modifier.size(48.dp).background(if (maxWidth < 300.dp) Color.Blue else Color.Green))
                        }
                    }
                }
                composable("detail") { Box(Modifier.fillMaxSize().background(Color.Red)) }
            }
        }
        val sample = with(compose.density) { 24.dp.roundToPx() }
        fun color() = compose.onRoot().captureToImage().toPixelMap()[sample, sample]
        assertEquals(Color.Blue, color())

        compose.mainClock.autoAdvance = false
        try {
            compose.runOnIdle { open() }
            compose.mainClock.advanceTimeBy(80)
            assertTrue("The compact feed must be in mid-fade", color().blue in 0.05f..0.9f)

            compose.runOnIdle { width = 360.dp }
            compose.mainClock.advanceTimeBy(192)
            assertEquals(Color.Green, color())
            compose.runOnIdle { assertEquals("feed", nav.currentDestination?.route) }
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun initialMemoRevealCrossfadesAndSettlesWithoutReplayingOnDataUpdates() {
        var pending by mutableStateOf(true)
        var memoColor by mutableStateOf(Color.Blue)
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                val arrival = rememberMemoFeedReveal(pending, hasMemos = !pending)
                Box(Modifier.size(240.dp, 320.dp).background(Color.White).testTag("memo-reveal")) {
                    if (pending) {
                        MemoFeedPlaceholder()
                    } else {
                        Box(Modifier.fillMaxSize().memoArrival(arrival).background(memoColor))
                        if (arrival != null) {
                            MemoFeedPlaceholder(Modifier.memoPlaceholderExit(arrival) { true }, announceLoading = false)
                        }
                    }
                }
            }
        }
        val region = compose.onNodeWithTag("memo-reveal")
        fun topColor() = region.captureToImage().toPixelMap().let { it[it.width / 2, 2] }
        assertEquals(Color.White, topColor())

        compose.mainClock.autoAdvance = false
        try {
            pending = false
            compose.mainClock.advanceTimeBy(112)
            val inFlight = topColor()
            assertTrue(inFlight.red in 0.02f..0.98f && inFlight.blue > 0.98f)
            compose.onNodeWithContentDescription(context.getString(R.string.loading)).assertDoesNotExist()
            compose.mainClock.advanceTimeBy(260)
            assertEquals(Color.Blue, topColor())

            memoColor = Color.Green
            compose.mainClock.advanceTimeByFrame()
            assertEquals(Color.Green, topColor())
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun compactMarkdownHasItsBodyOnTheFirstFrameAfterReturningToASpace() {
        var personal by mutableStateOf(false)
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                key(personal) {
                    Markdown(if (personal) "## Personal memo body" else "## Family memo body", compact = true)
                }
            }
        }
        compose.onNodeWithText("Family memo body").assertIsDisplayed()

        compose.mainClock.autoAdvance = false
        try {
            personal = true
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText("Personal memo body").assertIsDisplayed()

            personal = false
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText("Family memo body").assertIsDisplayed()
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun sarasaShapesTextWithTheAppLocalesRegionalFace() {
        val locales = mapOf("en" to 0, "zh-CN" to 0, "zh-Hant" to 1, "zh-HK" to 1, "ja-JP" to 2)
        val faces = mutableMapOf<String, List<Typeface>>()
        compose.setContent {
            val configuration = LocalConfiguration.current
            locales.keys.forEach { tag ->
                val localized = remember(configuration, tag) {
                    Configuration(configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
                }
                CompositionLocalProvider(LocalConfiguration provides localized) {
                    KubusTheme {
                        val resolver = LocalFontFamilyResolver.current
                        val typography = MaterialTheme.typography
                        faces[tag] = listOf(typography.bodyMedium, typography.headlineMedium).map {
                            resolver.resolve(it.fontFamily, fontWeight = requireNotNull(it.fontWeight)).value as Typeface
                        }
                    }
                }
            }
        }
        compose.runOnIdle {
            locales.forEach { (tag, index) ->
                faces.getValue(tag).forEachIndexed { weightIndex, face ->
                    val paint = Paint().apply { typeface = face; textSize = 32f }
                    val glyphs = TextRunShaper.shapeTextRun("A骨", 0, 2, 0, 2, 0f, 0f, false, paint)
                    assertEquals(2, glyphs.glyphCount())
                    for (glyph in 0 until 2) {
                        assertTrue(glyphs.getGlyphId(glyph) != 0)
                        assertEquals(tag, index, glyphs.getFont(glyph).ttcIndex)
                        assertEquals(if (weightIndex == 0) 400 else 700, glyphs.getFont(glyph).style.weight)
                    }
                    assertTrue(paint.hasGlyph("😀"))
                }
            }
        }
    }

    @Test fun postingSpacePickerOnlyOffersAvailableSpaces() {
        val family = MemoSpace("spaces/family", "Family notes and household projects for the coming year")
        val friends = MemoSpace("spaces/friends", "Friends")
        val spaces = context.getString(R.string.kubus_spaces)
        var available by mutableStateOf(emptyList<MemoSpace>())
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                var selected by remember { mutableStateOf<MemoSpace?>(null) }
                MemoSpacePicker(
                    available, selected?.name, null, active = selected != null,
                    modifier = Modifier.width(156.dp), onSelect = { selected = it },
                )
            }
        }
        val picker = compose.onNodeWithText(spaces)
        picker.assertIsNotEnabled()
        compose.onNode(isPopup()).assertDoesNotExist()
        compose.runOnIdle { available = listOf(family) }
        val familyTab = compose.onNodeWithText(family.title)
        familyTab.performClick().assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        compose.onNode(isPopup()).assertDoesNotExist()

        compose.runOnIdle { available = listOf(family, friends) }
        familyTab.performClick()
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertCountEquals(2)
        compose.onNodeWithText(friends.title).performClick().assertIsDisplayed()
        compose.onNode(isPopup()).assertDoesNotExist()
    }

    @Test fun homeSpacesCanBeSwitchedWithoutChangingPersonal() {
        val family = MemoSpace("spaces/family", "Family")
        val friends = MemoSpace("spaces/friends", "Friends")
        val spacesLabel = context.getString(R.string.kubus_spaces)
        val personalLabel = context.getString(R.string.kubus_personal)
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                var selected by remember { mutableStateOf<MemoSpace?>(null) }
                HomeSpaceTabs(listOf(family, friends), selected, onSelect = { selected = it })
            }
        }

        compose.onNodeWithText(spacesLabel).performClick()
        compose.onNodeWithText(family.title).performClick()
        compose.waitUntil { compose.onAllNodes(isPopup()).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(family.title).performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithText(friends.title).performClick()
        compose.waitUntil { compose.onAllNodes(isPopup()).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(friends.title).assertIsDisplayed()
        compose.onNodeWithText(personalLabel).performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithText(spacesLabel).assertIsDisplayed()
        compose.onNodeWithText(friends.title).assertDoesNotExist()
    }

    @Test fun homeWithOneSpaceSwitchesDirectlyAndKeepsPersonal() {
        val family = MemoSpace("spaces/family", "Family notes")
        val personal = context.getString(R.string.kubus_personal)
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                var selected by remember { mutableStateOf<MemoSpace?>(null) }
                HomeSpaceTabs(listOf(family), selected, onSelect = { selected = it })
            }
        }

        compose.onNodeWithText(family.title).performClick()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        compose.onNode(isPopup()).assertDoesNotExist()
        compose.onNodeWithText(personal).performClick()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        compose.onNodeWithText(family.title).assertIsDisplayed()
    }

    @Test fun backWaitsForTheRememberedSpaceBeforeSaving() {
        val preference = CompletableDeferred<MemoSpace>()
        val publishedTo = mutableListOf<String?>()
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                var destination by remember { mutableStateOf<MemoSpace?>(null) }
                LaunchedEffect(Unit) { destination = preference.await() }
                MemoInputTopBar(
                    isEditMode = false,
                    initialized = destination != null,
                    onClose = { publishedTo += destination?.name },
                    mode = {},
                )
            }
        }
        Espresso.pressBack()
        compose.runOnIdle {
            assertTrue(publishedTo.isEmpty())
            preference.complete(MemoSpace("spaces/family", "Family"))
        }
        compose.runOnIdle { assertEquals(listOf("spaces/family"), publishedTo) }
    }

    @Test fun commentAudienceLabelOpensTheDropdownAndTracksSelection() {
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                var visibility by remember { mutableStateOf(MemoVisibility.PRIVATE) }
                var expanded by remember { mutableStateOf(false) }
                MemoVisibilityPicker(
                    currentVisibility = visibility,
                    showSpaceVisibility = false,
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    onVisibilitySelected = { visibility = it },
                    showLabel = true,
                )
            }
        }
        val privateLabel = context.getString(MemoVisibility.PRIVATE.titleResource)
        val publicLabel = context.getString(MemoVisibility.PUBLIC.titleResource)
        compose.onNodeWithText(privateLabel).performClick()
        compose.onNodeWithText(context.getString(MemoVisibility.SPACE.titleResource)).assertDoesNotExist()
        compose.onNodeWithText(publicLabel).performClick()
        compose.onNodeWithContentDescription(publicLabel).assertIsDisplayed().performClick()
        compose.onNodeWithText(privateLabel).assertIsDisplayed()
    }

    @Test fun bottomNavigationShowsThreeDestinationsAndSwitchesTabs() {
        var selected by mutableStateOf(RouteName.MEMOS)
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                MemosNavigationScaffold(
                    useRail = false,
                    destinations = KubusDestination.entries,
                    selectedRoute = selected,
                    onSelectDestination = { selected = it.route },
                    onCompose = {},
                ) {
                    Text("Active: $selected")
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.memos)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.kubus_gallery)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.nav_me)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.nav_me)).performClick()
        compose.onNodeWithText("Active: ${RouteName.ME}").assertIsDisplayed()

        val zhConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.SIMPLIFIED_CHINESE)
        }
        val zhContext = context.createConfigurationContext(zhConfig)
        assertEquals(
            listOf("笔记", "图库", "我"),
            KubusDestination.entries.map { zhContext.getString(it.labelRes) },
        )
    }

    @Test fun returningToATabRestoresItsPreviousSelection() {
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                val navController = rememberNavController()
                val entry by navController.currentBackStackEntryAsState()
                MemosNavigationScaffold(
                    useRail = false,
                    destinations = listOf(KubusDestination.MEMOS, KubusDestination.RESOURCES),
                    selectedRoute = entry?.destination?.route ?: RouteName.MEMOS,
                    onSelectDestination = { navController.navigateToMemoTab(it.route) },
                    onCompose = {},
                ) {
                    MemoTabNavHost(navController, entry?.destination?.route ?: RouteName.MEMOS) { destination ->
                        when (destination) {
                            KubusDestination.MEMOS -> Text("Memo feed")
                            KubusDestination.RESOURCES -> {
                                var showImages by rememberSaveable { mutableStateOf(true) }
                                Button(onClick = { showImages = !showImages }) {
                                    Text(if (showImages) "Images" else "Other files")
                                }
                            }
                            KubusDestination.ME -> Text("Profile")
                        }
                    }
                }
            }
        }
        val resources = compose.onNodeWithText(context.getString(R.string.kubus_gallery))
        resources.performClick()
        compose.onNodeWithText("Images").performClick()
        compose.onNodeWithText("Other files").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.memos)).performClick()
        compose.onNodeWithText("Memo feed").assertIsDisplayed()
        resources.performClick()
        compose.onNodeWithText("Other files").assertIsDisplayed()
    }

    @Test fun rapidTabSwitchesRetargetTheInFlightPageAndLandOnTheLastTap() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val route = entry?.destination?.route ?: RouteName.MEMOS
                MemosNavigationScaffold(
                    useRail = false,
                    destinations = KubusDestination.entries,
                    selectedRoute = route,
                    onSelectDestination = { nav.navigateToMemoTab(it.route) },
                    onCompose = {},
                ) {
                    MemoTabNavHost(nav, route) { destination ->
                        val color = when (destination) {
                            KubusDestination.MEMOS -> Color.Red
                            KubusDestination.RESOURCES -> Color.Green
                            KubusDestination.ME -> Color.Blue
                        }
                        Box(Modifier.fillMaxSize().background(color)) {
                            Text("Page ${destination.name}", Modifier.padding(start = 64.dp))
                        }
                    }
                }
            }
        }
        val memos = compose.onNodeWithText(context.getString(R.string.memos))
        val gallery = compose.onNodeWithText(context.getString(R.string.kubus_gallery))
        val me = compose.onNodeWithText(context.getString(R.string.nav_me))
        val feed = compose.onNodeWithText("Page MEMOS")
        val media = compose.onNodeWithText("Page RESOURCES")
        val profile = compose.onNodeWithText("Page ME")
        val restingX = feed.getUnclippedBoundsInRoot().left
        val barX = gallery.getUnclippedBoundsInRoot().left
        fun pagePixel() = compose.onRoot().captureToImage().toPixelMap().let { it[it.width / 2, it.height / 3] }

        compose.mainClock.autoAdvance = false
        try {
            gallery.performClick()
            memos.performClick()
            compose.mainClock.advanceTimeByFrame()
            feed.assertIsDisplayed()
            media.assertDoesNotExist()

            gallery.performClick()
            compose.mainClock.advanceTimeBy(64)
            val galleryOffset = media.getUnclippedBoundsInRoot().left - restingX
            assertTrue("Gallery should be entering from the end", galleryOffset > 1.dp)
            val mix = pagePixel()
            assertTrue("The outgoing and incoming pages should both contribute: $mix",
                mix.red > mix.blue + 0.08f && mix.green > mix.blue + 0.08f)
            feed.assertDoesNotExist()

            me.performClick()
            compose.mainClock.advanceTimeBy(48)
            val meOffset = profile.getUnclippedBoundsInRoot().left - restingX
            assertTrue("Me should inherit the unfinished Gallery travel", meOffset > galleryOffset + 4.dp)
            val interruptedMix = pagePixel()
            assertTrue("The next tab should enter over the in-flight blend: $interruptedMix",
                interruptedMix.blue > mix.blue + 0.06f && interruptedMix.green > 0.08f)
            media.assertDoesNotExist()

            memos.performClick()
            compose.mainClock.advanceTimeBy(64)
            assertTrue("Changing direction should return from the current position", feed.getUnclippedBoundsInRoot().left < restingX)
            profile.assertDoesNotExist()
            assertEquals(barX, gallery.getUnclippedBoundsInRoot().left)
            compose.mainClock.advanceTimeBy(500)
            assertEquals(restingX, feed.getUnclippedBoundsInRoot().left)
            assertEquals(Color.Red, pagePixel())
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun settingRowExposesOneSwitchAndTogglesFromItsLabel() {
        compose.setContent {
            MaterialTheme {
                var checked by remember { mutableStateOf(false) }
                SettingSwitchItem(ImageVector.vectorResource(R.drawable.symbol_save), "Autosave", checked = checked) { checked = it }
            }
        }
        compose.onAllNodesWithText("Autosave").assertCountEquals(1)
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOff().performClick().assertIsOn()
    }

    @Test fun disabledSettingCannotBeToggled() {
        compose.setContent {
            MaterialTheme {
                SettingSwitchItem(ImageVector.vectorResource(R.drawable.symbol_save), "Autosave", checked = false, enabled = false) {
                    error("A disabled setting must not be changed")
                }
            }
        }
        compose.onNodeWithText("Autosave").assertIsNotEnabled().assertIsOff()
    }

    @Test fun overflowMenuClosesOnBackAndAfterSelectingAnAction() {
        var copies = 0
        var archives = 0
        var deletes = 0
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                MemoOverflowMenu(onDelete = { deletes++ }, onArchive = { archives++ }) {
                    listOf(MemoMenuAction(R.string.copy, R.drawable.symbol_content_copy) { copies++ })
                }
            }
        }

        val trigger = compose.onNodeWithContentDescription(context.getString(R.string.more_options))
        val copy = compose.onNodeWithText(context.getString(R.string.copy))
        val archive = compose.onNodeWithText(context.getString(R.string.archive))
        val delete = compose.onNodeWithText(context.getString(R.string.delete))
        trigger.performClick()
        copy.assertIsDisplayed()
        archive.assertIsDisplayed()
        delete.assertIsDisplayed()
        Espresso.pressBack()
        copy.assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, copies + archives + deletes) }

        trigger.performClick()
        copy.performClick()
        copy.assertDoesNotExist()
        trigger.performClick()
        archive.performClick()
        archive.assertDoesNotExist()
        trigger.performClick()
        delete.performClick()
        delete.assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, copies)
            assertEquals(1, archives)
            assertEquals(1, deletes)
        }
    }

    @Test fun syncingKeepsTheSearchTargetInPlaceAndDisablesSync() {
        var syncing by mutableStateOf(false)
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                Row {
                    SyncStatusBadge(syncing = syncing, unsyncedCount = 3, onSync = { syncing = true })
                    Button(onClick = {}) { Text("Search target") }
                }
            }
        }
        val search = compose.onNodeWithText("Search target")
        val restingBounds = search.fetchSemanticsNode().boundsInRoot
        val sync = compose.onNodeWithContentDescription(context.getString(R.string.sync_status_sync_now))
        sync.performClick()
        sync.assertIsNotEnabled()
        assertEquals(restingBounds, search.fetchSemanticsNode().boundsInRoot)
    }

    @Test fun searchRestoresItsQueryAndClearActionRemovesIt() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MaterialTheme { MemoSearchBar(rememberTextFieldState(), onBack = {}) }
        }
        compose.onNode(hasSetTextAction()).performTextInput("offline notes")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNode(hasSetTextAction()).assertTextEquals("offline notes")
        compose.onNodeWithContentDescription(context.getString(R.string.clear_search)).performClick()
        compose.onNode(hasSetTextAction()).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(""))
        )
    }

    @Test fun rtlPaddingPreservesPhysicalInsetsAndAddsBottomSpace() {
        var result: PaddingValues? = null
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                result = edgeToEdgeContentPadding(
                    PaddingValues.Absolute(left = 12.dp, right = 28.dp, bottom = 16.dp),
                    additionalBottomPadding = 20.dp,
                )
            }
        }
        compose.runOnIdle {
            val padding = requireNotNull(result)
            assertEquals(12.dp, padding.calculateLeftPadding(LayoutDirection.Rtl))
            assertEquals(28.dp, padding.calculateRightPadding(LayoutDirection.Rtl))
            assertEquals(36.dp, padding.calculateBottomPadding())
        }
    }

    @Test fun memoListFollowsTheNewToolbarHeightInTheSameFrame() {
        var showTags by mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                Scaffold(topBar = { Box(Modifier.size(96.dp, if (showTags) 96.dp else 48.dp)) }) { padding ->
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = edgeToEdgeContentPadding(padding, 16.dp)) {
                        item { Text("Memo", Modifier.testTag("memo-row")) }
                    }
                }
            }
        }
        val memo = compose.onNodeWithTag("memo-row")
        val initialTop = memo.getUnclippedBoundsInRoot().top
        compose.mainClock.autoAdvance = false
        try {
            showTags = true
            compose.mainClock.advanceTimeByFrame()
            val movement = memo.getUnclippedBoundsInRoot().top - initialTop
            assertTrue("Memo must clear the tag rail in the first frame: $movement", movement in 47.dp..49.dp)
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun compactMemoSelectionRestoresAndBackReturnsToList() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MaterialTheme {
                // Constrain logical width to a phone-sized pane on any test device.
                CompositionLocalProvider(LocalDensity provides Density(4f)) {
                    MemoListDetailLayout(
                        listPane = { select -> Button(onClick = { select("memo-one") }) { Text("Open memo") } },
                        detailPane = { id, back -> Button(onClick = back) { Text("Close $id") } },
                    )
                }
            }
        }
        compose.onNodeWithText("Open memo").performClick()
        compose.onNodeWithText("Close memo-one").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Close memo-one").assertIsDisplayed().performClick()
        compose.onNodeWithText("Open memo").assertIsDisplayed()
    }

    @Test fun selectionSurvivesChangingBetweenOneAndTwoPanes() {
        var wide by mutableStateOf(true)
        compose.setContent {
            KubusTheme(dynamicColor = false) {
                CompositionLocalProvider(LocalDensity provides Density(if (wide) 0.5f else 4f)) {
                    MemosNavigationScaffold(
                        useRail = wide,
                        destinations = KubusDestination.entries,
                        selectedRoute = RouteName.MEMOS,
                        onSelectDestination = {},
                        onCompose = {},
                    ) {
                        MemoListDetailLayout(
                            listPane = { select -> Button(onClick = { select("memo-two") }) { Text("List") } },
                            detailPane = { id, _ -> Text(id) },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("List").performClick()
        compose.onNodeWithText("List").assertIsDisplayed()
        compose.onNodeWithText("memo-two").assertIsDisplayed()
        compose.runOnIdle { wide = false }
        compose.onNodeWithText("memo-two").assertIsDisplayed()
        compose.runOnIdle { wide = true }
        compose.onNodeWithText("List").assertIsDisplayed()
        compose.onNodeWithText("memo-two").assertIsDisplayed()
    }
}
