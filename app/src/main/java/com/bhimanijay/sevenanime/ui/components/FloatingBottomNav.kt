package com.bhimanijay.sevenanime.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.rememberGlasmioInteractiveHighlight
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhimanijay.sevenanime.R
import com.bhimanijay.sevenanime.data.model.UserDto
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary

@Immutable
enum class BottomNavDestination(
    val label: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Filled.Home),
    BROWSE("Browse", Icons.Filled.Explore),
    SCHEDULE("Schedule", Icons.Filled.CalendarMonth),
    SEARCH("Search", Icons.Filled.Search),
    LIBRARY("Library", Icons.Filled.VideoLibrary)
}

/**
 * Mobile Liquid Glass Dynamic Island-style floating bottom bar matching `E:\7ANIME_NEW`'s `.mobile-tabbar`:
 * - On launch, pops smoothly from a compact centered pill into the full 5-tab bar.
 * - Slides the active purple glass indicator fluidly across tabs on selection.
 */
@Composable
fun FloatingBottomNav(
    selectedDestination: BottomNavDestination,
    onDestinationSelected: (BottomNavDestination) -> Unit,
    savedCount: Int = 0,
    modifier: Modifier = Modifier
) {
    var islandExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        islandExpanded = true
    }

    val widthFactor by animateFloatAsState(
        targetValue = if (islandExpanded) 1f else 0.42f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "dynamicIslandWidth"
    )
    val islandScale by animateFloatAsState(
        targetValue = if (islandExpanded) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "dynamicIslandScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (islandExpanded) 1f else 0f,
        animationSpec = tween(durationMillis = 220, delayMillis = 60),
        label = "dynamicIslandAlpha"
    )

    val destinations = BottomNavDestination.entries
    val selectedIndex = destinations.indexOf(selectedDestination).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Detached floating capsule matching layout.css .mobile-tabbar:
        // width: min(92vw, 440px), height: 60px, padding: 6px 10px,
        // background: rgba(14, 17, 26, 0.72), border: 1px solid rgba(255, 255, 255, 0.22)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.92f * widthFactor)
                .widthIn(max = 440.dp)
                .height(60.dp)
                .graphicsLayer {
                    scaleX = islandScale
                    scaleY = islandScale
                }
                .shadow(
                    elevation = 24.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(CircleShape)
                .background(Color(0xB80E111A))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = CircleShape
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            val innerWidth = maxWidth
            val tabWidth = innerWidth / destinations.size.coerceAtLeast(1)
            val indicatorOffsetX by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "activeTabSlide"
            )

            // Active white glass capsule matching .mobile-tabbar__btn.active:
            // background: rgba(255, 255, 255, 0.22), top specular highlight rgba(255, 255, 255, 0.45)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = contentAlpha }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        ),
                        shape = CircleShape
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = contentAlpha },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    val isSelected = destination == selectedDestination
                    val tabInteractionSource = remember(destination) { MutableInteractionSource() }
                    val pressHighlight = rememberGlasmioInteractiveHighlight(tabInteractionSource, enabled = true)
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.68f),
                        animationSpec = tween(180),
                        label = "navColor"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .tvFocusableClickable(
                                shape = CircleShape,
                                focusedScale = 1.03f,
                                interactionSource = tabInteractionSource,
                                onClick = { onDestinationSelected(destination) }
                            )
                            .then(pressHighlight.pointerTrackerModifier())
                            .then(
                                pressHighlight.highlightModifier(
                                    shape = CircleShape,
                                    accentColor = Color.White,
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (destination == BottomNavDestination.LIBRARY && savedCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-1).dp)
                                            .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                            .clip(CircleShape)
                                            .background(SevenAnimePrimary)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (savedCount > 99) "99" else savedCount.toString(),
                                            color = Color(0xFF09090B),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            lineHeight = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = destination.label,
                                color = contentColor,
                                fontSize = 10.5.sp,
                                lineHeight = 11.sp,
                                letterSpacing = (-0.1).sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Android TV 10-foot Collapsible Left Navigation Rail with overscan safe-area padding & Liquid Glass highlights.
 * Stays sleek and compact (`80.dp`) while browsing content and smoothly expands (`222.dp`) when D-Pad focuses into it.
 */
@Composable
fun TvNavigationRail(
    selectedDestination: BottomNavDestination?,
    isProfileSelected: Boolean = false,
    currentUser: UserDto?,
    onDestinationSelected: (BottomNavDestination) -> Unit,
    onOpenProfileOrAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    var railHasFocus by remember { mutableStateOf(false) }
    val railWidth by animateDpAsState(
        targetValue = if (railHasFocus) 222.dp else 80.dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "tvRailWidth"
    )

    Box(
        modifier = modifier
            .width(railWidth + 24.dp)
            .fillMaxHeight()
            .onFocusChanged { state -> railHasFocus = state.hasFocus }
            .padding(start = 24.dp, top = 28.dp, bottom = 28.dp, end = 6.dp)
            .sevenAnimeGlass(
                shape = RoundedCornerShape(24.dp),
                variant = SevenAnimeGlassVariant.REGULAR,
                borderWidth = 1.dp,
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = if (railHasFocus) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (railHasFocus) Arrangement.Start else Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                if (railHasFocus) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "7Anime",
                        modifier = Modifier
                            .height(34.dp)
                            .width(116.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = "7A",
                        color = SevenAnimePrimaryLight,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            BottomNavDestination.entries.forEach { dest ->
                TvRailItem(
                    icon = dest.icon,
                    label = dest.label,
                    expanded = railHasFocus,
                    selected = selectedDestination == dest && !isProfileSelected,
                    onClick = { onDestinationSelected(dest) }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            TvRailItem(
                icon = Icons.Filled.Person,
                label = currentUser?.username ?: "Sign in",
                expanded = railHasFocus,
                selected = isProfileSelected,
                onClick = onOpenProfileOrAuth
            )
        }
    }
}

@Composable
private fun TvRailItem(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val railItemInteraction = remember { MutableInteractionSource() }
    val railHighlight = rememberGlasmioInteractiveHighlight(railItemInteraction, enabled = !selected)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .tvFocusableClickable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.05f,
                interactionSource = railItemInteraction,
                onClick = onClick
            )
            .then(
                if (selected) {
                    Modifier.sevenAnimeGlass(
                        shape = RoundedCornerShape(14.dp),
                        variant = SevenAnimeGlassVariant.ACCENT,
                        isSelected = true,
                        interactive = true,
                        interactionSource = railItemInteraction,
                        borderWidth = 1.dp,
                    )
                } else {
                    Modifier
                        .background(Color.Transparent, RoundedCornerShape(14.dp))
                        .then(railHighlight.pointerTrackerModifier())
                        .then(railHighlight.highlightModifier(RoundedCornerShape(14.dp), SevenAnimePrimaryLight))
                }
            )
            .padding(horizontal = if (expanded) 14.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) SevenAnimePrimaryLight else SevenAnimeTextSecondary,
            modifier = Modifier.size(21.dp)
        )
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(140)) + expandHorizontally(),
            exit = fadeOut(tween(100)) + shrinkHorizontally(),
        ) {
            Row {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    color = if (selected) SevenAnimeTextPrimary else SevenAnimeTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
