package io.github.slopcommunistcooperative.meowmos.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.ui.util.AutoFocusAndShowKeyboard
import io.github.slopcommunistcooperative.meowmos.ui.util.LocalContainerTransformScene
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackground
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackgroundDefaults
import io.github.slopcommunistcooperative.meowmos.ui.util.rememberSharedBackgroundEnterReveal

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KubusSearchButton(
    backgroundKey: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val searchShape = rememberPressedShape(
        interactionSource = interactionSource,
        shape = CircleShape,
        pressedCorner = CornerSize(12.dp),
    )
    Box(modifier.size(48.dp), contentAlignment = Alignment.Center) {
        SharedBackground(
            key = backgroundKey,
            shape = searchShape,
            color = KubusTheme.colors.cardSurface,
            modifier = Modifier.size(40.dp),
            spec = SharedBackgroundDefaults.TopBarSpec,
        ) {
            FilledIconButton(
                onClick = onClick,
                modifier = Modifier.size(40.dp),
                interactionSource = interactionSource,
                shapes = IconButtonDefaults.shapes(shape = searchShape),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = scheme.onSurface,
                ),
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.symbol_search),
                    contentDescription = stringResource(R.string.search),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KubusSearchBar(
    searchText: TextFieldState,
    onBack: () -> Unit,
    placeholder: String = stringResource(R.string.search),
    backgroundKey: Any? = null,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scheme = MaterialTheme.colorScheme
    val leadingInteractionSource = remember { MutableInteractionSource() }
    val trailingInteractionSource = remember { MutableInteractionSource() }
    val leadingPressed by leadingInteractionSource.collectIsPressedAsState()
    val trailingPressed by trailingInteractionSource.collectIsPressedAsState()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Dp>()
    val startCornerRadius by animateDpAsState(
        targetValue = if (leadingPressed) 18.dp else 26.dp,
        animationSpec = effectsSpec,
        label = "SearchBarStartCorner",
    )
    val endCornerRadius by animateDpAsState(
        targetValue = if (trailingPressed) 18.dp else 26.dp,
        animationSpec = effectsSpec,
        label = "SearchBarEndCorner",
    )
    val searchBarShape = remember(startCornerRadius, endCornerRadius) {
        RoundedCornerShape(
            topStart = startCornerRadius,
            bottomStart = startCornerRadius,
            topEnd = endCornerRadius,
            bottomEnd = endCornerRadius,
        )
    }
    Box(
        modifier = Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        SharedBackground(
            key = backgroundKey,
            shape = searchBarShape,
            color = scheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            isDestination = true,
            spec = SharedBackgroundDefaults.TopBarSpec,
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = searchBarShape,
                color = Color.Transparent,
                contentColor = scheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionIconButton(
                        label = stringResource(R.string.back),
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onBack()
                        },
                        interactionSource = leadingInteractionSource,
                    ) {
                        Icon(ImageVector.vectorResource(R.drawable.symbol_arrow_back), contentDescription = null)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (searchText.text.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            state = searchText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                            cursorBrush = SolidColor(scheme.primary),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            onKeyboardAction = { focusManager.clearFocus() },
                        )
                    }
                    if (searchText.text.isNotEmpty()) {
                        ActionIconButton(
                            label = stringResource(R.string.clear_search),
                            onClick = {
                                searchText.edit { replace(0, length, "") }
                                focusRequester.requestFocus()
                            },
                            interactionSource = trailingInteractionSource,
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_close), contentDescription = null)
                        }
                    }
                }
            }
        }
    }
    AutoFocusAndShowKeyboard(focusRequester)
}

@Composable
internal fun KubusSearchScaffold(
    searchText: TextFieldState,
    onBack: () -> Unit,
    backgroundKey: Any?,
    placeholder: String = stringResource(R.string.search),
    content: @Composable (PaddingValues) -> Unit,
) {
    val contentReveal = rememberSharedBackgroundEnterReveal(SharedBackgroundDefaults.TopBarSpec)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            KubusSearchBar(
                searchText = searchText,
                onBack = onBack,
                placeholder = placeholder,
                backgroundKey = backgroundKey,
            )
        },
    ) { innerPadding ->
        // Prevent search result items from matching source-page shared elements during the Search transition.
        CompositionLocalProvider(LocalContainerTransformScene provides null) {
            Box(Modifier.fillMaxSize().then(contentReveal)) {
                content(innerPadding)
            }
        }
    }
}
