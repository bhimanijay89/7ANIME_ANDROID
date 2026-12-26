package com.bhimanijay.sevenanime.ui.browse

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.data.repository.BrowseQueryFilter
import com.bhimanijay.sevenanime.data.repository.SearchRepository
import com.bhimanijay.sevenanime.ui.components.AnimeCard
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownMenu
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownOption
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownTrigger
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlassContainer
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.home.FilterChipPill
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackgroundTop
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BrowseUiState(
    val query: String = "",
    val selectedGenre: String? = null,
    val selectedFormat: String? = null,
    val selectedSeason: String? = null,
    val selectedYear: Int? = null,
    val selectedSort: String = "TRENDING_DESC",
    val items: List<Anime> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: String? = null
)

class BrowseViewModel(
    private val repository: SearchRepository = SearchRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BrowseUiState())
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null

    fun ensureLoaded() {
        if (_uiState.value.items.isEmpty() && _uiState.value.error == null) {
            load(page = 1, append = false)
        }
    }

    fun onQueryChange(next: String) {
        _uiState.value = _uiState.value.copy(query = next)
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            delay(300)
            load(page = 1, append = false)
        }
    }

    fun selectGenre(genre: String?) {
        _uiState.value = _uiState.value.copy(selectedGenre = genre)
        load(page = 1, append = false)
    }

    fun selectFormat(format: String?) {
        _uiState.value = _uiState.value.copy(selectedFormat = format)
        load(page = 1, append = false)
    }

    fun selectSeason(season: String?) {
        _uiState.value = _uiState.value.copy(selectedSeason = season)
        load(page = 1, append = false)
    }

    fun selectYear(year: Int?) {
        _uiState.value = _uiState.value.copy(selectedYear = year)
        load(page = 1, append = false)
    }

    fun selectSort(sort: String) {
        _uiState.value = _uiState.value.copy(selectedSort = sort)
        load(page = 1, append = false)
    }

    fun clearFilters() {
        _uiState.value = _uiState.value.copy(
            query = "",
            selectedGenre = null,
            selectedFormat = null,
            selectedSeason = null,
            selectedYear = null,
            selectedSort = "TRENDING_DESC",
        )
        load(page = 1, append = false)
    }

    fun loadMore() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasNextPage) return
        load(page = s.page + 1, append = true)
    }

    private fun load(page: Int, append: Boolean) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            val s = _uiState.value
            _uiState.value = if (append) {
                s.copy(isLoadingMore = true, error = null)
            } else {
                s.copy(isLoading = true, error = null)
            }
            val filter = BrowseQueryFilter(
                query = s.query,
                genre = s.selectedGenre,
                format = s.selectedFormat,
                season = s.selectedSeason,
                year = s.selectedYear,
                sort = s.selectedSort,
                page = page,
                perPage = 24
            )
            repository.browseAnime(filter).fold(
                onSuccess = { (list, hasNext) ->
                    val combined = if (append) (_uiState.value.items + list).distinctBy { it.anilistId } else list
                    _uiState.value = _uiState.value.copy(
                        items = combined,
                        page = page,
                        hasNextPage = hasNext,
                        isLoading = false,
                        isLoadingMore = false,
                        error = null
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = err.message ?: "Unable to load catalog."
                    )
                }
            )
        }
    }
}

private val BROWSE_SORTS = listOf(
    "TRENDING_DESC" to "Trending",
    "POPULARITY_DESC" to "Popular",
    "SCORE_DESC" to "Top Rated",
    "START_DATE_DESC" to "Newest"
)

private val BROWSE_FORMATS = listOf(
    null to "All Formats",
    "TV" to "TV",
    "MOVIE" to "Movies",
    "OVA" to "OVA",
    "ONA" to "ONA"
)

private val BROWSE_GENRES = listOf(
    "Action", "Adventure", "Comedy", "Drama", "Fantasy", "Mystery",
    "Psychological", "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller"
)

private val BROWSE_SEASONS = listOf(
    null to "All Seasons",
    "WINTER" to "Winter",
    "SPRING" to "Spring",
    "SUMMER" to "Summer",
    "FALL" to "Fall"
)

private val BROWSE_YEARS: List<Pair<Int?, String>> =
    listOf(null to "All Years") + (2026 downTo 1995).map { it to it.toString() }

@Composable
fun BrowseScreen(
    browseViewModel: BrowseViewModel = viewModel(),
    onAnimeClick: (Anime) -> Unit = {},
    onOpenWatchlistPicker: (Anime) -> Unit = {},
) {
    val state by browseViewModel.uiState.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val savedIds = remember(watchlist) { watchlist.map { it.animeId }.toSet() }
    val savedStatuses = remember(watchlist) {
        watchlist.associate { it.animeId to WatchStatus.fromApi(it.status) }
    }
    val isTv = rememberIsTvDevice()
    var openMenu by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        browseViewModel.ensureLoaded()
    }

    val topPad = if (isTv) 32.dp else 12.dp
    val sidePad = if (isTv) 40.dp else 16.dp
    val bottomPad = if (isTv) 48.dp else 110.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SevenAnimeBackgroundTop, SevenAnimeBackground))
            )
            .padding(top = topPad)
    ) {
        Column(modifier = Modifier.padding(horizontal = sidePad)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Browse anime",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = SevenAnimeTextPrimary
                )
                Text(
                    text = "5,000+ catalogued",
                    style = MaterialTheme.typography.bodySmall,
                    color = SevenAnimeTextSecondary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.query,
                onValueChange = browseViewModel::onQueryChange,
                placeholder = { Text("Search anime...", color = SevenAnimeTextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SevenAnimeTextSecondary) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { browseViewModel.onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = SevenAnimeTextSecondary)
                        }
                    }
                },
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
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Website-Style Liquid Glass Dropdown Filters (Sort, Genre, Format, Year, Season)
        val sortOptions = remember {
            BROWSE_SORTS.map { (key, label) -> SevenAnimeGlassDropdownOption(key, label) }
        }
        val genreOptions = remember {
            listOf(SevenAnimeGlassDropdownOption<String?>(null, "All Genres")) +
                BROWSE_GENRES.map { SevenAnimeGlassDropdownOption<String?>(it, it) }
        }
        val formatOptions = remember {
            BROWSE_FORMATS.map { (key, label) -> SevenAnimeGlassDropdownOption(key, label) }
        }
        val yearOptions = remember {
            BROWSE_YEARS.map { (key, label) -> SevenAnimeGlassDropdownOption(key, label) }
        }
        val seasonOptions = remember {
            BROWSE_SEASONS.map { (key, label) -> SevenAnimeGlassDropdownOption(key, label) }
        }

        val currentSortLabel = BROWSE_SORTS.firstOrNull { it.first == state.selectedSort }?.second ?: "Trending"
        val currentFormatLabel = BROWSE_FORMATS.firstOrNull { it.first == state.selectedFormat }?.second ?: "All Formats"
        val currentSeasonLabel = BROWSE_SEASONS.firstOrNull { it.first == state.selectedSeason }?.second ?: "All Seasons"
        val hasActiveFilters = state.selectedGenre != null ||
            state.selectedFormat != null ||
            state.selectedSeason != null ||
            state.selectedYear != null ||
            state.selectedSort != "TRENDING_DESC" ||
            state.query.isNotBlank()

        LazyRow(
            modifier = Modifier.sevenAnimeGlassContainer(spacing = 8.dp),
            contentPadding = PaddingValues(horizontal = sidePad),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Box {
                    SevenAnimeGlassDropdownTrigger(
                        prefix = "Sort",
                        label = currentSortLabel,
                        isExpanded = openMenu == "sort",
                        isSelectedHighlight = state.selectedSort != "TRENDING_DESC",
                        onClick = { openMenu = if (openMenu == "sort") null else "sort" },
                    )
                    SevenAnimeGlassDropdownMenu(
                        expanded = openMenu == "sort",
                        onDismissRequest = { openMenu = null },
                        options = sortOptions,
                        selectedValue = state.selectedSort,
                        onSelect = { browseViewModel.selectSort(it.value) },
                    )
                }
            }
            item {
                Box {
                    SevenAnimeGlassDropdownTrigger(
                        prefix = "Genre",
                        label = state.selectedGenre ?: "All",
                        isExpanded = openMenu == "genre",
                        isSelectedHighlight = state.selectedGenre != null,
                        onClick = { openMenu = if (openMenu == "genre") null else "genre" },
                    )
                    SevenAnimeGlassDropdownMenu(
                        expanded = openMenu == "genre",
                        onDismissRequest = { openMenu = null },
                        options = genreOptions,
                        selectedValue = state.selectedGenre,
                        onSelect = { browseViewModel.selectGenre(it.value) },
                    )
                }
            }
            item {
                Box {
                    SevenAnimeGlassDropdownTrigger(
                        prefix = "Format",
                        label = currentFormatLabel,
                        isExpanded = openMenu == "format",
                        isSelectedHighlight = state.selectedFormat != null,
                        onClick = { openMenu = if (openMenu == "format") null else "format" },
                    )
                    SevenAnimeGlassDropdownMenu(
                        expanded = openMenu == "format",
                        onDismissRequest = { openMenu = null },
                        options = formatOptions,
                        selectedValue = state.selectedFormat,
                        onSelect = { browseViewModel.selectFormat(it.value) },
                    )
                }
            }
            item {
                Box {
                    SevenAnimeGlassDropdownTrigger(
                        prefix = "Year",
                        label = state.selectedYear?.toString() ?: "All",
                        isExpanded = openMenu == "year",
                        isSelectedHighlight = state.selectedYear != null,
                        onClick = { openMenu = if (openMenu == "year") null else "year" },
                    )
                    SevenAnimeGlassDropdownMenu(
                        expanded = openMenu == "year",
                        onDismissRequest = { openMenu = null },
                        options = yearOptions,
                        selectedValue = state.selectedYear,
                        onSelect = { browseViewModel.selectYear(it.value) },
                    )
                }
            }
            item {
                Box {
                    SevenAnimeGlassDropdownTrigger(
                        prefix = "Season",
                        label = currentSeasonLabel,
                        isExpanded = openMenu == "season",
                        isSelectedHighlight = state.selectedSeason != null,
                        onClick = { openMenu = if (openMenu == "season") null else "season" },
                    )
                    SevenAnimeGlassDropdownMenu(
                        expanded = openMenu == "season",
                        onDismissRequest = { openMenu = null },
                        options = seasonOptions,
                        selectedValue = state.selectedSeason,
                        onSelect = { browseViewModel.selectSeason(it.value) },
                    )
                }
            }
            if (hasActiveFilters) {
                item {
                    FilterChipPill(
                        label = "Reset",
                        selected = false,
                        onClick = {
                            openMenu = null
                            browseViewModel.clearFilters()
                        },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SevenAnimePrimary)
                    }
                }
                state.error != null && state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.error!!, color = SevenAnimeError)
                    }
                }
                state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No anime matched your filters.", color = SevenAnimeTextSecondary)
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = if (isTv) GridCells.Adaptive(minSize = 164.dp) else GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) 20.dp else 12.dp)
                    ) {
                        items(state.items, key = { it.anilistId }) { anime ->
                            AnimeCard(
                                anime = anime,
                                cardWidth = if (isTv) 168.dp else 152.dp,
                                isSaved = savedIds.contains(anime.anilistId),
                                savedStatus = savedStatuses[anime.anilistId],
                                onQuickAddClick = { onOpenWatchlistPicker(anime) },
                                onClick = { onAnimeClick(anime) }
                            )
                        }

                        if (state.hasNextPage) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(
                                            color = SevenAnimePrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .tvFocusableClickable(
                                                    shape = CircleShape,
                                                    onClick = { browseViewModel.loadMore() }
                                                )
                                                .sevenAnimeGlass(
                                                    shape = CircleShape,
                                                    variant = SevenAnimeGlassVariant.REGULAR,
                                                )
                                                .padding(horizontal = 24.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "Load More",
                                                color = SevenAnimeTextPrimary,
                                                fontWeight = FontWeight.Bold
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
