package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyVioletSoft
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Immutable
data class HeartBurstEvent(
    val id: Long,
    val origin: Offset,
    val tiltDegrees: Float = Random.nextFloat() * 32f - 16f,
    val swayAmplitudeDp: Float = (Random.nextFloat() * 14f + 6f) * if (Random.nextBoolean()) 1f else -1f
)

private val HeartVisualSize = 96.dp
private val GlowHaloSize = 132.dp
private val FloatDistanceDp = 112.dp

/**
 * Renders floating, glowing gradient hearts anchored at each double-tap coordinate.
 * Supports rapid consecutive double-taps without canceling earlier bursts.
 */
@Composable
fun FloatingHeartOverlay(
    events: List<HeartBurstEvent>,
    onEventFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (events.isEmpty()) return

    val density = LocalDensity.current
    val halfHeartPx = with(density) { (GlowHaloSize / 2).toPx() }
    val floatDistancePx = with(density) { FloatDistanceDp.toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }

        events.forEach { event ->
            key(event.id) {
                FloatingHeartItem(
                    event = event,
                    halfBoxPx = halfHeartPx,
                    maxWidthPx = maxWidthPx,
                    maxHeightPx = maxHeightPx,
                    floatDistancePx = floatDistancePx,
                    onFinished = { onEventFinished(event.id) }
                )
            }
        }
    }
}

@Composable
private fun FloatingHeartItem(
    event: HeartBurstEvent,
    halfBoxPx: Float,
    maxWidthPx: Float,
    maxHeightPx: Float,
    floatDistancePx: Float,
    onFinished: () -> Unit
) {
    val density = LocalDensity.current
    val swayAmplitudePx = with(density) { event.swayAmplitudeDp.dp.toPx() }
    val padPx = with(density) { 44.dp.toPx() }

    val progress = remember(event.id) { Animatable(0f) }
    val popScale = remember(event.id) { Animatable(0.25f) }
    val ringProgress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        val floatJob = launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing)
            )
        }
        val ringJob = launch {
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 460, easing = LinearOutSlowInEasing)
            )
        }
        popScale.animateTo(
            targetValue = 1.18f,
            animationSpec = tween(durationMillis = 160, easing = LinearOutSlowInEasing)
        )
        popScale.animateTo(
            targetValue = 0.96f,
            animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
        )
        popScale.animateTo(
            targetValue = 1.06f,
            animationSpec = tween(durationMillis = 650, easing = FastOutLinearInEasing)
        )
        floatJob.join()
        ringJob.join()
        onFinished()
    }

    val clampedX = if (maxWidthPx > padPx * 2f) {
        event.origin.x.coerceIn(padPx, maxWidthPx - padPx)
    } else {
        maxWidthPx / 2f
    }
    val clampedY = if (maxHeightPx > padPx * 2f) {
        event.origin.y.coerceIn(padPx, maxHeightPx - padPx)
    } else {
        maxHeightPx / 2f
    }

    val heartBrush = remember {
        Brush.linearGradient(
            colors = listOf(ZuppyPink, ZuppyCoral, ZuppyVioletSoft)
        )
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (clampedX - halfBoxPx).roundToInt(),
                    y = (clampedY - halfBoxPx).roundToInt()
                )
            }
            .size(GlowHaloSize)
    ) {
        // Subtle expanding ripple ring & soft halo at the tap origin
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rp = ringProgress.value
                    alpha = (1f - rp).coerceIn(0f, 1f) * 0.72f
                }
        ) {
            val rp = ringProgress.value
            val maxRadius = size.minDimension * 0.46f
            drawCircle(
                color = ZuppyPink.copy(alpha = 0.34f * (1f - rp)),
                radius = maxRadius * (0.28f + 0.72f * rp),
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = maxRadius * (0.25f + 0.7f * rp),
                center = center,
                style = Stroke(width = (3.5.dp.toPx() * (1f - rp)).coerceAtLeast(1f))
            )
        }

        // Main glowing gradient heart floating upward with gentle sway & tilt
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(HeartVisualSize)
                .offset {
                    val p = progress.value
                    val baseOffsetPx = ((GlowHaloSize - HeartVisualSize) / 2).toPx()
                    val sway = sin(p * PI * 1.4).toFloat() * swayAmplitudePx
                    IntOffset(
                        x = (baseOffsetPx + sway).roundToInt(),
                        y = (baseOffsetPx - p * floatDistancePx).roundToInt()
                    )
                }
                .graphicsLayer {
                    val p = progress.value
                    val s = popScale.value
                    scaleX = s
                    scaleY = s
                    rotationZ = event.tiltDegrees * (1f - p * 0.35f)
                    alpha = when {
                        p < 0.12f -> p / 0.12f
                        p > 0.58f -> ((1f - p) / 0.42f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithCache {
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = heartBrush, blendMode = BlendMode.SrcAtop)
                    }
                }
        )
    }
}

@Immutable
data class EmojiBurstEvent(
    val id: Long,
    val emoji: String,
    val horizontalBias: Float = Random.nextFloat() * 0.5f + 0.25f,
    val tiltDegrees: Float = Random.nextFloat() * 26f - 13f
)

/**
 * Renders lightweight rising emoji bursts when a user taps a quick reaction in Stories.
 */
@Composable
fun FloatingEmojiBurstOverlay(
    events: List<EmojiBurstEvent>,
    onEventFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (events.isEmpty()) return

    val density = LocalDensity.current
    val riseDistancePx = with(density) { 210.dp.toPx() }
    val baseSizePx = with(density) { 46.dp.toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        events.forEach { event ->
            key(event.id) {
                FloatingEmojiItem(
                    event = event,
                    startX = (widthPx * event.horizontalBias - baseSizePx / 2f).coerceIn(0f, (widthPx - baseSizePx).coerceAtLeast(0f)),
                    startY = (heightPx * 0.72f).coerceAtLeast(0f),
                    riseDistancePx = riseDistancePx,
                    onFinished = { onEventFinished(event.id) }
                )
            }
        }
    }
}

@Composable
private fun FloatingEmojiItem(
    event: EmojiBurstEvent,
    startX: Float,
    startY: Float,
    riseDistancePx: Float,
    onFinished: () -> Unit
) {
    val density = LocalDensity.current
    val swayPx = with(density) { 18.dp.toPx() }
    val progress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 980, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    androidx.compose.material3.Text(
        text = event.emoji,
        fontSize = androidx.compose.ui.unit.TextUnit(40f, androidx.compose.ui.unit.TextUnitType.Sp),
        modifier = Modifier
            .offset {
                val p = progress.value
                val sway = sin(p * PI * 1.6).toFloat() * swayPx
                IntOffset(
                    x = (startX + sway).roundToInt(),
                    y = (startY - p * riseDistancePx).roundToInt()
                )
            }
            .graphicsLayer {
                val p = progress.value
                val scale = when {
                    p < 0.16f -> 0.35f + (p / 0.16f) * 0.9f
                    p < 0.30f -> 1.25f - ((p - 0.16f) / 0.14f) * 0.25f
                    else -> 1f + (p - 0.3f) * 0.12f
                }
                scaleX = scale
                scaleY = scale
                rotationZ = event.tiltDegrees * (1f - p * 0.4f)
                alpha = when {
                    p < 0.10f -> p / 0.10f
                    p > 0.62f -> ((1f - p) / 0.38f).coerceIn(0f, 1f)
                    else -> 1f
                }
            }
    )
}
