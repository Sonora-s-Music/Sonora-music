@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package moe.susil.sonora.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource as androidPainterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import moe.susil.sonora.R
import moe.susil.sonora.sharedui.resources.Res
import moe.susil.sonora.sharedui.resources.ic_sonora_logo
import moe.susil.sonora.ui.haptics.Haptic
import moe.susil.sonora.ui.haptics.rememberHaptics
import moe.susil.sonora.ui.icons.SonoraIcons
import org.jetbrains.compose.resources.painterResource

private object PassColor {
    val Paper = Color(0xFFF6EFE2)
    val Stub = Color(0xFFEDDECA)
    val Field = Color(0xFFFAF7F0)
    val Ink = Color(0xFF241D19)
    val Secondary = Color(0xFF6D6056)
    val Muted = Color(0xFF77685D)
    val Burgundy = Color(0xFF862936)
    val DeepBurgundy = Color(0xFF641C2A)
    val Accent = Color(0xFFB99778)
    val Border = Color(0xFFDED0BF)
    val Perforation = Color(0xFFB9A794)
    val DisabledFill = Color(0xFFD8C8B8)
    val DisabledText = Color(0xFF786B60)
    val ButtonText = Color(0xFFFFF8F0)
}

private val TopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val StubShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private val FieldShape = RoundedCornerShape(14.dp)
private val ButtonShape = RoundedCornerShape(16.dp)
private val InterfaceFont = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map {
        Font(R.font.pass_manrope, weight = it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    },
)
private val DisplayFont = FontFamily(
    Font(R.font.pass_playfair, weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))),
)
private val MetadataFont = FontFamily(Font(R.font.pass_space_mono, FontWeight.Bold))

private fun uiStyle(size: Int, weight: FontWeight = FontWeight.Normal, lineHeight: Int = size + 5) =
    TextStyle(fontFamily = InterfaceFont, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)

private fun metadataStyle(size: Int) = TextStyle(
    fontFamily = MetadataFont, fontWeight = FontWeight.Bold,
    fontSize = size.sp, lineHeight = (size + 4).sp, letterSpacing = 0.75.sp,
)

@Composable
internal fun OnboardingConcertBackground(
    running: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (isActive) {
            phase.animateTo(1f, tween((28_000 * (1f - phase.value)).roundToInt(), easing = LinearEasing))
            phase.snapTo(0f)
        }
    }
    Box(modifier.drawWithCache {
        val base = Brush.verticalGradient(listOf(Color(0xFF17121C), Color(0xFF210D42), Color(0xFF17121C)))
        val radius = size.maxDimension.coerceAtLeast(1f)
        fun light(color: Long, x: Float, y: Float) = Brush.radialGradient(
            listOf(Color(color), Color(color).copy(alpha = 0f)),
            center = Offset(size.width * x, size.height * y),
            radius = radius * 0.72f,
        )
        val plum = light(0xFF3D1454, 0.86f, 0.21f)
        val burgundy = light(0xFF580D24, 0.15f, 0.25f)
        val amber = light(0xFF713A20, 0.84f, 0.73f)
        val cherry = light(0xFF38091E, 0.24f, 0.82f)
        onDrawBehind {
            val orbit = if (reduceMotion) 0.0 else phase.value * 2.0 * PI
            drawRect(base)
            drawRect(plum, alpha = 0.67f + 0.15f * cos(orbit).toFloat())
            drawRect(burgundy, alpha = 0.62f + 0.17f * cos(orbit + PI / 2).toFloat())
            drawRect(amber, alpha = 0.36f + 0.12f * cos(orbit + PI).toFloat())
            drawRect(cherry, alpha = 0.72f)
        }
    }) { content() }
}

@Composable
internal fun AllAccessTicket(
    welcome: Boolean,
    name: String,
    signedIn: Boolean,
    connecting: Boolean,
    enabled: Boolean,
    reduceMotion: Boolean,
    tearProgress: () -> Float,
    onNameChange: (String) -> Unit,
    onClaim: () -> Unit,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onComplete: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().shadow(3.dp, TopShape).clip(TopShape)
                .background(PassColor.Paper).paperGrain().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp),
        ) {
            TicketHeader(welcome, enabled && !connecting, onBack)
            if (welcome) {
                AccessGrantedContent(name.trim(), reduceMotion)
            } else {
                ListenerNameContent(name, enabled, reduceMotion, onNameChange, onClaim)
                DecorativeWaveform()
            }
        }
        TicketPerforation(tearProgress)
        Column(
            Modifier.fillMaxWidth().graphicsLayer {
                val separation = ((tearProgress() - 0.15f) / 0.85f).coerceIn(0f, 1f)
                translationY = 44.dp.toPx() * separation
                rotationZ = 3f * separation
                alpha = 1f - separation
            }.clip(StubShape).background(PassColor.Stub).paperGrain()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!welcome) {
                TicketAction(stringResource(R.string.pass_claim), enabled && name.isNotBlank(), reduceMotion, onClaim)
            } else if (signedIn && !connecting) {
                TicketAction(stringResource(R.string.pass_start), enabled, reduceMotion, onComplete)
            } else {
                TicketAction(
                    stringResource(R.string.onboarding_connect_music), enabled && !connecting,
                    reduceMotion, onConnect, provider = true, loading = connecting,
                )
                TicketAction(
                    stringResource(R.string.pass_start), enabled && !connecting, reduceMotion, onComplete,
                    primary = false,
                )
                Text(
                    stringResource(R.string.pass_optional), style = uiStyle(12), color = PassColor.Secondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun Modifier.paperGrain() = drawWithCache {
    val grain = Path()
    // One deterministic texture per measured ticket surface.
    repeat(380) { index ->
        val x = ((index * 863 + 27) % 997) / 997f * size.width
        val y = ((index * 571 + 91) % 991) / 991f * size.height
        val radius = (0.38f + (index % 4) * 0.13f).dp.toPx()
        grain.addOval(Rect(Offset(x, y), radius))
    }
    onDrawBehind { drawPath(grain, PassColor.Ink.copy(alpha = 0.035f)) }
}

@Composable
private fun TicketHeader(welcome: Boolean, backEnabled: Boolean, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(painterResource(Res.drawable.ic_sonora_logo), null, Modifier.size(46.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.pass_wordmark), style = uiStyle(20, FontWeight.ExtraBold), color = PassColor.Ink)
            Text(stringResource(R.string.pass_access), style = metadataStyle(10), color = PassColor.Burgundy)
        }
        Column(horizontalAlignment = Alignment.End) {
            val stepDescription = stringResource(R.string.pass_step_description, if (welcome) 2 else 1)
            Text(
                stringResource(if (welcome) R.string.pass_step_two else R.string.pass_step_one),
                modifier = Modifier.clearAndSetSemantics { contentDescription = stepDescription },
                style = metadataStyle(11), color = PassColor.Secondary,
            )
            if (welcome) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(
                        enabled = backEnabled, role = Role.Button, onClick = onBack,
                    ),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        stringResource(R.string.pass_edit_name),
                        tint = PassColor.Burgundy, modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ListenerNameContent(
    name: String,
    enabled: Boolean,
    reduceMotion: Boolean,
    onNameChange: (String) -> Unit,
    onClaim: () -> Unit,
) {
    Text(
        stringResource(R.string.pass_claim_headline),
        style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 38.sp),
        color = PassColor.Ink,
        modifier = Modifier.semantics { heading() },
    )
    var focused by remember { mutableStateOf(false) }
    val border by animateColorAsState(
        if (focused) PassColor.Burgundy else PassColor.Border,
        if (reduceMotion) snap() else tween(165), label = "passInputBorder",
    )
    val label = stringResource(R.string.pass_name_label)
    val inputStyle = uiStyle(18, FontWeight.Medium).copy(color = PassColor.Ink)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = uiStyle(13, FontWeight.SemiBold).copy(letterSpacing = 0.8.sp),
            color = if (focused) PassColor.Burgundy else PassColor.Secondary)
        BasicTextField(
            value = name, onValueChange = onNameChange, enabled = enabled, singleLine = true,
            textStyle = inputStyle, cursorBrush = SolidColor(PassColor.Burgundy),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false, imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onNext = { onClaim() }, onDone = { onClaim() }),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = label },
            decorationBox = { field ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(FieldShape)
                        .background(PassColor.Field).border(1.dp, border, FieldShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (name.isEmpty()) {
                        Text(stringResource(R.string.pass_name_placeholder), style = inputStyle, color = PassColor.Muted)
                    }
                    field()
                }
            },
        )
        Text(stringResource(R.string.pass_name_help), style = uiStyle(13), color = PassColor.Secondary)
    }
}

@Composable
private fun ColumnScope.AccessGrantedContent(name: String, reduceMotion: Boolean) {
    AccessGrantedStamp(reduceMotion, Modifier.align(Alignment.CenterHorizontally))
    Column(Modifier.semantics(mergeDescendants = true) { heading(); liveRegion = LiveRegionMode.Polite }) {
        val fontSize = if (name.length > 26) 31 else 38
        val style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold,
            fontSize = fontSize.sp, lineHeight = (fontSize + 5).sp)
        Text(
            stringResource(if (name.isBlank()) R.string.pass_welcome_fallback else R.string.pass_welcome_prefix),
            style = style, color = PassColor.Ink,
        )
        if (name.isNotBlank()) Text(stringResource(R.string.pass_welcome_name, name), style = style, color = PassColor.Burgundy)
    }
    Text(stringResource(R.string.pass_welcome_subtitle), style = uiStyle(14, FontWeight.Medium), color = PassColor.Secondary)
    CreatorNote(reduceMotion)
}

@Composable
private fun AccessGrantedStamp(reduceMotion: Boolean, modifier: Modifier) {
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val playedOnEntry = remember { !reduceMotion }
    val haptics = rememberHaptics()
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) progress.snapTo(1f)
        else if (playedOnEntry && progress.value < 1f) {
            delay(105)
            progress.animateTo(1f, tween(270))
            haptics.play(Haptic.Tap)
        }
    }
    Row(
        modifier.graphicsLayer {
            val phase = progress.value
            val impact = if (phase < 0.8f) 1.2f - 0.23f * (phase / 0.8f)
                else 0.97f + 0.03f * ((phase - 0.8f) / 0.2f)
            scaleX = impact
            scaleY = impact
            alpha = phase
            rotationZ = -12f + 6f * phase
        }.border(1.5.dp, PassColor.Burgundy.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.pass_granted), style = metadataStyle(12), color = PassColor.Burgundy)
        Icon(SonoraIcons.Check, null, tint = PassColor.Burgundy, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun CreatorNote(reduceMotion: Boolean) {
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) progress.snapTo(1f)
        else if (progress.value < 1f) progress.animateTo(1f, tween(250, 175))
    }
    Column(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = progress.value
            translationY = 7.dp.toPx() * (1f - progress.value)
        }.drawWithCache {
            val start = 2.dp.toPx()
            onDrawBehind {
                drawLine(PassColor.Accent.copy(alpha = 0.75f), Offset(start, start),
                    Offset(start, size.height - start), 1.dp.toPx())
            }
        }.padding(start = 13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(stringResource(R.string.pass_creator_label), style = uiStyle(11, FontWeight.SemiBold).copy(letterSpacing = 0.65.sp),
            color = PassColor.Burgundy)
        Text(stringResource(R.string.pass_creator_note), style = uiStyle(14, FontWeight.Medium, 20), color = PassColor.Ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(
                androidPainterResource(R.drawable.developer_avatar), null,
                Modifier.size(40.dp).clip(CircleShape), contentScale = ContentScale.Crop,
            )
            Column {
                Text(stringResource(R.string.onboarding_welcome_developer_name), style = uiStyle(15, FontWeight.Bold),
                    color = PassColor.Ink)
                Text(stringResource(R.string.onboarding_welcome_developer_role), style = uiStyle(12, FontWeight.Medium),
                    color = PassColor.Secondary)
            }
        }
    }
}

private val Waveform = intArrayOf(3, 4, 6, 9, 5, 11, 15, 8, 5, 12, 17, 21, 16, 9, 5, 12, 18, 14, 7, 12, 19, 14, 7, 4, 8, 6, 4, 3)

@Composable
private fun DecorativeWaveform() {
    Spacer(Modifier.fillMaxWidth().height(22.dp).drawWithCache {
        val pitch = size.width / Waveform.size
        val stroke = (pitch * 0.28f).coerceAtMost(2.dp.toPx())
        onDrawBehind {
            Waveform.forEachIndexed { index, height ->
                val x = (index + 0.5f) * pitch
                val half = height.dp.toPx() / 2f
                drawLine(
                    PassColor.Burgundy.copy(alpha = 0.22f),
                    Offset(x, center.y - half), Offset(x, center.y + half), stroke, StrokeCap.Round,
                )
            }
        }
    })
}

@Composable
private fun TicketPerforation(tearProgress: () -> Float) {
    Spacer(Modifier.fillMaxWidth().height(22.dp).drawWithCache {
        val y = size.height / 2f
        val notch = 10.dp.toPx()
        val holes = Path().apply {
            addOval(Rect(Offset(0f, y), notch))
            addOval(Rect(Offset(size.width, y), notch))
        }
        val inset = notch + 5.dp.toPx()
        val dashes = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))
        onDrawBehind {
            val tear = tearProgress()
            val highlight = (tear / 0.15f).coerceIn(0f, 1f)
            val separation = ((tear - 0.15f) / 0.85f).coerceIn(0f, 1f)
            clipPath(holes, ClipOp.Difference) {
                drawRect(PassColor.Stub, alpha = 1f - separation)
                drawRect(PassColor.Paper, size = Size(size.width, y))
                drawLine(
                    lerp(PassColor.Perforation, PassColor.Burgundy, highlight),
                    Offset(inset, y), Offset(size.width - inset, y),
                    strokeWidth = (1f + highlight * 0.45f).dp.toPx(), pathEffect = dashes,
                )
            }
        }
    })
}

@Composable
private fun TicketAction(
    label: String,
    enabled: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    primary: Boolean = true,
    provider: Boolean = false,
    loading: Boolean = false,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (primary && pressed) 0.98f else 1f,
        if (reduceMotion) snap() else tween(if (pressed) 90 else 140), label = "passPress",
    )
    val fill by animateColorAsState(
        when {
            !primary -> Color.Transparent
            !enabled && !loading -> PassColor.DisabledFill
            pressed -> PassColor.DeepBurgundy
            else -> PassColor.Burgundy
        },
        if (reduceMotion) snap() else tween(220), label = "passButtonFill",
    )
    val ink by animateColorAsState(
        if (!primary) PassColor.Burgundy else if (enabled || loading) PassColor.ButtonText else PassColor.DisabledText,
        if (reduceMotion) snap() else tween(220), label = "passButtonInk",
    )
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (primary) 55.dp else 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(ButtonShape).background(fill)
            .clickable(enabled = enabled && !loading, interactionSource = interactions,
                indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(17.dp), color = ink, strokeWidth = 2.dp)
        } else if (provider) {
            Icon(androidPainterResource(R.drawable.ic_onboarding_youtube_music), null, Modifier.size(20.dp), tint = ink)
        }
        Text(label, Modifier.weight(1f, fill = false),
            style = uiStyle(if (primary) 15 else 14, if (primary) FontWeight.Bold else FontWeight.SemiBold),
            color = ink, textAlign = TextAlign.Center)
        if (primary && !loading) ActionIcon(Icons.AutoMirrored.Rounded.ArrowForward, ink)
    }
}

@Composable
private fun ActionIcon(icon: ImageVector, color: Color) {
    Icon(icon, null, Modifier.size(20.dp), tint = color)
}

@Composable
internal fun PassProgress(welcome: Boolean, reduceMotion: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(2) { index ->
            val active = welcome == (index == 1)
            val width by animateDpAsState(if (active) 20.dp else 6.dp,
                if (reduceMotion) snap() else tween(250), label = "passStepWidth")
            val color by animateColorAsState(if (active) PassColor.Paper else PassColor.Paper.copy(alpha = 0.30f),
                if (reduceMotion) snap() else tween(250), label = "passStepColor")
            Spacer(Modifier.width(width).height(6.dp).background(color, CircleShape))
        }
    }
}
