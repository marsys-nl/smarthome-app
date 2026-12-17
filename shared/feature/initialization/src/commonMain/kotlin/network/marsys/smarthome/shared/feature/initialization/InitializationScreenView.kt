package network.marsys.smarthome.shared.feature.initialization

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.style.ExperimentalFoundationStyleApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.ModalBottomSheetState
import com.composeunstyled.SheetDetent
import com.composeunstyled.rememberModalBottomSheetState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import network.marsys.smarthome.common.annotations.ExcludeFromCoverage
import network.marsys.smarthome.shared.feature.initialization.InitializationScreenState.Authenticate
import network.marsys.smarthome.shared.feature.initialization.InitializationScreenState.CheckSystemHealth
import network.marsys.smarthome.shared.feature.initialization.InitializationScreenState.DownloadConfiguration
import network.marsys.smarthome.shared.feature.initialization.InitializationScreenState.SynchronizeApplicationState
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.Res
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.initialization_reset_action
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.initialization_retry_action
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.initialization_step_authenticate
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.initialization_step_check_system_health
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.initialization_step_download_configuration
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.initialization_step_synchronize_state
import network.marsys.smarthome.shared.feature.initialization.initialization.generated.resources.initialization_title
import network.marsys.smarthome.shared.library.core.coroutines.collectEffectsWithLifecycle
import network.marsys.smarthome.shared.library.core.coroutines.produceStateWithLifecycle
import network.marsys.smarthome.shared.library.design.SmartHomeTheme
import network.marsys.smarthome.shared.library.design.ThemeSelection
import network.marsys.smarthome.shared.library.design.adaptive.Breakpoints
import network.marsys.smarthome.shared.library.design.annotation.PreviewFontScales
import network.marsys.smarthome.shared.library.design.annotation.PreviewLocales
import network.marsys.smarthome.shared.library.design.annotation.PreviewScreenSizes
import network.marsys.smarthome.shared.library.design.component.Button
import network.marsys.smarthome.shared.library.design.component.ButtonStyle
import network.marsys.smarthome.shared.library.design.component.Card
import network.marsys.smarthome.shared.library.design.component.CardColors
import network.marsys.smarthome.shared.library.design.component.CardDefaults
import network.marsys.smarthome.shared.library.design.component.Icon
import network.marsys.smarthome.shared.library.design.component.IconButton
import network.marsys.smarthome.shared.library.design.component.IconCard
import network.marsys.smarthome.shared.library.design.component.ModalBottomSheet
import network.marsys.smarthome.shared.library.design.component.Text
import network.marsys.smarthome.shared.library.design.icons.CircleCheck
import network.marsys.smarthome.shared.library.design.icons.CircleClose
import network.marsys.smarthome.shared.library.design.icons.HeartPulse
import network.marsys.smarthome.shared.library.design.icons.Icons
import network.marsys.smarthome.shared.library.design.icons.LoaderCircle
import network.marsys.smarthome.shared.library.design.icons.RefreshCw
import network.marsys.smarthome.shared.library.design.icons.Reset
import network.marsys.smarthome.shared.library.design.icons.Settings
import network.marsys.smarthome.shared.library.design.icons.ShieldCheck
import network.marsys.smarthome.shared.library.design.icons.TriangleAlert
import network.marsys.smarthome.shared.library.design.icons.Wifi
import network.marsys.smarthome.shared.library.design.theme.LocalTextStyle
import network.marsys.smarthome.shared.library.design.theme.ThemeSelectionPreviewParameterProvider
import network.marsys.smarthome.shared.library.design.theme.tokens.ColorKeyToken
import network.marsys.smarthome.shared.library.design.theme.tokens.components.CardTokens
import network.marsys.smarthome.shared.library.i18n.stringResource
import network.marsys.smarthome.shared.library.resources.SmartHomeRes
import network.marsys.smarthome.shared.library.resources.modal_cancel
import network.marsys.smarthome.shared.library.resources.reset_onboarding_modal_accept
import network.marsys.smarthome.shared.library.resources.reset_onboarding_modal_description
import network.marsys.smarthome.shared.library.resources.reset_onboarding_modal_title
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun InitializationScreenView(
    modifier: Modifier = Modifier,
    viewModel: InitializationViewModel = koinViewModel(),
    content: @Composable () -> Unit,
) {
    val modalBottomSheetState = rememberModalBottomSheetState(
        initialDetent = SheetDetent.Hidden,
        detents = listOf(
            SheetDetent.Hidden,
            ResetInitializationDetent,
        ),
    )

    val state = viewModel.produceStateWithLifecycle()
    viewModel.collectEffectsWithLifecycle { effect ->
        when (effect) {
            is InitializationScreenEffect.DisplayConfirmResetInitializationDialog ->
                modalBottomSheetState.animateTo(ResetInitializationDetent)
        }
    }

    InitializationScreenViewContent(
        state = state,
        onAction = viewModel.accept,
        modifier = modifier,
        modalBottomSheetState = modalBottomSheetState,
        content = content,
    )
}

private val ResetInitializationDetent = SheetDetent("ResetInitialization") { _, height -> height }

@Composable
fun InitializationScreenViewContent(
    state: InitializationScreenState,
    onAction: (InitializationScreenAction) -> Unit,
    modifier: Modifier = Modifier,
    modalBottomSheetState: ModalBottomSheetState = rememberModalBottomSheetState(
        initialDetent = SheetDetent.Hidden,
        detents = listOf(
            SheetDetent.Hidden,
            ResetInitializationDetent,
        ),
    ),
    content: @Composable () -> Unit,
) {
    when (state.current) {
        InitializationScreenState.Done ->
            content.invoke()

        else ->
            InitializationScreenViewInitialization(
                state = state,
                onAction = onAction,
                modalBottomSheetState = modalBottomSheetState,
                modifier = modifier,
            )
    }
}

@Composable
private fun InitializationScreenViewInitialization(
    state: InitializationScreenState,
    onAction: (InitializationScreenAction) -> Unit,
    modalBottomSheetState: ModalBottomSheetState,
    modifier: Modifier = Modifier,
) {
    val blurModifier = if (modalBottomSheetState.currentDetent != SheetDetent.Hidden) {
        Modifier.blur(4.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(blurModifier),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = Breakpoints.MEDIUM.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            InitializationScreenIcon(
                modifier = Modifier
                    .padding(bottom = 24.dp),
            )

            Text(
                text = stringResource(Res.string.initialization_title),
                modifier = Modifier
                    .padding(bottom = 8.dp),
                lineHeight = 32.sp,
                fontSize = 24.sp,
                fontWeight = FontWeight.W700,
            )

            Text(
                text = state.uri,
                modifier = Modifier
                    .padding(bottom = 8.dp),
                lineHeight = 20.sp,
                fontSize = 14.sp,
                color = SmartHomeTheme.colors[ColorKeyToken.TextSecondary],
            )

            InitializationScreenSteps(state = state)

            InitializationScreenActions(
                state = state,
                onAction = onAction,
            )
        }
    }

    ModalBottomSheet(
        state = modalBottomSheetState,
    ) {
        when (modalBottomSheetState.currentDetent) {
            ResetInitializationDetent -> ResetOnboardingModalBottomSheetContent(
                modalBottomSheetState = modalBottomSheetState,
                onAction = onAction,
            )

            else -> Unit
        }
    }
}

@Composable
private fun ResetOnboardingModalBottomSheetContent(
    modalBottomSheetState: ModalBottomSheetState,
    onAction: (InitializationScreenAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    @OptIn(ExperimentalFoundationStyleApi::class)
    Column(
        modifier = modifier
            .fillMaxWidth(),
    ) {
        IconCard(
            icon = Icons.TriangleAlert,
            size = 56.dp,
            modifier = Modifier
                .padding(bottom = 16.dp),
            colors = CardDefaults.colors(
                backgroundColor = SolidColor(SmartHomeTheme.colors[ColorKeyToken.BackgroundInfoPrimary]),
                contentColor = SmartHomeTheme.colors[ColorKeyToken.ForegroundInfoPrimary],
            ),
        )

        Text(
            text = stringResource(SmartHomeRes.string.reset_onboarding_modal_title),
            modifier = Modifier
                .padding(bottom = 8.dp),
            lineHeight = 28.sp,
            fontSize = 18.sp,
            fontWeight = FontWeight.W600,
            color = SmartHomeTheme.colors[ColorKeyToken.TextPrimary],
        )

        Text(
            text = stringResource(SmartHomeRes.string.reset_onboarding_modal_description),
            modifier = Modifier
                .padding(bottom = 24.dp),
            lineHeight = 20.sp,
            fontSize = 14.sp,
            color = SmartHomeTheme.colors[ColorKeyToken.TextSecondary],
        )

        ConfirmModalBottomSheetButtons(
            modalBottomSheetState = modalBottomSheetState,
        ) {
            Button(
                onClick = {
                    it.launch {
                        onAction.invoke(InitializationScreenAction.ConfirmResetInitialization)
                        modalBottomSheetState.animateTo(SheetDetent.Hidden)
                    }
                },
                style = ButtonStyle.info(),
                modifier = Modifier
                    .weight(1f),
            ) {
                Text(
                    text = stringResource(SmartHomeRes.string.reset_onboarding_modal_accept),
                )
            }
        }
    }
}

@Composable
private fun ConfirmModalBottomSheetButtons(
    modalBottomSheetState: ModalBottomSheetState,
    modifier: Modifier = Modifier,
    acceptButtonContent: @Composable (CoroutineScope) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()

    @OptIn(ExperimentalFoundationStyleApi::class)
    Row(
        modifier = modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(
            onClick = {
                coroutineScope.launch {
                    modalBottomSheetState.animateTo(SheetDetent.Hidden)
                }
            },
            style = ButtonStyle.secondary(),
            modifier = Modifier
                .weight(1f),
        ) {
            Text(
                text = stringResource(SmartHomeRes.string.modal_cancel),
            )
        }

        acceptButtonContent.invoke(coroutineScope)
    }
}

@Composable
internal fun InitializationScreenIcon(
    modifier: Modifier = Modifier,
) = Card(
    modifier = modifier,
    colors = CardDefaults.colors(
        backgroundColor = CardTokens.BackgroundColor,
        contentColor = SmartHomeTheme.colors[ColorKeyToken.ForegroundBrandPrimary],
    ),
) {
    Icon(
        icon = Icons.Wifi,
        modifier = Modifier
            .padding(20.dp),
        size = 40.dp,
    )
}

@Composable
private fun InitializationScreenActions(
    state: InitializationScreenState,
    onAction: (InitializationScreenAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isError = state.current is InitializationScreenState.Error

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        InitializationScreenRetryAction(
            onClick = {
                if (isError) {
                    onAction.invoke(InitializationScreenAction.RetryInitialization)
                }
            },
            modifier = Modifier
                .padding(top = 48.dp)
                .alpha(if (isError) 1f else 0f),
        )

        InitializationScreenResetAction(
            onClick = {
                if (isError) {
                    onAction.invoke(InitializationScreenAction.ResetInitialization)
                }
            },
            modifier = Modifier
                .padding(top = 16.dp)
                .alpha(if (isError) 1f else 0f),
        )
    }
}

@OptIn(ExperimentalFoundationStyleApi::class)
@Composable
private fun InitializationScreenRetryAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = IconButton(
    text = stringResource(Res.string.initialization_retry_action),
    icon = Icons.Reset,
    onClick = onClick,
    modifier = modifier,
    foregroundColor = SmartHomeTheme.colors[ColorKeyToken.TextPrimary],
    style = ButtonStyle.outlined(),
)

@OptIn(ExperimentalFoundationStyleApi::class)
@Composable
private fun InitializationScreenResetAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val skipConfigButtonStyle = if (!isPressed) {
        LocalTextStyle.current.copy(
            textDecoration = TextDecoration.Underline,
        )
    } else {
        LocalTextStyle.current
    }

    Button(
        onClick = onClick,
        modifier = modifier,
        style = ButtonStyle.text(
            pressedContent = SmartHomeTheme.colors[ColorKeyToken.TextPrimary],
        ),
    ) {
        Text(
            text = stringResource(Res.string.initialization_reset_action),
            style = skipConfigButtonStyle,
            lineHeight = 20.sp,
            fontSize = 14.sp,
            fontWeight = FontWeight.W500,
            color = SmartHomeTheme.colors[ColorKeyToken.TextSecondary],
        )
    }
}

@Composable
private fun InitializationScreenSteps(
    state: InitializationScreenState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(top = 48.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        listOf(
            Step(
                title = stringResource(Res.string.initialization_step_check_system_health),
                icon = Icons.HeartPulse,
                state = determineStepState(current = state.current, step = CheckSystemHealth.order),
            ),
            Step(
                title = stringResource(Res.string.initialization_step_download_configuration),
                icon = Icons.Settings,
                state = determineStepState(current = state.current, step = DownloadConfiguration.order),
            ),
            Step(
                title = stringResource(Res.string.initialization_step_authenticate),
                icon = Icons.ShieldCheck,
                state = determineStepState(current = state.current, step = Authenticate.order),
            ),
            Step(
                title = stringResource(Res.string.initialization_step_synchronize_state),
                icon = Icons.RefreshCw,
                state = determineStepState(current = state.current, step = SynchronizeApplicationState.order),
            ),
        ).forEach { step ->
            InitializationScreenStep(
                title = step.title,
                icon = step.icon,
                state = step.state,
            )
        }
    }
}

@Composable
private fun InitializationScreenStep(
    title: String,
    icon: ImageVector,
    state: StepState,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth(),
        colors = stepCardColors(state = state),
    ) {
        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IconCard(
                icon = icon,
                colors = stepIconCardColors(state = state),
            )

            Text(
                text = title,
                modifier = Modifier
                    .weight(1f),
                lineHeight = 20.sp,
                fontSize = 14.sp,
                fontWeight = FontWeight.W500,
                color = stepTitleColor(state = state),
            )

            InitializationScreenStepStateIcon(state = state)
        }
    }
}

@Composable
private fun InitializationScreenStepStateIcon(
    state: StepState,
    modifier: Modifier = Modifier,
) {
    if (state != StepState.Idle) {
        val transition = rememberInfiniteTransition("loading-indicator")

        val angle = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 700,
                    easing = LinearEasing,
                ),
            ),
        )

        Icon(
            icon = when (state) {
                StepState.Complete -> Icons.CircleCheck
                StepState.InProgress -> Icons.LoaderCircle
                StepState.Failed -> Icons.CircleClose
            },
            modifier = modifier
                .graphicsLayer {
                    if (state == StepState.InProgress) {
                        rotationZ = angle.value
                    }
                },
            size = 20.dp,
            tint = when (state) {
                StepState.Complete -> SmartHomeTheme.colors[ColorKeyToken.ForegroundSuccessPrimary]
                StepState.InProgress -> SmartHomeTheme.colors[ColorKeyToken.ForegroundWarningPrimary]
                StepState.Failed -> SmartHomeTheme.colors[ColorKeyToken.ForegroundErrorPrimary]
            },
        )
    }
}

@Composable
private fun stepCardColors(
    state: StepState,
): CardColors = CardDefaults.colors(
    backgroundColor = when (state) {
        StepState.InProgress -> CardTokens.BackgroundColor
        else -> SolidColor(SmartHomeTheme.colors[ColorKeyToken.BackgroundDisabledAlternative])
    },
)

@Composable
private fun stepIconCardColors(
    state: StepState,
): CardColors = CardDefaults.colors(
    backgroundColor = SolidColor(
        value = when (state) {
            StepState.Complete -> SmartHomeTheme.colors[ColorKeyToken.BackgroundSuccessSecondary]
            StepState.InProgress -> SmartHomeTheme.colors[ColorKeyToken.BackgroundWarningSecondary]
            StepState.Idle -> SmartHomeTheme.colors[ColorKeyToken.BackgroundTertiary]
            StepState.Failed -> SmartHomeTheme.colors[ColorKeyToken.BackgroundErrorSecondary]
        },
    ),
    contentColor = when (state) {
        StepState.Complete -> SmartHomeTheme.colors[ColorKeyToken.ForegroundSuccessPrimary]
        StepState.InProgress -> SmartHomeTheme.colors[ColorKeyToken.ForegroundWarningPrimary]
        StepState.Idle -> SmartHomeTheme.colors[ColorKeyToken.TextDisabled]
        StepState.Failed -> SmartHomeTheme.colors[ColorKeyToken.ForegroundErrorPrimary]
    },
)

@Composable
private fun stepTitleColor(
    state: StepState,
): Color = when (state) {
    StepState.Idle -> SmartHomeTheme.colors[ColorKeyToken.TextDisabled]
    StepState.Failed -> SmartHomeTheme.colors[ColorKeyToken.TextErrorPrimary]
    else -> SmartHomeTheme.colors[ColorKeyToken.TextPrimary]
}

@Stable
data class Step(
    val title: String,
    val icon: ImageVector,
    val state: StepState,
)

sealed interface StepState {
    data object Idle : StepState
    data object InProgress : StepState
    data object Complete : StepState
    data object Failed : StepState
}

@ExcludeFromCoverage(reason = "Private mapping function created for composables")
private fun determineStepState(current: InitializationScreenState.State, step: Int): StepState =
    when (current) {
        is InitializationScreenState.Complete, InitializationScreenState.Done ->
            StepState.Complete

        is InitializationScreenState.Step if current.order == step ->
            StepState.InProgress

        is InitializationScreenState.Step if current.order > step ->
            StepState.Complete

        is InitializationScreenState.Error if current.step.order == step ->
            StepState.Failed

        is InitializationScreenState.Error if current.step.order > step ->
            StepState.Complete

        else -> StepState.Idle
    }

@PreviewLocales
@PreviewFontScales
@PreviewScreenSizes
@Composable
private fun IdleInitializationScreenViewPreview(
    @PreviewParameter(ThemeSelectionPreviewParameterProvider::class) theme: ThemeSelection,
) {
    SmartHomeTheme(
        theme = theme,
    ) {
        InitializationScreenViewContent(
            state = InitializationPreviewData.idle,
            onAction = {},
            content = {},
        )
    }
}

@PreviewLocales
@PreviewFontScales
@PreviewScreenSizes
@Composable
private fun InProgressInitializationScreenViewPreview(
    @PreviewParameter(ThemeSelectionPreviewParameterProvider::class) theme: ThemeSelection,
) {
    SmartHomeTheme(
        theme = theme,
    ) {
        InitializationScreenViewContent(
            state = InitializationPreviewData.inProgress,
            onAction = {},
            content = {},
        )
    }
}

@PreviewLocales
@PreviewFontScales
@PreviewScreenSizes
@Composable
private fun FailedInitializationScreenViewPreview(
    @PreviewParameter(ThemeSelectionPreviewParameterProvider::class) theme: ThemeSelection,
) {
    SmartHomeTheme(
        theme = theme,
    ) {
        InitializationScreenViewContent(
            state = InitializationPreviewData.failed,
            onAction = {},
            content = {},
        )
    }
}

@PreviewLocales
@PreviewFontScales
@PreviewScreenSizes
@Composable
private fun SucceededInitializationScreenViewPreview(
    @PreviewParameter(ThemeSelectionPreviewParameterProvider::class) theme: ThemeSelection,
) {
    SmartHomeTheme(
        theme = theme,
    ) {
        InitializationScreenViewContent(
            state = InitializationPreviewData.succeeded,
            onAction = {},
            content = {},
        )
    }
}

private object InitializationPreviewData {
    val idle = object : InitializationScreenState {
        override val current: InitializationScreenState.State = InitializationScreenState.Idle
        override val uri: String = "https://thisisaverylongurlthatshouldstillwork.com"
    }

    val inProgress = object : InitializationScreenState {
        override val current: InitializationScreenState.State = DownloadConfiguration
        override val uri: String = "https://example.com"
    }

    val failed = object : InitializationScreenState {
        override val current: InitializationScreenState.State = InitializationScreenState.Error(
            step = DownloadConfiguration,
        )
        override val uri: String = "https://example.com"
    }

    val succeeded = object : InitializationScreenState {
        override val current: InitializationScreenState.State = InitializationScreenState.Complete
        override val uri: String = "https://example.com"
    }
}
