package com.bhimanijay.sevenanime.ui.profile

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.ui.components.glass.LocalSevenAnimeGlassBackdrop
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownMenu
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownOption
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassDropdownTrigger
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassSwitch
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
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import kotlinx.coroutines.launch

/**
 * Cronicle-style dark Liquid Glass Profile screen:
 * - Circular `X` close/back button + bold `Profile` header
 * - Full-width rounded banner + overlapping bottom-left circular avatar
 * - Bold identity row + source badge (`7anime.qd.je`)
 * - 2-column Stat Cards (`Watched` / `Watchlist`)
 * - About / Bio card + Playback Preferences
 * - Personal Stats card with purple analytics badge & right chevron
 */
@Composable
fun ProfileScreen(
    onOpenAuth: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val user by SessionStore.currentUser.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val likedIds by SessionStore.likedIds.collectAsState()
    val history by SessionStore.continueWatching.collectAsState()
    val autoSkip by SessionStore.autoSkipEnabled.collectAsState()
    val autoNext by SessionStore.autoNextEnabled.collectAsState()
    val ambientLight by SessionStore.ambientLightEnabled.collectAsState()
    val isTv = rememberIsTvDevice()
    val scope = rememberCoroutineScope()

    var showStatsDialog by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }

    LaunchedEffect(user?.id) {
        if (user != null) {
            SessionStore.hydrateUserData()
        }
    }

    if (showStatsDialog) {
        PersonalStatsDialog(
            watchlistCount = watchlist.size,
            watchingCount = watchlist.count { WatchStatus.fromApi(it.status) == WatchStatus.WATCHING },
            completedCount = watchlist.count { WatchStatus.fromApi(it.status) == WatchStatus.COMPLETED },
            planToWatchCount = watchlist.count { WatchStatus.fromApi(it.status) == WatchStatus.PLAN_TO_WATCH },
            likedCount = likedIds.size,
            historyCount = history.size,
            onDismiss = { showStatsDialog = false }
        )
    }

    val sidePad = if (isTv) 44.dp else 16.dp
    val activeUser = user

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SevenAnimeBackgroundTop, SevenAnimeBackground))
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isTv) Modifier.widthIn(max = 900.dp) else Modifier)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            top = if (isTv) 28.dp else 14.dp,
            start = sidePad,
            end = sidePad,
            bottom = 36.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header: Circular `X` close/back button left + bold `Profile` title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .tvFocusableClickable(shape = CircleShape, onClick = onBackClick)
                        .liquidGlassSurface(shape = CircleShape, borderWidth = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Profile",
                        tint = SevenAnimeTextPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = SevenAnimeTextPrimary,
                    modifier = Modifier.weight(1f)
                )

                if (activeUser != null) {
                    Box {
                        SevenAnimeGlassDropdownTrigger(
                            label = "Account",
                            isExpanded = showAccountMenu,
                            isSelectedHighlight = false,
                            onClick = { showAccountMenu = !showAccountMenu },
                        )
                        val accountOptions = remember(ambientLight, autoSkip) {
                            listOf(
                                SevenAnimeGlassDropdownOption(
                                    value = "stats",
                                    label = "Personal stats",
                                    subtitle = "View watch & list metrics",
                                ),
                                SevenAnimeGlassDropdownOption(
                                    value = "ambient",
                                    label = if (ambientLight) "Ambient Light: On" else "Ambient Light: Off",
                                    subtitle = "Player surround glow",
                                ),
                                SevenAnimeGlassDropdownOption(
                                    value = "autoskip",
                                    label = if (autoSkip) "Auto-Skip OP/ED: On" else "Auto-Skip OP/ED: Off",
                                ),
                                SevenAnimeGlassDropdownOption(
                                    value = "signout",
                                    label = "Sign Out",
                                    destructive = true,
                                ),
                            )
                        }
                        SevenAnimeGlassDropdownMenu(
                            expanded = showAccountMenu,
                            onDismissRequest = { showAccountMenu = false },
                            options = accountOptions,
                            selectedValue = null,
                            onSelect = { opt ->
                                when (opt.value) {
                                    "stats" -> showStatsDialog = true
                                    "ambient" -> SessionStore.setAmbientLightEnabled(!ambientLight)
                                    "autoskip" -> SessionStore.setAutoSkipEnabled(!autoSkip)
                                    "signout" -> scope.launch { SessionStore.signOut() }
                                }
                            },
                            minWidth = 220.dp,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .tvFocusableClickable(shape = CircleShape, onClick = onOpenAuth)
                            .liquidGlassSurface(shape = CircleShape, accentSelected = true)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sign In",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. Banner + Overlapping Bottom-Left Circular Avatar + Identity Row
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Banner card (top 148dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .liquidGlassSurface(shape = RoundedCornerShape(22.dp))
                    ) {
                        val bannerModel = activeUser?.bannerUrl?.takeIf { it.isNotBlank() }
                            ?: history.firstOrNull()?.anime?.banner?.takeIf { it.isNotBlank() }
                            ?: history.firstOrNull()?.anime?.poster

                        if (!bannerModel.isNullOrBlank()) {
                            AsyncImage(
                                model = bannerModel,
                                contentDescription = "Profile Banner",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF2B1E4A),
                                                Color(0xFF1D2448),
                                                Color(0xFF15121F)
                                            )
                                        )
                                    )
                            )
                        }

                        // Subtle dark bottom gradient fade for avatar/identity readability
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0x4D100E11),
                                            Color(0xCC100E11)
                                        )
                                    )
                                )
                        )
                    }

                    // Overlapping circular avatar + adjacent bold Identity Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 108.dp, start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(SevenAnimeBackground)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(SevenAnimeNeonPurple, SevenAnimeNeonBlue))
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (activeUser != null && !activeUser.avatar.isNullOrBlank()) {
                                AsyncImage(
                                    model = activeUser.avatar,
                                    contentDescription = activeUser.username,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else if (activeUser != null) {
                                Text(
                                    text = activeUser.username.take(1).uppercase(),
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Guest",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 4.dp)
                        ) {
                            Text(
                                text = activeUser?.username ?: "Guest Explorer",
                                color = SevenAnimeTextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = SevenAnimePrimaryLight,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (activeUser != null) {
                                        "7anime.qd.je · ${activeUser.email}"
                                    } else {
                                        "7anime.qd.je · Not signed in"
                                    },
                                    color = SevenAnimeTextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Two-Column Stat Cards (Watched / Watchlist)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CronicleStatCard(
                    value = "${history.size}",
                    label = "Watched",
                    modifier = Modifier.weight(1f)
                )
                CronicleStatCard(
                    value = "${watchlist.size}",
                    label = "Watchlist",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. About / Bio Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(shape = RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "About",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = SevenAnimeTextPrimary
                )
                Text(
                    text = activeUser?.bio?.takeIf { it.isNotBlank() }
                        ?: if (activeUser != null) {
                            "Streaming anime & movies seamlessly across Phone, TV & 7anime.qd.je."
                        } else {
                            "Sign in to sync your watchlist, Continue Watching history, and profile banner across devices."
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SevenAnimeTextSecondary,
                    lineHeight = 20.sp
                )

                if (activeUser == null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .tvFocusableClickable(shape = CircleShape, onClick = onOpenAuth)
                            .liquidGlassSurface(shape = CircleShape, accentSelected = true)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Sign In / Create Account",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 5. Personal Stats Card (Purple analytics icon + bold title + muted subtitle + right chevron `>`)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusableClickable(
                        shape = RoundedCornerShape(18.dp),
                        focusedScale = 1.02f,
                        onClick = { showStatsDialog = true }
                    )
                    .liquidGlassSurface(shape = RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SevenAnimeNeonPurple.copy(alpha = 0.22f))
                        .border(1.dp, SevenAnimePrimary.copy(alpha = 0.36f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = SevenAnimePrimaryLight,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal stats",
                        color = SevenAnimeTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Anime & movies watched on this device",
                        color = SevenAnimeTextSecondary,
                        fontSize = 12.sp
                    )
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open stats",
                    tint = SevenAnimeTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 6. Player Preferences Glass Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(shape = RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Playback Preferences",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = SevenAnimeTextPrimary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusableClickable(
                            shape = RoundedCornerShape(12.dp),
                            onClick = { SessionStore.setAutoSkipEnabled(!autoSkip) }
                        )
                        .liquidGlassSurface(shape = RoundedCornerShape(12.dp), strong = true)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Skip Intro & Outro",
                            color = SevenAnimeTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "Automatically skip detected OP/ED windows",
                            color = SevenAnimeTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    SevenAnimeGlassSwitch(
                        checked = autoSkip,
                        onCheckedChange = { SessionStore.setAutoSkipEnabled(it) },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusableClickable(
                            shape = RoundedCornerShape(12.dp),
                            onClick = { SessionStore.setAmbientLightEnabled(!ambientLight) }
                        )
                        .liquidGlassSurface(shape = RoundedCornerShape(12.dp), strong = true)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ambient Light Mode",
                            color = SevenAnimeTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "Dynamic glow sampled from video frames",
                            color = SevenAnimeTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    SevenAnimeGlassSwitch(
                        checked = ambientLight,
                        onCheckedChange = { SessionStore.setAmbientLightEnabled(it) },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusableClickable(
                            shape = RoundedCornerShape(12.dp),
                            onClick = { SessionStore.setAutoNextEnabled(!autoNext) }
                        )
                        .liquidGlassSurface(shape = RoundedCornerShape(12.dp), strong = true)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Autoplay Next Episode",
                            color = SevenAnimeTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "Automatically start next episode when playback ends",
                            color = SevenAnimeTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    SevenAnimeGlassSwitch(
                        checked = autoNext,
                        onCheckedChange = { SessionStore.setAutoNextEnabled(it) },
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun CronicleStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .liquidGlassSurface(shape = RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            color = SevenAnimeTextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = SevenAnimeTextSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PersonalStatsDialog(
    watchlistCount: Int,
    watchingCount: Int,
    completedCount: Int,
    planToWatchCount: Int,
    likedCount: Int,
    historyCount: Int,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .sevenAnimeGlass(
                        shape = RoundedCornerShape(22.dp),
                        variant = SevenAnimeGlassVariant.REGULAR,
                        useBackdropRefraction = false,
                    ),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Personal stats",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SevenAnimeTextPrimary
                    )
                    StatLine("Total Library Entries", "$watchlistCount")
                    StatLine("Currently Watching", "$watchingCount")
                    StatLine("Completed", "$completedCount")
                    StatLine("Plan to Watch", "$planToWatchCount")
                    StatLine("Liked Titles", "$likedCount")
                    StatLine("Episodes in History", "$historyCount")

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        FilterChipPill(label = "Close", selected = true, onClick = onDismiss)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(shape = RoundedCornerShape(10.dp), strong = true)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = SevenAnimeTextSecondary, fontSize = 13.sp)
        Text(text = value, color = SevenAnimePrimaryLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
