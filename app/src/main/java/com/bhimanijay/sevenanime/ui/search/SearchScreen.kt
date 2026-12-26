package com.bhimanijay.sevenanime.ui.search

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.ui.components.AnimeCard
import com.bhimanijay.sevenanime.ui.components.AnimeCardSkeleton
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.liquidGlassSurface
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackgroundTop
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary

private val POPULAR_SEARCHES = listOf(
    "01" to "One Piece",
    "02" to "Solo Leveling",
    "03" to "Jujutsu Kaisen",
    "04" to "Demon Slayer",
    "05" to "Attack on Titan",
    "06" to "Frieren",
    "07" to "Bleach",
    "08" to "Chainsaw Man"
)

@Composable
fun SearchScreen(
    searchViewModel: SearchViewModel = viewModel(),
    onAnimeClick: (Anime) -> Unit = {},
    onOpenWatchlistPicker: (Anime) -> Unit = {},
) {
    val isTv = rememberIsTvDevice()
    if (isTv) {
        SearchTvContent(
            searchViewModel = searchViewModel,
            onAnimeClick = onAnimeClick,
            onOpenWatchlistPicker = onOpenWatchlistPicker,
        )
    } else {
        SearchMobileContent(
            searchViewModel = searchViewModel,
            onAnimeClick = onAnimeClick,
            onOpenWatchlistPicker = onOpenWatchlistPicker,
        )
    }
}

private enum class SearchModeTab {
    TITLES,
    DESCRIBE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchMobileContent(
    searchViewModel: SearchViewModel,
    onAnimeClick: (Anime) -> Unit,
    onOpenWatchlistPicker: (Anime) -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val query by searchViewModel.query.collectAsState()
    val uiState by searchViewModel.uiState.collectAsState()
    val recentSearches by searchViewModel.recentSearches.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val savedStatuses = remember(watchlist) {
        watchlist.associate { it.animeId to WatchStatus.fromApi(it.status) }
    }

    var searchMode by remember { mutableStateOf(SearchModeTab.TITLES) }
    var voiceMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        searchViewModel.initRecentSearches(context)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                voiceMessage = null
                searchViewModel.onQueryChanged(spoken)
                searchViewModel.addRecentSearch(spoken)
            }
        }
    }

    val launchVoiceInput: () -> Unit = {
        voiceMessage = null
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (searchMode == SearchModeTab.DESCRIBE) "Describe an anime plot or vibe" else "Speak an anime title"
            )
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            voiceMessage = "Voice search is unavailable on this device."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SevenAnimeBackgroundTop, SevenAnimeBackground))
            )
            .padding(top = 14.dp, start = 14.dp, end = 14.dp)
    ) {
        Text(
            text = "Search 7Anime",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            ),
            color = Color.White
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Segmented Titles / Describe pill matching SearchModal.tsx:287-325
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(0.85.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                SearchModeTab.TITLES to "Titles",
                SearchModeTab.DESCRIBE to "Describe"
            ).forEach { (tab, label) ->
                val active = searchMode == tab
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(if (active) Color.White else Color.Transparent)
                        .clickable { searchMode = tab }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) Color(0xFF09090B) else Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 48.dp Capsule Search Bar matching SearchModal.tsx:333-387
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = Color.White.copy(alpha = 0.70f),
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = if (searchMode == SearchModeTab.DESCRIBE) {
                            "Describe a plot, vibe, or character..."
                        } else {
                            "Search anime..."
                        },
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 14.5.sp,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = searchViewModel::onQueryChanged,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    cursorBrush = SolidColor(SevenAnimePrimaryLight),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            searchViewModel.submitCurrentQuery()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { searchViewModel.onQueryChanged("") },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search query",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            IconButton(
                onClick = launchVoiceInput,
                modifier = Modifier
                    .size(36.dp)
                    .sevenAnimeGlass(
                        shape = CircleShape,
                        variant = SevenAnimeGlassVariant.CLEAR,
                        tintColor = Color(0x18FFFFFF),
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Voice search",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        if (!voiceMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = voiceMessage!!,
                color = Color(0xFFF87171),
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (searchMode == SearchModeTab.DESCRIBE) {
                "Describe keywords, themes, or titles to explore matches."
            } else {
                "Start typing to search AniList and the 7Anime catalog."
            },
            color = Color.White.copy(alpha = 0.56f),
            fontSize = 12.5.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (val state = uiState) {
                is SearchUiState.Idle -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (recentSearches.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RECENT SEARCHES",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = Color.White.copy(alpha = 0.48f)
                                    )
                                    Text(
                                        text = "Clear",
                                        color = Color.White.copy(alpha = 0.60f),
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { searchViewModel.clearRecentSearches() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    recentSearches.forEach { term ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .border(0.85.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                                .clickable { searchViewModel.onQueryChanged(term) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = term,
                                                color = Color.White.copy(alpha = 0.90f),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }

                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = SevenAnimePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "POPULAR SEARCHES",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = SevenAnimeTextPrimary
                                )
                            }
                        }

                        items(POPULAR_SEARCHES) { (rank, title) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        searchViewModel.onQueryChanged(title)
                                        searchViewModel.addRecentSearch(title)
                                    }
                                    .sevenAnimeGlass(shape = RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SevenAnimePrimary.copy(alpha = 0.20f)
                                ) {
                                    Text(
                                        text = rank,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SevenAnimePrimaryLight
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SevenAnimeTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = SevenAnimeTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                is SearchUiState.Loading -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "Searching AniList catalog...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 110.dp)
                        ) {
                            items(6) {
                                AnimeCardSkeleton(cardWidth = 172.dp)
                            }
                        }
                    }
                }

                is SearchUiState.Empty -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No titles matched \"$query\".",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SevenAnimeTextSecondary
                        )
                    }
                }

                is SearchUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = SevenAnimeError
                        )
                    }
                }

                is SearchUiState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "${state.results.size} matching titles",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 110.dp)
                        ) {
                            items(items = state.results, key = { it.anilistId }) { anime ->
                                val status = savedStatuses[anime.anilistId]
                                AnimeCard(
                                    anime = anime,
                                    cardWidth = 172.dp,
                                    isSaved = status != null,
                                    savedStatus = status,
                                    onQuickAddClick = { onOpenWatchlistPicker(anime) },
                                    onClick = {
                                        searchViewModel.addRecentSearch(query)
                                        onAnimeClick(anime)
                                    }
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
private fun SearchTvContent(
    searchViewModel: SearchViewModel = viewModel(),
    onAnimeClick: (Anime) -> Unit = {},
    onOpenWatchlistPicker: (Anime) -> Unit = {},
) {
    val query by searchViewModel.query.collectAsState()
    val uiState by searchViewModel.uiState.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val savedIds = remember(watchlist) { watchlist.map { it.animeId }.toSet() }
    val isTv = rememberIsTvDevice()

    val popularSearches = listOf(
        "01" to "One Piece",
        "02" to "Solo Leveling",
        "03" to "Jujutsu Kaisen",
        "04" to "Demon Slayer",
        "05" to "Attack on Titan",
        "06" to "Frieren",
        "07" to "Bleach",
        "08" to "Chainsaw Man"
    )

    val topPad = if (isTv) 32.dp else 12.dp
    val sidePad = if (isTv) 40.dp else 16.dp
    val bottomPad = if (isTv) 48.dp else 110.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SevenAnimeBackgroundTop, SevenAnimeBackground))
            )
            .padding(top = topPad, start = sidePad, end = sidePad)
    ) {
        Text(
            text = "Search 7Anime",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = SevenAnimeTextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = searchViewModel::onQueryChanged,
            placeholder = { Text("Search by anime title...", color = SevenAnimeTextSecondary) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = SevenAnimeTextSecondary
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { searchViewModel.onQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = SevenAnimeTextSecondary
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = SevenAnimeTextPrimary,
                unfocusedTextColor = SevenAnimeTextPrimary,
                focusedBorderColor = SevenAnimePrimary,
                unfocusedBorderColor = SevenAnimeGlassBorder,
                focusedContainerColor = Color(0x8A141722),
                unfocusedContainerColor = Color(0x8A141722)
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(18.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (val state = uiState) {
                is SearchUiState.Idle -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPad),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = SevenAnimePrimary
                                )
                                Text(
                                    text = "POPULAR SEARCHES",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SevenAnimeTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        items(popularSearches) { (rank, title) ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusableClickable(
                                        shape = RoundedCornerShape(14.dp),
                                        focusedScale = 1.02f,
                                        onClick = { searchViewModel.onQueryChanged(title) }
                                    )
                                    .liquidGlassSurface(shape = RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = SevenAnimePrimary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = rank,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SevenAnimePrimaryLight
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SevenAnimeTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = SevenAnimeTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                is SearchUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SevenAnimePrimary)
                    }
                }

                is SearchUiState.Empty -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No anime found matching \"$query\".",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SevenAnimeTextSecondary
                        )
                    }
                }

                is SearchUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = SevenAnimeError
                        )
                    }
                }

                is SearchUiState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "${state.results.size} matching titles",
                            style = MaterialTheme.typography.bodySmall,
                            color = SevenAnimeTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = if (isTv) GridCells.Adaptive(minSize = 168.dp) else GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isTv) 20.dp else 12.dp),
                            contentPadding = PaddingValues(bottom = bottomPad)
                        ) {
                            items(items = state.results, key = { it.anilistId }) { anime ->
                                AnimeCard(
                                    anime = anime,
                                    cardWidth = if (isTv) 168.dp else 152.dp,
                                    isSaved = savedIds.contains(anime.anilistId),
                                    onQuickAddClick = { onOpenWatchlistPicker(anime) },
                                    onClick = { onAnimeClick(anime) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
