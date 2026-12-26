package com.bhimanijay.sevenanime.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.cleanSynopsis
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurface
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import kotlinx.coroutines.delay

@Composable
fun UpcomingHeroCarousel(
    animeList: List<Anime>,
    modifier: Modifier = Modifier,
    onAnimeClick: (Anime) -> Unit = {}
) {
    if (animeList.isEmpty()) return

    var activeIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(animeList.size) {
        if (animeList.size > 1) {
            while (true) {
                delay(6500)
                activeIndex = (activeIndex + 1) % animeList.size
            }
        }
    }

    val currentAnime = animeList.getOrNull(activeIndex) ?: return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(256.dp)
            .tvFocusableClickable(
                shape = RoundedCornerShape(20.dp),
                focusedScale = 1.02f,
                onClick = { onAnimeClick(currentAnime) }
            ),
        shape = RoundedCornerShape(20.dp),
        color = SevenAnimeSurface,
        border = BorderStroke(1.dp, SevenAnimeGlassBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = currentAnime,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "UpcomingHero"
            ) { anime ->
                Box(modifier = Modifier.fillMaxSize()) {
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
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE8120E1B),
                                        Color(0xB8120E1B),
                                        Color(0x66120E1B)
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UPCOMING ANIME",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SevenAnimePrimaryLight
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = anime.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TagPill(text = "COMING SOON", backgroundColor = SevenAnimePrimary, textColor = Color.Black)
                                anime.type?.let { TagPill(text = it) }
                                anime.year?.let { TagPill(text = it.toString()) }
                            }

                            anime.cleanSynopsis?.let { syn ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = syn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SevenAnimeTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = SevenAnimePrimaryLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Coming soon to 7Anime",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SevenAnimePrimaryLight
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        AsyncImage(
                            model = anime.poster,
                            contentDescription = anime.title,
                            modifier = Modifier
                                .width(104.dp)
                                .height(152.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, SevenAnimeGlassBorder, RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            if (animeList.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    animeList.take(5).forEachIndexed { index, _ ->
                        Box(
                            modifier = Modifier
                                .width(if (index == activeIndex % 5) 18.dp else 6.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == activeIndex % 5) SevenAnimePrimaryLight
                                    else Color.White.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagPill(
    text: String,
    backgroundColor: Color = Color.White.copy(alpha = 0.16f),
    textColor: Color = Color.White
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold
        )
    }
}
