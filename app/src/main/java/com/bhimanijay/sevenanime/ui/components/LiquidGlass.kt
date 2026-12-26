package com.bhimanijay.sevenanime.ui.components

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlassShape

/**
 * Shared 7Anime Liquid Glass surface modifier backed by Vitro (API 31+ / 33+ refraction & blur)
 * + Glasmio-inspired specular rim & interactive press glow, with a lightweight translucent
 * fallback on API 23-30 / older Android TVs (e.g. TCL 32S6500S) and Dialog windows.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    strong: Boolean = false,
    accentSelected: Boolean = false,
    borderWidth: Dp = 1.dp,
    interactive: Boolean = false,
    interactionSource: InteractionSource? = null,
    useBackdropRefraction: Boolean = true,
    tintColor: Color = Color.Unspecified,
): Modifier {
    val variant = when {
        accentSelected -> SevenAnimeGlassVariant.ACCENT
        strong -> SevenAnimeGlassVariant.REGULAR
        else -> SevenAnimeGlassVariant.SUBTLE
    }
    return this.sevenAnimeGlassShape(
        shape = shape,
        variant = variant,
        tintColor = tintColor,
        isSelected = accentSelected,
        interactive = interactive,
        interactionSource = interactionSource,
        useBackdropRefraction = useBackdropRefraction,
        borderWidth = borderWidth,
    )
}
