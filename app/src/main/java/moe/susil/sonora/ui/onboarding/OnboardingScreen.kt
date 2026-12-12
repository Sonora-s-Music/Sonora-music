package moe.susil.sonora.ui.onboarding

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation
import moe.susil.sonora.R
import moe.susil.sonora.data.settings.AppSettings
import moe.susil.sonora.sharedui.resources.Res
import moe.susil.sonora.sharedui.resources.ic_sonora_logo
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SonoraIcons
import moe.susil.sonora.ui.player.MeshGradientBackground
import moe.susil.sonora.ui.player.WelcomeMeshPalettes
import org.jetbrains.compose.resources.painterResource

private val BackdropShade = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.30f),
    0.5f to Color.Black.copy(alpha = 0.16f),
    1f to Color.Black.copy(alpha = 0.46f),
)
private val Paper = Color(0xFFF8F0E2)
private val Stub = Color(0xFFF0E0CC)
private val Ink = Color(0xFF251D1B)
private val SecondaryInk = Color(0xFF66534C)
private val Accent = Color(0xFF872C37)
private val TopCorners = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val BottomCorners = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private const val NAME_LIMIT = 40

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

/** Let an in-progress cue finish when the onboarding UI leaves the screen. */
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
    var name by rememberSaveable { mutableStateOf(initialName) }
    val returning = rememberSaveable { AppSettings.onboardingWelcomeCuePlayed.value || signedIn }
    val owner = LocalLifecycleOwner.current
    val focus = LocalFocusManager.current
    val haptics = rememberHaptics()
    val finish by rememberUpdatedState(onFinish)
    val turn = remember { Animatable(if (welcomed) 1f else 0f) }
    val stamp = remember { Animatable(if (welcomed) 1f else 0f) }

    LaunchedEffect(owner, cue, welcomed) {
        if (!welcomed) owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            cue.prepare(AppSettings.onboardingWelcomeCuePlayed.value)
        }
    }
    LaunchedEffect(welcomed, reduceMotion) {
        val target = if (welcomed) 1f else 0f
        if (reduceMotion) {
            turn.snapTo(target)
            stamp.snapTo(target)
        } else {
            if (welcomed && turn.value < 1f) stamp.snapTo(0f)
            turn.animateTo(target, tween(durationMillis = 560, easing = FastOutSlowInEasing))
            if (welcomed && stamp.value < 1f) {
                stamp.animateTo(1f, tween(durationMillis = 220, easing = LinearEasing))
            } else if (!welcomed) {
                stamp.snapTo(0f)
            }
        }
    }
    LaunchedEffect(signedIn, connectRequested) {
        if (signedIn && connectRequested) finish()
    }
    BackHandler(enabled = welcomed) {
        cue.stop()
        connectRequested = false
        welcomed = false
    }

    val advance = next@{
        val chosen = name.trim()
        if (chosen.isEmpty() || welcomed) return@next
        // Playback is started from the tap, independently of the animation.
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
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

    // Leave the initial stretch for the stub to tear before turning the pass.
    val flipFraction = remember(turn) {
        derivedStateOf { ((turn.value - 0.25f) / 0.75f).coerceIn(0f, 1f) }
    }
    val backFace by remember(flipFraction) { derivedStateOf { flipFraction.value >= 0.5f } }
    val reverse = if (reduceMotion) welcomed else backFace
    OnboardingBackdrop(
        welcomed = welcomed,
        reduceMotion = reduceMotion,
        modifier = modifier.pointerInput(Unit) { detectTapGestures { focus.clearFocus() } },
    ) {
        val availableHeight = maxHeight
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .heightIn(min = availableHeight).padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 440.dp).fillMaxWidth().graphicsLayer {
                    if (!reduceMotion) {
                        rotationY = 180f * flipFraction.value - if (reverse) 180f else 0f
                        cameraDistance = 26.dp.toPx()
                    }
                },
            ) {
                if (reverse) {
                    TicketBody {
                        WelcomeTicket(name.trim(), returning) { if (reduceMotion) 1f else stamp.value }
                    }
                    Perforation()
                    TicketStub {
                        if (!signedIn) {
                            TicketAction(
                                label = stringResource(R.string.onboarding_connect_music),
                                primary = true,
                                enabled = welcomed,
                                onClick = {
                                    connectRequested = true
                                    onSignIn()
                                },
                            )
                            TicketAction(
                                label = stringResource(R.string.onboarding_skip_sign_in),
                                primary = false,
                                enabled = welcomed,
                                onClick = onFinish,
                            )
                        } else {
                            TicketAction(
                                label = stringResource(R.string.onboarding_continue_home),
                                primary = true,
                                enabled = welcomed,
                                onClick = onFinish,
                            )
                        }
                    }
                } else {
                    TicketBody {
                        NameTicket(
                            name = name,
                            onNameChange = { if (!welcomed) name = it.take(NAME_LIMIT) },
                            onNext = advance,
                        )
                    }
                    Perforation()
                    TicketStub(
                        Modifier.graphicsLayer {
                            if (!reduceMotion) {
                                val tear = (turn.value / 0.5f).coerceIn(0f, 1f)
                                translationY = 25.dp.toPx() * tear
                                rotationZ = 3f * tear
                                alpha = 1f - tear
                            }
                        },
                    ) {
                        TicketAction(
                            label = stringResource(R.string.onboarding_boarding_next),
                            primary = true,
                            enabled = name.isNotBlank() && !welcomed,
                            onClick = advance,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingBackdrop(
    welcomed: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(Color.Black)) {
        MeshGradientBackground(
            palette = WelcomeMeshPalettes[if (welcomed) 1 else 0],
            modifier = Modifier.matchParentSize(),
            trackKey = welcomed,
            driftMillis = 10_000,
            colorFadeMillis = 3_000,
            animated = !reduceMotion,
        )
        Box(Modifier.matchParentSize().background(BackdropShade))
        BoxWithConstraints(
            Modifier.fillMaxSize().systemBarsPadding().imePadding(),
            content = content,
        )
    }
}

@Composable
private fun TicketBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(TopCorners).background(Paper).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@Composable
private fun TicketStub(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(BottomCorners).background(Stub)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
private fun Perforation() {
    Spacer(
        Modifier.fillMaxWidth().height(20.dp).drawWithCache {
            val y = size.height / 2f
            val notch = 9.dp.toPx()
            val cutouts = Path().apply {
                addOval(Rect(Offset(0f, y), notch))
                addOval(Rect(Offset(size.width, y), notch))
            }
            val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))
            val lineInset = notch + 5.dp.toPx()
            onDrawBehind {
                clipPath(cutouts, ClipOp.Difference) {
                    drawRect(Stub)
                    drawRect(Paper, size = Size(size.width, y))
                    drawLine(
                        color = SecondaryInk.copy(alpha = 0.52f),
                        start = Offset(lineInset, y),
                        end = Offset(size.width - lineInset, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash,
                    )
                }
            }
        },
    )
}

@Composable
private fun NameTicket(name: String, onNameChange: (String) -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(
            painter = painterResource(Res.drawable.ic_sonora_logo),
            contentDescription = null,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
        )
        Text(
            stringResource(R.string.onboarding_boarding_pass),
            color = Accent,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
    Text(
        stringResource(R.string.onboarding_title),
        color = Ink,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    val passengerLabel = stringResource(R.string.onboarding_passenger_name)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(passengerLabel, color = SecondaryInk, style = MaterialTheme.typography.labelLarge)
        val fieldShape = RoundedCornerShape(12.dp)
        val fieldStyle = MaterialTheme.typography.titleMedium.copy(color = Ink)
        BasicTextField(
            value = name,
            onValueChange = onNameChange,
            singleLine = true,
            textStyle = fieldStyle,
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() }, onDone = { onNext() }),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = passengerLabel },
            decorationBox = { field ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(fieldShape)
                        .background(Color.White.copy(alpha = 0.54f)).border(1.dp, Stub, fieldShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (name.isEmpty()) Text(
                        stringResource(R.string.onboarding_name_hint),
                        style = fieldStyle,
                        color = SecondaryInk,
                    )
                    field()
                }
            },
        )
        Text(
            stringResource(R.string.onboarding_name_footer),
            color = SecondaryInk,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

internal fun resolveWelcomeGreetingRes(hasName: Boolean, isReturningUser: Boolean): Int = when {
    isReturningUser && hasName -> R.string.onboarding_welcome_back_greeting
    isReturningUser -> R.string.onboarding_welcome_back_greeting_fallback
    hasName -> R.string.onboarding_welcome_greeting
    else -> R.string.onboarding_welcome_greeting_fallback
}

@Composable
private fun WelcomeTicket(name: String, returning: Boolean, stampProgress: () -> Float) {
    val greeting = resolveWelcomeGreetingRes(name.isNotBlank(), returning)
    Text(
        text = if (name.isNotBlank()) stringResource(greeting, name) else stringResource(greeting),
        color = Accent,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.5.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)
            .semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            }
            .graphicsLayer {
                val progress = stampProgress()
                val scale = if (progress < 0.55f) {
                    lerp(1.18f, 0.97f, progress / 0.55f)
                } else {
                    lerp(0.97f, 1f, (progress - 0.55f) / 0.45f)
                }
                scaleX = scale
                scaleY = scale
                alpha = (progress * 4f).coerceAtMost(1f)
                rotationZ = -4f + (1f - progress) * 3f
            }
            .drawBehind {
                val outerInset = 2.dp.toPx()
                val innerInset = 6.dp.toPx()
                drawRoundRect(
                    color = Accent.copy(alpha = 0.86f),
                    topLeft = Offset(outerInset, outerInset),
                    size = Size(size.width - 2 * outerInset, size.height - 2 * outerInset),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(2.dp.toPx()),
                )
                drawRoundRect(
                    color = Accent.copy(alpha = 0.54f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(size.width - 2 * innerInset, size.height - 2 * innerInset),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(1.dp.toPx()),
                )
                // Flecks of paper show through the ink along the outside edge.
                for (fleck in 0 until 14) {
                    val x = size.width * (0.08f + (fleck * 7 % 17) * 0.05f)
                    val y = if (fleck % 2 == 0) outerInset else size.height - outerInset
                    drawCircle(Paper.copy(alpha = 0.55f), (0.35f + fleck % 3 * 0.24f).dp.toPx(), Offset(x, y))
                }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Stub.copy(alpha = 0.56f)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = androidPainterResource(R.drawable.developer_avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(40.dp).clip(CircleShape),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.onboarding_welcome_developer_name),
                    color = Ink,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(R.string.onboarding_welcome_developer_role),
                    color = SecondaryInk,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Text(
            stringResource(R.string.onboarding_welcome_intro),
            color = Ink,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun TicketAction(label: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val fill = when {
        !primary -> Color.Transparent
        enabled -> Accent
        else -> Color(0xFFDBC8B8)
    }
    val color = if (primary && enabled) Color.White else Ink
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape).background(fill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                label,
                modifier = Modifier.weight(1f, fill = false),
                color = color,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            if (primary) Icon(SonoraIcons.ChevronRight, null, Modifier.size(18.dp), tint = color)
        }
    }
}
