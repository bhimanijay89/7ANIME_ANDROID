package com.bhimanijay.sevenanime.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight

@Composable
fun rememberIsTvDevice(): Boolean {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    return remember(context, config.screenWidthDp, config.uiMode) {
        isTelevisionDevice(context, config)
    }
}

fun isTelevisionDevice(context: Context, config: Configuration = context.resources.configuration): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
        return true
    }
    if ((config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION) {
        return true
    }
    val hasTouch = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    return hasLeanback || (!hasTouch && config.screenWidthDp >= 720)
}

/**
 * Performance-safe D-Pad focus ring + tactile spring press micro-animation.
 */
fun Modifier.tvFocusableClickable(
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.04f,
    borderWidth: Dp = 2.dp,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by resolvedInteractionSource.collectIsFocusedAsState()
    val isPressed by resolvedInteractionSource.collectIsPressedAsState()
    val isTv = rememberIsTvDevice()

    if (isFocused && onFocused != null) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            onFocused()
        }
    }

    val effectiveFocusScale = if (isTv && focusedScale in 1.01f..1.05f) 1.06f else focusedScale
    val targetScale = when {
        isPressed -> 0.965f
        isFocused -> effectiveFocusScale
        else -> 1f
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidScale"
    )

    val focusBrush = remember(isTv) {
        if (isTv) {
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.92f), SevenAnimeNeonPurple, SevenAnimePrimaryLight, SevenAnimeNeonBlue)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(SevenAnimeNeonPurple, SevenAnimePrimaryLight, SevenAnimeNeonBlue)
            )
        }
    }
    val effectiveBorderWidth = if (isTv && isFocused) borderWidth.coerceAtLeast(2.25.dp) else borderWidth

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (isFocused) {
                Modifier
                    .shadow(
                        elevation = if (isTv) 16.dp else 12.dp,
                        shape = shape,
                        ambientColor = SevenAnimeNeonPurple,
                        spotColor = SevenAnimeNeonBlue
                    )
                    .border(width = effectiveBorderWidth, brush = focusBrush, shape = shape)
            } else {
                Modifier
            }
        )
        .clip(shape)
        .focusable(enabled = enabled, interactionSource = resolvedInteractionSource)
        .clickable(
            enabled = enabled,
            interactionSource = resolvedInteractionSource,
            indication = null,
            role = role,
            onClick = onClick
        )
}
