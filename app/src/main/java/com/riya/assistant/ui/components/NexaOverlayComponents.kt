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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.riya.assistant.core.model.AssistantState
import com.riya.assistant.ui.theme.GlassSurface
import com.riya.assistant.ui.theme.NeonBlue
import com.riya.assistant.ui.theme.NeonCyan
import com.riya.assistant.ui.theme.NeonPurple
import com.riya.assistant.ui.theme.NeonViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class NexaQuickChip(
    val label: String,
    val command: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun NexaGoogleStyleOverlayCard(
    assistantName: String,
    state: AssistantState,
    headlineText: String,
    subText: String,
    reducedMotion: Boolean,
    lowPerformance: Boolean,
    onOrbClick: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onExpandFullApp: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chips = listOf(
        NexaQuickChip("NEXT", "next", Icons.Default.DoubleArrow, NeonCyan),
        NexaQuickChip("CALL", "call ", Icons.Default.Call, Color(0xFF00FFA3)),
        NexaQuickChip("WHATSAPP", "whatsapp ", Icons.Default.Chat, Color(0xFF25D366)),
        NexaQuickChip("UPI PAY", "pay 100 to ", Icons.Default.Payments, NeonPurple)
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        shape = RoundedCornerShape(28.dp),
        color = GlassSurface.copy(alpha = 0.96f),
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(
                listOf(NeonCyan.copy(alpha = 0.88f), NeonViolet.copy(alpha = 0.92f), NeonPurple.copy(alpha = 0.88f))
            )
        ),
        shadowElevation = 18.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RiyaAnimatedOrb(
                    state = state,
                    reducedMotion = reducedMotion,
                    size = 56.dp,
                    onClick = onOrbClick
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$assistantName Assistant",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (subText.isNotBlank()) headlineText else state.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onExpandFullApp) {
                    Icon(Icons.Default.OpenInFull, contentDescription = "Open Full Nexa", tint = NeonCyan)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color(0xFFFF7B7B))
                }
            }

            if (!lowPerformance) {
                Spacer(Modifier.height(6.dp))
                NexaFluidWaveRibbon(
                    active = state == AssistantState.LISTENING || state == AssistantState.SPEAKING || state == AssistantState.THINKING,
                    reducedMotion = reducedMotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chips.forEach { chip ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF131D38))
                            .clickable { onQuickCommand(chip.command) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(chip.icon, contentDescription = chip.label, tint = chip.tint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = chip.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NexaFluidWaveRibbon(
    active: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "nexa_wave_ribbon")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (active) 1100 else 2600,
                easing = if (active) FastOutSlowInEasing else LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val amp = when {
            reducedMotion -> h * 0.22f
            !active -> h * 0.18f
            else -> h * 0.44f
        }
        val currentPhase = if (reducedMotion) 0.4f else phase

        val steps = 64
        val topWave = Path().apply {
            moveTo(0f, midY)
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val lobe = kotlin.math.abs(sin(t * PI * 3.0)).toFloat()
                val y = midY - lobe * amp * (0.65f + 0.35f * sin(currentPhase + t * 6.0).toFloat())
                lineTo(x, y)
            }
        }
        val bottomWave = Path().apply {
            moveTo(0f, midY)
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val lobe = kotlin.math.abs(sin(t * PI * 3.0)).toFloat()
                val y = midY + lobe * amp * (0.65f + 0.35f * cos(currentPhase - t * 6.0).toFloat())
                lineTo(x, y)
            }
        }

        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, NeonCyan.copy(alpha = 0.45f), NeonPurple.copy(alpha = 0.45f), Color.Transparent)),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5.dp.toPx()
        )
        drawPath(topWave, brush = Brush.horizontalGradient(listOf(NeonCyan, Color.White, NeonBlue, NeonCyan)), style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(bottomWave, brush = Brush.horizontalGradient(listOf(NeonViolet, NeonPurple, NeonCyan, NeonViolet)), style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun NexaRoamingParrotsAroundPopup(
    reducedMotion: Boolean,
    lowPerformance: Boolean,
    modifier: Modifier = Modifier
) {
    if (lowPerformance) return

    val transition = rememberInfiniteTransition(label = "popup_roaming_parrots")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "roam_orbit"
    )
    val wingPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 380, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "roam_wings"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cardCenterX = w * 0.5f
        val cardCenterY = h * 0.52f
        val rx = w * 0.44f
        val ry = h * 0.36f

        val count = 4
        for (i in 0 until count) {
            val phaseOffset = i * ((2.0 * PI).toFloat() / count)
            val theta = if (reducedMotion) phaseOffset else orbitAngle + phaseOffset
            val px = cardCenterX + cos(theta) * rx
            val py = cardCenterY + sin(theta) * ry
            val flap = if (reducedMotion) 0.35f else sin(wingPhase + phaseOffset)
            val headingDeg = (theta * (180.0 / PI)).toFloat() + 90f

            draw3DHolographicParrot(
                center = Offset(px, py),
                angleDegrees = headingDeg,
                scaleFactor = 1.05f * (w / 390f),
                wingFlap = flap,
                isCyanPrimary = i % 2 == 0,
                glowAlpha = 0.96f
            )
        }
    }
}
