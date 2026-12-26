package com.bhimanijay.sevenanime.ui.components.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Spring parameters adapted from NEORUAA/Glasmio `InteractiveHighlight.kt`.
 */
fun glasmioPressHighlightSpring() = spring(
    dampingRatio = 0.5f,
    stiffness = 300f,
    visibilityThreshold = 0.001f,
)

/**
 * Pure-Compose interactive radial press & specular rim highlight adapted from
 * NEORUAA/Glasmio `InteractiveHighlight` so it runs cleanly on minSdk 23+ without native NDK.
 */
@Stable
class GlasmioInteractiveHighlight(
    private val animationScope: CoroutineScope,
) {
    private val pressProgressAnimationSpec = glasmioPressHighlightSpring()
    private val positionAnimationSpec = spring(0.5f, 300f, Offset.VisibilityThreshold)
    private val glowAttackSpec = spring<Float>(dampingRatio = 1f, stiffness = 3947.8418f, visibilityThreshold = 0.001f)
    private val dissipationSpec = spring<Float>(dampingRatio = 1f, stiffness = 157.91367f, visibilityThreshold = 0.001f)

    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val glowProgressAnimation = Animatable(0f, 0.001f)
    private val dissipationAnimation = Animatable(0f, 0.001f)
    private val positionAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    private var hasPointerPosition by mutableStateOf(false)
    var isPressed by mutableStateOf(false)
        private set

    val pressProgress: Float get() = pressProgressAnimation.value.coerceIn(0f, 1.2f)
    val glowProgress: Float get() = glowProgressAnimation.value.coerceIn(0f, 1f)
    val dissipationProgress: Float get() = dissipationAnimation.value.coerceIn(0f, 1f)

    fun startPress(position: Offset?) {
        isPressed = true
        if (position != null) {
            hasPointerPosition = true
            startPosition = position
        }
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { glowProgressAnimation.animateTo(1f, glowAttackSpec) }
            launch { dissipationAnimation.snapTo(0f) }
            if (position != null) {
                launch { positionAnimation.snapTo(position) }
            }
        }
    }

    fun movePress(position: Offset) {
        hasPointerPosition = true
        animationScope.launch {
            positionAnimation.snapTo(position)
        }
    }

    fun endPress() {
        if (!isPressed) return
        isPressed = false
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { glowProgressAnimation.animateTo(0f, dissipationSpec) }
            launch { dissipationAnimation.animateTo(1f, dissipationSpec) }
            if (hasPointerPosition) {
                launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
            }
        }
    }

    fun cancelPress() {
        isPressed = false
        animationScope.launch {
            pressProgressAnimation.snapTo(0f)
            glowProgressAnimation.snapTo(0f)
            dissipationAnimation.snapTo(0f)
        }
    }

    fun pointerTrackerModifier(): Modifier = Modifier.pointerInput(this) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val first = event.changes.firstOrNull() ?: continue
                if (first.pressed && !first.previousPressed) {
                    hasPointerPosition = true
                    startPosition = first.position
                    animationScope.launch { positionAnimation.snapTo(first.position) }
                } else if (first.pressed && first.position != first.previousPosition) {
                    hasPointerPosition = true
                    animationScope.launch { positionAnimation.snapTo(first.position) }
                }
            }
        }
    }

    fun highlightModifier(
        shape: Shape,
        accentColor: Color,
    ): Modifier = Modifier.drawWithContent {
        drawContent()

        val glow = glowProgress
        val press = pressProgress
        if (glow <= 0.004f && press <= 0.004f) return@drawWithContent

        val center = if (hasPointerPosition && positionAnimation.value != Offset.Zero) {
            Offset(
                x = positionAnimation.value.x.coerceIn(0f, size.width.coerceAtLeast(1f)),
                y = positionAnimation.value.y.coerceIn(0f, size.height.coerceAtLeast(1f)),
            )
        } else {
            Offset(size.width * 0.5f, size.height * 0.5f)
        }

        val radius = max(size.width, size.height) * (0.68f + 0.35f * dissipationProgress)
        val outline = shape.createOutline(size, layoutDirection, this)
        val clip = Path().apply {
            when (outline) {
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Generic -> addPath(outline.path)
            }
        }

        clipPath(clip) {
            if (glow > 0.004f && radius > 1f) {
                val radialAlpha = (glow * 0.24f).coerceIn(0f, 0.32f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = radialAlpha),
                            0.45f to accentColor.copy(alpha = radialAlpha * 0.72f),
                            1.0f to Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
        }

        val rimAlpha = (max(glow, press) * 0.32f).coerceIn(0f, 0.42f)
        if (rimAlpha > 0.004f) {
            drawOutline(
                outline = outline,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = rimAlpha),
                        accentColor.copy(alpha = rimAlpha * 0.65f),
                        Color.White.copy(alpha = rimAlpha * 0.25f),
                    ),
                ),
                style = Stroke(width = 1.25.dp.toPx()),
            )
        }
    }
}

@Composable
fun rememberGlasmioInteractiveHighlight(
    interactionSource: InteractionSource?,
    enabled: Boolean = true,
): GlasmioInteractiveHighlight {
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { GlasmioInteractiveHighlight(scope) }

    LaunchedEffect(interactionSource, enabled) {
        if (!enabled) {
            highlight.cancelPress()
            return@LaunchedEffect
        }
        if (interactionSource == null) return@LaunchedEffect
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> highlight.startPress(interaction.pressPosition)
                is PressInteraction.Release -> highlight.endPress()
                is PressInteraction.Cancel -> highlight.cancelPress()
                is FocusInteraction.Focus -> {
                    // Subtle D-Pad focus pulse without locking pressed state
                }
            }
        }
    }

    return highlight
}
