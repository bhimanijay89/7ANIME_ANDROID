package com.bhimanijay.sevenanime.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HighlightOff
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassIconButton
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeMobileBottomSheet
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeHairline
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary

/**
 * Full website-parity Watchlist Status Picker matching `E:\7ANIME_NEW`'s 5-list status dropdown:
 * Watching, Plan to Watch, Completed, On Hold, Dropped, plus Remove from Watchlist when saved.
 */
@Composable
fun WatchlistStatusPickerDialog(
    anime: Anime,
    currentStatus: WatchStatus?,
    onSelectStatus: (WatchStatus) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isTv = rememberIsTvDevice()
    if (isTv) {
        WatchlistStatusPickerTvDialog(
            anime = anime,
            currentStatus = currentStatus,
            onSelectStatus = onSelectStatus,
            onRemove = onRemove,
            onDismiss = onDismiss
        )
    } else {
        WatchlistStatusPickerMobileSheet(
            anime = anime,
            currentStatus = currentStatus,
            onSelectStatus = onSelectStatus,
            onRemove = onRemove,
            onDismiss = onDismiss
        )
    }
}

private fun WatchStatus.icon(): ImageVector = when (this) {
    WatchStatus.WATCHING -> Icons.Default.PlayArrow
    WatchStatus.PLAN_TO_WATCH -> Icons.Default.Bookmark
    WatchStatus.COMPLETED -> Icons.Default.CheckCircle
    WatchStatus.ON_HOLD -> Icons.Default.PauseCircleOutline
    WatchStatus.DROPPED -> Icons.Default.HighlightOff
}

@Composable
private fun WatchlistStatusPickerMobileSheet(
    anime: Anime,
    currentStatus: WatchStatus?,
    onSelectStatus: (WatchStatus) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    SevenAnimeMobileBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = anime.poster ?: anime.cover ?: anime.banner,
                contentDescription = anime.title,
                modifier = Modifier
                    .width(42.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SevenAnimeSurfaceVariant),
                contentScale = ContentScale.Crop,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Choose category",
                    color = SevenAnimeTextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = anime.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = SevenAnimeTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SevenAnimeGlassIconButton(
                icon = Icons.Default.Close,
                contentDescription = "Close",
                size = 34.dp,
                onClick = onDismiss,
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            thickness = 0.75.dp,
            color = SevenAnimeHairline,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            WatchStatus.entries.forEach { status ->
                val isSelected = currentStatus == status
                val interaction = remember(status) { MutableInteractionSource() }
                val itemShape = RoundedCornerShape(12.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .tvFocusableClickable(
                            shape = itemShape,
                            focusedScale = 1.02f,
                            interactionSource = interaction,
                            onClick = {
                                onSelectStatus(status)
                                onDismiss()
                            },
                        )
                        .sevenAnimeGlass(
                            shape = itemShape,
                            variant = if (isSelected) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.SUBTLE,
                            isSelected = isSelected,
                            interactive = true,
                            interactionSource = interaction,
                            useBackdropRefraction = false,
                            borderWidth = if (isSelected) 1.dp else 0.75.dp,
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = status.icon(),
                        contentDescription = null,
                        tint = if (isSelected) Color.White else SevenAnimeTextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = status.displayLabel,
                        color = if (isSelected) Color.White else SevenAnimeTextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = SevenAnimePrimaryLight,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }

        if (currentStatus != null) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                thickness = 0.75.dp,
                color = SevenAnimeHairline,
            )
            val removeInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .tvFocusableClickable(
                        shape = RoundedCornerShape(12.dp),
                        focusedScale = 1.02f,
                        interactionSource = removeInteraction,
                        onClick = {
                            onRemove()
                            onDismiss()
                        },
                    )
                    .background(SevenAnimeError.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                    .border(0.9.dp, SevenAnimeError.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = SevenAnimeError,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Remove from list",
                    color = SevenAnimeError,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun WatchlistStatusPickerTvDialog(
    anime: Anime,
    currentStatus: WatchStatus?,
    onSelectStatus: (WatchStatus) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val initialFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = Color.Black,
                        spotColor = SevenAnimeNeonPurple,
                    )
                    .sevenAnimeGlass(
                        shape = RoundedCornerShape(22.dp),
                        variant = SevenAnimeGlassVariant.MODAL,
                        useBackdropRefraction = false,
                        borderWidth = 1.dp,
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Header: mini poster + anime title + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = anime.poster ?: anime.cover ?: anime.banner,
                        contentDescription = anime.title,
                        modifier = Modifier
                            .width(42.dp)
                            .height(58.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SevenAnimeSurfaceVariant),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = SevenAnimePrimaryLight,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Add to Watchlist",
                                color = SevenAnimePrimaryLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = anime.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = SevenAnimeTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SevenAnimeGlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close",
                        size = 34.dp,
                        onClick = onDismiss,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 0.75.dp,
                    color = SevenAnimeHairline,
                )

                WatchStatus.entries.forEachIndexed { idx, status ->
                    val isSelected = currentStatus == status
                    val focusThis = (currentStatus == status) || (currentStatus == null && idx == 0)
                    val interaction = remember(status) { MutableInteractionSource() }
                    val itemShape = RoundedCornerShape(13.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (focusThis) Modifier.focusRequester(initialFocus) else Modifier)
                            .tvFocusableClickable(
                                shape = itemShape,
                                focusedScale = 1.02f,
                                interactionSource = interaction,
                                onClick = {
                                    onSelectStatus(status)
                                    onDismiss()
                                },
                            )
                            .sevenAnimeGlass(
                                shape = itemShape,
                                variant = if (isSelected) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.SUBTLE,
                                isSelected = isSelected,
                                interactive = true,
                                interactionSource = interaction,
                                useBackdropRefraction = false,
                                borderWidth = if (isSelected) 1.dp else 0.75.dp,
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = status.displayLabel,
                            color = if (isSelected) Color.White else SevenAnimeTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = SevenAnimePrimaryLight,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (currentStatus != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 0.75.dp,
                        color = SevenAnimeHairline,
                    )

                    val removeInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableClickable(
                                shape = RoundedCornerShape(13.dp),
                                focusedScale = 1.02f,
                                interactionSource = removeInteraction,
                                onClick = {
                                    onRemove()
                                    onDismiss()
                                },
                            )
                            .background(SevenAnimeError.copy(alpha = 0.10f), RoundedCornerShape(13.dp))
                            .border(0.9.dp, SevenAnimeError.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = SevenAnimeError,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Remove from Watchlist",
                            color = SevenAnimeError,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
