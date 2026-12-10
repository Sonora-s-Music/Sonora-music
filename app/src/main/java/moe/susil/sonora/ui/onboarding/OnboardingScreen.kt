package moe.susil.sonora.ui.onboarding

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import moe.susil.sonora.R
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.sharedui.resources.Res
import moe.susil.sonora.sharedui.resources.ic_google_g
import moe.susil.sonora.sharedui.resources.ic_sonora_logo
import moe.susil.sonora.ui.player.MESH_CYCLE_MILLIS
import moe.susil.sonora.ui.player.MeshGradientBackground
import moe.susil.sonora.ui.player.WelcomeMeshPalettes
import moe.susil.sonora.ui.player.cyclingMeshPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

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

@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    initialName: String,
    reduceMotion: Boolean,
    onSignIn: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var stampPlayed by rememberSaveable { mutableStateOf(false) }
    var signInRequested by rememberSaveable { mutableStateOf(false) }
    val isReturningUser = rememberSaveable { signedIn }
    var nameInput by rememberSaveable { mutableStateOf(initialName) }
    var nameSubmitted by rememberSaveable { mutableStateOf(false) }
    val name = nameInput.trim()
    val focusManager = LocalFocusManager.current
    val continueToWelcome: () -> Unit = {
        if (name.isNotEmpty()) {
            focusManager.clearFocus()
            nameSubmitted = true
        }
    }
    val greeting = resolveWelcomeGreetingRes(name.isNotEmpty(), isReturningUser)

    val appContext = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val cueScope = rememberCoroutineScope()
    val cueController = remember(appContext, cueScope) { OnboardingWelcomeCueController(appContext, cueScope) }
    LaunchedEffect(cueController, lifecycleOwner, nameSubmitted) {
        if (!nameSubmitted) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                cueController.startOnce(
                    alreadyPlayed = { AppSettings.onboardingWelcomeCuePlayed.value },
                    onMarkPlayed = AppSettings::setOnboardingWelcomeCuePlayed,
                )
                awaitCancellation()
            } finally {
                cueController.stop()
            }
        }
    }
    LaunchedEffect(signedIn, signInRequested) {
        if (signedIn && signInRequested) onFinish()
    }

    val palette = cyclingMeshPalette(WelcomeMeshPalettes, running = !reduceMotion)
    Box(
        modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center,
    ) {
        MeshGradientBackground(
            palette = palette,
            trackKey = "onboarding",
            continuous = !reduceMotion,
            animated = !reduceMotion,
            driftMillis = 6_000,
            colorFadeMillis = MESH_CYCLE_MILLIS,
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.18f),
                    1f to Color.Black.copy(alpha = 0.55f),
                ),
            ),
        )
        BoxWithConstraints(
            modifier = Modifier.systemBarsPadding().imePadding().widthIn(max = 480.dp)
                .fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val diameter = minOf(204.dp, maxWidth * 0.65f, (maxHeight * 0.36f).coerceAtLeast(112.dp))
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!nameSubmitted) {
                    Text(
                        text = stringResource(R.string.onboarding_name_prompt),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(40) },
                        label = { Text(stringResource(R.string.onboarding_name_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { continueToWelcome() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color.White,
                            unfocusedLabelColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.6f),
                            cursorColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PillButton(
                        label = stringResource(R.string.onboarding_next),
                        primary = true,
                        reduceMotion = reduceMotion,
                        enabled = name.isNotEmpty(),
                        onClick = continueToWelcome,
                    )
                    return@Column
                }
                Box(Modifier.fillMaxWidth().height(diameter + 12.dp), contentAlignment = Alignment.Center) {
                    StampBanner(
                        diameter = diameter,
                        skipIntro = stampPlayed,
                        reduceMotion = reduceMotion,
                        onPunched = { stampPlayed = true },
                    )
                }
                Text(
                    text = if (name.isEmpty()) stringResource(greeting) else stringResource(greeting, name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                if (!signedIn) {
                    Text(
                        text = stringResource(R.string.onboarding_youtube_optional),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                    )
                }
                PillButton(
                    label = stringResource(R.string.onboarding_start_listening),
                    primary = true,
                    reduceMotion = reduceMotion,
                    onClick = {
                        cueController.stop()
                        onFinish()
                    },
                )
                if (!signedIn) {
                    PillButton(
                        label = stringResource(R.string.onboarding_connect_music),
                        primary = false,
                        reduceMotion = reduceMotion,
                        onClick = {
                            cueController.stop()
                            signInRequested = true
                            onSignIn()
                        },
                        leading = {
                            Image(
                                painter = painterResource(Res.drawable.ic_google_g),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }
            }
        }
    }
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
) {
    val tapLabel = stringResource(R.string.onboarding_replay_vinyl)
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
                    role = Role.Button,
                    enabled = !reduceMotion,
                    onClickLabel = tapLabel,
                ) { round++ }
                .graphicsLayer {
                    scaleX = scale.value * (1f + 0.14f * squash.value)
                    scaleY = scale.value * (1f - 0.16f * squash.value)
                    rotationZ = tilt.value
                    this.alpha = alpha.value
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
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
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
