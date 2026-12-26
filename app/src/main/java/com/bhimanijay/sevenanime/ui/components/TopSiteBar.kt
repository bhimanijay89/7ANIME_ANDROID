package com.bhimanijay.sevenanime.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.R
import com.bhimanijay.sevenanime.data.model.EpisodeNotificationDto
import com.bhimanijay.sevenanime.data.model.UserDto
import com.bhimanijay.sevenanime.ui.components.glass.LocalSevenAnimeGlassBackdrop
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownMenu
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownOption
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlassContainer
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary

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

                // 2. Three-dot More Menu (36dp 1:1 circle; working routes/actions only)
                Box {
                    val moreInteraction = remember { MutableInteractionSource() }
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

                    val moreOptions = remember(currentUser != null, watchlistCount) {
                        buildList {
                            add(
                                SevenAnimeGlassDropdownOption(
                                    value = "browse",
                                    label = "Browse anime",
                                )
                            )
                            add(
                                SevenAnimeGlassDropdownOption(
                                    value = "schedule",
                                    label = "Airing schedule",
                                )
                            )
                            add(
                                SevenAnimeGlassDropdownOption(
                                    value = "random",
                                    label = "Roll random anime",
                                )
                            )
                            add(
                                SevenAnimeGlassDropdownOption(
                                    value = "library",
                                    label = if (watchlistCount > 0) "Library ($watchlistCount)" else "Library",
                                )
                            )
                            add(
                                SevenAnimeGlassDropdownOption(
                                    value = "profile",
                                    label = "Profile & playback preferences",
                                )
                            )
                            if (currentUser != null) {
                                add(
                                    SevenAnimeGlassDropdownOption(
                                        value = "signout",
                                        label = "Sign out",
                                        destructive = true,
                                    )
                                )
                            }
                        }
                    }

                    SevenAnimeGlassDropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        options = moreOptions,
                        selectedValue = null,
                        onSelect = { opt ->
                            when (opt.value) {
                                "browse" -> onBrowseClick()
                                "schedule" -> onScheduleClick()
                                "random" -> onRollRandomClick()
                                "library" -> onLibraryClick()
                                "profile" -> onOpenProfileOrPreferences()
                                "signout" -> onSignOutClick()
                            }
                        },
                        minWidth = 228.dp,
                    )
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
