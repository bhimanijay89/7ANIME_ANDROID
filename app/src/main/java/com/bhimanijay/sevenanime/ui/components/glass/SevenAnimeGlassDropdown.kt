package com.bhimanijay.sevenanime.ui.components.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeHairline
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary

@Immutable
data class SevenAnimeGlassDropdownOption<T>(
    val value: T,
    val label: String,
    val subtitle: String? = null,
    val accentColor: Color? = null,
    val destructive: Boolean = false,
)

/**
 * Liquid Glass pill dropdown trigger matching `E:\7ANIME_NEW`'s `.lg-dropdown-trigger`.
 */
@Composable
fun SevenAnimeGlassDropdownTrigger(
    label: String,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    isExpanded: Boolean = false,
    isSelectedHighlight: Boolean = false,
    height: Dp = 36.dp,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(stiffness = 500f),
        label = "dropdownArrow"
    )

    Row(
        modifier = modifier
            .height(height)
            .tvFocusableClickable(
                shape = CircleShape,
                focusedScale = 1.04f,
                interactionSource = interactionSource,
                onClick = onClick,
            )
            .sevenAnimeGlass(
                shape = CircleShape,
                variant = if (isSelectedHighlight || isExpanded) {
                    SevenAnimeGlassVariant.ACCENT
                } else {
                    SevenAnimeGlassVariant.CHIP
                },
                isSelected = isSelectedHighlight || isExpanded,
                interactive = true,
                interactionSource = interactionSource,
                borderWidth = if (isSelectedHighlight || isExpanded) 1.1.dp else 0.9.dp,
            )
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (!prefix.isNullOrBlank()) {
            Text(
                text = "$prefix:",
                color = if (isSelectedHighlight) Color.White.copy(alpha = 0.78f) else SevenAnimeTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = if (isSelectedHighlight || isExpanded) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = if (isSelectedHighlight) SevenAnimePrimaryLight else SevenAnimeTextSecondary,
            modifier = Modifier
                .size(16.dp)
                .rotate(arrowRotation),
        )
    }
}

/**
 * Custom Liquid Glass Popup Dropdown matching `E:\7ANIME_NEW`'s `GlassDropdownMenuContent`:
 * - Deep dark translucent frosted surface (`16.dp` radius) + `1.dp` specular border
 * - Smooth spring scale + fade unfold animation
 * - Purple glass highlight + checkmark on the currently selected item
 * - Full Android TV D-Pad focus navigation + hardware Back dismissal
 */
@Composable
fun <T> SevenAnimeGlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<SevenAnimeGlassDropdownOption<T>>,
    selectedValue: T?,
    onSelect: (SevenAnimeGlassDropdownOption<T>) -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 196.dp,
    maxWidth: Dp = 280.dp,
    maxHeight: Dp = 320.dp,
    yOffsetDp: Dp = 44.dp,
) {
    if (!expanded || options.isEmpty()) return

    val density = LocalDensity.current
    val offsetPx = remember(yOffsetDp, density) {
        IntOffset(0, with(density) { yOffsetDp.roundToPx() })
    }
    val initialFocusRequester = remember { FocusRequester() }
    val selectedIndex = remember(options, selectedValue) {
        options.indexOfFirst { it.value == selectedValue }.let { if (it >= 0) it else 0 }
    }

    LaunchedEffect(expanded) {
        if (expanded) {
            runCatching { initialFocusRequester.requestFocus() }
        }
    }

    Popup(
        alignment = Alignment.TopStart,
        offset = offsetPx,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = true,
        ),
    ) {
        CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(150)) + scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(0.15f, 0f),
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
                ),
                exit = fadeOut(tween(120)) + scaleOut(
                    targetScale = 0.94f,
                    transformOrigin = TransformOrigin(0.15f, 0f),
                ),
            ) {
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = modifier
                        .widthIn(min = minWidth, max = maxWidth)
                        .heightIn(max = maxHeight)
                        .shadow(
                            elevation = 24.dp,
                            shape = shape,
                            ambientColor = Color.Black,
                            spotColor = SevenAnimeNeonPurple,
                        )
                        .sevenAnimeGlass(
                            shape = shape,
                            variant = SevenAnimeGlassVariant.REGULAR,
                            tintColor = Color(0xEB131521),
                            useBackdropRefraction = false,
                            borderWidth = 1.dp,
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    options.forEachIndexed { index, option ->
                        if (option.destructive && index > 0 && !options[index - 1].destructive) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                thickness = 0.75.dp,
                                color = SevenAnimeHairline,
                            )
                        }

                        val isSelected = !option.destructive && option.value == selectedValue
                        val itemInteraction = remember(index, option.label) { MutableInteractionSource() }
                        val itemShape = RoundedCornerShape(11.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (index == selectedIndex) {
                                        Modifier.focusRequester(initialFocusRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .tvFocusableClickable(
                                    shape = itemShape,
                                    focusedScale = 1.02f,
                                    interactionSource = itemInteraction,
                                    onClick = {
                                        onSelect(option)
                                        onDismissRequest()
                                    },
                                )
                                .then(
                                    if (isSelected) {
                                        Modifier.sevenAnimeGlass(
                                            shape = itemShape,
                                            variant = SevenAnimeGlassVariant.ACCENT,
                                            isSelected = true,
                                            interactive = true,
                                            interactionSource = itemInteraction,
                                            useBackdropRefraction = false,
                                            borderWidth = 0.9.dp,
                                        )
                                    } else if (option.destructive) {
                                        Modifier.background(
                                            SevenAnimeError.copy(alpha = 0.08f),
                                            itemShape,
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    color = when {
                                        option.destructive -> SevenAnimeError
                                        option.accentColor != null -> option.accentColor
                                        isSelected -> Color.White
                                        else -> SevenAnimeTextPrimary
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!option.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = option.subtitle,
                                        color = SevenAnimeTextSecondary,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = SevenAnimePrimaryLight,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
