package com.bhimanijay.sevenanime.ui.components.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassSpecular
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary

/**
 * Compatibility CompositionLocal retained for dialogs/screens; continuous per-frame screen capture
 * shaders are intentionally bypassed for 60fps transitions across Mobile and older Android TVs.
 */
val LocalSevenAnimeGlassBackdrop = compositionLocalOf<Any?> { null }

enum class SevenAnimeGlassVariant {
    REGULAR,   // Floating nav, top bar pills, drawer (~0.70-0.78 alpha)
    CLEAR,     // Hero & player overlay controls (~0.56-0.66 alpha)
    SUBTLE,    // Episode rows, secondary cards (~0.82-0.88 alpha)
    CHIP,      // Filter chips, dropdown triggers (~0.66-0.74 alpha)
    ACCENT,    // Selected / active state (purple-blue frosted wash)
    MODAL,     // Dialogs, bottom sheets, dropdown popups (~0.92-0.95 alpha — zero bleed-through)
}

/**
 * Lightweight, hardware-accelerated 7Anime Liquid Glass surface modifier:
 * - Zero continuous GraphicsLayer / AGSL blur loops so scrolling & navigation never stutter or hang.
 * - Layered `#141118` translucent dark fills (`0.90f-0.95f` on modals to eliminate bleed-through,
 *   `0.56f-0.78f` on floating controls and pills).
 * - Crisp `1.dp` top-to-bottom specular border brush (`White 0.18 -> 0.04`).
 * - Lightweight spring press glow via [GlasmioInteractiveHighlight] when [interactive] = true.
 */
fun Modifier.sevenAnimeGlass(
    shape: CornerBasedShape = RoundedCornerShape(18.dp),
    variant: SevenAnimeGlassVariant = SevenAnimeGlassVariant.REGULAR,
    tintColor: Color = Color.Unspecified,
    isSelected: Boolean = false,
    interactive: Boolean = false,
    interactionSource: InteractionSource? = null,
    @Suppress("UNUSED_PARAMETER") useBackdropRefraction: Boolean = true,
    borderWidth: Dp = 1.dp,
): Modifier = sevenAnimeGlassShape(
    shape = shape,
    variant = variant,
    tintColor = tintColor,
    isSelected = isSelected,
    interactive = interactive,
    interactionSource = interactionSource,
    useBackdropRefraction = useBackdropRefraction,
    borderWidth = borderWidth,
)

fun Modifier.sevenAnimeGlassShape(
    shape: Shape = RoundedCornerShape(18.dp),
    variant: SevenAnimeGlassVariant = SevenAnimeGlassVariant.REGULAR,
    tintColor: Color = Color.Unspecified,
    isSelected: Boolean = false,
    interactive: Boolean = false,
    interactionSource: InteractionSource? = null,
    @Suppress("UNUSED_PARAMETER") useBackdropRefraction: Boolean = true,
    borderWidth: Dp = 1.dp,
): Modifier = composed {
    val effectiveVariant = if (!useBackdropRefraction && variant == SevenAnimeGlassVariant.REGULAR) {
        SevenAnimeGlassVariant.MODAL
    } else {
        variant
    }

    val fillBrush = remember(isSelected, effectiveVariant, tintColor) {
        when {
            tintColor != Color.Unspecified -> {
                Brush.verticalGradient(
                    listOf(
                        tintColor,
                        tintColor.copy(alpha = (tintColor.alpha * 0.88f).coerceIn(0f, 1f)),
                    )
                )
            }
            isSelected || effectiveVariant == SevenAnimeGlassVariant.ACCENT -> {
                Brush.linearGradient(
                    listOf(
                        Color(0x5CB29CE0),
                        Color(0x3D3B82F6),
                        Color(0xDB171324),
                    )
                )
            }
            effectiveVariant == SevenAnimeGlassVariant.MODAL -> {
                Brush.verticalGradient(
                    listOf(
                        Color(0xF2191622),
                        Color(0xEC141118),
                    )
                )
            }
            effectiveVariant == SevenAnimeGlassVariant.CLEAR -> {
                Brush.verticalGradient(
                    listOf(
                        Color(0xA61A1724),
                        Color(0x8E141118),
                    )
                )
            }
            effectiveVariant == SevenAnimeGlassVariant.SUBTLE -> {
                Brush.verticalGradient(
                    listOf(
                        Color(0xDF191622),
                        Color(0xD4141118),
                    )
                )
            }
            effectiveVariant == SevenAnimeGlassVariant.CHIP -> {
                Brush.verticalGradient(
                    listOf(
                        Color(0xBD1B1826),
                        Color(0xB3141118),
                    )
                )
            }
            else -> { // REGULAR
                Brush.verticalGradient(
                    listOf(
                        Color(0xCC1C1826),
                        Color(0xBD141118),
                    )
                )
            }
        }
    }

    val borderBrush = remember(isSelected, effectiveVariant) {
        if (isSelected || effectiveVariant == SevenAnimeGlassVariant.ACCENT) {
            Brush.verticalGradient(
                listOf(
                    SevenAnimePrimaryLight.copy(alpha = 0.82f),
                    SevenAnimePrimary.copy(alpha = 0.55f),
                    SevenAnimeNeonBlue.copy(alpha = 0.30f),
                )
            )
        } else {
            val topAlpha = when (effectiveVariant) {
                SevenAnimeGlassVariant.MODAL -> 0.20f
                SevenAnimeGlassVariant.CLEAR -> 0.22f
                else -> 0.16f
            }
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = topAlpha),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.04f),
                )
            )
        }
    }

    val highlight = if (interactive) {
        rememberGlasmioInteractiveHighlight(
            interactionSource = interactionSource,
            enabled = true,
        )
    } else {
        null
    }

    var result: Modifier = this
        .clip(shape)
        .background(fillBrush, shape)
    if (borderWidth > 0.dp) {
        result = result.border(width = borderWidth, brush = borderBrush, shape = shape)
    }
    if (highlight != null) {
        result = result
            .then(highlight.pointerTrackerModifier())
            .then(
                highlight.highlightModifier(
                    shape = shape,
                    accentColor = if (isSelected || effectiveVariant == SevenAnimeGlassVariant.ACCENT) {
                        SevenAnimePrimary
                    } else {
                        Color.White.copy(alpha = 0.85f)
                    },
                ),
            )
    }
    result
}

/**
 * Lightweight spacing container (kept API-compatible without frame-buffer blending stalls).
 */
fun Modifier.sevenAnimeGlassContainer(
    @Suppress("UNUSED_PARAMETER") spacing: Dp = 8.dp,
): Modifier = this

/**
 * Unified pill/rounded frosted glass CTA button reused across Hero, Details, Library, and Modals.
 */
@Composable
fun SevenAnimeGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = Color.White,
    textColor: Color = Color.White,
    selected: Boolean = false,
    enabled: Boolean = true,
    variant: SevenAnimeGlassVariant = if (selected) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.CLEAR,
    tintColor: Color = Color.Unspecified,
    height: Dp = 40.dp,
    fontSize: TextUnit = 13.5.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp),
    onFocused: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(height)
            .tvFocusableClickable(
                enabled = enabled,
                shape = CircleShape,
                interactionSource = interactionSource,
                onFocused = onFocused,
                onClick = onClick,
            )
            .sevenAnimeGlass(
                shape = CircleShape,
                variant = variant,
                tintColor = tintColor,
                isSelected = selected,
                interactive = enabled,
                interactionSource = interactionSource,
                borderWidth = 1.dp,
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = if (enabled) iconTint else iconTint.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = if (enabled) textColor else textColor.copy(alpha = 0.45f),
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Unified circular frosted glass icon button for Hero (`+`, `i`, `<`, `>`) and ALL Player controls.
 */
@Composable
fun SevenAnimeGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = size * 0.52f,
    tint: Color = Color.White,
    selected: Boolean = false,
    enabled: Boolean = true,
    tintColor: Color = Color.Unspecified,
    onFocused: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .tvFocusableClickable(
                enabled = enabled,
                shape = CircleShape,
                interactionSource = interactionSource,
                onFocused = onFocused,
                onClick = onClick,
            )
            .sevenAnimeGlass(
                shape = CircleShape,
                variant = if (selected) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.CLEAR,
                tintColor = tintColor,
                isSelected = selected,
                interactive = enabled,
                interactionSource = interactionSource,
                borderWidth = 1.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Unified frosted metadata / status capsule pill.
 */
@Composable
fun SevenAnimeGlassPill(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = SevenAnimeTextPrimary,
    selected: Boolean = false,
    fontSize: TextUnit = 11.5.sp,
) {
    Box(
        modifier = modifier.sevenAnimeGlass(
            shape = CircleShape,
            variant = if (selected) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.CHIP,
            isSelected = selected,
            borderWidth = 0.9.dp,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Compact Liquid Glass capsule switch with Glasmio spring physics & TV D-Pad focus ring.
 */
@Composable
fun SevenAnimeGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useBackdropRefraction: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color(0x40161824)
            checked -> SevenAnimePrimary.copy(alpha = 0.42f)
            else -> Color(0x8A151722)
        },
        animationSpec = spring(stiffness = 500f),
        label = "glassSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
        label = "glassSwitchThumbOffset",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color(0xFFF3ECFF) else Color(0xFFD0D4E0),
        animationSpec = spring(stiffness = 500f),
        label = "glassSwitchThumbColor",
    )

    val borderBrush = if (isFocused) {
        Brush.linearGradient(listOf(Color.White, SevenAnimePrimary))
    } else if (checked) {
        Brush.linearGradient(listOf(SevenAnimePrimary, Color.White.copy(alpha = 0.4f)))
    } else {
        Brush.linearGradient(listOf(SevenAnimeGlassSpecular, SevenAnimeGlassBorder))
    }

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .sevenAnimeGlass(
                shape = CircleShape,
                variant = if (checked) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.CHIP,
                tintColor = trackColor,
                isSelected = checked || isFocused,
                interactive = enabled,
                interactionSource = interactionSource,
                useBackdropRefraction = useBackdropRefraction,
                borderWidth = if (isFocused) 2.dp else 1.dp,
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                brush = borderBrush,
                shape = CircleShape,
            )
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
                .border(
                    width = 1.dp,
                    color = if (checked) SevenAnimePrimary.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.45f),
                    shape = CircleShape,
                ),
        )
    }
}

private val SheetEaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Mobile bottom-sheet container matching `E:\7ANIME_NEW`'s `.ytdlg-panel` / `.facet-popover`:
 * - 22.dp top-rounded modal glass surface (`#141118` high-opacity fill)
 * - 36x4.dp grabber pill at top center
 * - 240ms `--ease-out-expo` slide-up reveal + dimmed scrim + tap/Back dismissal
 * Used only on mobile (`!isTv`).
 */
@Composable
fun SevenAnimeMobileBottomSheet(
    onDismissRequest: () -> Unit,
    dismissEnabled: Boolean = true,
    maxHeightFraction: Float = 0.88f,
    scrollable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val maxSheetHeight = (screenHeightDp * maxHeightFraction).coerceAtLeast(240.dp)
    val sheetShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)

    Dialog(
        onDismissRequest = { if (dismissEnabled) onDismissRequest() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissEnabled,
            dismissOnClickOutside = dismissEnabled,
        ),
    ) {
        CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.64f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = dismissEnabled,
                        onClick = onDismissRequest,
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        animationSpec = tween(durationMillis = 240, easing = SheetEaseOutExpo),
                        initialOffsetY = { it / 2 },
                    ),
                    exit = fadeOut(tween(160)) + slideOutVertically(
                        animationSpec = tween(durationMillis = 180),
                        targetOffsetY = { it / 2 },
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxSheetHeight)
                            .shadow(
                                elevation = 32.dp,
                                shape = sheetShape,
                                ambientColor = Color.Black,
                                spotColor = Color.Black,
                            )
                            .sevenAnimeGlassShape(
                                shape = sheetShape,
                                variant = SevenAnimeGlassVariant.MODAL,
                                useBackdropRefraction = false,
                                borderWidth = 1.dp,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .imePadding()
                            .navigationBarsPadding(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.24f)),
                            )
                        }

                        val bodyModifier = if (scrollable) {
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(contentPadding)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(contentPadding)
                        }

                        Column(
                            modifier = bodyModifier,
                            content = content,
                        )
                    }
                }
            }
        }
    }
}
