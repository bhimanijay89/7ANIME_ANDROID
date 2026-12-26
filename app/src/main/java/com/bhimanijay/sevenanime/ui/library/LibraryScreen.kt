package com.bhimanijay.sevenanime.ui.library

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.ui.components.AnimeCard
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.components.liquidGlassSurface
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.home.FilterChipPill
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

enum class LibraryTab(val label: String) {
    WATCHING("Watching"),
    PLAN_TO_WATCH("Plan to Watch"),
    COMPLETED("Completed"),
    ON_HOLD("On Hold"),
    DROPPED("Dropped"),
    RECENTLY_WATCHED("Recently Watched"),
    LIKED("Liked"),
    HISTORY("History")
}

@Composable
fun LibraryScreen(
    onAnimeClick: (Anime) -> Unit = {},
    onPlayClick: (anilistId: Int, episodeNumber: Int) -> Unit = { _, _ -> },
    onOpenWatchlistPicker: (Anime) -> Unit = {},
    onOpenAuth: () -> Unit = {}
) {
    val user by SessionStore.currentUser.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val savedIds = remember(watchlist) { watchlist.map { it.animeId }.toSet() }
    val savedStatuses = remember(watchlist) {
        watchlist.associate { it.animeId to WatchStatus.fromApi(it.status) }
    }
    val likedIds by SessionStore.likedIds.collectAsState()
    val history by SessionStore.continueWatching.collectAsState()
    val isHydrating by SessionStore.isHydrating.collectAsState()
    val isTv = rememberIsTvDevice()
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(LibraryTab.WATCHING) }

    LaunchedEffect(user?.id) {
        if (user != null) {
            SessionStore.hydrateUserData()
        }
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sidePad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Lists",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = SevenAnimeTextPrimary
            )

            if (user == null) {
                Box(
                    modifier = Modifier
                        .tvFocusableClickable(shape = CircleShape, onClick = onOpenAuth)
                        .liquidGlassSurface(shape = CircleShape)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Sign in to sync",
                        color = SevenAnimeTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeTab == LibraryTab.HISTORY && history.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .tvFocusableClickable(
                                    shape = CircleShape,
                                    onClick = { scope.launch { SessionStore.clearHistory() } }
                                )
                                .background(SevenAnimeError.copy(alpha = 0.16f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = SevenAnimeError, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear", color = SevenAnimeError, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .tvFocusableClickable(
                                shape = CircleShape,
                                onClick = { scope.launch { SessionStore.hydrateUserData() } }
                            )
                            .background(SevenAnimeSurfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Library",
                            tint = SevenAnimePrimaryLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (user == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = sidePad, vertical = 20.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sevenAnimeGlass(
                            shape = RoundedCornerShape(22.dp),
                            variant = SevenAnimeGlassVariant.MODAL,
                            useBackdropRefraction = false,
                        )
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        tint = SevenAnimeTextSecondary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Sign in to manage your Library",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SevenAnimeTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Save anime across Watching, Plan to Watch, Completed, On Hold, and Dropped, and keep History in sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SevenAnimeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Box(
                        modifier = Modifier
                            .tvFocusableClickable(shape = CircleShape, onClick = onOpenAuth)
                            .background(Color.White, CircleShape)
                            .padding(horizontal = 28.dp, vertical = 11.dp)
                    ) {
                        Text("Sign in", color = Color(0xFF09090B), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
            }
            return@Column
        }

        // 8 Library Tabs matching E:\7ANIME_NEW
        LazyRow(
            contentPadding = PaddingValues(horizontal = sidePad),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                FilterChipPill(
                    label = tab.label,
                    selected = tab == activeTab,
                    onClick = { activeTab = tab }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(modifier = Modifier.weight(1f)) {
            if (isHydrating && watchlist.isEmpty() && history.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SevenAnimePrimary)
                }
            } else {
                when (activeTab) {
                    LibraryTab.WATCHING,
                    LibraryTab.PLAN_TO_WATCH,
                    LibraryTab.COMPLETED,
                    LibraryTab.ON_HOLD,
                    LibraryTab.DROPPED -> {
                        val targetStatus = when (activeTab) {
                            LibraryTab.WATCHING -> WatchStatus.WATCHING
                            LibraryTab.PLAN_TO_WATCH -> WatchStatus.PLAN_TO_WATCH
                            LibraryTab.COMPLETED -> WatchStatus.COMPLETED
                            LibraryTab.ON_HOLD -> WatchStatus.ON_HOLD
                            LibraryTab.DROPPED -> WatchStatus.DROPPED
                            else -> WatchStatus.WATCHING
                        }
                        val matching = remember(watchlist, targetStatus) {
                            watchlist.filter { WatchStatus.fromApi(it.status) == targetStatus }
                        }
                        if (matching.isEmpty()) {
                            EmptyTabMessage("No anime in ${activeTab.label} yet.")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isTv) 168.dp else 130.dp),
                                contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad),
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 14.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isTv) 20.dp else 18.dp)
                            ) {
                                items(matching, key = { it.animeId }) { entry ->
                                    val anime = Anime(
                                        id = entry.animeId.toString(),
                                        anilistId = entry.animeId,
                                        title = entry.animeTitle?.takeIf { it.isNotBlank() } ?: "Anime #${entry.animeId}",
                                        poster = entry.posterUrl,
                                        cover = entry.posterUrl,
                                        type = entry.format ?: "TV"
                                    )
                                    AnimeCard(
                                        anime = anime,
                                        cardWidth = if (isTv) 168.dp else 152.dp,
                                        isSaved = true,
                                        savedStatus = targetStatus,
                                        onQuickAddClick = { onOpenWatchlistPicker(anime) },
                                        onClick = { onAnimeClick(anime) }
                                    )
                                }
                            }
                        }
                    }

                    LibraryTab.RECENTLY_WATCHED -> {
                        if (history.isEmpty()) {
                            EmptyTabMessage("No recently watched episodes yet.")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isTv) 168.dp else 130.dp),
                                contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad),
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 14.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isTv) 20.dp else 18.dp)
                            ) {
                                items(history, key = { it.watchProgress.id }) { item ->
                                    AnimeCard(
                                        anime = item.anime,
                                        cardWidth = if (isTv) 168.dp else 152.dp,
                                        badgeText = "EP ${item.watchProgress.episodeNumber}",
                                        isSaved = savedIds.contains(item.anime.anilistId),
                                        savedStatus = savedStatuses[item.anime.anilistId],
                                        onQuickAddClick = { onOpenWatchlistPicker(item.anime) },
                                        onClick = { onAnimeClick(item.anime) }
                                    )
                                }
                            }
                        }
                    }

                    LibraryTab.LIKED -> {
                        val likedAnime = remember(likedIds, watchlist, history) {
                            likedIds.map { id ->
                                val fromWatchlist = watchlist.find { it.animeId == id }
                                val fromHistory = history.find { it.anime.anilistId == id }?.anime
                                val fromHydrated = SessionStore.getHydratedAnimeSnapshot(id)
                                fromHistory?.takeIf { !it.poster.isNullOrBlank() }
                                    ?: fromHydrated
                                    ?: fromHistory
                                    ?: Anime(
                                        id = id.toString(),
                                        anilistId = id,
                                        title = fromWatchlist?.animeTitle ?: "Anime #$id",
                                        poster = fromWatchlist?.posterUrl,
                                        cover = fromWatchlist?.posterUrl,
                                        type = fromWatchlist?.format ?: "TV"
                                    )
                            }
                        }
                        if (likedAnime.isEmpty()) {
                            EmptyTabMessage("You haven't liked any anime yet.")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isTv) 168.dp else 130.dp),
                                contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad),
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 16.dp else 14.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isTv) 20.dp else 18.dp)
                            ) {
                                items(likedAnime, key = { it.anilistId }) { anime ->
                                    AnimeCard(
                                        anime = anime,
                                        cardWidth = if (isTv) 168.dp else 152.dp,
                                        isSaved = savedIds.contains(anime.anilistId),
                                        savedStatus = savedStatuses[anime.anilistId],
                                        onQuickAddClick = { onOpenWatchlistPicker(anime) },
                                        onClick = { onAnimeClick(anime) }
                                    )
                                }
                            }
                        }
                    }

                    LibraryTab.HISTORY -> {
                        if (history.isEmpty()) {
                            EmptyTabMessage("Your watch history is empty.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(history, key = { "${it.anime.anilistId}-${it.watchProgress.episodeNumber}" }) { item ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tvFocusableClickable(
                                                shape = RoundedCornerShape(14.dp),
                                                focusedScale = 1.02f,
                                                onClick = {
                                                    onPlayClick(item.anime.anilistId, item.watchProgress.episodeNumber)
                                                }
                                            ),
                                        shape = RoundedCornerShape(14.dp),
                                        color = SevenAnimeSurface,
                                        border = BorderStroke(1.dp, SevenAnimeGlassBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = item.anime.poster ?: item.anime.cover,
                                                contentDescription = item.anime.title,
                                                modifier = Modifier
                                                    .width(56.dp)
                                                    .height(78.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.anime.title,
                                                    color = SevenAnimeTextPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Episode ${item.watchProgress.episodeNumber}",
                                                    color = SevenAnimePrimaryLight,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Resume",
                                                tint = SevenAnimePrimaryLight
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

@Composable
private fun EmptyTabMessage(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = SevenAnimeTextSecondary
        )
    }
}
