package com.bhimanijay.sevenanime.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassButton
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassIconButton
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassPill
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlassContainer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.cleanSynopsis
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeStarGold
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSuccess
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import kotlinx.coroutines.delay

/**
 * Hero Spotlight Banner matching `E:\7ANIME_NEW`'s `.spot` mobile/desktop hero:
 * - Unblurred high-resolution artwork (`coverImage.extraLarge` portrait on mobile, `bannerImage` on TV)
 * - Stylized transparent Anime Title Logo (or bold 2-line typography fallback)
 * - Frosted metadata pills (`★ Rating`, `Year`, `Episodes`, `Format`, `Genres`)
 * - Concise 2-line synopsis
 * - `Play` pill + circular `+`/`✓` + circular `i` + prev/next `<` `>` controls
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Top10Carousel(
    animeList: List<Anime>,
    logos: Map<Int, String> = emptyMap(),
    savedAnimeIds: Set<Int> = emptySet(),
    isTv: Boolean = false,
    modifier: Modifier = Modifier,
    onPlayClick: (Anime) -> Unit = {},
    onToggleWatchlist: (Anime) -> Unit = {},
    onAnimeClick: (Anime) -> Unit = {}
) {
    val slides = remember(animeList) { animeList.take(10) }
    if (slides.isEmpty()) return

    var activeIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }

    LaunchedEffect(isPaused, slides.size) {
        if (isPaused || slides.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6500)
            activeIndex = (activeIndex + 1) % slides.size
        }
    }

    val currentAnime = slides[activeIndex.coerceIn(0, slides.lastIndex)]
    val heroHeight = if (isTv) 468.dp else 520.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .clip(RoundedCornerShape(if (isTv) 24.dp else 0.dp))
            .then(
                if (isTv) {
                    Modifier.border(1.dp, SevenAnimeGlassBorder, RoundedCornerShape(24.dp))
                } else {
                    Modifier
                }
            )
            .background(SevenAnimeBackground)
    ) {
        Crossfade(
            targetState = currentAnime,
            label = "spot-hero"
        ) { anime ->
            var logoLoadFailed by remember(anime.anilistId) { mutableStateOf(false) }
            val resolvedLogoUrl = if (!logoLoadFailed) {
                logos[anime.anilistId] ?: anime.logoUrl
            } else {
                null
            }
            val isSaved = savedAnimeIds.contains(anime.anilistId)

            // Match web `buildBannerFallbackChain(..., { preferPortrait: isMobileViewport })`:
            // On mobile portrait viewports, `poster` (AniList coverImage.extraLarge) stays razor-sharp
            // instead of upscaling ultra-wide bannerImage strips. On TV, prefer widescreen `banner`.
            val heroArtUrl = if (isTv) {
                anime.banner?.takeIf { it.isNotBlank() }
                    ?: anime.cover?.takeIf { it.isNotBlank() }
                    ?: anime.poster
            } else {
                anime.poster?.takeIf { it.isNotBlank() }
                    ?: anime.banner?.takeIf { it.isNotBlank() }
                    ?: anime.cover
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = heroArtUrl,
                    contentDescription = anime.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = if (isTv) Alignment.Center else BiasAlignment(0f, -0.58f)
                )

                // Top subtle vignette so translucent TopSiteBar remains crisp over bright art
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x880A0810),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Bottom smooth dark gradient fade into #100E11 background (`.spot-cinematic-grade`)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.38f to Color(0x28100E11),
                                0.68f to Color(0xBD100E11),
                                1.0f to SevenAnimeBackground
                            )
                        )
                )

                // Widescreen left-to-right cinema scrim on TV for razor-sharp 10-foot hero copy
                if (isTv) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color(0xD90B0912),
                                    0.46f to Color(0x7A0B0912),
                                    0.85f to Color.Transparent,
                                )
                            )
                    )
                }

                // Bottom editorial copy + actions block
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            top = if (isTv) 24.dp else 64.dp,
                            start = if (isTv) 40.dp else 16.dp,
                            end = if (isTv) 40.dp else 16.dp,
                            bottom = if (isTv) 32.dp else 18.dp
                        )
                ) {
                    if (!resolvedLogoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = resolvedLogoUrl,
                            contentDescription = anime.title,
                            modifier = Modifier
                                .heightIn(min = 44.dp, max = if (isTv) 96.dp else 70.dp)
                                .widthIn(max = if (isTv) 340.dp else 268.dp),
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            onError = { logoLoadFailed = true }
                        )
                    } else {
                        Text(
                            text = anime.title,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = if (isTv) 34.sp else 25.sp,
                                lineHeight = if (isTv) 40.sp else 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 10f
                                )
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Metadata frosted pills: ★ Rating, Year, Episodes, Format, Genres
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        anime.rating?.takeIf { it > 0.0 }?.let { rating ->
                            SevenAnimeGlassPill(
                                text = "★ ${String.format("%.1f", rating)}",
                                textColor = SevenAnimeStarGold
                            )
                        }
                        anime.year?.let { year ->
                            SevenAnimeGlassPill(text = year.toString())
                        }
                        val epCount = anime.availableEpisodes ?: anime.totalEpisodes
                        if (epCount != null && epCount > 0) {
                            SevenAnimeGlassPill(text = "$epCount Episodes")
                        }
                        anime.type?.let { type ->
                            SevenAnimeGlassPill(text = type)
                        }
                        anime.genres.orEmpty().take(if (isTv) 3 else 2).forEach { genre ->
                            SevenAnimeGlassPill(text = genre)
                        }
                    }

                    val synopsis = anime.cleanSynopsis
                    if (!synopsis.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = synopsis,
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = if (isTv) 14.5.sp else 12.5.sp,
                            lineHeight = if (isTv) 19.sp else 17.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = if (isTv) 600.dp else 400.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Buttons (Play + Watchlist + Info) on Left, Carousel Arrows (< >) on Right
                    val actionBtnSize = if (isTv) 44.dp else 38.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SevenAnimeGlassButton(
                                text = "Play",
                                icon = Icons.Default.PlayArrow,
                                height = actionBtnSize,
                                fontSize = if (isTv) 15.sp else 13.5.sp,
                                variant = SevenAnimeGlassVariant.CLEAR,
                                onFocused = { isPaused = true },
                                onClick = { onPlayClick(anime) },
                            )

                            val anchoredPicker = LocalOpenWatchlistPicker.current
                            var heroAddBounds by remember { mutableStateOf<Rect?>(null) }
                            SevenAnimeGlassIconButton(
                                icon = if (isSaved) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = if (isSaved) "Update Watchlist" else "Add to Watchlist",
                                size = actionBtnSize,
                                iconSize = 18.dp,
                                tint = if (isSaved) SevenAnimeSuccess else SevenAnimeTextPrimary,
                                tintColor = if (isSaved) Color(0xBD182924) else Color.Unspecified,
                                modifier = if (!isTv) {
                                    Modifier.onGloballyPositioned { heroAddBounds = it.boundsInRoot() }
                                } else {
                                    Modifier
                                },
                                onFocused = { isPaused = true },
                                onClick = {
                                    if (!isTv && anchoredPicker != null) {
                                        anchoredPicker(anime, heroAddBounds)
                                    } else {
                                        onToggleWatchlist(anime)
                                    }
                                },
                            )

                            SevenAnimeGlassIconButton(
                                icon = Icons.Default.Info,
                                contentDescription = "Info & Episodes",
                                size = actionBtnSize,
                                iconSize = 18.dp,
                                tint = SevenAnimeTextPrimary,
                                onFocused = { isPaused = true },
                                onClick = { onAnimeClick(anime) },
                            )
                        }

                        if (slides.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SevenAnimeGlassIconButton(
                                    icon = Icons.Default.ChevronLeft,
                                    contentDescription = "Previous spotlight",
                                    size = 36.dp,
                                    iconSize = 20.dp,
                                    onFocused = { isPaused = true },
                                    onClick = {
                                        activeIndex = if (activeIndex <= 0) slides.lastIndex else activeIndex - 1
                                    },
                                )

                                SevenAnimeGlassIconButton(
                                    icon = Icons.Default.ChevronRight,
                                    contentDescription = "Next spotlight",
                                    size = 36.dp,
                                    iconSize = 20.dp,
                                    onFocused = { isPaused = true },
                                    onClick = {
                                        activeIndex = (activeIndex + 1) % slides.size
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotMetaPill(
    text: String,
    textColor: Color = Color.White
) {
    Box(
        modifier = Modifier.sevenAnimeGlass(
            shape = CircleShape,
            variant = SevenAnimeGlassVariant.CLEAR,
            borderWidth = 0.75.dp,
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
    }
}
