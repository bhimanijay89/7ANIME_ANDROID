package com.bhimanijay.sevenanime.ui.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.AnimeEpisode
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.data.model.cleanSynopsis
import com.bhimanijay.sevenanime.ui.components.LocalOpenWatchlistPicker
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownMenu
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownOption
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlassContainer
import com.bhimanijay.sevenanime.ui.components.liquidGlassSurface
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.home.FilterChipPill
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeFiller
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassFill
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPink
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeStarGold
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSuccess
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurface
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeWarning

private enum class EpisodeFilter(val label: String) {
    ALL("All"),
    CANON("Canon"),
    MIXED("Mixed"),
    FILLER("Filler"),
    SUB("Sub"),
    DUB("Dub")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailsScreen(
    anilistId: Int,
    detailsViewModel: AnimeDetailsViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onEpisodeClick: (anilistId: Int, episodeNumber: Int) -> Unit = { _, _ -> },
    onOpenAuth: () -> Unit = {}
) {
    val uiState by detailsViewModel.uiState.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val likedIds by SessionStore.likedIds.collectAsState()
    val continueWatching by SessionStore.continueWatching.collectAsState()
    val isTv = rememberIsTvDevice()

    LaunchedEffect(anilistId) {
        detailsViewModel.loadAnimeDetails(anilistId)
    }

    var activeFilter by remember { mutableStateOf(EpisodeFilter.ALL) }
    var episodeSearchQuery by remember { mutableStateOf("") }
    var selectedPageIndex by remember { mutableIntStateOf(0) }
    var showStatusMenu by remember { mutableStateOf(false) }
    var synExpanded by remember(anilistId) { mutableStateOf(false) }

    val sidePad = if (isTv) 40.dp else 18.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenAnimeBackground)
    ) {
        when (val state = uiState) {
            is AnimeDetailsUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SevenAnimePrimary)
                }
            }

            is AnimeDetailsUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = state.message, color = SevenAnimeError)
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .tvFocusableClickable(shape = CircleShape, onClick = { detailsViewModel.loadAnimeDetails(anilistId) })
                                .background(SevenAnimePrimary, CircleShape)
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("Retry", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            is AnimeDetailsUiState.Success -> {
                val anime = state.anime
                val allEpisodes = anime.episodes.orEmpty()
                val resumeItem = remember(continueWatching, anime.anilistId) {
                    continueWatching.find { it.anime.anilistId == anime.anilistId }
                }
                val watchEpisodeNumber = resumeItem?.watchProgress?.episodeNumber ?: 1

                val savedEntry = remember(watchlist, anime.anilistId) {
                    watchlist.find { it.animeId == anime.anilistId }
                }
                val savedStatus = savedEntry?.let { WatchStatus.fromApi(it.status) }
                val isLiked = likedIds.contains(anime.anilistId)

                val filteredEpisodes = remember(allEpisodes, activeFilter, episodeSearchQuery) {
                    val byType = when (activeFilter) {
                        EpisodeFilter.ALL -> allEpisodes
                        EpisodeFilter.CANON -> allEpisodes.filter { !it.isFiller && !it.isMixed }
                        EpisodeFilter.MIXED -> allEpisodes.filter { it.isMixed || it.canonType == "mixed" }
                        EpisodeFilter.FILLER -> allEpisodes.filter { it.isFiller || it.canonType == "filler" }
                        EpisodeFilter.SUB -> allEpisodes.filter { it.hasSub }
                        EpisodeFilter.DUB -> allEpisodes.filter { it.hasDub }
                    }
                    if (episodeSearchQuery.isBlank()) byType
                    else {
                        val q = episodeSearchQuery.trim()
                        byType.filter { ep ->
                            ep.number.toString().contains(q) ||
                                (ep.title?.contains(q, ignoreCase = true) == true)
                        }
                    }
                }

                val episodesPerPage = 50
                val totalPages = ((filteredEpisodes.size.coerceAtLeast(1) + episodesPerPage - 1) / episodesPerPage)
                val safePageIdx = selectedPageIndex.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                val pageEpisodes = filteredEpisodes.drop(safePageIdx * episodesPerPage).take(episodesPerPage)

                var logoLoadFailed by remember(anime.anilistId) { mutableStateOf(false) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    // 1. Backdrop Header
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTv) 320.dp else 280.dp)
                        ) {
                            AsyncImage(
                                model = anime.banner ?: anime.cover ?: anime.poster,
                                contentDescription = anime.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.25f),
                                                Color(0xAA100E11),
                                                SevenAnimeBackground
                                            )
                                        )
                                    )
                            )

                            // Back button
                            Box(
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .padding(top = 12.dp, start = sidePad)
                                    .size(42.dp)
                                    .tvFocusableClickable(shape = CircleShape, onClick = onBackClick)
                                    .background(SevenAnimeGlassFill, CircleShape)
                                    .border(1.dp, SevenAnimeGlassBorder, CircleShape)
                                    .align(Alignment.TopStart),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // 2. Mobile Centered Hero Stack (07-details.png) vs TV Widescreen Split
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad),
                            horizontalAlignment = if (isTv) Alignment.Start else Alignment.CenterHorizontally
                        ) {
                            if (isTv) {
                                Row(verticalAlignment = Alignment.Top) {
                                    AsyncImage(
                                        model = anime.poster ?: anime.cover,
                                        contentDescription = anime.title,
                                        modifier = Modifier
                                            .width(142.dp)
                                            .height(204.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, SevenAnimeGlassBorder, RoundedCornerShape(16.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (!anime.logoUrl.isNullOrBlank() && !logoLoadFailed) {
                                            AsyncImage(
                                                model = anime.logoUrl,
                                                contentDescription = anime.title,
                                                modifier = Modifier
                                                    .heightIn(min = 42.dp, max = 88.dp)
                                                    .widthIn(max = 280.dp),
                                                contentScale = ContentScale.Fit,
                                                alignment = Alignment.CenterStart,
                                                onError = { logoLoadFailed = true }
                                            )
                                        } else {
                                            Text(
                                                text = anime.title,
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = SevenAnimeTextPrimary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            anime.rating?.takeIf { it > 0.0 }?.let { r -> DetailChip("★ ${String.format("%.1f", r)}", SevenAnimeStarGold) }
                                            anime.year?.let { DetailChip(it.toString()) }
                                            (anime.availableEpisodes ?: anime.totalEpisodes)?.takeIf { it > 0 }?.let { DetailChip("$it Episodes") }
                                            anime.type?.let { DetailChip(it) }
                                            anime.genres.orEmpty().take(3).forEach { DetailChip(it) }
                                        }
                                    }
                                }
                            } else {
                                // Mobile (`07-details.png`): Centered poster overlapping backdrop bottom
                                AsyncImage(
                                    model = anime.poster ?: anime.cover,
                                    contentDescription = anime.title,
                                    modifier = Modifier
                                        .width(136.dp)
                                        .height(202.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                if (!anime.logoUrl.isNullOrBlank() && !logoLoadFailed) {
                                    AsyncImage(
                                        model = anime.logoUrl,
                                        contentDescription = anime.title,
                                        modifier = Modifier
                                            .heightIn(min = 38.dp, max = 72.dp)
                                            .widthIn(max = 260.dp),
                                        contentScale = ContentScale.Fit,
                                        alignment = Alignment.Center,
                                        onError = { logoLoadFailed = true }
                                    )
                                } else {
                                    Text(
                                        text = anime.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SevenAnimeTextPrimary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    anime.rating?.takeIf { it > 0.0 }?.let { r -> DetailChip("★ ${String.format("%.1f", r)}", SevenAnimeStarGold) }
                                    anime.year?.let { DetailChip(it.toString()) }
                                    (anime.availableEpisodes ?: anime.totalEpisodes)?.takeIf { it > 0 }?.let { DetailChip("$it Episodes") }
                                    anime.type?.let { DetailChip(it) }
                                    anime.genres.orEmpty().take(3).forEach { DetailChip(it) }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val synopsisText = anime.cleanSynopsis ?: "No synopsis available."
                            Text(
                                text = synopsisText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SevenAnimeTextSecondary,
                                lineHeight = 20.sp,
                                maxLines = if (synExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (synopsisText.length > 110) {
                                Text(
                                    text = if (synExpanded) "Less" else "More",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .align(Alignment.Start)
                                        .padding(top = 4.dp)
                                        .tvFocusableClickable(shape = RoundedCornerShape(6.dp), onClick = { synExpanded = !synExpanded })
                                        .padding(vertical = 2.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Action Row (`▶ Watch now` white pill + circular `+` / `♡` glass buttons matching 07-details.png)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp, if (isTv) Alignment.Start else Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sevenAnimeGlassContainer(spacing = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(42.dp)
                                        .tvFocusableClickable(
                                            shape = CircleShape,
                                            onClick = { onEpisodeClick(anime.anilistId, watchEpisodeNumber) }
                                        )
                                        .background(Color.White, CircleShape)
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF09090B), modifier = Modifier.size(19.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (resumeItem != null) "Resume EP $watchEpisodeNumber" else "Watch now",
                                        color = Color(0xFF09090B),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                }

                                Box {
                                    val statusBtnInteraction = remember { MutableInteractionSource() }
                                    val anchoredPicker = LocalOpenWatchlistPicker.current
                                    var detailsAddBounds by remember { mutableStateOf<Rect?>(null) }
                                    Row(
                                        modifier = Modifier
                                            .height(42.dp)
                                            .then(
                                                if (!isTv) {
                                                    Modifier.onGloballyPositioned { detailsAddBounds = it.boundsInRoot() }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .tvFocusableClickable(
                                                shape = CircleShape,
                                                interactionSource = statusBtnInteraction,
                                                onClick = {
                                                    if (!isTv && anchoredPicker != null) {
                                                        anchoredPicker(anime, detailsAddBounds)
                                                    } else if (SessionStore.currentUser.value == null) {
                                                        onOpenAuth()
                                                    } else {
                                                        showStatusMenu = true
                                                    }
                                                }
                                            )
                                            .sevenAnimeGlass(
                                                shape = CircleShape,
                                                variant = if (savedStatus != null) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.REGULAR,
                                                isSelected = savedStatus != null,
                                                interactive = true,
                                                interactionSource = statusBtnInteraction,
                                            )
                                            .padding(horizontal = if (savedStatus != null) 14.dp else 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (savedStatus != null) Icons.Default.Check else Icons.Default.Add,
                                            contentDescription = "Watchlist Status",
                                            tint = if (savedStatus != null) SevenAnimePrimaryLight else Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        if (savedStatus != null) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = savedStatus.displayLabel,
                                                color = SevenAnimeTextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = SevenAnimePrimaryLight,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    val statusOptions = remember(savedStatus) {
                                        buildList {
                                            WatchStatus.entries.forEach { st ->
                                                add(
                                                    SevenAnimeGlassDropdownOption<WatchStatus?>(
                                                        value = st,
                                                        label = st.displayLabel,
                                                    )
                                                )
                                            }
                                            if (savedStatus != null) {
                                                add(
                                                    SevenAnimeGlassDropdownOption<WatchStatus?>(
                                                        value = null,
                                                        label = "Remove from List",
                                                        destructive = true,
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    SevenAnimeGlassDropdownMenu(
                                        expanded = showStatusMenu,
                                        onDismissRequest = { showStatusMenu = false },
                                        options = statusOptions,
                                        selectedValue = savedStatus,
                                        onSelect = { opt ->
                                            detailsViewModel.setWatchStatus(anime, opt.value, onOpenAuth)
                                        },
                                        yOffsetDp = 48.dp,
                                    )
                                }

                                val likeInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .tvFocusableClickable(
                                            shape = CircleShape,
                                            interactionSource = likeInteraction,
                                            onClick = { detailsViewModel.toggleLike(anime.anilistId, onOpenAuth) }
                                        )
                                        .sevenAnimeGlass(
                                            shape = CircleShape,
                                            variant = SevenAnimeGlassVariant.REGULAR,
                                            tintColor = if (isLiked) SevenAnimeNeonPink.copy(alpha = 0.22f) else Color.Unspecified,
                                            interactive = true,
                                            interactionSource = likeInteraction,
                                        )
                                        .then(
                                            if (isLiked) Modifier.border(1.dp, SevenAnimeNeonPink, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isLiked) SevenAnimeNeonPink else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            // 3. Episodes Header + Filters (All, Canon, Mixed, Filler, Sub, Dub)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Episodes (${filteredEpisodes.size})",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SevenAnimeTextPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(EpisodeFilter.entries) { filter ->
                                    FilterChipPill(
                                        label = filter.label,
                                        selected = filter == activeFilter,
                                        onClick = {
                                            activeFilter = filter
                                            selectedPageIndex = 0
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = episodeSearchQuery,
                                onValueChange = {
                                    episodeSearchQuery = it
                                    selectedPageIndex = 0
                                },
                                placeholder = { Text("Search episodes...", color = SevenAnimeTextSecondary) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SevenAnimeTextSecondary) },
                                singleLine = true,
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = SevenAnimeTextPrimary,
                                    unfocusedTextColor = SevenAnimeTextPrimary,
                                    focusedBorderColor = SevenAnimePrimary,
                                    unfocusedBorderColor = SevenAnimeGlassBorder,
                                    focusedContainerColor = Color(0x8A141722),
                                    unfocusedContainerColor = Color(0x8A141722)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (totalPages > 1) {
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(totalPages) { pageIdx ->
                                        val startEp = (pageIdx * episodesPerPage) + 1
                                        val endEp = ((pageIdx + 1) * episodesPerPage).coerceAtMost(filteredEpisodes.size)
                                        FilterChipPill(
                                            label = "$startEp–$endEp",
                                            selected = pageIdx == safePageIdx,
                                            onClick = { selectedPageIndex = pageIdx }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    // 4. Episode Cards
                    items(items = pageEpisodes, key = { it.number }) { ep ->
                        EpisodeItemRow(
                            episode = ep,
                            fallbackThumb = anime.banner ?: anime.cover ?: anime.poster,
                            sidePad = sidePad,
                            onClick = { onEpisodeClick(anime.anilistId, ep.number) }
                        )
                    }

                    // 5. Pagination
                    if (totalPages > 1) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .tvFocusableClickable(
                                            enabled = safePageIdx > 0,
                                            shape = CircleShape,
                                            onClick = { if (safePageIdx > 0) selectedPageIndex = safePageIdx - 1 }
                                        )
                                        .background(SevenAnimeSurfaceVariant, CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = SevenAnimeTextPrimary)
                                    Text("Prev", color = SevenAnimeTextPrimary, fontSize = 13.sp)
                                }

                                Text(
                                    text = "${safePageIdx + 1} / $totalPages",
                                    color = SevenAnimeTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier
                                        .tvFocusableClickable(
                                            enabled = safePageIdx < totalPages - 1,
                                            shape = CircleShape,
                                            onClick = { if (safePageIdx < totalPages - 1) selectedPageIndex = safePageIdx + 1 }
                                        )
                                        .background(SevenAnimeSurfaceVariant, CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Next", color = SevenAnimeTextPrimary, fontSize = 13.sp)
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SevenAnimeTextPrimary)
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
private fun DetailChip(
    text: String,
    textColor: Color = SevenAnimeTextPrimary
) {
    Box(
        modifier = Modifier.sevenAnimeGlass(
            shape = CircleShape,
            variant = SevenAnimeGlassVariant.CHIP,
            borderWidth = 0.9.dp,
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor
        )
    }
}

@Composable
private fun EpisodeItemRow(
    episode: AnimeEpisode,
    fallbackThumb: String?,
    sidePad: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val dotColor = when {
        episode.isFiller || episode.canonType == "filler" -> SevenAnimeFiller
        episode.isMixed || episode.canonType == "mixed" -> SevenAnimeWarning
        else -> SevenAnimeSuccess
    }
    val durationLabel = "${episode.durationMinutes ?: 24}m"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePad, vertical = 5.dp)
            .tvFocusableClickable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.02f,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = SevenAnimeSurface,
        border = BorderStroke(1.dp, SevenAnimeGlassBorder)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(106.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(SevenAnimeSurfaceVariant)
            ) {
                AsyncImage(
                    model = episode.thumbnail ?: fallbackThumb,
                    contentDescription = "Episode ${episode.number}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xCC120E1B))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "${episode.number}",
                        color = SevenAnimePrimaryLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = episode.title?.takeIf { it.isNotBlank() } ?: "Episode ${episode.number}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SevenAnimeTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("EP ${episode.number} · $durationLabel")
                        if (episode.hasSub) append(" · SUB")
                        if (episode.hasDub) append(" · DUB")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SevenAnimeTextSecondary
                )
            }
        }
    }
}
