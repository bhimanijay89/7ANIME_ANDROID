package com.bhimanijay.sevenanime.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassIconButton
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeStarGold
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSuccess
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant

/**
 * Portrait 2:3 anime card matching `ref-assets/01-home-top.png`, `02-home-scroll.png`, and `03-browse.png`:
 * - Clean artwork (no top-left badge clutter unless explicitly passed via `badgeText`)
 * - Top-right `32.dp` frosted glass `+` / `✓` quick-watchlist circle
 * - Bottom gradient fade with crisp title, genre · episode count, and gold star rating
 */
@Composable
fun AnimeCard(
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
