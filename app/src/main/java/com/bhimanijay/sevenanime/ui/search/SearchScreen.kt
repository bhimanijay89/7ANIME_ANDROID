package com.bhimanijay.sevenanime.ui.search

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Clear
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.ui.components.AnimeCard
import com.bhimanijay.sevenanime.ui.components.liquidGlassSurface
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackgroundTop
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary

@Composable
fun SearchScreen(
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
