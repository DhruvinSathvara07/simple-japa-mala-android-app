package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.data.model.BeadMaterial
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.SageComplete
import com.example.ui.theme.SubtleGoldGlow
import com.example.ui.theme.TempleSaffron
import com.example.ui.theme.WarmUmber
import com.example.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CircularMalaCanvas(
    currentBead: Int,
    beadsPerMala: Int,
    roundStartMillis: Long,
    beadMaterial: BeadMaterial,
    tapAnywhereEnabled: Boolean,
    pulseToken: Int,
    onAdvanceBead: () -> Unit,
    onStartNextRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeTarget = beadsPerMala.coerceAtLeast(1)
    val isRoundComplete = currentBead >= safeTarget
    val targetProgress = (currentBead.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)

    // Controlled single-step animation: snaps instantly when reset to 0 (no reverse auto-spin!)
    val progressAnim = remember { Animatable(targetProgress) }
    LaunchedEffect(targetProgress) {
        if (targetProgress == 0f || targetProgress < progressAnim.value) {
            progressAnim.snapTo(targetProgress)
        } else {
            progressAnim.animateTo(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
            )
        }
    }

    // Subtle crisp pop strictly on the active bead + counter number per user click
    val beadPopAnim = remember { Animatable(1f) }
    val rippleAnim = remember { Animatable(1f) }
    val countScaleAnim = remember { Animatable(1f) }
    LaunchedEffect(pulseToken) {
        if (pulseToken > 0) {
            launch {
                rippleAnim.snapTo(0f)
                rippleAnim.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            }
            launch {
                beadPopAnim.snapTo(1.26f)
                beadPopAnim.animateTo(1f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
            }
            launch {
                countScaleAnim.snapTo(1.08f)
                countScaleAnim.animateTo(1f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
            }
        }
    }

    val latestAdvance by rememberUpdatedState(onAdvanceBead)
    val latestTapAnywhere by rememberUpdatedState(tapAnywhereEnabled)
    val latestComplete by rememberUpdatedState(isRoundComplete)
    val latestBeadState = rememberUpdatedState(currentBead)
    val latestProgressState = rememberUpdatedState(progressAnim.value)

    val touchSlop = LocalViewConfiguration.current.touchSlop
    val pullThresholdPx = with(LocalDensity.current) { 46.dp.toPx() }
    val lastAdvanceRef = remember { longArrayOf(0L) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val brassColor = MaterialTheme.colorScheme.secondary
    val backgroundColor = MaterialTheme.colorScheme.background

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("circular_mala_arena")
            .semantics {
                contentDescription = if (isRoundComplete) {
                    "Mala complete: $safeTarget of $safeTarget beads."
                } else {
                    "Japmala counter: $currentBead of $safeTarget beads. Tap once or swipe once to count 1 bead."
                }
                role = Role.Button
            }
            // Strict SINGLE-GESTURE = SINGLE-BEAD pointer handler.
            // Zero multi-fire loops, zero automatic spinning when dragging around the ring!
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRingTapDist = minOf(size.width, size.height) * 0.49f
                    val startedInsideArea = latestTapAnywhere || (downPos - center).getDistance() <= maxRingTapDist

                    var didAdvance = false
                    var maxDragDist = 0f
                    var cancelled = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            break
                        }
                        if (change.isConsumed) {
                            cancelled = true
                            break
                        }
                        if (change.positionChanged()) {
                            val dist = (change.position - downPos).getDistance()
                            if (dist > maxDragDist) maxDragDist = dist

                            // One intentional pull advances EXACTLY 1 bead, then LOCKS until finger lifts!
                            if (!didAdvance && startedInsideArea && !latestComplete && dist >= pullThresholdPx) {
                                val now = android.os.SystemClock.uptimeMillis()
                                if (now - lastAdvanceRef[0] >= 120L) {
                                    lastAdvanceRef[0] = now
                                    didAdvance = true
                                    latestAdvance()
                                }
                                change.consume()
                            } else if (didAdvance) {
                                // Swallow any further swirl/drag during the same touch so it NEVER auto-spins!
                                change.consume()
                            }
                        }
                    }

                    // Clean single tap (minimal finger movement) advances EXACTLY 1 bead
                    if (!cancelled && !didAdvance && startedInsideArea && !latestComplete && maxDragDist < touchSlop) {
                        val now = android.os.SystemClock.uptimeMillis()
                        if (now - lastAdvanceRef[0] >= 120L) {
                            lastAdvanceRef[0] = now
                            latestAdvance()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val diameter = min(maxWidth, maxHeight) * 0.94f

        Box(
            modifier = Modifier.size(diameter),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val widthPx = size.width.roundToInt().coerceAtLeast(1)
                        val heightPx = size.height.roundToInt().coerceAtLeast(1)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val ringRadius = size.minDimension * 0.41f
                        val visualCount = safeTarget.coerceAtMost(108)
                        val baseBeadRadius = when {
                            visualCount <= 27 -> (ringRadius * 0.095f).coerceAtMost(11.dp.toPx())
                            visualCount <= 54 -> (ringRadius * 0.062f).coerceAtMost(7.5.dp.toPx())
                            else -> (ringRadius * 0.036f).coerceAtMost(4.5.dp.toPx())
                        }
                        val startGapDeg = 8.0
                        val usableArcDeg = 360.0 - (startGapDeg * 2.0)

                        val beadX = FloatArray(visualCount)
                        val beadY = FloatArray(visualCount)
                        for (i in 0 until visualCount) {
                            val fraction = (i + 0.5) / visualCount.toDouble()
                            val angleRad = Math.toRadians(-90.0 + startGapDeg + fraction * usableArcDeg)
                            beadX[i] = center.x + (ringRadius * cos(angleRad)).toFloat()
                            beadY[i] = center.y + (ringRadius * sin(angleRad)).toFloat()
                        }

                        // Cache entire static mala base layer once
                        val staticBitmap = ImageBitmap(widthPx, heightPx)
                        CanvasDrawScope().draw(
                            density = this,
                            layoutDirection = LayoutDirection.Ltr,
                            canvas = Canvas(staticBitmap),
                            size = Size(widthPx.toFloat(), heightPx.toFloat()),
                        ) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        SubtleGoldGlow.copy(alpha = 0.28f),
                                        primaryColor.copy(alpha = 0.06f),
                                        backgroundColor.copy(alpha = 0f),
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.5f,
                                ),
                                radius = size.minDimension * 0.5f,
                                center = center,
                            )

                            val petals = 12
                            val lotusRadius = ringRadius * 0.72f
                            val lotusColor = brassColor.copy(alpha = 0.13f)
                            val petalStroke = Stroke(width = 1.1.dp.toPx())
                            val lotusPath = Path().apply {
                                moveTo(center.x, center.y - lotusRadius * 0.42f)
                                quadraticTo(
                                    center.x + lotusRadius * 0.22f,
                                    center.y - lotusRadius * 0.72f,
                                    center.x,
                                    center.y - lotusRadius,
                                )
                                quadraticTo(
                                    center.x - lotusRadius * 0.22f,
                                    center.y - lotusRadius * 0.72f,
                                    center.x,
                                    center.y - lotusRadius * 0.42f,
                                )
                                close()
                            }
                            for (i in 0 until petals) {
                                rotate(degrees = i * (360f / petals), pivot = center) {
                                    drawPath(path = lotusPath, color = lotusColor, style = petalStroke)
                                }
                            }
                            drawCircle(
                                color = lotusColor,
                                radius = lotusRadius * 0.42f,
                                center = center,
                                style = Stroke(width = 0.9.dp.toPx()),
                            )

                            drawCircle(
                                color = beadMaterial.threadColor.copy(alpha = 0.20f),
                                radius = ringRadius,
                                center = center,
                                style = Stroke(width = 2.dp.toPx()),
                            )

                            val inactiveRadius = baseBeadRadius * 0.92f
                            for (i in 0 until visualCount) {
                                val cx = beadX[i]
                                val cy = beadY[i]
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            beadMaterial.highlightColor.copy(alpha = 0.42f),
                                            beadMaterial.baseColor.copy(alpha = 0.42f),
                                            beadMaterial.shadowColor.copy(alpha = 0.42f),
                                        ),
                                        center = Offset(cx - inactiveRadius * 0.28f, cy - inactiveRadius * 0.28f),
                                        radius = inactiveRadius * 1.45f,
                                    ),
                                    radius = inactiveRadius,
                                    center = Offset(cx, cy),
                                )
                            }

                            val meruCenter = Offset(center.x, center.y - ringRadius)
                            val meruRadius = 11.dp.toPx()
                            val tasselTop = Offset(meruCenter.x, meruCenter.y - meruRadius - 2.dp.toPx())
                            val tasselPath = Path().apply {
                                moveTo(tasselTop.x - 2.5.dp.toPx(), tasselTop.y)
                                lineTo(tasselTop.x - 7.5.dp.toPx(), tasselTop.y - 17.dp.toPx())
                                quadraticTo(
                                    tasselTop.x,
                                    tasselTop.y - 20.dp.toPx(),
                                    tasselTop.x + 7.5.dp.toPx(),
                                    tasselTop.y - 17.dp.toPx(),
                                )
                                lineTo(tasselTop.x + 2.5.dp.toPx(), tasselTop.y)
                                close()
                            }
                            drawPath(path = tasselPath, color = beadMaterial.tasselColor.copy(alpha = 0.88f))
                            drawCircle(color = brassColor, radius = 3.5.dp.toPx(), center = tasselTop)
                            drawCircle(
                                color = brassColor.copy(alpha = 0.22f),
                                radius = meruRadius * 1.45f,
                                center = meruCenter,
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        beadMaterial.highlightColor,
                                        beadMaterial.meruColor,
                                        beadMaterial.shadowColor,
                                    ),
                                    center = Offset(meruCenter.x - meruRadius * 0.28f, meruCenter.y - meruRadius * 0.28f),
                                    radius = meruRadius * 1.5f,
                                ),
                                radius = meruRadius,
                                center = meruCenter,
                            )
                            drawCircle(
                                color = brassColor,
                                radius = meruRadius,
                                center = meruCenter,
                                style = Stroke(width = 1.6.dp.toPx()),
                            )
                        }

                        // Pre-bake ONE completed shaded bead sprite
                        val compRadius = baseBeadRadius * 1.08f
                        val spriteSize = ((compRadius * 2f) + 2f).roundToInt().coerceAtLeast(4)
                        val compSprite = ImageBitmap(spriteSize, spriteSize)
                        val compCenter = Offset(spriteSize / 2f, spriteSize / 2f)
                        CanvasDrawScope().draw(
                            density = this,
                            layoutDirection = LayoutDirection.Ltr,
                            canvas = Canvas(compSprite),
                            size = Size(spriteSize.toFloat(), spriteSize.toFloat()),
                        ) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        beadMaterial.highlightColor,
                                        beadMaterial.baseColor,
                                        beadMaterial.shadowColor,
                                    ),
                                    center = Offset(compCenter.x - compRadius * 0.28f, compCenter.y - compRadius * 0.28f),
                                    radius = compRadius * 1.45f,
                                ),
                                radius = compRadius,
                                center = compCenter,
                            )
                        }

                        // Pre-bake ONE focal traveling bead sprite
                        val focalBaseR = 11.dp.toPx()
                        val focalSpriteSize = (focalBaseR * 3.8f).roundToInt().coerceAtLeast(16)
                        val focalSprite = ImageBitmap(focalSpriteSize, focalSpriteSize)
                        val focalCenter = Offset(focalSpriteSize / 2f, focalSpriteSize / 2f)
                        CanvasDrawScope().draw(
                            density = this,
                            layoutDirection = LayoutDirection.Ltr,
                            canvas = Canvas(focalSprite),
                            size = Size(focalSpriteSize.toFloat(), focalSpriteSize.toFloat()),
                        ) {
                            drawCircle(
                                color = beadMaterial.activeGlow.copy(alpha = 0.26f),
                                radius = focalBaseR * 1.75f,
                                center = focalCenter,
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        beadMaterial.highlightColor,
                                        beadMaterial.baseColor,
                                        beadMaterial.shadowColor,
                                    ),
                                    center = Offset(focalCenter.x - focalBaseR * 0.3f, focalCenter.y - focalBaseR * 0.3f),
                                    radius = focalBaseR * 1.4f,
                                ),
                                radius = focalBaseR,
                                center = focalCenter,
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.65f),
                                radius = focalBaseR,
                                center = focalCenter,
                                style = Stroke(width = 1.4.dp.toPx()),
                            )
                        }

                        val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                        val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
                        val arcStroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        val completedArcColor = primaryColor.copy(alpha = 0.78f)
                        val completeRingColor = SageComplete.copy(alpha = 0.85f)
                        val rippleStrokeMax = 2.6.dp.toPx()
                        val spriteHalf = spriteSize / 2
                        val rippleMaxR = focalBaseR * 2.7f

                        onDrawBehind {
                            drawImage(staticBitmap)

                            val p = latestProgressState.value
                            val beadCount = latestBeadState.value
                            val finished = beadCount >= safeTarget

                            if (p > 0.002f) {
                                drawArc(
                                    color = if (finished) completeRingColor else completedArcColor,
                                    startAngle = -90f,
                                    sweepAngle = p * 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = arcStroke,
                                )
                            }

                            val completedVisual = (p * visualCount).toInt().coerceIn(0, visualCount)
                            for (i in 0 until completedVisual) {
                                drawImage(
                                    image = compSprite,
                                    dstOffset = IntOffset(
                                        x = beadX[i].roundToInt() - spriteHalf,
                                        y = beadY[i].roundToInt() - spriteHalf,
                                    ),
                                )
                            }

                            if (beadCount > 0 && !finished) {
                                val markerRad = Math.toRadians(-90.0 + startGapDeg + p * usableArcDeg)
                                val mx = center.x + (ringRadius * cos(markerRad)).toFloat()
                                val my = center.y + (ringRadius * sin(markerRad)).toFloat()

                                // Localized soft halo pulse right on the active bead (clean & grounded)
                                val rp = rippleAnim.value
                                if (rp > 0f && rp < 1f) {
                                    drawCircle(
                                        color = primaryColor.copy(alpha = (1f - rp) * 0.45f),
                                        radius = focalBaseR + rp * (rippleMaxR - focalBaseR),
                                        center = Offset(mx, my),
                                        style = Stroke(width = (1f - rp) * rippleStrokeMax),
                                    )
                                }

                                val pop = beadPopAnim.value
                                val drawSize = (focalSpriteSize * pop).roundToInt()
                                val half = drawSize / 2
                                drawImage(
                                    image = focalSprite,
                                    dstOffset = IntOffset(mx.roundToInt() - half, my.roundToInt() - half),
                                    dstSize = IntSize(drawSize, drawSize),
                                )
                            }
                        }
                    },
            )

            // Center editorial counter readout (with explicit Next Round action at 108/108!)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            ) {
                Text(
                    text = when {
                        isRoundComplete -> "Round Complete"
                        currentBead == 0 -> "Ready"
                        else -> "Bead"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRoundComplete) SageComplete else WarmUmber,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$currentBead",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (isRoundComplete) SageComplete else EspressoInk,
                    modifier = Modifier
                        .graphicsLayer {
                            val s = countScaleAnim.value
                            scaleX = s
                            scaleY = s
                        }
                        .testTag("bead_count_text"),
                )
                Text(
                    text = "of $safeTarget",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isRoundComplete) SageComplete else TempleSaffron,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (isRoundComplete) {
                    Button(
                        onClick = onStartNextRound,
                        colors = ButtonDefaults.buttonColors(containerColor = TempleSaffron),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("start_next_round_button"),
                    ) {
                        Text(
                            text = "Start Next Round",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                } else {
                    RoundElapsedTimer(
                        isRunning = currentBead > 0 && roundStartMillis > 0L,
                        roundStartMillis = roundStartMillis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundElapsedTimer(
    isRunning: Boolean,
    roundStartMillis: Long,
) {
    var elapsedSeconds by remember(roundStartMillis, isRunning) { mutableIntStateOf(0) }

    LaunchedEffect(isRunning, roundStartMillis) {
        if (!isRunning || roundStartMillis <= 0L) {
            elapsedSeconds = 0
            return@LaunchedEffect
        }
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - roundStartMillis) / 1000L)
                .toInt()
                .coerceAtLeast(0)
            delay(1000L)
        }
    }

    if (isRunning && elapsedSeconds > 0) {
        Text(
            text = DateUtils.formatDuration(elapsedSeconds),
            style = MaterialTheme.typography.labelMedium,
            color = AntiqueBrass,
        )
    } else {
        Text(
            text = "ॐ",
            style = MaterialTheme.typography.titleLarge,
            color = AntiqueBrass.copy(alpha = 0.72f),
        )
    }
}
