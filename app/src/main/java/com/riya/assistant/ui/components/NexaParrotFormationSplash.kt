package com.riya.assistant.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.riya.assistant.ui.theme.AmoledVoid
import com.riya.assistant.ui.theme.NeonBlue
import com.riya.assistant.ui.theme.NeonCyan
import com.riya.assistant.ui.theme.NeonPurple
import com.riya.assistant.ui.theme.NeonViolet
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class ParrotAgent(
    val startNormX: Float,
    val startNormY: Float,
    val letterIndex: Int,
    val targetLocalX: Float,
    val targetLocalY: Float,
    val phaseOffset: Float,
    val wingSpeedMult: Float,
    val isCyanPrimary: Boolean
)

@Composable
fun NexaParrotFormationSplash(
    assistantName: String,
    reducedMotion: Boolean,
    onFinished: () -> Unit
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        started = true
        delay(if (reducedMotion) 1100L else 3000L)
        onFinished()
    }

    val assemblyProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 500 else 2100,
            easing = FastOutSlowInEasing
        ),
        label = "nexa_parrot_assembly"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "parrot_wings_and_aura")
    val wingFlapPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wing_flap"
    )
    val ringSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_spin"
    )

    val parrots = remember {
        listOf(
            // N
            ParrotAgent(-0.16f, -0.08f, 0, -0.8f, -0.9f, 0.0f, 1.08f, true),
            ParrotAgent(-0.22f, 0.52f, 0, -0.8f, 0.0f, 0.7f, 0.96f, false),
            ParrotAgent(-0.14f, 1.14f, 0, -0.8f, 0.9f, 1.4f, 1.12f, true),
            ParrotAgent(0.24f, -0.16f, 0, 0.0f, 0.0f, 2.1f, 1.02f, false),
            ParrotAgent(0.36f, 1.16f, 0, 0.8f, -0.9f, 2.8f, 1.09f, true),
            // E
            ParrotAgent(0.12f, -0.18f, 1, -0.75f, -0.9f, 0.4f, 1.14f, false),
            ParrotAgent(0.46f, -0.15f, 1, 0.75f, -0.9f, 1.1f, 0.98f, true),
            ParrotAgent(0.18f, 1.16f, 1, -0.35f, 0.0f, 1.9f, 1.05f, true),
            ParrotAgent(0.42f, 1.18f, 1, -0.75f, 0.9f, 2.5f, 0.94f, false),
            ParrotAgent(0.56f, -0.12f, 1, 0.75f, 0.9f, 3.1f, 1.07f, true),
            // X
            ParrotAgent(0.66f, -0.16f, 2, -0.8f, -0.9f, 0.2f, 1.04f, true),
            ParrotAgent(1.14f, 0.14f, 2, 0.8f, -0.9f, 0.9f, 1.15f, false),
            ParrotAgent(0.72f, 1.14f, 2, 0.0f, 0.0f, 1.7f, 1.00f, true),
            ParrotAgent(1.18f, 0.86f, 2, -0.8f, 0.9f, 2.4f, 1.06f, false),
            ParrotAgent(0.86f, 1.18f, 2, 0.8f, 0.9f, 3.0f, 0.95f, true),
            // A
            ParrotAgent(0.96f, -0.16f, 3, 0.0f, -0.95f, 0.5f, 1.10f, false),
            ParrotAgent(1.20f, 0.34f, 3, -0.55f, 0.1f, 1.2f, 0.98f, true),
            ParrotAgent(1.16f, 0.66f, 3, 0.55f, 0.1f, 2.0f, 1.12f, false),
            ParrotAgent(1.22f, 1.06f, 3, -0.85f, 0.9f, 2.7f, 1.02f, true),
            ParrotAgent(1.06f, 1.16f, 3, 0.85f, 0.9f, 3.3f, 1.06f, false)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledVoid)
            .clickable { onFinished() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerX = w * 0.5f
            val centerY = h * 0.45f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.22f + 0.12f * assemblyProgress),
                        NeonViolet.copy(alpha = 0.18f * assemblyProgress),
                        Color.Transparent
                    ),
                    center = Offset(centerX, centerY),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(centerX, centerY)
            )

            // Twin tilted holographic orbital rings behind NEXA & orb (matching reference)
            val ringRx = w * 0.38f
            val ringRy = w * 0.22f
            rotate(degrees = if (reducedMotion) -28f else -28f + ringSpin * 0.18f, pivot = Offset(centerX, centerY + w * 0.06f)) {
                drawOval(
                    brush = Brush.sweepGradient(listOf(NeonCyan, NeonViolet, NeonBlue, NeonCyan)),
                    topLeft = Offset(centerX - ringRx, centerY + w * 0.06f - ringRy),
                    size = Size(ringRx * 2f, ringRy * 2f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            rotate(degrees = if (reducedMotion) 28f else 28f - ringSpin * 0.18f, pivot = Offset(centerX, centerY + w * 0.06f)) {
                drawOval(
                    brush = Brush.sweepGradient(listOf(NeonPurple, NeonCyan, NeonViolet, NeonPurple)),
                    topLeft = Offset(centerX - ringRx * 0.92f, centerY + w * 0.06f - ringRy * 0.92f),
                    size = Size(ringRx * 1.84f, ringRy * 1.84f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val totalWordWidth = w * 0.76f
            val letterSlotWidth = totalWordWidth / 4f
            val letterHalfW = letterSlotWidth * 0.34f
            val letterHalfH = letterSlotWidth * 0.46f
            val wordLeft = centerX - totalWordWidth * 0.5f

            val letterReveal = ((assemblyProgress - 0.32f) / 0.68f).coerceIn(0f, 1f)
            if (letterReveal > 0f) {
                drawNexaNeonLetters(
                    wordLeft = wordLeft,
                    slotWidth = letterSlotWidth,
                    centerY = centerY,
                    halfW = letterHalfW,
                    halfH = letterHalfH,
                    alpha = letterReveal
                )
            }

            val orbCenter = Offset(centerX, centerY + letterHalfH * 2.5f)
            val orbRadius = (w * 0.115f) * (0.35f + 0.65f * assemblyProgress)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.98f * assemblyProgress),
                        NeonCyan,
                        NeonViolet,
                        NeonBlue.copy(alpha = 0.75f),
                        Color.Transparent
                    ),
                    center = Offset(orbCenter.x - orbRadius * 0.25f, orbCenter.y - orbRadius * 0.25f),
                    radius = orbRadius * 1.55f
                ),
                radius = orbRadius,
                center = orbCenter
            )

            val t = assemblyProgress
            val easeT = 1f - (1f - t) * (1f - t) * (1f - t)
            val settleFactor = ((t - 0.78f) / 0.22f).coerceIn(0f, 1f)

            parrots.forEachIndexed { idx, p ->
                val startX = p.startNormX * w
                val startY = p.startNormY * h
                val letterCenterX = wordLeft + letterSlotWidth * (p.letterIndex + 0.5f)
                val targetX = letterCenterX + p.targetLocalX * letterHalfW
                val targetY = centerY + p.targetLocalY * letterHalfH

                val swirlStrength = sin(easeT * PI).toFloat() * (w * 0.17f)
                val swirlAngle = p.phaseOffset + easeT * 4.4f
                val curX = startX + (targetX - startX) * easeT + cos(swirlAngle) * swirlStrength
                val curY = startY + (targetY - startY) * easeT + sin(swirlAngle) * swirlStrength

                val dx = targetX - curX
                val dy = targetY - curY
                val flightHeadingDeg = (atan2(dy, dx) * (180.0 / PI)).toFloat() + 90f
                val displayAngle = flightHeadingDeg * (1f - settleFactor)

                if (t < 0.96f) {
                    val tailX = curX - cos(atan2(dy, dx)) * (w * 0.15f * (1f - settleFactor))
                    val tailY = curY - sin(atan2(dy, dx)) * (w * 0.15f * (1f - settleFactor))
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                (if (p.isCyanPrimary) NeonCyan else NeonPurple).copy(alpha = 0.85f * (1f - settleFactor))
                            ),
                            start = Offset(tailX, tailY),
                            end = Offset(curX, curY)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(curX, curY),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                val flap = if (reducedMotion) {
                    0.35f
                } else {
                    sin(wingFlapPhase * p.wingSpeedMult + p.phaseOffset) * (1f - 0.5f * settleFactor)
                }
                val parrotScale = (1.32f - 0.58f * settleFactor) * (w / 410f)

                draw3DHolographicParrot(
                    center = Offset(curX, curY),
                    angleDegrees = displayAngle,
                    scaleFactor = parrotScale,
                    wingFlap = flap,
                    isCyanPrimary = p.isCyanPrimary,
                    glowAlpha = 0.98f - 0.18f * settleFactor
                )

                if (idx % 2 == 0 && t < 0.95f) {
                    val shardX = curX + cos(p.phaseOffset + t * 8f) * 28.dp.toPx()
                    val shardY = curY + sin(p.phaseOffset + t * 8f) * 28.dp.toPx()
                    drawEnergyShard(
                        center = Offset(shardX, shardY),
                        sizePx = 7.5.dp.toPx() * (1f - settleFactor),
                        color = if (p.isCyanPrimary) NeonCyan else NeonPurple
                    )
                }
            }
        }
    }
}

internal fun DrawScope.draw3DHolographicParrot(
    center: Offset,
    angleDegrees: Float,
    scaleFactor: Float,
    wingFlap: Float,
    isCyanPrimary: Boolean,
    glowAlpha: Float
) {
    val primary = if (isCyanPrimary) NeonCyan else NeonPurple
    val secondary = if (isCyanPrimary) NeonViolet else NeonBlue
    val deepShadow = Color(0xFF0A1128)

    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = angleDegrees, pivot = Offset.Zero)
        scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero)
    }) {
        // Volumetric 3D aura bloom behind parrot
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.48f * glowAlpha), secondary.copy(alpha = 0.22f * glowAlpha), Color.Transparent),
                center = Offset.Zero,
                radius = 52f
            ),
            radius = 52f,
            center = Offset.Zero
        )

        val wingTipX = 46f * (0.72f + 0.28f * cos(wingFlap))
        val wingTipY = -16f + 24f * wingFlap
        val midWingY = -20f + 13f * wingFlap

        // Left 3D sculpted wing (deep under-shadow + primary coverts + individual feather vanes)
        val leftOuterWing = Path().apply {
            moveTo(-3f, -6f)
            cubicTo(-20f, midWingY - 12f, -wingTipX * 0.84f, wingTipY - 8f, -wingTipX, wingTipY)
            cubicTo(-wingTipX * 0.72f, wingTipY + 15f, -18f, 11f, -4f, 7f)
            close()
        }
        drawPath(
            path = leftOuterWing,
            brush = Brush.linearGradient(
                colors = listOf(Color.White, primary, secondary, deepShadow),
                start = Offset(-2f, -8f),
                end = Offset(-wingTipX, wingTipY + 8f)
            )
        )
        drawPath(
            path = leftOuterWing,
            color = Color.White.copy(alpha = 0.85f),
            style = Stroke(width = 1.6f)
        )

        // Individual left primary feather vanes & glowing tip nodes
        for (f in 1..5) {
            val frac = f / 5.5f
            val fx = -5f - (wingTipX - 6f) * frac
            val fy = -2f + (wingTipY + 5f) * frac
            drawLine(
                color = Color.White.copy(alpha = 0.68f * glowAlpha),
                start = Offset(-4f - 8f * frac, -1f + 3f * frac),
                end = Offset(fx, fy),
                strokeWidth = 1.35f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 2.4f, center = Offset(-wingTipX * 0.62f, wingTipY + 2f))

        // Right 3D sculpted wing
        val rightOuterWing = Path().apply {
            moveTo(3f, -6f)
            cubicTo(20f, midWingY - 12f, wingTipX * 0.84f, wingTipY - 8f, wingTipX, wingTipY)
            cubicTo(wingTipX * 0.72f, wingTipY + 15f, 18f, 11f, 4f, 7f)
            close()
        }
        drawPath(
            path = rightOuterWing,
            brush = Brush.linearGradient(
                colors = listOf(Color.White, primary, secondary, deepShadow),
                start = Offset(2f, -8f),
                end = Offset(wingTipX, wingTipY + 8f)
            )
        )
        drawPath(
            path = rightOuterWing,
            color = Color.White.copy(alpha = 0.85f),
            style = Stroke(width = 1.6f)
        )

        for (f in 1..5) {
            val frac = f / 5.5f
            val fx = 5f + (wingTipX - 6f) * frac
            val fy = -2f + (wingTipY + 5f) * frac
            drawLine(
                color = Color.White.copy(alpha = 0.68f * glowAlpha),
                start = Offset(4f + 8f * frac, -1f + 3f * frac),
                end = Offset(fx, fy),
                strokeWidth = 1.35f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 2.4f, center = Offset(wingTipX * 0.62f, wingTipY + 2f))

        // Long 3D streaming tail plumes
        val tailCenter = Path().apply {
            moveTo(-3.5f, 8f)
            lineTo(0f, 38f)
            lineTo(3.5f, 8f)
            close()
        }
        val tailLeft = Path().apply {
            moveTo(-4f, 8f)
            lineTo(-7f, 33f)
            lineTo(-1f, 10f)
            close()
        }
        val tailRight = Path().apply {
            moveTo(4f, 8f)
            lineTo(7f, 33f)
            lineTo(1f, 10f)
            close()
        }
        drawPath(path = tailCenter, brush = Brush.verticalGradient(listOf(Color.White, primary, secondary, Color.Transparent)))
        drawPath(path = tailLeft, brush = Brush.verticalGradient(listOf(primary, secondary, Color.Transparent)))
        drawPath(path = tailRight, brush = Brush.verticalGradient(listOf(secondary, primary, Color.Transparent)))

        // Sculpted 3D torso, head crest, and specular highlight
        val body = Path().apply {
            moveTo(0f, -24f)
            cubicTo(8f, -17f, 8f, -4f, 5f, 10f)
            lineTo(-5f, 10f)
            cubicTo(-8f, -4f, -8f, -17f, 0f, -24f)
            close()
        }
        drawPath(
            path = body,
            brush = Brush.radialGradient(
                colors = listOf(Color.White, primary, secondary, deepShadow),
                center = Offset(-2f, -10f),
                radius = 25f
            )
        )
        drawPath(path = body, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 1.1f))
        drawCircle(color = Color.White, radius = 2.0f, center = Offset(-1.8f, -14f))
        drawCircle(color = Color.White, radius = 2.0f, center = Offset(1.8f, -14f))
    }
}

private fun DrawScope.drawEnergyShard(center: Offset, sizePx: Float, color: Color) {
    if (sizePx <= 0.5f) return
    val p = Path().apply {
        moveTo(center.x, center.y - sizePx)
        lineTo(center.x + sizePx * 0.65f, center.y)
        lineTo(center.x, center.y + sizePx)
        lineTo(center.x - sizePx * 0.65f, center.y)
        close()
    }
    drawPath(path = p, color = color.copy(alpha = 0.92f))
}

private fun DrawScope.drawNexaNeonLetters(
    wordLeft: Float,
    slotWidth: Float,
    centerY: Float,
    halfW: Float,
    halfH: Float,
    alpha: Float
) {
    val strokeW = 6.dp.toPx()
    val glowStrokeW = 16.dp.toPx()

    val nCenter = wordLeft + slotWidth * 0.5f
    val pathN = Path().apply {
        moveTo(nCenter - halfW, centerY + halfH)
        lineTo(nCenter - halfW, centerY - halfH)
        lineTo(nCenter + halfW, centerY + halfH)
        lineTo(nCenter + halfW, centerY - halfH)
    }

    val eCenter = wordLeft + slotWidth * 1.5f
    val pathE = Path().apply {
        moveTo(eCenter + halfW, centerY - halfH)
        lineTo(eCenter - halfW, centerY - halfH)
        lineTo(eCenter - halfW, centerY + halfH)
        lineTo(eCenter + halfW, centerY + halfH)
        moveTo(eCenter - halfW, centerY)
        lineTo(eCenter + halfW * 0.75f, centerY)
    }

    val xCenter = wordLeft + slotWidth * 2.5f
    val pathX = Path().apply {
        moveTo(xCenter - halfW, centerY - halfH)
        lineTo(xCenter + halfW, centerY + halfH)
        moveTo(xCenter + halfW, centerY - halfH)
        lineTo(xCenter - halfW, centerY + halfH)
    }

    val aCenter = wordLeft + slotWidth * 3.5f
    val pathA = Path().apply {
        moveTo(aCenter - halfW, centerY + halfH)
        lineTo(aCenter, centerY - halfH)
        lineTo(aCenter + halfW, centerY + halfH)
        moveTo(aCenter - halfW * 0.55f, centerY + halfH * 0.2f)
        lineTo(aCenter + halfW * 0.55f, centerY + halfH * 0.2f)
    }

    val letters = listOf(
        pathN to NeonCyan,
        pathE to NeonBlue,
        pathX to NeonViolet,
        pathA to NeonPurple
    )

    for ((path, color) in letters) {
        drawPath(
            path = path,
            color = color.copy(alpha = 0.42f * alpha),
            style = Stroke(width = glowStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.98f * alpha),
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
