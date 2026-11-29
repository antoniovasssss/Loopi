package com.antoniovass.loopi.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.antoniovass.loopi.ui.theme.Amber
import com.antoniovass.loopi.ui.theme.Coral
import com.antoniovass.loopi.ui.theme.Mint
import com.antoniovass.loopi.ui.theme.TextSecondary
import com.antoniovass.loopi.ui.theme.Track

/** Colour for a usage fraction: calm -> warning -> over. */
fun ringColorFor(fraction: Float): Color = when {
    fraction < 0.6f -> Mint
    fraction < 0.9f -> Amber
    else -> Coral
}

@Composable
fun UsageRing(
    usedMinutes: Int,
    limitMinutes: Int,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 18.dp,
) {
    val target = if (limitMinutes > 0) (usedMinutes.toFloat() / limitMinutes).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "ringProgress",
    )
    val ringColor by animateColorAsState(targetValue = ringColorFor(target), label = "ringColor")
    val minutesLeft = (limitMinutes - usedMinutes).coerceAtLeast(0)

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "$usedMinutes", style = MaterialTheme.typography.displayLarge)
            Text(
                text = "of $limitMinutes min today",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (minutesLeft > 0) "$minutesLeft min left" else "Limit reached",
                style = MaterialTheme.typography.labelLarge,
                color = ringColor,
            )
        }
    }
}
