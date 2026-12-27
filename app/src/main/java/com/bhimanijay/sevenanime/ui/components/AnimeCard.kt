package com.bhimanijay.sevenanime.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.data.repository.TitleLogoResolver
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassIconButton
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeStarGold
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSuccess
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant

/**
 * Portrait 2:3 anime card:
 * - On Android TV (`isTv == true`), preserves the finalized TV card layout and focus behavior untouched.
 * - On Mobile (`isTv == false`), matches `E:\7ANIME_NEW`'s `.ac` / `.t10` card (`clearlogo` overlay,
 *   centered genre + sub/dub + star metadata, and white saved-status pill badge).
 */
@Composable
fun AnimeCard(
    anime: Anime,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 152.dp,
    badgeText: String? = null,
    isSaved: Boolean = false,
    savedStatus: WatchStatus? = null,
    isRail: Boolean = false,
    onQuickAddClick: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    val isTv = rememberIsTvDevice()
    if (isTv) {
        AnimeCardTv(
            anime = anime,
            modifier = modifier,
            cardWidth = cardWidth,
            badgeText = badgeText,
            isSaved = isSaved,
            onQuickAddClick = onQuickAddClick,
            onFocused = onFocused,
            onClick = onClick
        )
    } else {
        AnimeCardMobile(
            anime = anime,
            modifier = modifier,
            cardWidth = cardWidth,
            badgeText = badgeText,
            isSaved = isSaved || savedStatus != null,
            savedStatus = savedStatus,
            isRail = isRail,
            onQuickAddClick = onQuickAddClick,
            onFocused = onFocused,
            onClick = onClick
        )
    }
}

@Composable
private fun AnimeCardMobile(
    anime: Anime,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 152.dp,
    badgeText: String? = null,
    isSaved: Boolean = false,
    savedStatus: WatchStatus? = null,
    isRail: Boolean = false,
    onQuickAddClick: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    val cornerRadius = if (isRail) 18.dp else 16.dp
    val cardShape = RoundedCornerShape(cornerRadius)
    val logosMap by TitleLogoResolver.logos.collectAsState()
    val resolvedLogo = anime.logoUrl
        ?: logosMap[anime.anilistId]
        ?: TitleLogoResolver.getCachedLogo(anime.anilistId)
    var logoFailed by remember(anime.anilistId, resolvedLogo) { mutableStateOf(false) }

    LaunchedEffect(anime.anilistId) {
        if (anime.anilistId > 0 && anime.logoUrl.isNullOrBlank() &&
            TitleLogoResolver.getCachedLogo(anime.anilistId) == null
        ) {
            TitleLogoResolver.resolveLogo(anime.anilistId)
        }
    }

    Box(
        modifier = modifier
            .width(cardWidth)
            .aspectRatio(2f / 3f)
            .tvFocusableClickable(
                shape = cardShape,
                focusedScale = 1.03f,
                onFocused = onFocused,
                onClick = onClick
            )
            .clip(cardShape)
            .background(Color(0xFF0E0E12))
            .border(0.75.dp, SevenAnimeGlassBorder, cardShape)
    ) {
        AsyncImage(
            model = anime.poster?.takeIf { it.isNotBlank() } ?: anime.cover ?: anime.banner,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Bottom gradient matching `.ac-fade` / `.t10-fade`
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.46f to Color.Transparent,
                        0.74f to Color(0x42000000),
                        1.0f to Color(0xCC000000)
                    )
                )
        )

        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD60C0E14))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SevenAnimePrimaryLight,
                    maxLines = 1
                )
            }
        }

        // Top-right `+` circle or white saved status pill matching `.library-status-trigger`
        if (onQuickAddClick != null) {
            val anchoredPicker = LocalOpenWatchlistPicker.current
            var addButtonBounds by remember { mutableStateOf<Rect?>(null) }
            val triggerClick: () -> Unit = {
                if (anchoredPicker != null) {
                    anchoredPicker(anime, addButtonBounds)
                } else {
                    onQuickAddClick()
                }
            }
            if (isSaved) {
                val statusLabel = savedStatus?.pillLabel ?: "Saved"
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .onGloballyPositioned { addButtonBounds = it.boundsInRoot() }
                        .height(30.dp)
                        .tvFocusableClickable(
                            shape = CircleShape,
                            focusedScale = 1.04f,
                            onClick = triggerClick
                        )
                        .clip(CircleShape)
                        .background(Color(0x5212141E))
                        .background(Color(0x30FFFFFF))
                        .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "In watchlist: $statusLabel",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = statusLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            } else {
                SevenAnimeGlassIconButton(
                    icon = Icons.Default.Add,
                    contentDescription = "Add to Watchlist",
                    onClick = triggerClick,
                    size = 34.dp,
                    iconSize = 16.dp,
                    tint = Color.White,
                    tintColor = Color(0xD110121C),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .onGloballyPositioned { addButtonBounds = it.boundsInRoot() },
                )
            }
        }

        // Bottom overlaid caption (`.cov-cap`: Clear Logo or Title + centered `.cov-meta`)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!resolvedLogo.isNullOrBlank() && !logoFailed) {
                AsyncImage(
                    model = resolvedLogo,
                    contentDescription = anime.title,
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .heightIn(max = if (isRail) 46.dp else 40.dp),
                    contentScale = ContentScale.Fit,
                    onError = { logoFailed = true }
                )
            } else {
                Text(
                    text = anime.title,
                    color = Color.White,
                    fontSize = if (isRail) 13.5.sp else 12.sp,
                    lineHeight = if (isRail) 17.sp else 15.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val primaryGenre = anime.genres?.firstOrNull() ?: anime.type ?: anime.year?.toString() ?: ""
                if (primaryGenre.isNotBlank()) {
                    Text(
                        text = primaryGenre,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = if (isRail) 11.sp else 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                val subCount = anime.subEpisodes ?: anime.availableEpisodes ?: 0
                val dubCount = anime.dubEpisodes ?: 0
                if (subCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ClosedCaption,
                            contentDescription = "$subCount Subbed",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = subCount.toString(),
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = if (isRail) 11.sp else 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
                if (dubCount > 0 && dubCount != subCount) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "$dubCount Dubbed",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = dubCount.toString(),
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = if (isRail) 11.sp else 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }

                anime.rating?.takeIf { it > 0.0 }?.let { rating ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = SevenAnimeStarGold,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = String.format("%.1f", rating),
                            fontSize = if (isRail) 11.sp else 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SevenAnimeStarGold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeCardTv(
    anime: Anime,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 152.dp,
    badgeText: String? = null,
    isSaved: Boolean = false,
    onQuickAddClick: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .width(cardWidth)
            .aspectRatio(2f / 3f)
            .tvFocusableClickable(
                shape = RoundedCornerShape(16.dp),
                focusedScale = 1.04f,
                onFocused = onFocused,
                onClick = onClick
            )
            .clip(RoundedCornerShape(16.dp))
            .background(SevenAnimeSurfaceVariant)
            .border(1.dp, SevenAnimeGlassBorder, RoundedCornerShape(16.dp))
    ) {
        AsyncImage(
            model = anime.poster?.takeIf { it.isNotBlank() } ?: anime.cover ?: anime.banner,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Smooth bottom gradient fade matching `.ac-fade` / `.t10-fade` in 02-home-scroll.png
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.48f to Color.Transparent,
                        0.74f to Color(0x9E0A0810),
                        1.0f to Color(0xEB0A0810)
                    )
                )
        )

        // Explicit badge only when requested (e.g. Library -> Recently Watched "EP 24")
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xB80C0F16))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SevenAnimePrimaryLight,
                    maxLines = 1
                )
            }
        }

        // Top-right quick `+` / `✓` unified frosted circle button (`.cov-add`)
        if (onQuickAddClick != null) {
            SevenAnimeGlassIconButton(
                icon = if (isSaved) Icons.Default.Check else Icons.Default.Add,
                contentDescription = if (isSaved) "Update Watchlist" else "Add to Watchlist",
                onClick = onQuickAddClick,
                size = 32.dp,
                iconSize = 16.dp,
                tint = if (isSaved) SevenAnimeSuccess else Color.White,
                tintColor = if (isSaved) Color(0xC8162922) else Color.Unspecified,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp),
            )
        }

        // Bottom overlaid caption (`.cov-cap` matching 02-home-scroll.png & 03-browse.png)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Text(
                text = anime.title,
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val genreText = anime.genres?.firstOrNull() ?: anime.type ?: anime.year?.toString() ?: ""
                val epCount = anime.availableEpisodes ?: anime.totalEpisodes
                val leftMeta = if (epCount != null && epCount > 0 && genreText.isNotBlank()) {
                    "$genreText · $epCount"
                } else if (epCount != null && epCount > 0) {
                    "$epCount ep"
                } else {
                    genreText
                }

                Text(
                    text = leftMeta,
                    color = Color.White.copy(alpha = 0.74f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                anime.rating?.takeIf { it > 0.0 }?.let { rating ->
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "★ ${String.format("%.1f", rating)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SevenAnimeStarGold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
