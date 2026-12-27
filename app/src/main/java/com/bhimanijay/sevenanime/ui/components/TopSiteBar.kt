package com.bhimanijay.sevenanime.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.R
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.EpisodeNotificationDto
import com.bhimanijay.sevenanime.data.model.UserDto
import com.bhimanijay.sevenanime.ui.components.glass.LocalSevenAnimeGlassBackdrop
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlassContainer
import com.bhimanijay.sevenanime.ui.theme.MobileFontChoice
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeHairline
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import com.bhimanijay.sevenanime.ui.theme.fontFamilyForChoice

private val NotificationDotRose = Color(0xFFF43F5E)

/**
 * Full-width translucent mobile top bar matching `E:\7ANIME_NEW`'s `.sitebar` at <=767px:
 * - 54dp height, 12dp horizontal padding, 1dp white@0.08 bottom divider, statusBarsPadding
 * - Right cluster: Bell (36dp circle + unread rose dot), Three-dot menu (36dp circle),
 *   User avatar circle (36dp with 26dp image/initial) or "Sign in" pill (36dp height, 14dp h-pad)
 */
@Composable
fun TopSiteBar(
    currentUser: UserDto?,
    notifications: List<EpisodeNotificationDto>,
    hasUnreadNotifications: Boolean = notifications.isNotEmpty(),
    watchlistCount: Int = 0,
    onLogoClick: () -> Unit = {},
    onNotificationsOpened: () -> Unit = {},
    onNotificationAnimeClick: (anilistId: Int, episodeNumber: Int) -> Unit = { _, _ -> },
    onBrowseClick: () -> Unit = {},
    onScheduleClick: () -> Unit = {},
    onLibraryClick: () -> Unit = {},
    onRollRandomClick: () -> Unit = {},
    onOpenProfileOrPreferences: () -> Unit = {},
    onAvatarOrSignInClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showNotifications by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    if (showNotifications) {
        NotificationsDialog(
            notifications = notifications,
            onDismiss = { showNotifications = false },
            onSelect = { item ->
                showNotifications = false
                onNotificationAnimeClick(item.anilistId, item.episodeNumber)
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xA60C0F18),
                        Color(0x8A0C0F18)
                    )
                )
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Brand Logo (.sitebar__brand)
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .tvFocusableClickable(
                        shape = RoundedCornerShape(8.dp),
                        onClick = onLogoClick
                    )
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "7Anime",
                    modifier = Modifier
                        .height(28.dp)
                        .width(102.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Right actions (.sitebar__actions: height 36dp, gap 8dp)
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .sevenAnimeGlassContainer(spacing = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 1. Notification Bell (36dp 1:1 circle + #F43F5E unread dot)
                val bellInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .tvFocusableClickable(
                            shape = CircleShape,
                            interactionSource = bellInteraction,
                            onClick = {
                                showNotifications = true
                                onNotificationsOpened()
                            }
                        )
                        .sevenAnimeGlass(
                            shape = CircleShape,
                            variant = SevenAnimeGlassVariant.CLEAR,
                            tintColor = Color(0x24FFFFFF),
                            borderWidth = 1.dp,
                            interactive = true,
                            interactionSource = bellInteraction,
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    if (hasUnreadNotifications) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(NotificationDotRose)
                        )
                    }
                }

                // 2. Three-dot More Menu (36dp 1:1 circle; working routes + live Font Style submenu)
                Box {
                    val moreInteraction = remember { MutableInteractionSource() }
                    val activeFont by SessionStore.mobileFontChoice.collectAsState()
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .tvFocusableClickable(
                                shape = CircleShape,
                                interactionSource = moreInteraction,
                                onClick = { showMoreMenu = !showMoreMenu }
                            )
                            .sevenAnimeGlass(
                                shape = CircleShape,
                                variant = SevenAnimeGlassVariant.CLEAR,
                                tintColor = Color(0x24FFFFFF),
                                isSelected = showMoreMenu,
                                borderWidth = 1.dp,
                                interactive = true,
                                interactionSource = moreInteraction,
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (showMoreMenu) {
                        TopBarMoreMenuPopup(
                            activeFont = activeFont,
                            isSignedIn = currentUser != null,
                            watchlistCount = watchlistCount,
                            onSelectFont = { choice -> SessionStore.setMobileFontChoice(choice) },
                            onBrowseClick = { showMoreMenu = false; onBrowseClick() },
                            onScheduleClick = { showMoreMenu = false; onScheduleClick() },
                            onRollRandomClick = { showMoreMenu = false; onRollRandomClick() },
                            onLibraryClick = { showMoreMenu = false; onLibraryClick() },
                            onProfileClick = { showMoreMenu = false; onOpenProfileOrPreferences() },
                            onSignOutClick = { showMoreMenu = false; onSignOutClick() },
                            onDismiss = { showMoreMenu = false },
                        )
                    }
                }

                // 3. User Avatar Circle (36dp with 26dp image/initial) or "Sign in" Capsule (36dp, px=14dp)
                val userPillInteraction = remember { MutableInteractionSource() }
                if (currentUser != null) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .tvFocusableClickable(
                                shape = CircleShape,
                                interactionSource = userPillInteraction,
                                onClick = onAvatarOrSignInClick
                            )
                            .sevenAnimeGlass(
                                shape = CircleShape,
                                variant = SevenAnimeGlassVariant.CLEAR,
                                tintColor = Color(0x24FFFFFF),
                                borderWidth = 1.dp,
                                interactive = true,
                                interactionSource = userPillInteraction,
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(SevenAnimeNeonPurple, SevenAnimeNeonBlue))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentUser.avatar.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentUser.avatar,
                                    contentDescription = currentUser.username,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = currentUser.username.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .tvFocusableClickable(
                                shape = CircleShape,
                                interactionSource = userPillInteraction,
                                onClick = onAvatarOrSignInClick
                            )
                            .sevenAnimeGlass(
                                shape = CircleShape,
                                variant = SevenAnimeGlassVariant.CLEAR,
                                tintColor = Color(0x24FFFFFF),
                                borderWidth = 1.dp,
                                interactive = true,
                                interactionSource = userPillInteraction,
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sign in",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 1dp bottom border matching layout.css: border-bottom: 1px solid rgba(255, 255, 255, 0.08)
        HorizontalDivider(
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.08f)
        )
    }
}

@Composable
private fun NotificationsDialog(
    notifications: List<EpisodeNotificationDto>,
    onDismiss: () -> Unit,
    onSelect: (EpisodeNotificationDto) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .sevenAnimeGlass(
                        shape = RoundedCornerShape(20.dp),
                        variant = SevenAnimeGlassVariant.REGULAR,
                        useBackdropRefraction = false,
                    ),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
            ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Latest Releases",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SevenAnimeTextPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = SevenAnimeTextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (notifications.isEmpty()) {
                    Text(
                        text = "No new episode notifications yet.",
                        color = SevenAnimeTextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifications, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusableClickable(
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = { onSelect(item) }
                                    )
                                    .background(SevenAnimeSurfaceVariant, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = item.thumbnailUrl ?: item.posterUrl,
                                    contentDescription = item.animeTitle,
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.animeTitle,
                                        color = SevenAnimeTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Episode ${item.episodeNumber}" +
                                            (item.episodeTitle?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                        color = SevenAnimePrimary,
                                        fontSize = 11.5.sp,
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
        }
    }
}

private enum class MoreMenuView {
    MAIN,
    FONT
}

private val MoreMenuSpringEasing = CubicBezierEasing(0.22f, 1.28f, 0.36f, 1f)

@Composable
private fun TopBarMoreMenuPopup(
    activeFont: MobileFontChoice,
    isSignedIn: Boolean,
    watchlistCount: Int,
    onSelectFont: (MobileFontChoice) -> Unit,
    onBrowseClick: () -> Unit,
    onScheduleClick: () -> Unit,
    onRollRandomClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    var view by remember { mutableStateOf(MoreMenuView.MAIN) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val density = LocalDensity.current
    val yOffsetPx = with(density) { 44.dp.roundToPx() }
    val xOffsetPx = with(density) { 12.dp.roundToPx() }
    val shape = RoundedCornerShape(20.dp)

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(xOffsetPx, yOffsetPx),
        onDismissRequest = {
            if (view == MoreMenuView.FONT) {
                view = MoreMenuView.MAIN
            } else {
                onDismiss()
            }
        },
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        )
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.65f,
                transformOrigin = TransformOrigin(0.92f, 0f),
                animationSpec = tween(240, easing = MoreMenuSpringEasing)
            ),
            exit = fadeOut(tween(140)) + scaleOut(
                targetScale = 0.72f,
                transformOrigin = TransformOrigin(0.92f, 0f),
                animationSpec = tween(160)
            )
        ) {
            CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
                Column(
                    modifier = Modifier
                        .width(304.dp)
                        .heightIn(max = 460.dp)
                        .shadow(
                            elevation = 28.dp,
                            shape = shape,
                            ambientColor = Color.Black,
                            spotColor = Color.Black
                        )
                        .clip(shape)
                        .background(Color(0xF714161F))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    AnimatedContent(
                        targetState = view,
                        transitionSpec = {
                            fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                        },
                        label = "moreMenuView"
                    ) { currentView ->
                        when (currentView) {
                            MoreMenuView.MAIN -> {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "EXPLORE",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.7.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                    MoreMenuRow(
                                        icon = Icons.Default.Explore,
                                        label = "Browse anime",
                                        onClick = onBrowseClick
                                    )
                                    MoreMenuRow(
                                        icon = Icons.Default.CalendarMonth,
                                        label = "Airing schedule",
                                        onClick = onScheduleClick
                                    )
                                    MoreMenuRow(
                                        icon = Icons.Default.Casino,
                                        label = "Roll random anime",
                                        onClick = onRollRandomClick
                                    )
                                    MoreMenuRow(
                                        icon = Icons.Default.Bookmark,
                                        label = if (watchlistCount > 0) "Library ($watchlistCount)" else "Library",
                                        onClick = onLibraryClick
                                    )

                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp),
                                        thickness = 0.75.dp,
                                        color = SevenAnimeHairline
                                    )

                                    Text(
                                        text = "PREFERENCES",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.7.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                    MoreMenuRow(
                                        icon = Icons.Default.Title,
                                        label = "Font style",
                                        trailingText = activeFont.shortLabel,
                                        showChevron = true,
                                        onClick = { view = MoreMenuView.FONT }
                                    )
                                    MoreMenuRow(
                                        icon = Icons.Default.Person,
                                        label = "Profile & playback",
                                        onClick = onProfileClick
                                    )

                                    if (isSignedIn) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp),
                                            thickness = 0.75.dp,
                                            color = SevenAnimeHairline
                                        )
                                        MoreMenuRow(
                                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                                            label = "Sign out",
                                            destructive = true,
                                            onClick = onSignOutClick
                                        )
                                    }
                                }
                            }

                            MoreMenuView.FONT -> {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { view = MoreMenuView.MAIN }
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = "Back",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Font Style",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp),
                                        thickness = 0.75.dp,
                                        color = SevenAnimeHairline
                                    )

                                    MobileFontChoice.entries.forEach { option ->
                                        val isSelected = option == activeFont
                                        val previewFamily: FontFamily = remember(option) { fontFamilyForChoice(option) }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) Color.White.copy(alpha = 0.09f) else Color.Transparent
                                                )
                                                .then(
                                                    if (isSelected) {
                                                        Modifier.border(
                                                            0.75.dp,
                                                            Color.White.copy(alpha = 0.14f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clickable { onSelectFont(option) }
                                                .padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color(0xFF60A5FA),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = option.label,
                                                fontFamily = previewFamily,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                fontSize = 13.5.sp,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    label: String,
    trailingText: String? = null,
    showChevron: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val contentTint = if (destructive) SevenAnimeError else Color.White.copy(alpha = 0.88f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = label,
            color = contentTint,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                color = Color.White.copy(alpha = 0.54f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 96.dp)
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
