package com.bhimanijay.sevenanime.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.repository.ScheduleItem
import com.bhimanijay.sevenanime.data.repository.ScheduleWeekday
import com.bhimanijay.sevenanime.ui.components.liquidGlassSurface
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import com.bhimanijay.sevenanime.ui.components.tvFocusableClickable
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackgroundTop
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeGlassBorder
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSuccess
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import java.util.TimeZone

/**
 * Weekly Airing Schedule Screen matching `ref-assets/04-schedule.png`.
 */
@Composable
fun ScheduleScreen(
    scheduleViewModel: ScheduleViewModel = viewModel(),
    onAnimeClick: (Anime) -> Unit = {}
) {
    val uiState by scheduleViewModel.uiState.collectAsState()
    val selectedDay by scheduleViewModel.selectedDay.collectAsState()
    val isTv = rememberIsTvDevice()
    val tzId = remember { TimeZone.getDefault().id }

    LaunchedEffect(Unit) {
        scheduleViewModel.loadSchedule()
    }

    val topPad = if (isTv) 32.dp else 12.dp
    val sidePad = if (isTv) 40.dp else 16.dp
    val bottomPad = if (isTv) 48.dp else 110.dp

    val allItems = (uiState as? ScheduleUiState.Success)?.allSchedules.orEmpty()
    val dayCounts = remember(allItems) {
        allItems.groupingBy { it.localDayOfWeek.uppercase() }.eachCount()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SevenAnimeBackgroundTop, SevenAnimeBackground))
            )
            .padding(top = topPad)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = sidePad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = SevenAnimeTextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = "Weekly Airing Schedule",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = SevenAnimeTextPrimary
                )
                Text(
                    text = "Official release timetable in $tzId",
                    style = MaterialTheme.typography.bodySmall,
                    color = SevenAnimePrimaryLight
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Rounded Liquid Glass weekday tile cards matching `04-schedule.png`
        LazyRow(
            contentPadding = PaddingValues(horizontal = sidePad),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ScheduleWeekday.entries) { day ->
                val isSelected = day == selectedDay
                val count = dayCounts[day.name] ?: 0
                Column(
                    modifier = Modifier
                        .width(86.dp)
                        .tvFocusableClickable(
                            shape = RoundedCornerShape(16.dp),
                            onClick = { scheduleViewModel.selectDay(day) }
                        )
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            accentSelected = isSelected
                        )
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = day.shortLabel,
                        color = if (isSelected) Color.White else SevenAnimeTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (isSelected) 0.18f else 0.08f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$count eps",
                            color = if (isSelected) Color.White else SevenAnimeTextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (val state = uiState) {
                is ScheduleUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SevenAnimePrimary)
                    }
                }
                is ScheduleUiState.Empty -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No airing episodes scheduled for ${selectedDay.fullName}.",
                            color = SevenAnimeTextSecondary
                        )
                    }
                }
                is ScheduleUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.message, color = SevenAnimeError)
                    }
                }
                is ScheduleUiState.Success -> {
                    if (state.filteredSchedules.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No airing episodes for ${selectedDay.fullName}.",
                                color = SevenAnimeTextSecondary
                            )
                        }
                    } else if (isTv) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad)
                        ) {
                            items(items = state.filteredSchedules, key = { it.id }) { item ->
                                ScheduleCard(item = item, onClick = { onAnimeClick(item.anime) })
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(start = sidePad, end = sidePad, bottom = bottomPad)
                        ) {
                            items(items = state.filteredSchedules, key = { it.id }) { item ->
                                ScheduleCard(item = item, onClick = { onAnimeClick(item.anime) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleCard(
    item: ScheduleItem,
    onClick: () -> Unit
) {
    val nowSec = System.currentTimeMillis() / 1000L
    val released = item.airingAt <= nowSec

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableClickable(
                shape = RoundedCornerShape(16.dp),
                focusedScale = 1.02f,
                onClick = onClick
            )
            .liquidGlassSurface(shape = RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(96.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SevenAnimeSurfaceVariant)
                .border(0.75.dp, SevenAnimeGlassBorder, RoundedCornerShape(10.dp))
        ) {
            AsyncImage(
                model = item.anime.poster,
                contentDescription = item.anime.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xCC0A0810))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "EP ${item.episode}",
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = SevenAnimeTextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = item.localTimeFormatted,
                        style = MaterialTheme.typography.bodySmall,
                        color = SevenAnimeTextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (released) SevenAnimeSuccess.copy(alpha = 0.16f)
                            else SevenAnimePrimary.copy(alpha = 0.18f)
                        )
                        .border(
                            0.75.dp,
                            if (released) SevenAnimeSuccess.copy(alpha = 0.45f)
                            else SevenAnimePrimaryLight.copy(alpha = 0.45f),
                            CircleShape
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (released) "RELEASED" else "UPCOMING",
                        color = if (released) SevenAnimeSuccess else SevenAnimePrimaryLight,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = item.anime.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = SevenAnimeTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = listOfNotNull(
                    item.anime.type,
                    item.anime.studio?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { "TV Series" },
                style = MaterialTheme.typography.bodySmall,
                color = SevenAnimeTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (released) "Aired" else "Scheduled",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (released) SevenAnimeSuccess else SevenAnimePrimaryLight
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = SevenAnimeTextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Watch Ep",
                        color = SevenAnimeTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
