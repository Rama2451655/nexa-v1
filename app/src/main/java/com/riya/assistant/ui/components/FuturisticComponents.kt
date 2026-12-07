package com.riya.assistant.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.riya.assistant.core.model.AssistantState
import com.riya.assistant.ui.theme.AmoledVoid
import com.riya.assistant.ui.theme.NeonBlue
import com.riya.assistant.ui.theme.NeonCyan
import com.riya.assistant.ui.theme.NeonPurple
import com.riya.assistant.ui.theme.NeonViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FuturisticBackdrop(
    reducedMotion: Boolean,
    lowPerformance: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Box(modifier = modifier.fillMaxSize().background(AmoledVoid)) {
        if (!lowPerformance) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shift = if (reducedMotion) 0.5f else drift
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonCyan.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * (0.22f + 0.14f * shift), size.height * 0.16f),
                        radius = size.minDimension * 0.68f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonViolet.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * (0.82f - 0.14f * shift), size.height * 0.72f),
                        radius = size.minDimension * 0.74f
                    )
                )
                val particleCount = if (reducedMotion) 10 else 30
                for (i in 0 until particleCount) {
                    val angle = (i * 2.39996) + (if (reducedMotion) 0.0 else shift * PI)
                    val radiusFactor = ((i % 7) + 1) / 8f
                    val px = size.width * 0.5f + cos(angle).toFloat() * size.width * 0.45f * radiusFactor
                    val py = size.height * 0.5f + sin(angle).toFloat() * size.height * 0.45f * radiusFactor
                    drawCircle(
                        color = if (i % 2 == 0) NeonCyan.copy(alpha = 0.36f) else NeonPurple.copy(alpha = 0.32f),
                        radius = if (i % 3 == 0) 3.5f else 2.0f,
                        center = Offset(px, py)
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = NeonCyan.copy(alpha = 0.65f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0B1122).copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                listOf(accentColor, NeonViolet.copy(alpha = 0.55f), NeonCyan.copy(alpha = 0.40f))
            )
        ),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun RiyaAnimatedOrb(
    state: AssistantState,
    reducedMotion: Boolean,
    size: Dp = 250.dp,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "nexa_3d_sculpted_orb")
    val parrotOrbitRad by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    AssistantState.THINKING -> 2800
                    AssistantState.LISTENING -> 4200
                    AssistantState.SPEAKING -> 3400
                    else -> 6800
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_parrot_orbit"
    )
    val wingFlapPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_parrot_wings"
    )
    val plasmaSpin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "plasma_spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val coreColor = when (state) {
        AssistantState.IDLE -> NeonCyan
        AssistantState.LISTENING -> Color(0xFF00FFA3)
        AssistantState.THINKING -> NeonViolet
        AssistantState.SPEAKING -> NeonPurple
    }

    Box(
        modifier = Modifier
            .size(size)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseR = this.size.minDimension * 0.28f * (if (reducedMotion) 1f else pulse)

            // 1. Deep outer atmospheric cyan-violet volumetric halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.42f),
                        NeonViolet.copy(alpha = 0.28f),
                        NeonBlue.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = baseR * 2.15f
                ),
                radius = baseR * 2.15f,
                center = c
            )

            // 2. Sculpted 3D base sphere with upper-left cyan light and lower-right violet shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE6FFFF),
                        coreColor,
                        Color(0xFF1F6FEB),
                        NeonViolet,
                        Color(0xFF160B2E)
                    ),
                    center = Offset(c.x - baseR * 0.34f, c.y - baseR * 0.34f),
                    radius = baseR * 1.48f
                ),
                radius = baseR,
                center = c
            )

            // 3. Volumetric plasma ridges / procedural energy veins inside the sphere for 3D depth
            val spinDeg = if (reducedMotion) 18f else plasmaSpin
            val ridgeLayers = if (size >= 140.dp) 14 else 6
            for (k in 0 until ridgeLayers) {
                val frac = (k + 1).toFloat() / (ridgeLayers + 1)
                val rLayer = baseR * (0.30f + 0.64f * frac)
                val offsetAngle = (k * 1.35 + spinDeg * (PI / 180.0) * (if (k % 2 == 0) 1.0 else -0.8))
                val lx = c.x + cos(offsetAngle).toFloat() * (baseR * 0.14f * (1f - frac))
                val ly = c.y + sin(offsetAngle).toFloat() * (baseR * 0.14f * (1f - frac))

                rotate(degrees = spinDeg * (if (k % 2 == 0) 1.2f else -1.1f) + k * 27f, pivot = Offset(lx, ly)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.White.copy(alpha = 0.48f),
                                NeonCyan.copy(alpha = 0.55f),
                                NeonPurple.copy(alpha = 0.50f),
                                Color.Transparent
                            )
                        ),
                        startAngle = (k * 31f) % 360f,
                        sweepAngle = 195f,
                        useCenter = false,
                        topLeft = Offset(lx - rLayer, ly - rLayer * 0.86f),
                        size = Size(rLayer * 2f, rLayer * 1.72f),
                        style = Stroke(width = (baseR * 0.085f).coerceAtLeast(1.4.dp.toPx()), cap = StrokeCap.Round)
                    )
                }
            }

            // 4. Inner rim lighting & top-left specular highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        NeonCyan.copy(alpha = 0.55f),
                        NeonPurple.copy(alpha = 0.65f)
                    ),
                    center = c,
                    radius = baseR
                ),
                radius = baseR,
                center = c
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(c.x - baseR * 0.36f, c.y - baseR * 0.36f),
                    radius = baseR * 0.45f
                ),
                radius = baseR * 0.45f,
                center = Offset(c.x - baseR * 0.36f, c.y - baseR * 0.36f)
            )

            // 5. Large, sculptural 3D winged parrots orbiting around the orb
            val parrotCount = if (size >= 150.dp) 6 else if (size >= 70.dp) 4 else 3
            val orbitRx = baseR * 1.54f
            val orbitRy = baseR * 1.32f
            val parrotScale = if (size >= 150.dp) {
                (this.size.minDimension / 152.dp.toPx()).coerceIn(1.05f, 1.55f)
            } else {
                (this.size.minDimension / 138.dp.toPx()).coerceIn(0.42f, 0.78f)
            }

            for (i in 0 until parrotCount) {
                val offset = i * ((2.0 * PI).toFloat() / parrotCount)
                val theta = if (reducedMotion) offset else parrotOrbitRad + offset
                val px = c.x + cos(theta) * orbitRx
                val py = c.y + sin(theta) * orbitRy
                val flap = if (reducedMotion) 0.35f else sin(wingFlapPhase + offset)
                val headingDeg = (theta * (180.0 / PI)).toFloat() + 90f

                draw3DHolographicParrot(
                    center = Offset(px, py),
                    angleDegrees = headingDeg,
                    scaleFactor = parrotScale,
                    wingFlap = flap,
                    isCyanPrimary = i % 2 == 0,
                    glowAlpha = 1.0f
                )
            }
        }

        if (size >= 120.dp) {
            val labelText = when (state) {
                AssistantState.IDLE -> "NEXA"
                AssistantState.LISTENING -> "LISTEN"
                AssistantState.THINKING -> "THINK"
                AssistantState.SPEAKING -> "SPEAK"
            }
            Box(contentAlignment = Alignment.Center) {
                // Soft cyan-violet halo behind label for glowing 3D contrast
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF041022).copy(alpha = 0.75f)
                )
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFE8FFFF)
                )
            }
        }
    }
}

@Composable
fun AudioVisualizerBars(
    active: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "neon_waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val amp = when {
            reducedMotion -> h * 0.16f
            !active -> h * 0.14f
            else -> h * 0.44f
        }
        val curPhase = if (reducedMotion) 0.5f else phase

        val waveGlow = Path().apply {
            moveTo(0f, midY)
            val steps = 80
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val envelope = sin(t * PI).toFloat()
                val y = midY + sin(t * 24.0 + curPhase).toFloat() * amp * envelope
                lineTo(x, y)
            }
        }
        val waveSub = Path().apply {
            moveTo(0f, midY)
            val steps = 80
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val envelope = sin(t * PI).toFloat()
                val y = midY + sin(t * 15.0 - curPhase * 1.3).toFloat() * (amp * 0.65f) * envelope
                lineTo(x, y)
            }
        }

        // Outer neon bloom + crisp core stroke
        drawPath(
            path = waveGlow,
            brush = Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.35f), NeonViolet.copy(alpha = 0.35f), NeonPurple.copy(alpha = 0.35f))),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = waveGlow,
            brush = Brush.horizontalGradient(listOf(NeonCyan, Color.White, NeonViolet, NeonPurple)),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = waveSub,
            brush = Brush.horizontalGradient(listOf(NeonPurple, NeonCyan, NeonViolet)),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun RoamingParrotsAroundMic(
    active: Boolean,
    reducedMotion: Boolean,
    lowPerformance: Boolean,
    modifier: Modifier = Modifier
) {
    if (lowPerformance) return

    val transition = rememberInfiniteTransition(label = "mic_tap_roaming_parrots")
    val angleRad by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 3200 else 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mic_parrot_orbit"
    )
    val wingPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 340, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mic_parrot_wing"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val rx = this.size.width * 0.43f
        val ry = this.size.height * 0.43f
        val birdCount = 4

        for (i in 0 until birdCount) {
            val offset = i * ((2.0 * PI).toFloat() / birdCount)
            val theta = if (reducedMotion) offset else angleRad + offset
            val bx = cx + cos(theta) * rx
            val by = cy + sin(theta) * ry
            val flap = if (reducedMotion) 0.3f else sin(wingPhase + offset)
            val heading = (theta * (180.0 / PI)).toFloat() + 90f

            draw3DHolographicParrot(
                center = Offset(bx, by),
                angleDegrees = heading,
                scaleFactor = 0.72f,
                wingFlap = flap,
                isCyanPrimary = i % 2 == 0,
                glowAlpha = if (active) 0.98f else 0.78f
            )
        }
    }
}
