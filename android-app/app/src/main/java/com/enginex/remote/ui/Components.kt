package com.enginex.remote.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enginex.remote.data.AutoMixState
import com.enginex.remote.data.DeckState
import kotlin.math.*

fun formatTimeMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = (ms / 1000L).toInt()
    return "${totalSec / 60}:%02d".format(totalSec % 60)
}

fun formatTimeSec(sec: Int): String {
    if (sec <= 0) return ""
    return "${sec / 60}:%02d".format(sec % 60)
}

/**
 * Sculpted Denon hardware chassis surface with brushed depth, 1dp hairline steel rim,
 * and optional top LED accent bar.
 */
@Composable
fun DenonPanel(
    modifier: Modifier = Modifier,
    ledColor: Color? = null,
    ledActive: Boolean = false,
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(13.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val borderCol by animateColorAsState(
        targetValue = if (ledActive && ledColor != null) ledColor.copy(alpha = 0.55f) else BoothColors.Border,
        animationSpec = tween(220),
        label = "panelBorder"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF151921), Color(0xFF0E1116))
                )
            )
            .border(1.dp, borderCol, RoundedCornerShape(cornerRadius))
    ) {
        if (ledColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            if (ledActive) listOf(Color.Transparent, ledColor, ledColor, Color.Transparent)
                            else listOf(Color.Transparent, ledColor.copy(alpha = 0.3f), Color.Transparent)
                        )
                    )
            )
        }
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Sleek custom dark capsule input (replaces generic bulky Material OutlinedTextField).
 */
@Composable
fun BoothInputCapsule(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = BoothColors.EngineGreen,
    trailingClear: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF090B0F))
            .border(1.dp, BoothColors.BorderHi.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = leadingTint, modifier = Modifier.size(18.dp))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = BoothColors.TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = keyboardOptions,
                textStyle = TextStyle(
                    color = BoothColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                cursorBrush = SolidColor(BoothColors.EngineGreen),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailingClear && value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(BoothColors.SurfaceHi)
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Limpiar", tint = BoothColors.TextSec, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun AnimatedPulseLed(
    color: Color,
    pulsing: Boolean = true,
    size: Dp = 8.dp
) {
    val inf = rememberInfiniteTransition(label = "led")
    val alpha by inf.animateFloat(
        initialValue = if (pulsing) 0.3f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(760, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ledA"
    )
    Box(contentAlignment = Alignment.Center) {
        if (pulsing) {
            Box(
                modifier = Modifier
                    .size(size * 2.2f)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha * 0.28f))
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color.copy(alpha = alpha))
        )
    }
}

/**
 * Fluid Sliding Segmented Rail — elastic spring capsule glides smoothly under labels.
 */
@Composable
fun FluidSegmentedRail(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = BoothColors.EngineGreen
) {
    val haptic = LocalHapticFeedback.current
    val safeIdx = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFF0A0C10))
            .border(1.dp, BoothColors.Border, RoundedCornerShape(11.dp))
            .padding(3.dp)
    ) {
        val count = items.size.coerceAtLeast(1)
        val tabW = maxWidth / count
        val offsetX by animateDpAsState(
            targetValue = tabW * safeIdx,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = 340f),
            label = "segOff"
        )

        Box(
            modifier = Modifier
                .offset(x = offsetX)
                .width(tabW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(listOf(BoothColors.SurfaceHi, Color(0xFF141821)))
                )
                .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { idx, label ->
                val sel = idx == safeIdx
                val txtCol by animateColorAsState(
                    if (sel) accent else BoothColors.TextMuted,
                    tween(150),
                    label = "segTxt"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = txtCol,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * FLAGSHIP GOOEY LIQUID-WAVE BOTTOM NAVIGATION BAR (120 FPS).
 * Continuous cubic-Bezier meniscus flows like liquid mercury tracking finger swipes
 * and elastic spring taps, with a glowing active orb, specular crest, and droplet morphing!
 */
data class FluidNavItem(
    val label: String,
    val icon: ImageVector,
    val badge: Int = 0,
    val accent: Color = BoothColors.EngineGreen
)

@Composable
fun FluidLiquidNavBar(
    items: List<FluidNavItem>,
    fluidPosition: Float,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val count = items.size.coerceAtLeast(1)
    val density = LocalDensity.current

    val distFromNearest = abs(fluidPosition - round(fluidPosition))
    val liquidStretch = (distFromNearest * 2f).coerceIn(0f, 1f)

    val activeAccent by animateColorAsState(
        targetValue = items.getOrNull(selectedIndex)?.accent ?: BoothColors.EngineGreen,
        animationSpec = tween(260),
        label = "liqAcc"
    )

    val barHeight = 62.dp
    val orbSize = 52.dp
    val topOverhang = 24.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight + topOverhang)
    ) {
        val totalW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val slotW = totalW / count
        val centerX = (fluidPosition + 0.5f) * slotW

        // 1. Liquid-Wave Curved Bar Canvas
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(barHeight)
        ) {
            val w = size.width
            val h = size.height
            val dipDepth = 33.dp.toPx() * (1f - liquidStretch * 0.22f)
            val curveHalfW = 50.dp.toPx() * (1f + liquidStretch * 0.28f)
            val cx = centerX.coerceIn(curveHalfW, w - curveHalfW)

            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo((cx - curveHalfW).coerceAtLeast(0f), 0f)
                cubicTo(
                    cx - curveHalfW * 0.50f, 0f,
                    cx - curveHalfW * 0.42f, dipDepth,
                    cx, dipDepth
                )
                cubicTo(
                    cx + curveHalfW * 0.42f, dipDepth,
                    cx + curveHalfW * 0.50f, 0f,
                    (cx + curveHalfW).coerceAtMost(w), 0f
                )
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }

            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(Color(0xFF141821), Color(0xFF080A0E)))
            )

            // Luminous ambient pool inside the liquid valley
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeAccent.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(cx, dipDepth * 0.45f),
                    radius = 46.dp.toPx()
                ),
                radius = 46.dp.toPx(),
                center = Offset(cx, dipDepth * 0.45f)
            )

            // Specular metallic liquid rim stroke
            val rimPath = Path().apply {
                moveTo(0f, 1f)
                lineTo((cx - curveHalfW).coerceAtLeast(0f), 1f)
                cubicTo(
                    cx - curveHalfW * 0.50f, 1f,
                    cx - curveHalfW * 0.42f, dipDepth,
                    cx, dipDepth
                )
                cubicTo(
                    cx + curveHalfW * 0.42f, dipDepth,
                    cx + curveHalfW * 0.50f, 1f,
                    (cx + curveHalfW).coerceAtMost(w), 1f
                )
                lineTo(w, 1f)
            }
            drawPath(
                path = rimPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        BoothColors.Border,
                        activeAccent.copy(alpha = 0.7f),
                        BoothColors.Border
                    ),
                    startX = (cx - curveHalfW * 1.4f).coerceAtLeast(0f),
                    endX = (cx + curveHalfW * 1.4f).coerceAtMost(w)
                ),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // 2. Floating Luminous Droplet Orb with Halo Glow
        val orbW = orbSize * (1f + liquidStretch * 0.18f)
        val orbH = orbSize * (1f - liquidStretch * 0.10f)
        val orbWpx = with(density) { orbW.toPx() }
        val orbOffX = with(density) { (centerX - orbWpx / 2f).toDp() }
        val orbOffY = with(density) { (topOverhang.toPx() - 20.dp.toPx() + liquidStretch * 9.dp.toPx()).toDp() }

        // Soft ambient glow halo behind orb
        Box(
            modifier = Modifier
                .offset(x = orbOffX - 6.dp, y = orbOffY - 6.dp)
                .width(orbW + 12.dp)
                .height(orbH + 12.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(activeAccent.copy(alpha = 0.36f), Color.Transparent)
                    )
                )
        )

        Box(
            modifier = Modifier
                .offset(x = orbOffX, y = orbOffY)
                .width(orbW)
                .height(orbH)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(activeAccent, activeAccent.copy(alpha = 0.78f))
                    )
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.42f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val activeItem = items.getOrNull(selectedIndex)
            if (activeItem != null) {
                Icon(
                    activeItem.icon,
                    contentDescription = activeItem.label,
                    tint = Color(0xFF040608),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // 3. Interactive Touch Slots
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(barHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, item ->
                val proximity = (1f - abs(fluidPosition - idx)).coerceIn(0f, 1f)
                val isSelected = idx == selectedIndex

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(top = if (isSelected) 24.dp else 4.dp)
                    ) {
                        if (proximity < 0.52f) {
                            Box {
                                Icon(
                                    item.icon,
                                    contentDescription = item.label,
                                    tint = BoothColors.TextMuted.copy(alpha = (1f - proximity * 1.5f).coerceIn(0.1f, 1f)),
                                    modifier = Modifier.size(21.dp)
                                )
                                if (item.badge > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 7.dp, y = (-4).dp)
                                            .clip(CircleShape)
                                            .background(item.accent)
                                            .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                    ) {
                                        Text(
                                            if (item.badge > 99) "99" else "${item.badge}",
                                            color = Color(0xFF040608),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.label,
                            color = if (isSelected) activeAccent else BoothColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * REAL ROTARY DJ POTENTIOMETER KNOB (Drag vertically up/down to twist; double-tap to center!).
 * Replaces clunky generic sliders for HIGH / MID / LOW / FILTER / OUTPUT EQ.
 */
@Composable
fun DenonRotaryKnob(
    label: String,
    value: Float, // 0f..1f
    accent: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    bipolar: Boolean = true,
    valueText: String? = null,
    onDoubleTapReset: (() -> Unit)? = null,
    knobSize: Dp = 52.dp
) {
    val haptic = LocalHapticFeedback.current
    var local by remember(value) { mutableFloatStateOf(value.coerceIn(0f, 1f)) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val reset = if (bipolar) 0.5f else 0f
                            local = reset
                            if (onDoubleTapReset != null) onDoubleTapReset() else onChange(reset)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        val next = (local - dragAmount / 180f).coerceIn(0f, 1f)
                        local = next
                        onChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val strokeW = 3.2.dp.toPx()
                val arcRect = Size(size.width - strokeW * 2, size.height - strokeW * 2)
                val arcTopLeft = Offset(strokeW, strokeW)

                // Background 270° track arc (135° to 405°)
                drawArc(
                    color = BoothColors.Border,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcRect,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Illuminated value arc
                if (bipolar) {
                    val sweep = (local - 0.5f) * 270f
                    if (abs(sweep) > 1.5f) {
                        drawArc(
                            color = accent,
                            startAngle = 270f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcRect,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                } else {
                    val sweep = local * 270f
                    if (sweep > 1.5f) {
                        drawArc(
                            color = accent,
                            startAngle = 135f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcRect,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }

                // Machined metallic rotary dial cap
                val capR = r - strokeW * 2.1f
                drawCircle(
                    brush = Brush.verticalGradient(listOf(Color(0xFF282E3A), Color(0xFF101319))),
                    radius = capR
                )
                drawCircle(
                    color = BoothColors.BorderHi,
                    radius = capR,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Pointer indicator line
                val angleDeg = 135f + local * 270f
                val rad = angleDeg * PI / 180.0
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawLine(
                    color = if (bipolar && abs(local - 0.5f) < 0.04f) Color.White else accent,
                    start = Offset((cx + cos(rad) * capR * 0.25f).toFloat(), (cy + sin(rad) * capR * 0.25f).toFloat()),
                    end = Offset((cx + cos(rad) * capR * 0.85f).toFloat(), (cy + sin(rad) * capR * 0.85f).toFloat()),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(label, color = BoothColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
        if (valueText != null) {
            Text(valueText, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * HERO STAGE DENON PRIME 4 JOG PLATTER (152dp flagship platter with radial progress rim,
 * brushed vinyl reflections, beat-synced halo, rotating needle, and Prime 4 Center LCD!).
 */
@Composable
fun HeroDenonPlatter(
    deck: DeckState,
    accent: Color,
    size: Dp = 152.dp,
    onTap: () -> Unit = {}
) {
    val inf = rememberInfiniteTransition(label = "heroPlatter${deck.deck}")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "heroSpin"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heroPulse"
    )
    val angle = if (deck.playing) spin else ((deck.posMs % 1800L) / 1800f) * 360f
    val progress = if (deck.lenMs > 0) (deck.posMs.toFloat() / deck.lenMs.toFloat()).coerceIn(0f, 1f) else 0f
    val remMs = (deck.lenMs - deck.posMs).coerceAtLeast(0L)

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = this.size.minDimension / 2f

            // Ambient bloom ring when playing
            if (deck.playing) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(accent.copy(alpha = pulse * 0.45f), Color.Transparent)),
                    radius = r
                )
            }

            // Outer brushed chassis bezel
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFF1A1E27), Color(0xFF0B0D12), Color(0xFF222834), Color(0xFF0B0D12), Color(0xFF1A1E27))
                ),
                radius = r - 2.dp.toPx()
            )
            drawCircle(color = BoothColors.BorderHi, radius = r - 2.dp.toPx(), style = Stroke(1.2.dp.toPx()))

            // Radial Track Progress Arc around outer platter rim!
            val rimInset = 6.dp.toPx()
            val arcSz = Size(this.size.width - rimInset * 2, this.size.height - rimInset * 2)
            drawArc(
                color = accent.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(rimInset, rimInset),
                size = arcSz,
                style = Stroke(width = 3.2.dp.toPx())
            )
            if (progress > 0.005f) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(rimInset, rimInset),
                    size = arcSz,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Fine vinyl concentric grooves
            for (g in 1..4) {
                drawCircle(
                    color = Color(0xFF1D222D),
                    radius = r * (0.86f - g * 0.065f),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            // Rotating illuminated white cue needle
            val rad = (angle - 90f) * PI / 180.0
            drawLine(
                color = Color.White,
                start = Offset((cx + cos(rad) * (r * 0.57f)).toFloat(), (cy + sin(rad) * (r * 0.57f)).toFloat()),
                end = Offset((cx + cos(rad) * (r - 8.dp.toPx())).toFloat(), (cy + sin(rad) * (r - 8.dp.toPx())).toFloat()),
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Center Prime 4 High-Contrast LCD Glass Disc
            drawCircle(color = Color(0xFF050608), radius = r * 0.54f)
            drawCircle(color = BoothColors.BorderHi, radius = r * 0.54f, style = Stroke(1.2.dp.toPx()))
        }

        // Center LCD Readout
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                "DECK ${deck.deck}",
                color = accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            Text(
                if (deck.bpm > 0) "%.1f".format(deck.bpm) else "---",
                color = BoothColors.TextPrimary,
                fontSize = if (size >= 120.dp) 22.sp else 14.sp,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
            )
            if (size >= 120.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (deck.key.isNotBlank()) {
                        Text(deck.key, color = BoothColors.CueAmber, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    if (deck.lenMs > 0) {
                        Text(
                            "-${formatTimeMs(remMs)}",
                            color = if (remMs < 30_000L && deck.playing) BoothColors.AlertRed else BoothColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Slide-to-Lock / Slide-to-Unlock Hardware Control Rail!
 */
@Composable
fun SwipeToLockBar(
    locked: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thumbSize = 46.dp
    var dragPx by remember(locked) { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (locked) BoothColors.AlertRed.copy(alpha = 0.16f) else Color(0xFF0A0D12))
            .border(1.5.dp, if (locked) BoothColors.AlertRed else BoothColors.EngineGreen.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        val maxTravelPx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val targetPx = if (locked) maxTravelPx else 0f
        var dragging by remember { mutableStateOf(false) }

        val animatedPx by animateFloatAsState(
            targetValue = if (dragging) dragPx else targetPx,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            label = "lockSlide"
        )

        val accent = if (locked) BoothColors.AlertRed else BoothColors.EngineGreen

        // Center instructional label
        Text(
            if (locked) "◀  DESLIZA PARA DESBLOQUEAR" else "DESLIZA PARA BLOQUEAR  ▶",
            color = accent.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            modifier = Modifier.align(Alignment.Center)
        )

        // Draggable metallic lock puck
        Box(
            modifier = Modifier
                .offset(x = with(density) { animatedPx.toDp() })
                .size(thumbSize)
                .clip(RoundedCornerShape(10.dp))
                .background(accent)
                .pointerInput(locked, enabled, maxTravelPx) {
                    if (!enabled) return@pointerInput
                    detectTapGestures {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggle(!locked)
                    }
                }
                .pointerInput(locked, enabled, maxTravelPx) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragging = true
                            dragPx = targetPx
                        },
                        onDragEnd = {
                            val crossed = if (locked) dragPx < maxTravelPx * 0.45f else dragPx > maxTravelPx * 0.55f
                            dragging = false
                            if (crossed) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggle(!locked)
                            }
                        },
                        onDragCancel = { dragging = false }
                    ) { _, delta ->
                        dragPx = (dragPx + delta).coerceIn(0f, maxTravelPx)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = null,
                tint = Color(0xFF040608),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Live Animated Crossfade Curve Visualizer for AutoMix Studio!
 */
@Composable
fun AutoMixCrossfadeVisualizer(
    enabled: Boolean,
    mixing: Boolean,
    countdownSec: Int,
    bars: Int,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "xfade")
    val sweep by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "xfSweep"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF07090C))
            .border(1.dp, BoothColors.Border, RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        val pad = 5.dp.toPx()

        // Outgoing deck curve (Blue fading down)
        val outPath = Path().apply {
            moveTo(0f, pad)
            cubicTo(w * 0.42f, pad, w * 0.58f, h - pad, w, h - pad)
        }
        drawPath(outPath, color = BoothColors.DeckBlue.copy(alpha = if (enabled) 0.85f else 0.35f), style = Stroke(2.2.dp.toPx()))

        // Incoming deck curve (Engine Green fading up)
        val inPath = Path().apply {
            moveTo(0f, h - pad)
            cubicTo(w * 0.42f, h - pad, w * 0.58f, pad, w, pad)
        }
        drawPath(inPath, color = BoothColors.EngineGreen.copy(alpha = if (enabled) 0.9f else 0.35f), style = Stroke(2.2.dp.toPx()))

        // Moving transition cursor when mixing
        if (mixing) {
            val px = sweep * w
            drawLine(Color.White, Offset(px, 0f), Offset(px, h), strokeWidth = 2.dp.toPx())
        }
    }
}

@Composable
fun DenonTransportRing(
    icon: ImageVector? = null,
    label: String = "",
    active: Boolean,
    ringColor: Color,
    onClick: () -> Unit,
    size: Dp = 56.dp
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.89f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
        label = "ringSc"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    if (active) listOf(ringColor.copy(alpha = 0.32f), Color(0xFF0A0C10))
                    else listOf(Color(0xFF171B24), Color(0xFF090B0E))
                )
            )
            .border(
                width = if (active) 2.5.dp else 1.8.dp,
                color = if (active) ringColor else ringColor.copy(alpha = 0.55f),
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = label, tint = if (active) ringColor else BoothColors.TextPrimary, modifier = Modifier.size(size * 0.48f))
        } else {
            Text(label, color = if (active) ringColor else BoothColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
        }
    }
}

@Composable
fun TactilePad(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 40.dp,
    cornerRadius: Dp = 9.dp,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "padSc"
    )
    val bg by animateColorAsState(
        targetValue = when {
            !enabled -> BoothColors.Surface.copy(alpha = 0.45f)
            active -> accent.copy(alpha = 0.22f)
            else -> BoothColors.SurfaceHi
        },
        tween(140),
        label = "pBg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            !enabled -> BoothColors.TextMuted.copy(alpha = 0.4f)
            active -> accent
            else -> BoothColors.TextPrimary
        },
        tween(140),
        label = "pFg"
    )
    val border by animateColorAsState(if (active) accent else BoothColors.Border, tween(140), label = "pBd")

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(cornerRadius))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.55f)
                    .height(2.dp)
                    .background(accent)
            )
        }
        Row(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            if (label.isNotEmpty()) {
                Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.4.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun BeatPhaseStrip(beatNumber: Int, playing: Boolean, accent: Color, modifier: Modifier = Modifier) {
    val activeIdx = if (playing) (abs(beatNumber) % 4) else -1
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until 4) {
            val lit = i == activeIdx
            val c = when {
                lit && i == 0 -> BoothColors.AlertRed
                lit -> accent
                else -> BoothColors.Border
            }
            Box(
                modifier = Modifier
                    .width(if (i == 0) 14.dp else 10.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c)
            )
        }
    }
}

@Composable
fun VuMeterBar(level: Float, modifier: Modifier = Modifier) {
    val smooth by animateFloatAsState(level.coerceIn(0f, 1f), tween(80, easing = LinearEasing), label = "vu")
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.5.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BoothColors.Bg)
    ) {
        val segs = 30
        val gap = 1.5.dp.toPx()
        val segW = (size.width - gap * (segs - 1)) / segs
        val lit = (smooth * segs).toInt()
        for (i in 0 until segs) {
            val f = i.toFloat() / segs
            val col = when {
                i >= lit -> BoothColors.SurfaceHi
                f > 0.85f -> BoothColors.AlertRed
                f > 0.65f -> BoothColors.CueAmber
                else -> BoothColors.EngineGreen
            }
            drawRect(col, Offset(i * (segW + gap), 0f), Size(segW, size.height))
        }
    }
}

@Composable
fun VerticalHardwareFader(
    value: Float,
    accent: Color,
    vuLevel: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var local by remember(value) { mutableFloatStateOf(value.coerceIn(0f, 1f)) }
    val smoothVu by animateFloatAsState(vuLevel.coerceIn(0f, 1f), tween(80), label = "vVu")

    Box(
        modifier = modifier
            .width(56.dp)
            .height(172.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF07090D))
            .border(1.dp, BoothColors.Border, RoundedCornerShape(9.dp))
            .pointerInput(Unit) {
                detectTapGestures { off ->
                    val v = (1f - off.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    local = v; onChange(v)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    val v = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    local = v; onChange(v)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 14.dp, horizontal = 8.dp)) {
            val cx = size.width * 0.42f
            val h = size.height
            for (i in 0..10) {
                val ty = h * (i / 10f)
                val tw = if (i % 5 == 0) 9.dp.toPx() else 5.dp.toPx()
                drawLine(BoothColors.BorderHi, Offset(0f, ty), Offset(tw, ty), strokeWidth = 1.dp.toPx())
            }
            drawRoundRect(Color.Black, Offset(cx - 2.5.dp.toPx(), 0f), Size(5.dp.toPx(), h), CornerRadius(3f, 3f))
            val capY = (1f - local) * h
            drawRoundRect(accent.copy(alpha = 0.9f), Offset(cx - 2.dp.toPx(), capY), Size(4.dp.toPx(), h - capY), CornerRadius(2f, 2f))

            val vuX = size.width - 5.dp.toPx()
            val segs = 14
            val segH = h / segs
            val lit = (smoothVu * segs).toInt()
            for (i in 0 until segs) {
                val idxFromBottom = segs - 1 - i
                val frac = idxFromBottom.toFloat() / segs
                val col = when {
                    idxFromBottom >= lit -> BoothColors.SurfaceHi
                    frac > 0.8f -> BoothColors.AlertRed
                    frac > 0.6f -> BoothColors.CueAmber
                    else -> BoothColors.EngineGreen
                }
                drawRect(col, Offset(vuX, i * segH + 1f), Size(4.dp.toPx(), segH - 2.5f))
            }

            val capH = 22.dp.toPx()
            val capW = 28.dp.toPx()
            val topY = (capY - capH / 2f).coerceIn(-6f, h - capH + 6f)
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF424A5C), Color(0xFF1D222C), Color(0xFF3A4252))),
                Offset(cx - capW / 2f, topY),
                Size(capW, capH),
                CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawLine(Color.White, Offset(cx - capW / 2f + 4.dp.toPx(), topY + capH / 2f), Offset(cx + capW / 2f - 4.dp.toPx(), topY + capH / 2f), 2.dp.toPx())
        }
    }
}

@Composable
fun LiveWaveformScrubber(
    deck: DeckState,
    accent: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (deck.lenMs > 0) (deck.posMs.toFloat() / deck.lenMs.toFloat()).coerceIn(0f, 1f) else 0f
    var dragFrac by remember { mutableStateOf<Float?>(null) }
    val shown = dragFrac ?: progress
    val seed = remember(deck.title, deck.deck) { (deck.title.hashCode() xor (deck.deck * 37)) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF06080B))
                .border(1.dp, BoothColors.Border, RoundedCornerShape(8.dp))
                .pointerInput(deck.loaded) {
                    if (!deck.loaded) return@pointerInput
                    detectTapGestures { off -> onSeek((off.x / size.width.coerceAtLeast(1)).coerceIn(0f, 0.995f)) }
                }
                .pointerInput(deck.loaded) {
                    if (!deck.loaded) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = { dragFrac?.let(onSeek); dragFrac = null },
                        onDragCancel = { dragFrac = null }
                    ) { change, _ ->
                        val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 0.995f)
                        dragFrac = f; onSeek(f)
                    }
                }
                .padding(horizontal = 4.dp, vertical = 3.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bars = 56
                val gap = 1.4.dp.toPx()
                val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(1.5f)
                val midY = size.height / 2f
                val playX = shown * size.width

                drawLine(BoothColors.Border.copy(alpha = 0.45f), Offset(0f, midY), Offset(size.width, midY), 1f)

                for (i in 0 until bars) {
                    val x = i * (bw + gap)
                    val e = if (deck.loaded) {
                        val w = abs(sin(i * 0.36 + (seed % 19) * 0.41)) * 0.65 + abs(sin(i * 1.21 + seed * 0.09)) * 0.35
                        (0.16f + w.toFloat() * 0.84f).coerceIn(0.16f, 1f)
                    } else 0.10f
                    val bh = size.height * e
                    val passed = x <= playX
                    val col = when {
                        !deck.loaded -> BoothColors.SurfaceHi
                        passed -> accent
                        else -> accent.copy(alpha = 0.22f)
                    }
                    drawRect(col, Offset(x, midY - bh / 2f), Size(bw, bh))
                    if (deck.loaded && passed) {
                        // Inner bright treble core (Denon 3-band / Blue waveform richness!)
                        drawRect(Color.White.copy(alpha = 0.45f), Offset(x, midY - bh * 0.22f), Size(bw, bh * 0.44f))
                    }
                }
                if (deck.loaded) {
                    drawLine(Color.White, Offset(playX, 0f), Offset(playX, size.height), 2.dp.toPx())
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                formatTimeMs(deck.posMs),
                color = BoothColors.TextSec,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
            )
            if (deck.loaded && deck.lenMs > 0) {
                val rem = (deck.lenMs - deck.posMs).coerceAtLeast(0L)
                Text(
                    "-${formatTimeMs(rem)}",
                    color = if (rem < 30_000L && deck.playing) BoothColors.AlertRed else BoothColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                )
            } else {
                Text("NO TRACK", color = BoothColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SourcePill(source: String, modifier: Modifier = Modifier) {
    val label = source.ifBlank { "usb" }.uppercase()
    val col = BoothColors.sourceColor(source)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(col.copy(alpha = 0.15f))
            .border(1.dp, col.copy(alpha = 0.48f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    ) {
        Text(label, color = col, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
    }
}

@Composable
fun MiniNowPlayingDock(
    decks: List<DeckState>,
    autoMix: AutoMixState,
    onTogglePlay: (Int) -> Unit,
    onOpenDecks: () -> Unit,
    onMixNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = decks.firstOrNull { it.playing } ?: decks.firstOrNull { it.loaded } ?: return
    val accent = BoothColors.deckAccent(active.deck)
    val frac = if (active.lenMs > 0) (active.posMs.toFloat() / active.lenMs.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clickable { onOpenDecks() },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xF5131720),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 10.dp
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(BoothColors.Bg)) {
                Box(modifier = Modifier.fillMaxWidth(frac).fillMaxHeight().background(accent))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                HeroDenonPlatter(deck = active, accent = accent, size = 34.dp, onTap = { onTogglePlay(active.deck) })
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        active.title.ifBlank { "Deck ${active.deck}" },
                        color = BoothColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (active.bpm > 0) Text("%.1f BPM".format(active.bpm), color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        if (autoMix.enabled) {
                            Text(
                                if (autoMix.countdownSec > 0) "MIX ${autoMix.countdownSec}s" else "AUTOMIX",
                                color = BoothColors.EngineGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                if (autoMix.enabled) {
                    TactilePad("MIX", true, BoothColors.EngineGreen, onMixNow, Modifier.width(46.dp), height = 30.dp)
                }
                DenonTransportRing(
                    icon = if (active.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    active = active.playing,
                    ringColor = BoothColors.EngineGreen,
                    onClick = { onTogglePlay(active.deck) },
                    size = 34.dp
                )
            }
        }
    }
}
