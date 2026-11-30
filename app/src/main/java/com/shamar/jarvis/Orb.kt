package com.shamar.jarvis

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

@Composable
fun Orb(state: VState, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "orb")
    val fast = state == VState.THINKING
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (fast) 700 else 1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val rot by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (fast) 2500 else 10000, easing = LinearEasing)),
        label = "rot"
    )
    val c1 = MaterialTheme.colorScheme.primary
    val c2 = MaterialTheme.colorScheme.secondary
    val amp = when (state) {
        VState.IDLE -> 0.03f
        VState.LISTENING -> 0.10f
        VState.THINKING -> 0.05f
        VState.SPEAKING -> 0.15f
    }
    Canvas(modifier) {
        val c = center
        val base = size.minDimension / 2f
        val k = 1f + amp * pulse
        drawCircle(
            brush = Brush.radialGradient(listOf(c1.copy(alpha = 0.35f), Color.Transparent), center = c, radius = base * k),
            radius = base * k,
            center = c
        )
        drawCircle(color = c1, radius = base * 0.78f * k, center = c, style = Stroke(width = 3.dp.toPx()))
        rotate(rot, pivot = c) {
            drawCircle(
                color = c1,
                radius = base * 0.64f * k,
                center = c,
                style = Stroke(width = 4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(34f, 26f)))
            )
        }
        rotate(-rot * 1.5f, pivot = c) {
            drawCircle(
                color = c2,
                radius = base * 0.50f * k,
                center = c,
                style = Stroke(width = 4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(60f, 30f)))
            )
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f), c1), center = c, radius = base * 0.34f * k),
            radius = base * 0.34f * k,
            center = c
        )
    }
}
