package moe.susil.sonora.ui.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import moe.susil.sonora.R
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.sharedui.resources.Res
import moe.susil.sonora.sharedui.resources.ic_google_g
import moe.susil.sonora.sharedui.resources.ic_logo
import moe.susil.sonora.sharedui.resources.ic_sonora_logo
import moe.susil.sonora.ui.icons.SonoraIcons
import moe.susil.sonora.ui.player.MESH_CYCLE_MILLIS
import moe.susil.sonora.ui.player.MeshGradientBackground
import moe.susil.sonora.ui.player.MeshPalette
import moe.susil.sonora.ui.player.WelcomeMeshPalettes
import moe.susil.sonora.ui.player.cyclingMeshPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

private const val INSTAGRAM_URL = "https://www.instagram.com/susil.archive_"
private const val UPI_ID = "iamsusil@fam"
private const val UPI_SUPPORT_URL =
    "upi://pay?pa=$UPI_ID&pn=Susil%20Kumar&am=&tn=Thank%20You%20so%20much%20for%20this%20support"

/**
 * The first-run pages: a name for Listen Together, a personal welcome with
 * Sonora's vinyl seal, then the optional YouTube sign-in.
 *
 * Shown once — to new installs and, because the flag it sets is new, to anyone
 * updating from a build without it. The sign-in page is skipped for an account
 * that is already signed in; asking somebody to connect what is connected
 * reads as the app having forgotten them.
 *
 * Always drawn dark, whatever the theme, for the same reason Replay is: the
 * mesh is colour, and white type is what sits on colour.
 */
@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    initialName: String,
    /** Saves the party name. Called on Next, before the second page. */
    onNameChosen: (String) -> Unit,
    /** Opens the Google sign-in. The caller finishes onboarding once it lands. */
    onSignIn: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableIntStateOf(PAGE_NAME) }
    var name by rememberSaveable { mutableStateOf(initialName) }
    // Survives rotation and a trip to the next page and back, so the stamp
    // punches once per first run rather than on every recomposition of the page.
    var stampPlayed by rememberSaveable { mutableStateOf(false) }
    var cuePlayedInSession by rememberSaveable { mutableStateOf(false) }
    val persistedCuePlayed by AppSettings.onboardingWelcomeCuePlayed.collectAsStateWithLifecycle()
    val isReturningUser = rememberSaveable {
        persistedCuePlayed || AppSettings.onboardingComplete.value || signedIn
    }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cueScope = rememberCoroutineScope()
    val cueController = remember(context, cueScope) {
        OnboardingWelcomeCueController(context.applicationContext, cueScope)
    }
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff
    val totalSteps = if (signedIn) 2 else 3

    DisposableEffect(cueController, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when {
                event == Lifecycle.Event.ON_RESUME && page == PAGE_NAME -> {
                    cueController.preload(cuePlayedInSession, persistedCuePlayed)
                }
                event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP -> cueController.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cueController.stop()
        }
    }
    LaunchedEffect(page, cueController, lifecycleOwner) {
        if (page == PAGE_NAME && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            cueController.preload(cuePlayedInSession, persistedCuePlayed)
        }
    }
    BackHandler(enabled = page != PAGE_NAME) {
        cueController.stop()
        page = if (page == PAGE_CONNECT) PAGE_WELCOME else PAGE_NAME
    }
    // "Sign in with Google" goes through the app's own sign-in WebView, raised
    // over this page; the account landing is what ends the welcome.
    LaunchedEffect(signedIn, page) {
        if (signedIn && page == PAGE_CONNECT) onFinish()
    }

    // The mesh never settles on one palette: each crossfade is as long as the
    // hold, so one runs straight into the next.
    val palette = cyclingMeshPalette(if (page == PAGE_CONNECT) ConnectPalettes else WelcomeMeshPalettes)

    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            // Swallows every touch the pages don't, so nothing reaches the app
            // laid out underneath — and a tap on the backdrop puts the keyboard
            // away, which is where a thumb goes to dismiss one.
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        MeshGradientBackground(
            palette = palette,
            trackKey = page,
            continuous = !reduceMotion,
            driftMillis = 6_000,
            colorFadeMillis = MESH_CYCLE_MILLIS,
        )
        // Deeper bottom scrim so cards, capsules and captions stay effortless to read
        // across every palette rotation.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.08f),
                        0.5f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.52f),
                    ),
                ),
        )

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(120)).togetherWith(fadeOut(tween(120)))
                } else {
                    val forward = targetState > initialState
                    val slide = tween<IntOffset>(420, easing = FastOutSlowInEasing)
                    (slideInHorizontally(slide) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(320, 80)))
                        .togetherWith(
                            slideOutHorizontally(slide) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200)),
                        )
                }
            },
            label = "onboardingPage",
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
        ) { shown ->
            OnboardingPage {
                when (shown) {
                    PAGE_NAME -> NamePage(
                        name = name,
                        totalSteps = totalSteps,
                        reduceMotion = reduceMotion,
                        onNameChange = { name = it.take(NAME_LIMIT) },
                        onNext = next@{
                            val chosen = name.trim()
                            if (chosen.isEmpty() || page != PAGE_NAME) return@next
                            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                                cueController.triggerOnce(cuePlayedInSession, persistedCuePlayed) {
                                    cuePlayedInSession = true
                                    AppSettings.setOnboardingWelcomeCuePlayed()
                                }
                            }
                            focusManager.clearFocus()
                            onNameChosen(chosen)
                            page = PAGE_WELCOME
                        },
                    )
                    PAGE_WELCOME -> WelcomePage(
                        name = name.trim(),
                        signedIn = signedIn,
                        isReturningUser = isReturningUser,
                        totalSteps = totalSteps,
                        stampPlayed = stampPlayed,
                        reduceMotion = reduceMotion,
                        onStampPlayed = { stampPlayed = true },
                        onStopWelcomeCue = cueController::stop,
                        onBack = {
                            cueController.stop()
                            page = PAGE_NAME
                        },
                        onContinue = {
                            if (signedIn) onFinish() else page = PAGE_CONNECT
                        },
                    )
                    else -> ConnectPage(
                        totalSteps = totalSteps,
                        reduceMotion = reduceMotion,
                        onBack = { page = PAGE_WELCOME },
                        onSignIn = onSignIn,
                        onSkip = onFinish,
                    )
                }
            }
        }
    }
}

/** The column every page is laid out in, capped so a tablet doesn't stretch it. */
@Composable
private fun OnboardingPage(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            content = content,
        )
    }
}

@Composable
private fun StepIndicator(
    currentStep: Int,
    totalSteps: Int,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val progressLabel = stringResource(R.string.onboarding_step_progress, currentStep + 1, totalSteps)
    Row(
        modifier = modifier.semantics { contentDescription = progressLabel },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalSteps) { index ->
            val active = index == currentStep
            val width by animateDpAsState(
                targetValue = if (active) 22.dp else 7.dp,
                animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(stiffness = 500f),
                label = "stepWidth",
            )
            val alpha by animateFloatAsState(
                targetValue = when {
                    active -> 1f
                    index < currentStep -> 0.65f
                    else -> 0.28f
                },
                animationSpec = tween(if (reduceMotion) 0 else 220),
                label = "stepAlpha",
            )
            Box(
                Modifier
                    .size(width = width, height = 7.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = alpha)),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.NamePage(
    name: String,
    totalSteps: Int,
    reduceMotion: Boolean,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    // With the keyboard up there is room for the title or the logo, not both;
    // the title is the one that says where you are.
    val keyboardUp = WindowInsets.isImeVisible
    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.weight(1f))
        StepIndicator(currentStep = PAGE_NAME, totalSteps = totalSteps, reduceMotion = reduceMotion)
    }
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(top = 16.dp, bottom = 12.dp),
    ) {
        AnimatedVisibility(
            visible = !keyboardUp,
            enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
            exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
        ) {
            Box(
                modifier = Modifier.padding(bottom = 14.dp).size(64.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_sonora_logo),
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                )
            }
        }
        Title(stringResource(R.string.onboarding_title))
        Spacer(Modifier.height(if (keyboardUp) 12.dp else 22.dp))
        val nameLabel = stringResource(R.string.onboarding_name_prompt)
        Text(
            text = nameLabel,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
        Spacer(Modifier.height(8.dp))
        NameField(
            value = name,
            label = nameLabel,
            onValueChange = onNameChange,
            onDone = {
                if (name.isNotBlank()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNext()
                }
            },
            reduceMotion = reduceMotion,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_name_footer),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.77f),
        )
    }
    PillButton(
        label = stringResource(R.string.onboarding_next),
        reduceMotion = reduceMotion,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onNext()
        },
        enabled = name.isNotBlank(),
        primary = true,
    )
    Spacer(Modifier.height(16.dp))
}

internal fun resolveWelcomeGreetingRes(
    hasName: Boolean,
    isReturningUser: Boolean,
): Int = when {
    isReturningUser && hasName -> R.string.onboarding_welcome_back_greeting
    isReturningUser -> R.string.onboarding_welcome_back_greeting_fallback
    hasName -> R.string.onboarding_welcome_greeting
    else -> R.string.onboarding_welcome_greeting_fallback
}

@Composable
private fun ColumnScope.WelcomePage(
    name: String,
    signedIn: Boolean,
    isReturningUser: Boolean,
    totalSteps: Int,
    stampPlayed: Boolean,
    reduceMotion: Boolean,
    onStampPlayed: () -> Unit,
    onStopWelcomeCue: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // Read once on entry: a page that has already played shows its settled state.
    val skipIntro = remember { stampPlayed }
    fun d(ms: Int) = if (skipIntro || reduceMotion) 0 else ms
    // Advancing to ConnectPage sends the seal flying toward the top-right corner
    // where it lands as LandedSeal instead of vanishing with the page.
    val scope = rememberCoroutineScope()
    val exit = remember { Animatable(0f) }
    var upiCopiedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(upiCopiedNotice) {
        if (!upiCopiedNotice) return@LaunchedEffect
        delay(2_800)
        upiCopiedNotice = false
    }

    Spacer(Modifier.height(14.dp))
    Box(Modifier.fillMaxWidth()) {
        BackButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        StepIndicator(
            currentStep = PAGE_WELCOME,
            totalSteps = totalSteps,
            reduceMotion = reduceMotion,
            modifier = Modifier.align(Alignment.Center),
        )
    }
    Spacer(Modifier.height(8.dp))

    BoxWithConstraints(
        Modifier
            .weight(1f)
            .fillMaxWidth(),
    ) {
        val availableHeight = maxHeight
        // Keep the vinyl stamp spacious on standard phones while guaranteeing it
        // never collapses or vanishes on compact viewports.
        val stampSize = minOf(
            204.dp,
            maxWidth * 0.62f,
            (availableHeight * 0.36f).coerceAtLeast(132.dp),
        )
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stampSize + 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                StampBanner(
                    diameter = stampSize,
                    skipIntro = skipIntro,
                    reduceMotion = reduceMotion,
                    onPunched = onStampPlayed,
                    exit = { exit.value },
                )
            }

            Column(Modifier.fillMaxWidth()) {
                val greetingRes = resolveWelcomeGreetingRes(
                    hasName = name.isNotBlank(),
                    isReturningUser = isReturningUser,
                )
                val greeting = if (name.isNotBlank()) {
                    stringResource(greetingRes, name)
                } else {
                    stringResource(greetingRes)
                }
                RevealText(
                    text = greeting,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 25.sp,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.5).sp,
                    ),
                    delayMillis = d(920),
                    reduceMotion = reduceMotion,
                    color = Color.White,
                )
                Spacer(Modifier.height(12.dp))

                RevealBlock(delayMillis = d(1120), reduceMotion = reduceMotion) {
                    DeveloperWelcomeCard(
                        upiCopiedNotice = upiCopiedNotice,
                        reduceMotion = reduceMotion,
                        onSupportClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val opened = runCatching { uriHandler.openUri(UPI_SUPPORT_URL) }.isSuccess
                            if (!opened) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Sonora UPI ID", UPI_ID))
                                upiCopiedNotice = true
                            }
                        },
                        onInstagramClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            runCatching { uriHandler.openUri(INSTAGRAM_URL) }
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    Spacer(Modifier.height(10.dp))
    PillButton(
        label = stringResource(
            if (signedIn) R.string.onboarding_start_listening else R.string.onboarding_next,
        ),
        reduceMotion = reduceMotion,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onStopWelcomeCue()
            if (reduceMotion || signedIn) {
                onContinue()
            } else if (!exit.isRunning && exit.value == 0f) {
                scope.launch {
                    exit.animateTo(1f, tween(320, easing = FastOutLinearInEasing))
                    onContinue()
                }
            }
        },
        primary = true,
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun DeveloperWelcomeCard(
    upiCopiedNotice: Boolean,
    reduceMotion: Boolean,
    onSupportClick: () -> Unit,
    onInstagramClick: () -> Unit,
) {
    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.11f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Image(
                painter = androidPainterResource(R.drawable.developer_avatar),
                contentDescription = stringResource(R.string.onboarding_welcome_developer_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.onboarding_welcome_developer_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.W700,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.onboarding_welcome_developer_role),
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.66f),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_intro),
            style = bodyStyle,
            color = Color.White.copy(alpha = 0.86f),
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CompactGlassPill(
                label = stringResource(R.string.onboarding_support_developer),
                onClick = onSupportClick,
                reduceMotion = reduceMotion,
                accent = Color(0xFFFFD54F).copy(alpha = 0.14f),
                borderTint = Color(0xFFFFD54F).copy(alpha = 0.34f),
                modifier = Modifier.weight(1f),
            )
            CompactGlassPill(
                label = stringResource(R.string.onboarding_follow_instagram),
                onClick = onInstagramClick,
                reduceMotion = reduceMotion,
                leading = {
                    Icon(
                        painter = androidPainterResource(R.drawable.ic_instagram),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
        AnimatedVisibility(
            visible = upiCopiedNotice,
            enter = if (reduceMotion) EnterTransition.None else fadeIn() + expandVertically(),
            exit = if (reduceMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
        ) {
            Text(
                text = stringResource(R.string.onboarding_upi_copied, UPI_ID),
                style = MaterialTheme.typography.labelMedium,
                fontSize = 12.sp,
                color = Color(0xFFFFE082),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun CompactGlassPill(
    label: String,
    onClick: () -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = Color.White.copy(alpha = 0.14f),
    borderTint: Color = Color.White.copy(alpha = 0.20f),
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && !reduceMotion) 0.96f else 1f,
        spring(stiffness = 900f),
        label = "miniPillScale",
    )
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(accent)
            .border(1.dp, borderTint, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.W600,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

private class Spark(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val kind: Int,
    val spin: Float,
    val color: Color,
)

private val SparkColors = listOf(
    Color.White,
    Color(0xFFFFD54F),
    Color(0xFFFF6E9C),
    Color(0xFF4DD0E1),
    Color(0xFFFF9100),
    Color(0xFFB388FF),
)

/**
 * The welcome seal is a vinyl record punched onto the page. It drops in
 * oversized and tilted, smacks down with a haptic thump, a flash, shockwave
 * rings, a squash-and-stretch and a burst of confetti and music notes, then
 * spins up like a record and settles into a slow drift with a rotating glare.
 * Tap it to punch it again.
 */
@Composable
private fun StampBanner(
    diameter: Dp,
    skipIntro: Boolean,
    reduceMotion: Boolean,
    onPunched: () -> Unit,
    exit: () -> Float = { 0f },
) {
    val k = (diameter.value / 220f).coerceAtLeast(0.1f)
    val scale = remember { Animatable(3.6f) }
    val alpha = remember { Animatable(0f) }
    val tilt = remember { Animatable(-24f) }
    val ring = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val pop = remember { Animatable(0f) }
    val squash = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val kick = remember { Animatable(0f) }
    var round by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer()
    val notes = remember(measurer) {
        listOf("♪", "♫").map { measurer.measure(it, TextStyle(fontSize = 22.sp)) }
    }
    val sparks = remember {
        val rnd = kotlin.random.Random(11)
        List(24) { i ->
            Spark(
                angle = (i / 24f) * 2f * PI.toFloat() + rnd.nextFloat() * 0.3f,
                speed = 0.9f + rnd.nextFloat() * 1.3f,
                size = 4f + rnd.nextFloat() * 5f,
                kind = i % 3,
                spin = rnd.nextFloat() * 720f - 360f,
                color = SparkColors[i % SparkColors.size],
            )
        }
    }
    val drift = if (reduceMotion) {
        0f
    } else {
        val infinite by rememberInfiniteTransition(label = "vinyl").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "drift",
        )
        infinite
    }

    LaunchedEffect(round, reduceMotion) {
        // Reduced motion, or a page that already played: show the settled seal.
        if (reduceMotion || (skipIntro && round == 0)) {
            scale.snapTo(1f); alpha.snapTo(1f); tilt.snapTo(-6f); pop.snapTo(1f)
            onPunched()
            return@LaunchedEffect
        }
        scale.snapTo(3.6f); alpha.snapTo(0f); tilt.snapTo(-24f); ring.snapTo(0f)
        shake.snapTo(0f); pop.snapTo(0f); squash.snapTo(0f); burst.snapTo(0f)
        flash.snapTo(0f); kick.snapTo(0f)
        delay(if (round == 0) 260 else 60)
        coroutineScope {
            launch { alpha.animateTo(1f, tween(80)) }
            launch { tilt.animateTo(-8f, tween(140, easing = FastOutLinearInEasing)) }
            scale.animateTo(1f, tween(140, easing = FastOutLinearInEasing))
            // PUNCH
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onPunched()
            launch { ring.animateTo(1f, tween(800, easing = LinearOutSlowInEasing)) }
            launch { burst.animateTo(1f, tween(1300, easing = LinearEasing)) }
            launch {
                flash.snapTo(1f)
                flash.animateTo(0f, tween(280))
            }
            launch {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(460, easing = LinearEasing))
            }
            launch {
                squash.snapTo(1f)
                squash.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = 380f))
            }
            launch { tilt.animateTo(-6f, spring(dampingRatio = 0.35f, stiffness = 300f)) }
            launch { kick.animateTo(900f, tween(1800, easing = LinearOutSlowInEasing)) }
            launch {
                delay(130)
                pop.animateTo(1f, spring(dampingRatio = 0.36f, stiffness = 320f))
            }
            launch {
                delay(260)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = sin(shake.value * 38f) * 16f * shake.value
                translationY = cos(shake.value * 31f) * 11f * shake.value
            }
            .drawBehind {
                val c = center
                val base = (diameter / 2).toPx().coerceAtLeast(1f)
                val f = flash.value
                if (f > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.6f * f), Color.Transparent),
                            center = c,
                            radius = base * 3.2f,
                        ),
                        radius = base * 3.2f,
                        center = c,
                    )
                }
                val r = ring.value
                if (r > 0f && r < 1f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f * (1f - r)),
                        radius = base + this.size.maxDimension * 0.6f * r,
                        center = c,
                        style = Stroke(width = 6.dp.toPx() * (1f - r) + 1f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.3f * (1f - r)),
                        radius = base + this.size.maxDimension * 0.45f * r,
                        center = c,
                        style = Stroke(width = 3.dp.toPx() * (1f - r) + 1f),
                    )
                    for (i in 0 until 18) {
                        val a = i * 2.0 * PI / 18
                        val dx = cos(a).toFloat()
                        val dy = sin(a).toFloat()
                        val inner = base + 8.dp.toPx() + 46.dp.toPx() * r
                        val outer = inner + 26.dp.toPx() * (1f - r)
                        drawLine(
                            color = Color.White.copy(alpha = 0.8f * (1f - r)),
                            start = Offset(c.x + dx * inner, c.y + dy * inner),
                            end = Offset(c.x + dx * outer, c.y + dy * outer),
                            strokeWidth = 3.dp.toPx(),
                        )
                    }
                }
                val t = burst.value
                if (t > 0f && t < 1f) {
                    val ease = 1f - (1f - t) * (1f - t) * (1f - t)
                    val fade = (1f - t * t).coerceIn(0f, 1f)
                    sparks.forEachIndexed { i, sp ->
                        val dist = base * 0.9f + sp.speed * base * 1.1f * ease
                        val pos = Offset(
                            c.x + cos(sp.angle) * dist,
                            c.y + sin(sp.angle) * dist + 220.dp.toPx() * t * t,
                        )
                        val u = sp.size * density
                        when (sp.kind) {
                            0 -> drawCircle(sp.color.copy(alpha = fade), radius = u * 0.7f, center = pos)
                            1 -> rotate(sp.spin * t, pos) {
                                drawRoundRect(
                                    color = sp.color.copy(alpha = fade),
                                    topLeft = Offset(pos.x - u, pos.y - u * 0.5f),
                                    size = Size(u * 2f, u),
                                    cornerRadius = CornerRadius(u * 0.4f),
                                )
                            }
                            else -> {
                                val layout = notes[i % 2]
                                rotate(sp.spin * t * 0.3f, pos) {
                                    drawText(
                                        textLayoutResult = layout,
                                        color = sp.color,
                                        topLeft = Offset(
                                            pos.x - layout.size.width / 2f,
                                            pos.y - layout.size.height / 2f,
                                        ),
                                        alpha = fade,
                                    )
                                }
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(diameter)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !reduceMotion,
                ) { round++ }
                .graphicsLayer {
                    val e = exit()
                    val shrink = 1f - 0.82f * e
                    scaleX = scale.value * (1f + 0.14f * squash.value) * shrink
                    scaleY = scale.value * (1f - 0.16f * squash.value) * shrink
                    // Up and to the right, toward where the badge lands.
                    translationX = e * diameter.toPx() * 0.95f
                    translationY = -e * diameter.toPx() * 0.85f
                    rotationZ = tilt.value + e * 55f
                    this.alpha = alpha.value * (1f - e * e)
                }
                .drawBehind {
                    val c = center
                    val rad = this.size.minDimension / 2f
                    // Subtle radial depth so the frosted disc reads like pressed vinyl.
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.16f),
                            0.55f to Color.White.copy(alpha = 0.08f),
                            1f to Color.White.copy(alpha = 0.14f),
                            center = c,
                            radius = rad,
                        ),
                        radius = rad,
                        center = c,
                    )
                    var g = rad * 0.24f
                    while (g < rad * 0.94f) {
                        drawCircle(Color.White.copy(alpha = 0.065f), radius = g, style = Stroke(0.9.dp.toPx()))
                        g += 4.5.dp.toPx()
                    }
                    // Center label ring.
                    drawCircle(
                        color = Color.White.copy(alpha = 0.18f),
                        radius = rad * 0.42f,
                        style = Stroke(1.dp.toPx()),
                    )
                    rotate(kick.value + drift, c) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.08f to Color.White.copy(alpha = 0.28f),
                                    0.16f to Color.Transparent,
                                    0.5f to Color.Transparent,
                                    0.58f to Color.White.copy(alpha = 0.22f),
                                    0.66f to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                                center = c,
                            ),
                            radius = rad * 0.97f,
                            center = c,
                        )
                    }
                }
                .border(4.5.dp, Color.White.copy(alpha = 0.95f), CircleShape)
                .padding(10.dp)
                .border(1.5.dp, Color.White.copy(alpha = 0.58f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Lock fontScale inside the circular vinyl seal so large system font sizes
            // never overflow or wrap the stamp typography.
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(currentDensity.density, fontScale = 1f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "★  ★  ★",
                        fontSize = (11 * k).sp,
                        color = Color.White.copy(alpha = 0.72f),
                        softWrap = false,
                    )
                    Spacer(Modifier.height((5 * k).dp))
                    Text(
                        text = stringResource(R.string.onboarding_stamp_welcome_to),
                        fontSize = (13.5f * k).sp,
                        fontWeight = FontWeight.W800,
                        letterSpacing = (3.8f * k).sp,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.onboarding_stamp_name),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = (20.5f * k).sp,
                                lineHeight = (24 * k).sp,
                                letterSpacing = (-0.5).sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.width((7 * k).dp))
                        Box(
                            modifier = Modifier
                                .size((30 * k).dp)
                                .graphicsLayer {
                                    scaleX = pop.value
                                    scaleY = pop.value
                                    this.alpha = pop.value.coerceIn(0f, 1f)
                                }
                                .padding((3 * k).dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.ic_sonora_logo),
                                contentDescription = stringResource(R.string.app_name),
                                colorFilter = ColorFilter.tint(Color.White),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The seal again, small, landing in the corner of the sign-in page with a bounce. */
@Composable
private fun LandedSeal(reduceMotion: Boolean) {
    val grow = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val spin = remember { Animatable(if (reduceMotion) -8f else 50f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            grow.snapTo(1f)
            spin.snapTo(-8f)
            return@LaunchedEffect
        }
        delay(200)
        coroutineScope {
            launch { spin.animateTo(-8f, spring(dampingRatio = 0.4f, stiffness = 260f)) }
            grow.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 380f))
        }
    }
    Box(
        Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = grow.value
                scaleY = grow.value
                rotationZ = spin.value
            }
            .background(Color.White.copy(alpha = 0.12f), CircleShape)
            .border(2.5.dp, Color.White.copy(alpha = 0.95f), CircleShape)
            .padding(5.dp)
            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_logo),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(width = 18.dp, height = 18.dp),
        )
    }
}

/** Fades up from below once the stamp has landed; no per-character typing. */
@Composable
private fun RevealText(
    text: String,
    style: TextStyle,
    delayMillis: Int,
    reduceMotion: Boolean,
    color: Color = Color.White.copy(alpha = 0.80f),
) {
    val progress = remember(text, reduceMotion) { Animatable(if (reduceMotion || delayMillis == 0) 1f else 0f) }
    LaunchedEffect(text, delayMillis, reduceMotion) {
        if (reduceMotion || delayMillis == 0) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        delay(delayMillis.toLong())
        progress.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
    }
    Text(
        text = text,
        style = style,
        color = color,
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 22.dp.toPx()
        },
    )
}

@Composable
private fun RevealBlock(
    delayMillis: Int,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val progress = remember(reduceMotion) { Animatable(if (reduceMotion || delayMillis == 0) 1f else 0f) }
    LaunchedEffect(delayMillis, reduceMotion) {
        if (reduceMotion || delayMillis == 0) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        delay(delayMillis.toLong())
        progress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 26.dp.toPx()
        },
    ) {
        content()
    }
}

@Composable
private fun ColumnScope.ConnectPage(
    totalSteps: Int,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onSkip: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Spacer(Modifier.height(14.dp))
    Box(Modifier.fillMaxWidth()) {
        BackButton(onBack, modifier = Modifier.align(Alignment.CenterStart))
        StepIndicator(
            currentStep = PAGE_CONNECT,
            totalSteps = totalSteps,
            reduceMotion = reduceMotion,
            modifier = Modifier.align(Alignment.Center),
        )
        Box(Modifier.align(Alignment.CenterEnd)) {
            LandedSeal(reduceMotion = reduceMotion)
        }
    }
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(top = 18.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Title(stringResource(R.string.onboarding_connect_title))
        Text(
            text = stringResource(R.string.onboarding_connect_body),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.80f),
        )
        val perksShape = RoundedCornerShape(20.dp)
        Column(
            modifier = Modifier.fillMaxWidth().clip(perksShape)
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), perksShape),
        ) {
            ConnectPerkRow(
                icon = SonoraIcons.Library,
                text = stringResource(R.string.onboarding_connect_perk_library),
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            ConnectPerkRow(
                icon = SonoraIcons.MusicNote,
                text = stringResource(R.string.onboarding_connect_perk_mixes),
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            ConnectPerkRow(
                icon = SonoraIcons.HeartFilled,
                text = stringResource(R.string.onboarding_connect_perk_party),
            )
        }
        Text(
            text = stringResource(R.string.onboarding_connect_footer),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.74f),
        )
    }

    PillButton(
        label = stringResource(R.string.onboarding_sign_in_google),
        reduceMotion = reduceMotion,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSignIn()
        },
        primary = true,
        leading = {
            Image(
                painter = painterResource(Res.drawable.ic_google_g),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
    )
    Spacer(Modifier.height(12.dp))
    PillButton(
        label = stringResource(R.string.onboarding_skip_sign_in),
        reduceMotion = reduceMotion,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSkip()
        },
        primary = false,
    )
    Spacer(Modifier.height(14.dp))
}

@Composable
private fun ConnectPerkRow(
    icon: ImageVector,
    text: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.W500,
            color = Color.White.copy(alpha = 0.90f),
        )
    }
}

/** Replay's heading, scaled up: the one line each page exists to say. */
@Composable
private fun Title(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = 38.sp,
            lineHeight = 42.sp,
            letterSpacing = (-1.1).sp,
        ),
        color = Color.White,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * The name, set in the heading's own face and weight so what you type reads
 * as part of the page rather than a form on top of it.
 */
@Composable
private fun NameField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    reduceMotion: Boolean,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = Color.White.copy(alpha = if (focused) 0.48f else 0.18f),
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "nameFieldBorder",
    )
    val fillColor by animateColorAsState(
        targetValue = Color.White.copy(alpha = if (focused) 0.19f else 0.13f),
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "nameFieldFill",
    )
    val style = MaterialTheme.typography.displayLarge.copy(
        fontSize = 25.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp,
        color = Color.White,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(CircleShape)
            .background(fillColor)
            .border(1.2.dp, borderColor, CircleShape)
            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = stringResource(R.string.onboarding_name_hint),
                    style = style,
                    color = Color.White.copy(alpha = 0.66f),
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { onDone() },
                    onDone = { onDone() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = label }
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        AnimatedVisibility(
            visible = value.isNotEmpty(),
            enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(140)),
            exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(120)),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.onboarding_clear_name),
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * A full-width capsule. Primary is white on the mesh, the way Apple Music's
 * own welcome sheet does it; secondary is the same shape in frosted white, so
 * the pair reads as a choice rather than a button and an afterthought.
 */
@Composable
private fun PillButton(
    label: String,
    onClick: () -> Unit,
    primary: Boolean,
    reduceMotion: Boolean,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && !reduceMotion) 0.97f else 1f,
        spring(stiffness = 900f),
        label = "pillScale",
    )
    val alpha by animateFloatAsState(if (enabled) 1f else 0.4f, tween(if (reduceMotion) 0 else 180), label = "pillAlpha")
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(CircleShape)
            .background(if (primary) Color.White else Color.White.copy(alpha = 0.16f))
            .then(
                if (primary) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 17.sp,
            fontWeight = FontWeight.W700,
            color = if (primary) Color.Black else Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = SonoraIcons.ChevronRight,
            contentDescription = stringResource(R.string.onboarding_back),
            tint = Color.White,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { scaleX = -1f },
        )
    }
}

private const val PAGE_NAME = 0
private const val PAGE_WELCOME = 1
private const val PAGE_CONNECT = 2

/** Long enough for a full name; the party server keeps the first 80. */
private const val NAME_LIMIT = 40

/** The account page keeps leaning into YouTube's red while it moves. */
private val ConnectPalettes = listOf(
    MeshPalette(listOf(Color(0xFFFF1E3C), Color(0xFFC2185B), Color(0xFFFF8F3D), Color(0xFF4A1C8C))),
    MeshPalette(listOf(Color(0xFFE53935), Color(0xFFFF6E40), Color(0xFFAD1457), Color(0xFF311B92))),
    MeshPalette(listOf(Color(0xFFFF3D00), Color(0xFFD81B60), Color(0xFF8E24AA), Color(0xFFB71C1C))),
    MeshPalette(listOf(Color(0xFFF50057), Color(0xFFFF9100), Color(0xFFC51162), Color(0xFF4527A0))),
)
