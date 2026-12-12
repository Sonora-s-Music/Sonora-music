package moe.susil.sonora.ui.onboarding

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics

private const val NAME_LIMIT = 40

internal fun normalizeOnboardingName(name: String): String? = name.trim().takeIf { it.isNotEmpty() }

@Composable
internal fun rememberOnboardingReduceMotion(): Boolean {
    val appReduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    return appReduceMotion || systemAnimationsOff
}

/** Keeps the cue alive through the onboarding exit so it can finish fading. */
@Composable
internal fun rememberOnboardingWelcomeCueController(): OnboardingWelcomeCueController {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val cue = remember(context, scope) { OnboardingWelcomeCueController(context, scope) }
    LaunchedEffect(owner, cue) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                awaitCancellation()
            } finally {
                cue.stop()
            }
        }
    }
    DisposableEffect(cue) { onDispose { cue.stop() } }
    return cue
}

@Composable
internal fun OnboardingScreen(
    signedIn: Boolean,
    signInActive: Boolean,
    signInAccepted: Boolean,
    initialName: String,
    reduceMotion: Boolean,
    cue: OnboardingWelcomeCueController,
    onNameChosen: (String) -> Unit,
    onSignIn: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var welcomed by rememberSaveable { mutableStateOf(false) }
    var connectRequested by rememberSaveable { mutableStateOf(false) }
    var completing by rememberSaveable { mutableStateOf(false) }
    var completionDispatched by rememberSaveable { mutableStateOf(false) }
    var entrancePlayed by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf(initialName) }
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val lifecycle by owner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val finish by rememberUpdatedState(onFinish)
    val paperSound = remember { BoardingPaperSound() }
    val entrance = remember { Animatable(if (entrancePlayed || reduceMotion) 1f else 0f) }
    val tear = remember { Animatable(0f) }

    DisposableEffect(context, owner, reduceMotion) {
        if (!reduceMotion) paperSound.load(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) paperSound.stop()
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            paperSound.release()
        }
    }
    LaunchedEffect(owner, cue, welcomed) {
        if (!welcomed) owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            cue.prepare(AppSettings.onboardingWelcomeCuePlayed.value)
        }
    }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) entrance.snapTo(1f)
        else if (entrance.value < 1f) entrance.animateTo(1f, tween(480, easing = LinearOutSlowInEasing))
        entrancePlayed = true
    }

    fun completePass() {
        if (completing) return
        val environment = readWelcomeCueEnvironment(context, false, false)
        val tearAudible = shouldPlayOnboardingWelcomeCue(environment.copy(
            otherMusicActive = environment.otherMusicActive && !cue.isPlaying,
        ))
        cue.fadeOutAndStop()
        if (!reduceMotion && lifecycle.isAtLeast(Lifecycle.State.RESUMED)) {
            if (tearAudible) paperSound.play()
            haptics.play(Haptic.Tap)
        }
        completing = true
    }

    LaunchedEffect(signInActive, signInAccepted, connectRequested) {
        if (connectRequested && signInAccepted) completePass()
        else if (connectRequested && !signInActive) connectRequested = false
    }
    LaunchedEffect(completing, reduceMotion) {
        if (completing && !completionDispatched) {
            if (reduceMotion) tear.snapTo(1f)
            else tear.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
            completionDispatched = true
            finish()
        }
    }

    val backToName: () -> Unit = {
        if (!completing && !connectRequested && !signInActive) {
            cue.stop()
            welcomed = false
        }
    }
    BackHandler(enabled = welcomed && !signInActive, onBack = backToName)

    val advance: () -> Unit = advance@{
        if (welcomed) return@advance
        val chosen = normalizeOnboardingName(name) ?: return@advance
        if (lifecycle.isAtLeast(Lifecycle.State.RESUMED)) {
            cue.startOnce(
                alreadyPlayed = { AppSettings.onboardingWelcomeCuePlayed.value },
                onMarkPlayed = AppSettings::setOnboardingWelcomeCuePlayed,
            )
        }
        if (!reduceMotion) haptics.play(Haptic.Tap)
        focus.clearFocus()
        onNameChosen(chosen)
        welcomed = true
    }

    OnboardingConcertBackground(
        running = !reduceMotion && !completing && !signInActive && lifecycle.isAtLeast(Lifecycle.State.RESUMED),
        reduceMotion = reduceMotion,
        modifier = modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { focus.clearFocus() } },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            val maxScreenHeight = maxHeight
            val gutter = if (maxWidth < 360.dp) 16.dp else 24.dp
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxScreenHeight)
                    .padding(horizontal = gutter, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Column(
                    Modifier.widthIn(max = 440.dp).fillMaxWidth().graphicsLayer {
                        val intro = entrance.value
                        val exit = ((tear.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        alpha = intro * (1f - exit * 0.5f)
                        translationY = 28.dp.toPx() * (1f - intro)
                        scaleX = (0.97f + intro * 0.03f) * (1f - 0.03f * exit)
                        scaleY = scaleX
                    },
                ) {
                    AnimatedContent(
                        targetState = welcomed,
                        transitionSpec = {
                            if (reduceMotion) {
                                (EnterTransition.None togetherWith ExitTransition.None).using(null)
                            } else {
                                val direction = if (targetState) 1 else -1
                                val enterDelay = if (targetState) 105 else 50
                                val enter = fadeIn(tween(290, enterDelay)) +
                                    slideInVertically(tween(300, enterDelay)) { direction * with(density) { 16.dp.roundToPx() } }
                                val exit = fadeOut(tween(175)) +
                                    slideOutVertically(tween(175)) { -direction * with(density) { 14.dp.roundToPx() } }
                                (enter togetherWith exit).using(
                                    SizeTransform(clip = false) { _, _ -> tween(if (targetState) 360 else 325) },
                                )
                            }
                        },
                        label = "allAccessPassStep",
                    ) { showWelcome ->
                        AllAccessTicket(
                            welcome = showWelcome,
                            name = name,
                            signedIn = signedIn,
                            connecting = connectRequested || signInActive,
                            enabled = showWelcome == welcomed && !completing,
                            reduceMotion = reduceMotion,
                            tearProgress = { tear.value },
                            onNameChange = { if (!welcomed) name = it.take(NAME_LIMIT) },
                            onClaim = advance,
                            onBack = backToName,
                            onConnect = connect@{
                                if (connectRequested || signInActive || completing) return@connect
                                connectRequested = true
                                cue.fadeOutAndStop()
                                onSignIn()
                            },
                            onComplete = { if (!connectRequested && !signInActive) completePass() },
                        )
                    }
                }
                if (maxScreenHeight >= 720.dp) {
                    PassProgress(welcomed, reduceMotion, Modifier.graphicsLayer { alpha = 1f - tear.value })
                }
            }
        }
    }
}
