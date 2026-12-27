package com.bhimanijay.sevenanime.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HighlightOff
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.ui.components.glass.LocalSevenAnimeGlassBackdrop
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassIconButton
import com.bhimanijay.sevenanime.ui.components.glass.SevenAnimeGlassVariant
import com.bhimanijay.sevenanime.ui.components.glass.sevenAnimeGlass
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeError
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeHairline
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimaryLight
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeSurfaceVariant
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextPrimary
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Allows mobile `+` / watchlist buttons to supply their root anchor Rect so `.library-status-picker`
 * unfolds right next to the tapped button (unchanged signature for TV callers).
 */
val LocalOpenWatchlistPicker = compositionLocalOf<((Anime, Rect?) -> Unit)?> { null }

/**
 * Full website-parity Watchlist Status Picker:
 * - Android TV (`isTv == true`): keeps existing centered TV dialog untouched.
 * - Mobile (`isTv == false`): exact `.library-status-picker` anchored popup with staged selection,
 *   blue `#0A6CFF` Save button (`Saving` -> `Saved` -> 1050ms auto-close), custom Folders checkboxes,
 *   inline "Create folder", and "Remove from list".
 */
@Composable
fun WatchlistStatusPickerDialog(
    anime: Anime,
    currentStatus: WatchStatus?,
    anchorBounds: Rect? = null,
    onSelectStatus: (WatchStatus) -> Unit,
    onCommitStatus: (suspend (WatchStatus) -> Result<Unit>)? = null,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isTv = rememberIsTvDevice()
    if (isTv) {
        WatchlistStatusPickerTvDialog(
            anime = anime,
            currentStatus = currentStatus,
            onSelectStatus = onSelectStatus,
            onRemove = onRemove,
            onDismiss = onDismiss
        )
    } else {
        WatchlistStatusPickerMobilePopup(
            anime = anime,
            currentStatus = currentStatus,
            anchorBounds = anchorBounds,
            onCommitStatus = onCommitStatus ?: { status ->
                onSelectStatus(status)
                Result.success(Unit)
            },
            onRemove = onRemove,
            onDismiss = onDismiss
        )
    }
}

private fun WatchStatus.icon(): ImageVector = when (this) {
    WatchStatus.WATCHING -> Icons.Default.PlayArrow
    WatchStatus.PLAN_TO_WATCH -> Icons.Default.Bookmark
    WatchStatus.COMPLETED -> Icons.Default.CheckCircle
    WatchStatus.ON_HOLD -> Icons.Default.PauseCircleOutline
    WatchStatus.DROPPED -> Icons.Default.HighlightOff
}

private enum class SaveActionState {
    IDLE,
    SAVING,
    SAVED,
    ERROR
}

private val PickerSpringEasing = CubicBezierEasing(0.22f, 1.28f, 0.36f, 1f)

@Composable
private fun WatchlistStatusPickerMobilePopup(
    anime: Anime,
    currentStatus: WatchStatus?,
    anchorBounds: Rect?,
    onCommitStatus: suspend (WatchStatus) -> Result<Unit>,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val screenWidthPx = with(density) { config.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { config.screenHeightDp.dp.toPx() }
    val marginPx = with(density) { 12.dp.toPx() }
    val gapPx = with(density) { 10.dp.toPx() }
    val fallbackWidthPx = with(density) { 260.dp.toPx() }
    val fallbackHeightPx = with(density) { 360.dp.toPx() }

    val folders by SessionStore.folders.collectAsState()
    var stagedStatus by remember(anime.anilistId, currentStatus) {
        mutableStateOf(currentStatus ?: WatchStatus.WATCHING)
    }
    var hasInteracted by remember(anime.anilistId) { mutableStateOf(false) }
    var saveState by remember { mutableStateOf(SaveActionState.IDLE) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var saveGeneration by remember { mutableIntStateOf(0) }

    var creatingFolder by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    var popupSize by remember { mutableStateOf(IntSize.Zero) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val measuredW = if (popupSize.width > 0) popupSize.width.toFloat() else fallbackWidthPx
    val measuredH = if (popupSize.height > 0) popupSize.height.toFloat() else fallbackHeightPx

    val (offsetInt, transformOrigin) = remember(anchorBounds, measuredW, measuredH, screenWidthPx, screenHeightPx) {
        if (anchorBounds == null) {
            val x = ((screenWidthPx - measuredW) / 2f).coerceAtLeast(marginPx)
            val y = ((screenHeightPx - measuredH) / 2f).coerceAtLeast(marginPx)
            IntOffset(x.roundToInt(), y.roundToInt()) to TransformOrigin(0.5f, 0f)
        } else {
            // Side = bottom preferred, align start (or flush inside margin if near right edge)
            val rawX = anchorBounds.left
            val clampedX = rawX.coerceIn(marginPx, (screenWidthPx - measuredW - marginPx).coerceAtLeast(marginPx))
            val fitsBelow = anchorBounds.bottom + gapPx + measuredH <= screenHeightPx - marginPx
            val y = if (fitsBelow) {
                anchorBounds.bottom + gapPx
            } else {
                (anchorBounds.top - gapPx - measuredH).coerceAtLeast(marginPx)
            }
            val pivotX = ((anchorBounds.center.x - clampedX) / measuredW.coerceAtLeast(1f)).coerceIn(0.08f, 0.92f)
            val pivotY = if (fitsBelow) 0f else 1f
            IntOffset(clampedX.roundToInt(), y.roundToInt()) to TransformOrigin(pivotX, pivotY)
        }
    }

    Popup(
        alignment = Alignment.TopStart,
        offset = offsetInt,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        )
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.6f,
                transformOrigin = transformOrigin,
                animationSpec = tween(durationMillis = 240, easing = PickerSpringEasing)
            ),
            exit = fadeOut(tween(160)) + scaleOut(
                targetScale = 0.65f,
                transformOrigin = transformOrigin,
                animationSpec = tween(durationMillis = 160)
            )
        ) {
            CompositionLocalProvider(LocalSevenAnimeGlassBackdrop provides null) {
                val shape = RoundedCornerShape(20.dp)
                Column(
                    modifier = Modifier
                        .onSizeChanged { popupSize = it }
                        .widthIn(min = 264.dp, max = 316.dp)
                        .heightIn(max = (config.screenHeightDp * 0.78f).dp)
                        .shadow(
                            elevation = 28.dp,
                            shape = shape,
                            ambientColor = Color.Black,
                            spotColor = Color.Black,
                        )
                        .clip(shape)
                        .background(Color(0xF714161F))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Choose category",
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 5.dp)
                    )

                    WatchStatus.entries.forEach { opt ->
                        val isStaged = stagedStatus == opt
                        val isSavedDb = currentStatus == opt
                        val showRowHighlight = isStaged && hasInteracted
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (showRowHighlight) Color(0xFF222228) else Color.Transparent
                                )
                                .clickable {
                                    stagedStatus = opt
                                    hasInteracted = true
                                    saveState = SaveActionState.IDLE
                                    saveError = null
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = opt.icon(),
                                contentDescription = null,
                                tint = if (isStaged) Color.White else Color.White.copy(alpha = 0.76f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = opt.displayLabel,
                                color = if (isStaged) Color.White else Color.White.copy(alpha = 0.68f),
                                fontSize = 14.sp,
                                fontWeight = if (isStaged) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            when {
                                isSavedDb -> {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Saved",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                isStaged -> {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(SevenAnimePrimary)
                                    )
                                }
                            }
                        }
                    }

                    // Commit action button (GlassActionButton pill + detached circle droplet, #0A6CFF)
                    val isUpdatingSame = currentStatus == stagedStatus
                    val actionLabel = when (saveState) {
                        SaveActionState.IDLE -> if (isUpdatingSame) "Save ${stagedStatus.displayLabel}" else "Save to ${stagedStatus.displayLabel}"
                        SaveActionState.SAVING -> "Saving"
                        SaveActionState.SAVED -> "Saved"
                        SaveActionState.ERROR -> "Retry"
                    }
                    val actionBgColor = when (saveState) {
                        SaveActionState.SAVED -> Color(0xFF16A34A)
                        SaveActionState.ERROR -> Color(0xFFDC2626)
                        else -> Color(0xFF0A6CFF)
                    }
                    val isIdleOrError = saveState == SaveActionState.IDLE || saveState == SaveActionState.ERROR
                    val onCommitClick: () -> Unit = {
                        if (saveState != SaveActionState.SAVING) {
                            val myGen = ++saveGeneration
                            saveState = SaveActionState.SAVING
                            saveError = null
                            scope.launch {
                                val result = onCommitStatus(stagedStatus)
                                if (myGen != saveGeneration) return@launch
                                if (result.isSuccess) {
                                    saveState = SaveActionState.SAVED
                                    delay(1050)
                                    if (myGen == saveGeneration) {
                                        onDismiss()
                                    }
                                } else {
                                    saveState = SaveActionState.ERROR
                                    saveError = result.exceptionOrNull()?.message ?: "Save failed"
                                }
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isIdleOrError) 8.dp else 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(actionBgColor)
                                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                    .clickable(enabled = saveState != SaveActionState.SAVING, onClick = onCommitClick)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (isIdleOrError) Arrangement.Start else Arrangement.Center
                            ) {
                                Text(
                                    text = actionLabel,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (saveState == SaveActionState.SAVING) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else if (saveState == SaveActionState.SAVED) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Saved",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            if (isIdleOrError) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(actionBgColor)
                                        .border(0.75.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                        .clickable(onClick = onCommitClick),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = actionLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (!saveError.isNullOrBlank()) {
                            Text(
                                text = saveError!!,
                                color = Color(0xFFFF8E8E),
                                fontSize = 11.sp,
                                maxLines = 2
                            )
                        }
                    }

                    // Custom Folders list
                    if (folders.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                            thickness = 0.75.dp,
                            color = Color.White.copy(alpha = 0.12f)
                        )
                        folders.forEach { folder ->
                            val inFolder = SessionStore.folderContainsAnime(folder, anime)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (inFolder) Color(0xFF222228) else Color.Transparent)
                                    .clickable {
                                        scope.launch {
                                            SessionStore.toggleAnimeInFolder(folder.folderId, anime)
                                        }
                                    }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = folder.name,
                                    color = if (inFolder) Color.White else Color.White.copy(alpha = 0.74f),
                                    fontSize = 13.5.sp,
                                    fontWeight = if (inFolder) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (inFolder) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "In ${folder.name}",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Inline Create Folder
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                        thickness = 0.75.dp,
                        color = Color.White.copy(alpha = 0.08f)
                    )
                    if (creatingFolder) {
                        val submitFolder = {
                            val clean = folderName.trim()
                            if (clean.isNotEmpty()) {
                                folderName = ""
                                creatingFolder = false
                                scope.launch {
                                    SessionStore.createFolder(clean, anime)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (folderName.isEmpty()) {
                                    Text(
                                        text = "Folder name...",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 12.5.sp,
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = folderName,
                                    onValueChange = { folderName = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = Color.White,
                                        fontSize = 12.5.sp
                                    ),
                                    cursorBrush = SolidColor(SevenAnimePrimaryLight),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { submitFolder() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF1F1F1))
                                    .clickable { submitFolder() }
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Add",
                                    color = Color(0xFF09090B),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { creatingFolder = true }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CreateNewFolder,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Create folder",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Remove from list (only when already saved)
                    if (currentStatus != null) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                            thickness = 0.75.dp,
                            color = Color.White.copy(alpha = 0.08f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onRemove()
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = Color(0xD9FF7D7D),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Remove from list",
                                color = Color(0xD9FF7D7D),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchlistStatusPickerTvDialog(
    anime: Anime,
    currentStatus: WatchStatus?,
    onSelectStatus: (WatchStatus) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val initialFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = Color.Black,
                        spotColor = SevenAnimeNeonPurple,
                    )
                    .sevenAnimeGlass(
                        shape = RoundedCornerShape(22.dp),
                        variant = SevenAnimeGlassVariant.MODAL,
                        useBackdropRefraction = false,
                        borderWidth = 1.dp,
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Header: mini poster + anime title + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = anime.poster ?: anime.cover ?: anime.banner,
                        contentDescription = anime.title,
                        modifier = Modifier
                            .width(42.dp)
                            .height(58.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SevenAnimeSurfaceVariant),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = SevenAnimePrimaryLight,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Add to Watchlist",
                                color = SevenAnimePrimaryLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = anime.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = SevenAnimeTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SevenAnimeGlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close",
                        size = 34.dp,
                        onClick = onDismiss,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 0.75.dp,
                    color = SevenAnimeHairline,
                )

                WatchStatus.entries.forEachIndexed { idx, status ->
                    val isSelected = currentStatus == status
                    val focusThis = (currentStatus == status) || (currentStatus == null && idx == 0)
                    val interaction = remember(status) { MutableInteractionSource() }
                    val itemShape = RoundedCornerShape(13.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (focusThis) Modifier.focusRequester(initialFocus) else Modifier)
                            .tvFocusableClickable(
                                shape = itemShape,
                                focusedScale = 1.02f,
                                interactionSource = interaction,
                                onClick = {
                                    onSelectStatus(status)
                                    onDismiss()
                                },
                            )
                            .sevenAnimeGlass(
                                shape = itemShape,
                                variant = if (isSelected) SevenAnimeGlassVariant.ACCENT else SevenAnimeGlassVariant.SUBTLE,
                                isSelected = isSelected,
                                interactive = true,
                                interactionSource = interaction,
                                useBackdropRefraction = false,
                                borderWidth = if (isSelected) 1.dp else 0.75.dp,
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = status.displayLabel,
                            color = if (isSelected) Color.White else SevenAnimeTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = SevenAnimePrimaryLight,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (currentStatus != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 0.75.dp,
                        color = SevenAnimeHairline,
                    )

                    val removeInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableClickable(
                                shape = RoundedCornerShape(13.dp),
                                focusedScale = 1.02f,
                                interactionSource = removeInteraction,
                                onClick = {
                                    onRemove()
                                    onDismiss()
                                },
                            )
                            .background(SevenAnimeError.copy(alpha = 0.10f), RoundedCornerShape(13.dp))
                            .border(0.9.dp, SevenAnimeError.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = SevenAnimeError,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Remove from Watchlist",
                            color = SevenAnimeError,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
