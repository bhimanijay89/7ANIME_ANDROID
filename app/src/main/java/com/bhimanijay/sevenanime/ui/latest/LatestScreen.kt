package com.bhimanijay.sevenanime.ui.latest

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import android.util.Log
import com.bhimanijay.sevenanime.data.api.AniListGraphQLRequest
import com.bhimanijay.sevenanime.data.api.AniListQueries
import com.bhimanijay.sevenanime.data.api.AniListRetrofitClient
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.mapper.AnimeMapper
import com.bhimanijay.sevenanime.data.model.RecentAiredEpisodeDto
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.home.FilterChipPill
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackgroundTop
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurface
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LatestUiState(
    val items: List<RecentAiredEpisodeDto> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class LatestViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(LatestUiState())
    val uiState: StateFlow<LatestUiState> = _uiState.asStateFlow()

    fun loadLatest() {
        if (_uiState.value.items.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.value = LatestUiState(isLoading = true)
            try {
                // 1. Try backend recent-airing first
                val backendItems = try {
                    val resp = RetrofitClient.api.getRecentAiring(page = 1, limit = 24)
                    if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                        resp.body()?.data.orEmpty()
                    } else {
                        Log.w("LatestViewModel", "Backend /recent-airing HTTP ${resp.code()}")
                        emptyList()
                    }
                } catch (e: Exception) {
                    Log.e("LatestViewModel", "Backend /recent-airing failed: ${e.message}", e)
                    emptyList()
                }

                if (backendItems.isNotEmpty()) {
                    _uiState.value = LatestUiState(items = backendItems, isLoading = false)
                    return@launch
                }

                // 2. Fallback: Direct AniList recently aired schedule items (last 7 days)
                val nowSec = System.currentTimeMillis() / 1000L
                val weekAgoSec = nowSec - (7L * 24 * 60 * 60)
                val schedResp = AniListRetrofitClient.api.getAiringSchedule(
                    AniListGraphQLRequest(
                        query = AniListQueries.RECENT_AIRING_EPISODES,
                        variables = mapOf(
                            "airingAtGreater" to weekAgoSec.toInt(),
                            "airingAtLesser" to nowSec.toInt(),
                            "page" to 1,
                            "perPage" to 36
                        )
                    )
                )
                if (schedResp.isSuccessful) {
                    val raw = schedResp.body()?.data?.Page?.airingSchedules.orEmpty()
                    val mapped = raw.mapNotNull { entry ->
                        val media = entry.media ?: return@mapNotNull null
                        val anime = AnimeMapper.mapAniListAnime(media)
                        RecentAiredEpisodeDto(
                            id = entry.id.toLong(),
                            anilistId = anime.anilistId,
                            routeId = anime.routeId,
                            title = anime.title,
                            episode = entry.episode,
                            airingAt = entry.airingAt,
                            timeAgoText = formatRelativeTime(nowSec - entry.airingAt),
                            thumbnail = anime.banner ?: anime.poster,
                            poster = anime.poster,
                            duration = anime.duration ?: "24m",
                            hasSub = true,
                            hasDub = (anime.dubEpisodes ?: 0) > 0
                        )
                    }.distinctBy { it.anilistId }

                    if (mapped.isNotEmpty()) {
                        _uiState.value = LatestUiState(items = mapped.take(24), isLoading = false)
                        return@launch
                    }
                } else {
                    Log.e("LatestViewModel", "AniList RECENT_AIRING_EPISODES HTTP ${schedResp.code()}")
                }

                // 3. Secondary Fallback matching E:\7ANIME_NEW LatestPage.tsx: releasing media sorted by UPDATED_AT_DESC
                val browseResp = AniListRetrofitClient.api.browseAnime(
                    AniListGraphQLRequest(
                        query = AniListQueries.BROWSE_ANIME,
                        variables = mapOf(
                            "page" to 1,
                            "perPage" to 24,
                            "status" to "RELEASING",
                            "sort" to listOf("UPDATED_AT_DESC", "POPULARITY_DESC")
                        )
                    )
                )
                if (browseResp.isSuccessful) {
                    val items = browseResp.body()?.data?.Page?.media.orEmpty().mapIndexed { idx, dto ->
                        val anime = AnimeMapper.mapAniListAnime(dto)
                        RecentAiredEpisodeDto(
                            id = (anime.anilistId.toLong() * 100L) + idx,
                            anilistId = anime.anilistId,
                            title = anime.title,
                            episode = (anime.availableEpisodes ?: 1).coerceAtLeast(1),
                            airingAt = anime.nextAiringAt ?: 0L,
                            timeAgoText = "Recently",
                            thumbnail = anime.banner ?: anime.poster,
                            poster = anime.poster,
                            duration = anime.duration ?: "24m",
                            hasSub = true,
                            hasDub = false
                        )
                    }
                    _uiState.value = LatestUiState(items = items, isLoading = false)
                } else {
                    Log.e("LatestViewModel", "AniList BROWSE_ANIME latest HTTP ${browseResp.code()}")
                    _uiState.value = LatestUiState(isLoading = false, error = "Unable to load latest episodes.")
                }
            } catch (e: Exception) {
                Log.e("LatestViewModel", "loadLatest failed: ${e.message}", e)
                _uiState.value = LatestUiState(
                    isLoading = false,
                    error = e.message ?: "Unable to load latest episodes."
                )
            }
        }
    }

    private fun formatRelativeTime(diffSec: Long): String {
        val safe = diffSec.coerceAtLeast(0L)
        return when {
            safe < 3600L -> "${(safe / 60L).coerceAtLeast(1)}m ago"
            safe < 86400L -> "${safe / 3600L}h ago"
            else -> "${safe / 86400L}d ago"
        }
    }
}

@Composable
fun LatestScreen(
    latestViewModel: LatestViewModel = viewModel(),
    onEpisodeClick: (anilistId: Int, episodeNumber: Int) -> Unit = { _, _ -> }
) {
    val state by latestViewModel.uiState.collectAsState()
    val isTv = rememberIsTvDevice()
    var filterMode by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) {
        latestViewModel.loadLatest()
    }

    val filtered = remember(state.items, filterMode) {
        when (filterMode) {
            "SUB" -> state.items.filter { it.hasSub }
            "DUB" -> state.items.filter { it.hasDub }
            else -> state.items
        }
    }

    val topPad = if (isTv) 24.dp else 12.dp
    val sidePad = if (isTv) 28.dp else 16.dp
    val bottomPad = if (isTv) 32.dp else 110.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SevenAnimeBackgroundTop, SevenAnimeBackground))
            )
            .padding(top = topPad)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sidePad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Latest Episodes",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = SevenAnimeTextPrimary
                )
                Text(
                    text = "${filtered.size} recent drops",
                    style = MaterialTheme.typography.bodySmall,
                    color = SevenAnimeTextSecondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "SUB", "DUB").forEach { mode ->
                    FilterChipPill(
                        label = mode,
                        selected = filterMode == mode,
                        onClick = { filterMode = mode }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SevenAnimePrimary)
                    }
                }
                state.error != null && filtered.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.error!!, color = SevenAnimeError)
                    }
                }
                filtered.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No recent episodes found.", color = SevenAnimeTextSecondary)
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 230.dp else 168.dp),
                        contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(filtered, key = { "${it.anilistId}-${it.episode}" }) { ep ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusableClickable(
                                        shape = RoundedCornerShape(14.dp),
                                        focusedScale = 1.04f,
                                        onClick = { onEpisodeClick(ep.anilistId, ep.episode) }
                                    ),
                                shape = RoundedCornerShape(14.dp),
                                color = SevenAnimeSurface,
                                border = BorderStroke(1.dp, SevenAnimeGlassBorder)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(106.dp)
                                    ) {
                                        AsyncImage(
                                            model = ep.thumbnail ?: ep.poster,
                                            contentDescription = ep.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                                    )
                                                )
                                        )
                                        ep.timeAgoText?.let { ago ->
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(Color(0xCC120E1B))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(ago, fontSize = 10.sp, color = SevenAnimeTextSecondary)
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(SevenAnimePrimary)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "EP ${ep.episode}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Black
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = ep.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = SevenAnimeTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Episode ${ep.episode}" +
                                                if (ep.hasDub) " · SUB/DUB" else " · SUB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SevenAnimePrimaryLight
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
