package com.antoniovass.loopi.ui.home
import androidx.compose.animation.core.animateFloat
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.antoniovass.loopi.R
import com.antoniovass.loopi.ui.components.ringColorFor
import com.antoniovass.loopi.ui.theme.TextSecondary
import com.antoniovass.loopi.ui.theme.Track

/** Loopi's mood, driven by how much of the daily limit has been used. */
enum class LoopiMood(val label: String, val line: String, val gloom: Float) {
    CHILL("Chill", "Look at us, touching grass.", 0f),
    RUNNING("On the wheel", "Okay… we're running a bit now.", 0.25f),
    DIZZY("Dizzy", "The wheel is spinning really fast…", 0.6f),
    WIPED("Wiped out", "We need a break. Hop off?", 1f);

    companion object {
        fun from(fraction: Float): LoopiMood = when {
            fraction < 0.6f -> CHILL
            fraction < 0.9f -> RUNNING
            fraction < 1f -> DIZZY
            else -> WIPED
        }
    }
}

/**
 * Home hero: Loopi on his hill. The world turns grey and Loopi's animation
 * changes as you use up your daily limit. Tap the scene to preview every mood.
 */
@Composable
fun LoopiScene(usedMinutes: Int, limitMinutes: Int, modifier: Modifier = Modifier) {
    val fraction = if (limitMinutes > 0) usedMinutes.toFloat() / limitMinutes else 0f
    // -1 = show the real mood; 0..3 = previewing that mood (for testing and demo videos).
    var previewIndex by rememberSaveable { mutableIntStateOf(-1) }
    val mood = if (previewIndex >= 0) LoopiMood.entries[previewIndex] else LoopiMood.from(fraction)

    val gloom by animateFloatAsState(mood.gloom, tween(1200), label = "gloom")

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(400.dp)
                .clip(RoundedCornerShape(28.dp))
                .clickable {
                    previewIndex = if (previewIndex >= LoopiMood.entries.lastIndex) -1 else previewIndex + 1
                },
        ) {
            // Two worlds: healthy fades into gloomy as the mood worsens.
            Image(
                painterResource(R.drawable.loopi_bg_healthy),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Image(
                painterResource(R.drawable.loopi_bg_gloomy),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = gloom,
                modifier = Modifier.fillMaxSize(),
            )

            // Speech bubble
            AnimatedContent(
                targetState = mood,
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInVertically { -it / 2 }) togetherWith fadeOut(tween(150))
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp, start = 24.dp, end = 24.dp),
                label = "bubble",
            ) { m ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(2.5.dp, Color(0xFF1B1B1F)),
                ) {
                    Text(
                        m.line,
                        color = Color(0xFF1B1B1F),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }

            // Loopi: pops in with a bounce whenever the mood changes.
            AnimatedContent(
                targetState = mood,
                transitionSpec = {
                    (scaleIn(initialScale = 0.5f, animationSpec = spring(dampingRatio = 0.45f, stiffness = 260f)) +
                        fadeIn(tween(200))) togetherWith (scaleOut(targetScale = 0.8f) + fadeOut(tween(150)))
                },
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp),
                label = "loopi",
            ) { m -> LoopiCharacter(m) }

            // Preview hint
            Text(
                if (previewIndex >= 0) "Preview: ${mood.label} · tap again" else "Tap to preview Loopi's moods",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .background(Color(0x99000000), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        UsageSummary(usedMinutes, limitMinutes)
    }
}

@Composable
private fun LoopiCharacter(mood: LoopiMood) {
    val t = rememberInfiniteTransition(label = "loopiMotion")
    when (mood) {
        LoopiMood.CHILL -> {
            // Slow breathing + gentle hop, empty wheel resting beside him.
            val breathe by t.animateFloat(1f, 1.04f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
            val hop by t.animateFloat(0f, -8f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hop")
            Row(verticalAlignment = Alignment.Bottom) {
                Sprite(R.drawable.loopi_chill, 190.dp, "Loopi relaxing with a flower", Modifier.graphicsLayer {
                    scaleX = breathe; scaleY = breathe
                    translationY = hop.dp.toPx()
                    transformOrigin = TransformOrigin(0.5f, 1f)
                })
                Spacer(Modifier.width(8.dp))
                Sprite(R.drawable.loopi_wheel, 100.dp, null, Modifier.graphicsLayer { alpha = 0.9f })
            }
        }

        LoopiMood.RUNNING -> {
            // Quick bobbing and a tiny tilt: running in the wheel.
            val bob by t.animateFloat(0f, -10f, infiniteRepeatable(tween(220, easing = LinearEasing), RepeatMode.Reverse), label = "bob")
            val tilt by t.animateFloat(-2f, 2f, infiniteRepeatable(tween(160, easing = LinearEasing), RepeatMode.Reverse), label = "tilt")
            Sprite(R.drawable.loopi_running, 250.dp, "Loopi running on his wheel", Modifier.graphicsLayer {
                translationY = bob.dp.toPx()
                rotationZ = tilt
            })
        }

        LoopiMood.DIZZY -> {
            // Wobbling side to side, about to fall over.
            val wobble by t.animateFloat(-10f, 10f, infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")
            val sway by t.animateFloat(-10f, 10f, infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sway")
            Sprite(R.drawable.loopi_dizzy, 230.dp, "Loopi dizzy with swirly eyes", Modifier.graphicsLayer {
                rotationZ = wobble
                translationX = sway.dp.toPx()
                transformOrigin = TransformOrigin(0.5f, 1f)
            })
        }

        LoopiMood.WIPED -> {
            // Slow, heavy snoring breath.
            val snore by t.animateFloat(1f, 0.94f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "snore")
            Sprite(R.drawable.loopi_wiped, 240.dp, "Loopi flopped flat, exhausted", Modifier.graphicsLayer {
                scaleY = snore
                scaleX = 2f - snore
                transformOrigin = TransformOrigin(0.5f, 1f)
            })
        }
    }
}

@Composable
private fun Sprite(@DrawableRes res: Int, size: Dp, description: String?, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(res),
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

/** Minutes used, a progress bar coloured by stage, and minutes left. */
@Composable
private fun UsageSummary(usedMinutes: Int, limitMinutes: Int) {
    val target = if (limitMinutes > 0) (usedMinutes.toFloat() / limitMinutes).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(target, tween(900, easing = FastOutSlowInEasing), label = "usage")
    val color = ringColorFor(target)
    val left = (limitMinutes - usedMinutes).coerceAtLeast(0)

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$usedMinutes", style = MaterialTheme.typography.displayLarge)
            Text(
                " / $limitMinutes min",
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth(0.8f)
                .height(12.dp)
                .clip(CircleShape)
                .background(Track),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (left > 0) "$left min left today" else "Daily limit reached",
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}
