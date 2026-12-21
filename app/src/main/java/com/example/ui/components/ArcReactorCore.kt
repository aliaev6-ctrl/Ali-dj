package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.CoreVisualState
import com.example.ui.theme.ArcAzure
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanGlow
import com.example.ui.theme.ArcDeepBlue
import com.example.ui.theme.StarkAmber
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcReactorCore(
    coreState: CoreVisualState,
    rmsLevel: Float,
    enhancedGlow: Boolean,
    contentDescriptionText: String,
    size: Dp = 220.dp,
    powerLevel: Float = 1f,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "arc_reactor")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (coreState) {
                    CoreVisualState.PROCESSING -> 3800
                    CoreVisualState.LISTENING -> 8500
                    CoreVisualState.SPEAKING -> 10000
                    CoreVisualState.IDLE -> 18000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rot"
    )

    val reverseRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (coreState) {
                    CoreVisualState.PROCESSING -> 2900
                    CoreVisualState.LISTENING -> 6200
                    CoreVisualState.SPEAKING -> 7600
                    CoreVisualState.IDLE -> 13000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "rev_rot"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (coreState) {
                    CoreVisualState.LISTENING -> 750
                    CoreVisualState.SPEAKING -> 650
                    CoreVisualState.PROCESSING -> 520
                    CoreVisualState.IDLE -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val smoothRms by animateFloatAsState(
        targetValue = when (coreState) {
            CoreVisualState.LISTENING -> rmsLevel.coerceIn(0.12f, 1f)
            CoreVisualState.SPEAKING -> 0.42f * breathe
            CoreVisualState.PROCESSING -> 0.25f
            CoreVisualState.IDLE -> 0.04f
        },
        animationSpec = tween(durationMillis = 90),
        label = "smooth_rms"
    )

    val primaryGlow by animateColorAsState(
        targetValue = when (coreState) {
            CoreVisualState.IDLE -> ArcCyan
            CoreVisualState.LISTENING -> ArcCyanGlow
            CoreVisualState.PROCESSING -> StarkAmber
            CoreVisualState.SPEAKING -> ArcAzure
        },
        animationSpec = tween(350),
        label = "primary_glow"
    )

    val secondaryRing by animateColorAsState(
        targetValue = when (coreState) {
            CoreVisualState.IDLE -> ArcAzure
            CoreVisualState.LISTENING -> ArcCyan
            CoreVisualState.PROCESSING -> ArcCyan
            CoreVisualState.SPEAKING -> ArcCyanGlow
        },
        animationSpec = tween(350),
        label = "secondary_ring"
    )

    val clickableModifier = if (onClick != null) {
        modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    } else {
        modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = clickableModifier
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val maxRadius = (minOf(w, h) / 2f) * powerLevel.coerceIn(0.05f, 1f)
            val pulseScale = if (coreState == CoreVisualState.LISTENING) {
                0.95f + smoothRms * 0.14f
            } else {
                0.96f + (breathe - 0.88f) * 0.35f
            }

            // 1. Deep Ambient Radial Halo
            if (enhancedGlow) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = (0.34f + smoothRms * 0.25f) * powerLevel),
                            secondaryRing.copy(alpha = 0.14f * powerLevel),
                            ArcDeepBlue.copy(alpha = 0.05f * powerLevel),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxRadius * 1.05f
                    ),
                    radius = maxRadius * 1.05f,
                    center = center
                )
            }

            // 2. Outer calibrated tick ring
            val outerTickRadius = maxRadius * 0.90f
            val tickCount = 60
            for (i in 0 until tickCount) {
                val angleDeg = i * (360f / tickCount) + slowRotation * 0.12f
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 5 == 0
                val innerR = outerTickRadius - if (isMajor) maxRadius * 0.075f else maxRadius * 0.036f
                val start = Offset(
                    center.x + (cos(rad) * innerR).toFloat(),
                    center.y + (sin(rad) * innerR).toFloat()
                )
                val end = Offset(
                    center.x + (cos(rad) * outerTickRadius).toFloat(),
                    center.y + (sin(rad) * outerTickRadius).toFloat()
                )
                drawLine(
                    color = if (isMajor) primaryGlow.copy(alpha = 0.78f) else secondaryRing.copy(alpha = 0.32f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) maxRadius * 0.016f else maxRadius * 0.008f,
                    cap = StrokeCap.Round
                )
            }

            // 3. Outer thin orbital ring
            drawCircle(
                color = primaryGlow.copy(alpha = 0.22f),
                radius = maxRadius * 0.79f,
                center = center,
                style = Stroke(width = maxRadius * 0.010f)
            )

            // 4. Dynamic audio-reactive radial equalizer halo
            if (coreState != CoreVisualState.IDLE || smoothRms > 0.06f) {
                val barCount = 48
                val baseR = maxRadius * 0.72f
                for (i in 0 until barCount) {
                    val angle = i * (2.0 * PI / barCount)
                    val harmonic = when (coreState) {
                        CoreVisualState.LISTENING ->
                            ((sin(angle * 4 + wavePhase) + 1.0) * 0.5).toFloat() * 0.65f +
                                ((cos(angle * 7 - wavePhase * 1.4f) + 1.0) * 0.5).toFloat() * 0.35f
                        CoreVisualState.SPEAKING ->
                            ((sin(angle * 3 + wavePhase) + 1.0) * 0.5).toFloat()
                        CoreVisualState.PROCESSING ->
                            ((sin(angle * 2 + wavePhase * 2f) + 1.0) * 0.5).toFloat()
                        CoreVisualState.IDLE -> 0.1f
                    }
                    val barLen = maxRadius * (0.025f + smoothRms * 0.15f * harmonic)
                    val start = Offset(
                        center.x + (cos(angle) * baseR).toFloat(),
                        center.y + (sin(angle) * baseR).toFloat()
                    )
                    val end = Offset(
                        center.x + (cos(angle) * (baseR + barLen)).toFloat(),
                        center.y + (sin(angle) * (baseR + barLen)).toFloat()
                    )
                    drawLine(
                        color = primaryGlow.copy(alpha = 0.38f + 0.52f * harmonic),
                        start = start,
                        end = end,
                        strokeWidth = maxRadius * 0.018f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 5. Rotating segmented primary arcs
            val arcRadius1 = maxRadius * 0.66f
            val arcStroke1 = maxRadius * 0.048f
            val topLeft1 = Offset(center.x - arcRadius1, center.y - arcRadius1)
            val arcSize1 = Size(arcRadius1 * 2f, arcRadius1 * 2f)
            rotate(degrees = slowRotation, pivot = center) {
                for (i in 0 until 3) {
                    drawArc(
                        color = primaryGlow.copy(alpha = 0.86f),
                        startAngle = i * 120f + 12f,
                        sweepAngle = 78f,
                        useCenter = false,
                        topLeft = topLeft1,
                        size = arcSize1,
                        style = Stroke(width = arcStroke1, cap = StrokeCap.Butt)
                    )
                }
            }

            // 6. Counter-rotating inner technical brackets
            val arcRadius2 = maxRadius * 0.54f
            val arcStroke2 = maxRadius * 0.026f
            val topLeft2 = Offset(center.x - arcRadius2, center.y - arcRadius2)
            val arcSize2 = Size(arcRadius2 * 2f, arcRadius2 * 2f)
            rotate(degrees = reverseRotation, pivot = center) {
                for (i in 0 until 6) {
                    drawArc(
                        color = secondaryRing.copy(alpha = if (i % 2 == 0) 0.9f else 0.42f),
                        startAngle = i * 60f + 8f,
                        sweepAngle = 32f,
                        useCenter = false,
                        topLeft = topLeft2,
                        size = arcSize2,
                        style = Stroke(width = arcStroke2, cap = StrokeCap.Round)
                    )
                }
            }

            // 7. Dark inner reactor housing
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.40f * pulseScale),
                        ArcDeepBlue.copy(alpha = 0.55f),
                        VoidBlack.copy(alpha = 0.94f)
                    ),
                    center = center,
                    radius = maxRadius * 0.46f
                ),
                radius = maxRadius * 0.46f,
                center = center
            )

            // 8. Glowing geometric triangular core ring (signature Mark VI/VII nod)
            rotate(degrees = slowRotation * 0.35f, pivot = center) {
                val triR = maxRadius * 0.36f * pulseScale
                val trianglePath = Path().apply {
                    for (i in 0 until 3) {
                        val a = (i * 120.0 - 90.0) * (PI / 180.0)
                        val px = center.x + (cos(a) * triR).toFloat()
                        val py = center.y + (sin(a) * triR).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(
                    path = trianglePath,
                    color = primaryGlow.copy(alpha = 0.92f),
                    style = Stroke(width = maxRadius * 0.022f, cap = StrokeCap.Round)
                )

                val innerTriR = triR * 0.62f
                val innerTrianglePath = Path().apply {
                    for (i in 0 until 3) {
                        val a = (i * 120.0 + 90.0) * (PI / 180.0)
                        val px = center.x + (cos(a) * innerTriR).toFloat()
                        val py = center.y + (sin(a) * innerTriR).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(
                    path = innerTrianglePath,
                    color = Color.White.copy(alpha = 0.55f),
                    style = Stroke(width = maxRadius * 0.012f, cap = StrokeCap.Round)
                )
            }

            // 9. Radiant center energy nucleus
            val nucleusR = maxRadius * 0.22f * pulseScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        primaryGlow.copy(alpha = 0.88f),
                        secondaryRing.copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = nucleusR * 1.5f
                ),
                radius = nucleusR * 1.5f,
                center = center
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = nucleusR * 0.42f,
                center = center
            )
        }
    }
}
