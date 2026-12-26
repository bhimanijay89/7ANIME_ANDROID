package com.bhimanijay.sevenanime.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.ContinueWatchingItem
import com.bhimanijay.sevenanime.data.model.RecentAiredEpisodeDto
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.ui.components.AnimeCard
import com.bhimanijay.sevenanime.ui.components.AnimeCardSkeleton
import com.bhimanijay.sevenanime.ui.components.HeroSpotlightSkeleton
import com.bhimanijay.sevenanime.ui.components.Top10Carousel
import com.bhimanijay.sevenanime.ui.components.UpcomingHeroCarousel
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.liquidGlassSurface
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackgroundTop
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurface
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import kotlinx.coroutines.launch

private val HOME_GENRES = listOf(
    "Romance", "Action", "Fantasy", "Comedy", "Drama", "Sci-Fi", "Slice of Life", "Adventure"
)
private val HOME_FORMATS = listOf("Animes", "Movies", "OVAs")

@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel = viewModel(),
    onAnimeClick: (Anime) -> Unit = {},
    onPlayAnimeClick: (anilistId: Int, episodeNumber: Int) -> Unit = { _, _ -> },
    onOpenWatchlistPicker: (Anime) -> Unit = {},
    onOpenAuth: () -> Unit = {},
    onViewAllBrowse: () -> Unit = {},
    onViewAllLatest: () -> Unit = {}
) {
    val uiState by homeViewModel.uiState.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val isTv = rememberIsTvDevice()
    val savedIds = remember(watchlist) { watchlist.map { it.animeId }.toSet() }
    val savedStatuses = remember(watchlist) {
        watchlist.associate { it.animeId to WatchStatus.fromApi(it.status) }
    }

    LaunchedEffect(Unit) {
        homeViewModel.loadHomeData()
    }

    val horizontalPad = if (isTv) 40.dp else 16.dp
    val bottomPad = if (isTv) 48.dp else 104.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SevenAnimeBackgroundTop, SevenAnimeBackground, SevenAnimeBackground)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = if (isTv) 28.dp else 0.dp,
                bottom = bottomPad
            ),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 28.dp else 22.dp)
        ) {
            // 1. Hero Spotlight Carousel (never leave zero-height under TopSiteBar!)
            item {
                when (val state = uiState.spotlightState) {
                    is SectionState.Success -> {
                        Top10Carousel(
                            animeList = state.data,
                            logos = uiState.spotlightLogos,
                            savedAnimeIds = savedIds,
                            isTv = isTv,
                            modifier = Modifier.padding(horizontal = if (isTv) horizontalPad else 0.dp),
                            onPlayClick = { anime -> onPlayAnimeClick(anime.anilistId, 1) },
                            onToggleWatchlist = { anime -> onOpenWatchlistPicker(anime) },
                            onAnimeClick = onAnimeClick
                        )
                    }
                    is SectionState.Loading -> {
                        HeroSpotlightSkeleton(
                            isTv = isTv,
                            modifier = Modifier.padding(horizontal = if (isTv) horizontalPad else 0.dp)
                        )
                    }
                    is SectionState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (!isTv) Modifier.statusBarsPadding() else Modifier)
                                .padding(
                                    top = if (isTv) 40.dp else 84.dp,
                                    bottom = 24.dp,
                                    start = horizontalPad,
                                    end = horizontalPad
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.message,
                                color = SevenAnimeError,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .tvFocusableClickable(
                                        shape = CircleShape,
                                        onClick = { homeViewModel.loadHomeData(forceRefresh = true) }
                                    )
                                    .background(SevenAnimePrimary, CircleShape)
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    is SectionState.Empty -> {
                        if (!isTv) {
                            Spacer(
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .height(64.dp)
                            )
                        }
                    }
                }
            }

            // 2. Continue Watching (Auto-appears as soon as user logs in — zero reload)
            item {
                val cwState = uiState.continueWatchingState
                if (cwState is SectionState.Success && cwState.data.isNotEmpty()) {
                    ContinueWatchingSection(
                        items = cwState.data,
                        horizontalPad = horizontalPad,
                        onResumeClick = onPlayAnimeClick
                    )
                }
            }

            // 3. Top Weekly Animes
            item {
                AnimeRailSection(
                    title = "Top Weekly Animes",
                    state = uiState.trendingState,
                    horizontalPad = horizontalPad,
                    savedAnimeIds = savedIds,
                    savedStatuses = savedStatuses,
                    onQuickAddClick = { anime -> onOpenWatchlistPicker(anime) },
                    onViewAllClick = onViewAllBrowse,
                    onAnimeClick = onAnimeClick
                )
            }

            // 4. Top Weekly Movies
            item {
                AnimeRailSection(
                    title = "Top Weekly Movies",
                    state = uiState.moviesState,
                    horizontalPad = horizontalPad,
                    savedAnimeIds = savedIds,
                    savedStatuses = savedStatuses,
                    onQuickAddClick = { anime -> onOpenWatchlistPicker(anime) },
                    onViewAllClick = onViewAllBrowse,
                    onAnimeClick = onAnimeClick
                )
            }

            // 5. Top [Genre] Animes
            item {
                val pool = remember(uiState.popularState, uiState.trendingState) {
                    val pop = (uiState.popularState as? SectionState.Success)?.data.orEmpty()
                    val tr = (uiState.trendingState as? SectionState.Success)?.data.orEmpty()
                    (pop + tr).distinctBy { it.anilistId }
                }
                val filteredByGenre = remember(pool, uiState.selectedGenre) {
                    pool.filter { anime ->
                        anime.genres.orEmpty().any { it.equals(uiState.selectedGenre, ignoreCase = true) }
                    }.ifEmpty { pool.take(14) }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeaderRow(
                        title = "Top ${uiState.selectedGenre} Animes",
                        horizontalPad = horizontalPad,
                        onViewAllClick = onViewAllBrowse
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(HOME_GENRES) { genre ->
                            val selected = genre == uiState.selectedGenre
                            FilterChipPill(
                                label = genre,
                                selected = selected,
                                onClick = { homeViewModel.selectGenre(genre) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (uiState.popularState is SectionState.Loading && filteredByGenre.isEmpty()) {
                        SkeletonRailRow(horizontalPad = horizontalPad)
                    } else if (filteredByGenre.isNotEmpty()) {
                        TvAutoScrollAnimeRow(
                            items = filteredByGenre,
                            horizontalPad = horizontalPad,
                            savedAnimeIds = savedIds,
                            savedStatuses = savedStatuses,
                            onQuickAddClick = { anime -> onOpenWatchlistPicker(anime) },
                            onAnimeClick = onAnimeClick
                        )
                    }
                }
            }

            // 6. New Animes / Movies / OVAs
            item {
                val airing = (uiState.airingState as? SectionState.Success)?.data.orEmpty()
                val movies = (uiState.moviesState as? SectionState.Success)?.data.orEmpty()
                val newList = remember(airing, movies, uiState.selectedNewFormat) {
                    when (uiState.selectedNewFormat) {
                        "Movies" -> movies
                        "OVAs" -> airing.filter {
                            it.type.equals("OVA", true) || it.type.equals("ONA", true) || it.type.equals("Special", true)
                        }.ifEmpty { airing }
                        else -> airing
                    }
                }
                if (uiState.airingState is SectionState.Loading || newList.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "New ${uiState.selectedNewFormat}",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SevenAnimeTextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HOME_FORMATS.forEach { fmt ->
                                    FilterChipPill(
                                        label = fmt,
                                        selected = fmt == uiState.selectedNewFormat,
                                        onClick = { homeViewModel.selectNewFormat(fmt) }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (uiState.airingState is SectionState.Loading && newList.isEmpty()) {
                            SkeletonRailRow(horizontalPad = horizontalPad)
                        } else {
                            TvAutoScrollAnimeRow(
                                items = newList,
                                horizontalPad = horizontalPad,
                                savedAnimeIds = savedIds,
                                savedStatuses = savedStatuses,
                                onQuickAddClick = { anime -> onOpenWatchlistPicker(anime) },
                                onAnimeClick = onAnimeClick
                            )
                        }
                    }
                }
            }

            // 7. Latest Episodes Rail
            item {
                val recentState = uiState.recentAiringState
                if (recentState is SectionState.Success && recentState.data.isNotEmpty()) {
                    val latestListState = rememberLazyListState()
                    val latestScope = rememberCoroutineScope()
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeaderRow(
                            title = "Latest Episodes",
                            horizontalPad = horizontalPad,
                            onViewAllClick = onViewAllLatest
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            state = latestListState,
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 12.dp)
                        ) {
                            items(recentState.data.size, key = { idx ->
                                val ep = recentState.data[idx]
                                "${ep.anilistId}-${ep.episode}"
                            }) { idx ->
                                val ep = recentState.data[idx]
                                LatestEpisodeHomeCard(
                                    item = ep,
                                    onFocused = { latestScope.launch { latestListState.animateScrollToItem(idx) } },
                                    onClick = { onPlayAnimeClick(ep.anilistId, ep.episode) }
                                )
                            }
                        }
                    }
                }
            }

            // 8. Upcoming Hero Carousel
            item {
                val upState = uiState.upcomingState
                if (upState is SectionState.Success && upState.data.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeaderRow(
                            title = "Most Anticipated",
                            horizontalPad = horizontalPad,
                            onViewAllClick = onViewAllBrowse
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        UpcomingHeroCarousel(
                            animeList = upState.data,
                            modifier = Modifier.padding(horizontal = horizontalPad),
                            onAnimeClick = onAnimeClick
                        )
                    }
                }
            }

            // 9. Popular All Time
            item {
                AnimeRailSection(
                    title = "Popular All Time",
                    state = uiState.popularState,
                    horizontalPad = horizontalPad,
                    savedAnimeIds = savedIds,
                    savedStatuses = savedStatuses,
                    onQuickAddClick = { anime -> onOpenWatchlistPicker(anime) },
                    onViewAllClick = onViewAllBrowse,
                    onAnimeClick = onAnimeClick
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onViewAllClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            ),
            color = SevenAnimeTextPrimary,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (onViewAllClick != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onViewAllClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View All",
                    color = SevenAnimeTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "View all $title",
                    tint = SevenAnimeTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SkeletonRailRow(
    horizontalPad: androidx.compose.ui.unit.Dp,
    count: Int = 5
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = horizontalPad),
        userScrollEnabled = false
    ) {
        items(count) {
            AnimeCardSkeleton()
        }
    }
}

@Composable
private fun AnimeRailSection(
    title: String,
    state: SectionState<List<Anime>>,
    horizontalPad: androidx.compose.ui.unit.Dp,
    savedAnimeIds: Set<Int> = emptySet(),
    savedStatuses: Map<Int, WatchStatus> = emptyMap(),
    onQuickAddClick: (Anime) -> Unit = {},
    onViewAllClick: (() -> Unit)? = null,
    onAnimeClick: (Anime) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeaderRow(
            title = title,
            horizontalPad = horizontalPad,
            onViewAllClick = onViewAllClick
        )
        Spacer(modifier = Modifier.height(12.dp))
        when (state) {
            is SectionState.Loading -> {
                SkeletonRailRow(horizontalPad = horizontalPad)
            }
            is SectionState.Success -> {
                TvAutoScrollAnimeRow(
                    items = state.data,
                    horizontalPad = horizontalPad,
                    savedAnimeIds = savedAnimeIds,
                    savedStatuses = savedStatuses,
                    onQuickAddClick = onQuickAddClick,
                    onAnimeClick = onAnimeClick
                )
            }
            is SectionState.Error -> {
                Text(
                    text = state.message,
                    color = SevenAnimeError,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = horizontalPad)
                )
            }
            is SectionState.Empty -> {}
        }
    }
}

@Composable
private fun TvAutoScrollAnimeRow(
    items: List<Anime>,
    horizontalPad: androidx.compose.ui.unit.Dp,
    savedAnimeIds: Set<Int> = emptySet(),
    savedStatuses: Map<Int, WatchStatus> = emptyMap(),
    onQuickAddClick: ((Anime) -> Unit)? = null,
    onAnimeClick: (Anime) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val isTv = rememberIsTvDevice()

    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 12.dp),
        contentPadding = PaddingValues(horizontal = horizontalPad)
    ) {
        items(items.size, key = { idx -> items[idx].anilistId }) { idx ->
            val anime = items[idx]
            AnimeCard(
                anime = anime,
                cardWidth = if (isTv) 172.dp else 152.dp,
                isSaved = savedAnimeIds.contains(anime.anilistId),
                savedStatus = savedStatuses[anime.anilistId],
                isRail = !isTv,
                onQuickAddClick = onQuickAddClick?.let { callback -> { callback(anime) } },
                onFocused = {
                    scope.launch { listState.animateScrollToItem(idx) }
                },
                onClick = { onAnimeClick(anime) }
            )
        }
    }
}

@Composable
private fun ContinueWatchingSection(
    items: List<ContinueWatchingItem>,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onResumeClick: (anilistId: Int, episodeNumber: Int) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Continue Watching",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = SevenAnimeTextPrimary,
            modifier = Modifier.padding(horizontal = horizontalPad)
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = horizontalPad)
        ) {
            items(items.size, key = { idx -> items[idx].watchProgress.id }) { idx ->
                val item = items[idx]
                ContinueWatchingCard(
                    item = item,
                    onFocused = {
                        scope.launch { listState.animateScrollToItem(idx) }
                    },
                    onClick = {
                        onResumeClick(item.anime.anilistId, item.watchProgress.episodeNumber)
                    }
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: ContinueWatchingItem,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val dur = item.watchProgress.durationSeconds.coerceAtLeast(1)
    val pct = (item.watchProgress.progressSeconds.toFloat() / dur.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .width(236.dp)
            .tvFocusableClickable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.04f,
                onFocused = onFocused,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = SevenAnimeSurface,
        border = BorderStroke(1.dp, SevenAnimeGlassBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                AsyncImage(
                    model = item.anime.banner ?: item.anime.cover ?: item.anime.poster,
                    contentDescription = item.anime.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xB814111B))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC120E1B))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "EP ${item.watchProgress.episodeNumber}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SevenAnimePrimaryLight
                    )
                }

                // Bottom progress bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pct)
                            .height(3.5.dp)
                            .background(
                                Brush.horizontalGradient(listOf(SevenAnimeNeonPurple, SevenAnimeNeonBlue))
                            )
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.anime.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = SevenAnimeTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Continue Episode ${item.watchProgress.episodeNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SevenAnimePrimary
                )
            }
        }
    }
}

@Composable
private fun LatestEpisodeHomeCard(
    item: RecentAiredEpisodeDto,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(224.dp)
            .tvFocusableClickable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.04f,
                onFocused = onFocused,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = SevenAnimeSurface,
        border = BorderStroke(1.dp, SevenAnimeGlassBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(122.dp)
            ) {
                AsyncImage(
                    model = item.thumbnail ?: item.poster,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (item.hasSub) MiniBadge("SUB")
                    if (item.hasDub) MiniBadge("DUB")
                }
                item.timeAgoText?.let { ago ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC120E1B))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = ago, fontSize = 10.sp, color = SevenAnimeTextSecondary)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SevenAnimePrimary)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "EP ${item.episode}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = SevenAnimeTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Episode ${item.episode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SevenAnimeTextSecondary
                )
            }
        }
    }
}

@Composable
private fun MiniBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xCC120E1B))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = SevenAnimePrimaryLight
        )
    }
}

@Composable
fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .tvFocusableClickable(
                shape = CircleShape,
                focusedScale = 1.04f,
                interactionSource = interactionSource,
                onClick = onClick
            )
            .sevenAnimeGlass(
                shape = CircleShape,
                variant = if (selected) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.CHIP,
                isSelected = selected,
                interactive = true,
                interactionSource = interactionSource,
                borderWidth = if (selected) 1.1.dp else 0.85.dp
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else SevenAnimeTextPrimary,
            maxLines = 1
        )
    }
}
