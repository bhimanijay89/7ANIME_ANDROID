package com.bhimanijay.sevenanime.ui.player

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.ui.PlayerView
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonBlue
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeNeonPurple
import com.bhimanijay.sevenanime.ui.theme.SevenAnimePrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.max

@Immutable
data class AmbientPaletteColors(
    val primary: Color = SevenAnimePrimary.copy(alpha = 0.55f),
    val secondary: Color = SevenAnimeNeonPurple.copy(alpha = 0.45f),
    val tertiary: Color = SevenAnimeNeonBlue.copy(alpha = 0.42f),
)

/**
 * Throttled live Ambient Light color sampler matching `E:\7ANIME_NEW`'s Ambilight behavior:
 * - Pre-playback: samples cached anime poster/banner via Coil so the glow appears immediately.
 * - During playback: downscales ExoPlayer's `TextureView` (`24x14` / `16x9` on older TVs)
 *   every ~1.5s–2.4s to extract vivid left/center/right edge glow colors with smooth `520ms`
 *   cross-fades (`fadeDuration` ~ 497ms on web) and zero UI lag.
 */
@Composable
fun rememberAmbientLightPalette(
    enabled: Boolean,
    isPlaying: Boolean,
    hasStartedPlayback: Boolean,
    isTv: Boolean,
    playerViewRef: PlayerView?,
    fallbackArtUrl: String?,
): AmbientPaletteColors {
    val context = LocalContext.current
    var rawPalette by remember { mutableStateOf(AmbientPaletteColors()) }

    // 1. Pre-playback / backdrop fallback color extraction
    LaunchedEffect(enabled, fallbackArtUrl) {
        if (!enabled || fallbackArtUrl.isNullOrBlank()) return@LaunchedEffect
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(fallbackArtUrl)
                    .size(32, 32)
                    .allowHardware(false)
                    .build()
                val res = context.imageLoader.execute(request) as? SuccessResult
                val bmp = res?.drawable?.toBitmap(config = Bitmap.Config.ARGB_8888)
                if (bmp != null) {
                    val palette = extractAmbientPaletteFromBitmap(bmp)
                    bmp.recycle()
                    palette
                } else null
            }.getOrNull()
        }
        if (extracted != null && (!isPlaying || !hasStartedPlayback)) {
            rawPalette = extracted
        }
    }

    // 2. Live throttled TextureView frame sampling during active video playback
    val sampleIntervalMs = remember(isTv) {
        when {
            isTv && Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> 2400L
            isTv -> 1800L
            else -> 1500L
        }
    }
    val sampleWidth = if (isTv && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 16 else 24
    val sampleHeight = if (isTv && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 9 else 14

    LaunchedEffect(enabled, isPlaying, hasStartedPlayback, playerViewRef, sampleIntervalMs) {
        if (!enabled || !isPlaying || !hasStartedPlayback || playerViewRef == null) return@LaunchedEffect
        while (isActive) {
            val tv = findExoTextureView(playerViewRef)
            if (tv != null && tv.isAvailable && tv.width > 0 && tv.height > 0) {
                val frameBmp = runCatching { tv.getBitmap(sampleWidth, sampleHeight) }.getOrNull()
                if (frameBmp != null) {
                    val sampled = withContext(Dispatchers.Default) {
                        val res = extractAmbientPaletteFromBitmap(frameBmp)
                        frameBmp.recycle()
                        res
                    }
                    if (sampled != null) {
                        rawPalette = sampled
                    }
                }
            }
            delay(sampleIntervalMs)
        }
    }

    val fadeAnim = tween<Color>(durationMillis = 520)
    val c1 by animateColorAsState(targetValue = rawPalette.primary, animationSpec = fadeAnim, label = "amb1")
    val c2 by animateColorAsState(targetValue = rawPalette.secondary, animationSpec = fadeAnim, label = "amb2")
    val c3 by animateColorAsState(targetValue = rawPalette.tertiary, animationSpec = fadeAnim, label = "amb3")

    return AmbientPaletteColors(primary = c1, secondary = c2, tertiary = c3)
}

private fun findExoTextureView(root: View?): TextureView? {
    if (root == null) return null
    if (root is TextureView) return root
    if (root is ViewGroup) {
        for (i in 0 until root.childCount) {
            val found = findExoTextureView(root.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

internal fun extractAmbientPaletteFromBitmap(bitmap: Bitmap): AmbientPaletteColors? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null

    fun sampleRegion(xStart: Int, xEnd: Int, yStart: Int, yEnd: Int): Color? {
        var sumR = 0f
        var sumG = 0f
        var sumB = 0f
        var totalWeight = 0f
        val hsv = FloatArray(3)

        for (y in yStart until yEnd) {
            for (x in xStart until xEnd) {
                val px = bitmap.getPixel(x, y)
                val r = AndroidColor.red(px)
                val g = AndroidColor.green(px)
                val b = AndroidColor.blue(px)
                val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                if (luma < 14f) continue
                AndroidColor.RGBToHSV(r, g, b, hsv)
                // Favor colorful & mid-bright scene pixels over flat black bars/blown highlights
                val satWeight = 0.35f + hsv[1] * 1.45f
                val lumWeight = if (luma > 235f) 0.45f else 1f
                val weight = satWeight * lumWeight
                sumR += r * weight
                sumG += g * weight
                sumB += b * weight
                totalWeight += weight
            }
        }
        if (totalWeight <= 0.01f) return null

        val avgR = (sumR / totalWeight).toInt().coerceIn(0, 255)
        val avgG = (sumG / totalWeight).toInt().coerceIn(0, 255)
        val avgB = (sumB / totalWeight).toInt().coerceIn(0, 255)
        AndroidColor.RGBToHSV(avgR, avgG, avgB, hsv)
        // Match web `saturate(1.45)` ambient richness cleanly without neon clipping
        hsv[1] = (hsv[1] * 1.38f).coerceIn(0.22f, 0.92f)
        hsv[2] = max(hsv[2], 0.38f).coerceAtMost(0.95f)
        return Color(AndroidColor.HSVToColor(hsv))
    }

    val left = sampleRegion(0, (w * 0.45f).toInt().coerceAtLeast(1), 0, h)
    val center = sampleRegion((w * 0.20f).toInt(), (w * 0.80f).toInt().coerceAtLeast(1), 0, h)
    val right = sampleRegion((w * 0.55f).toInt().coerceAtMost(w - 1), w, 0, h)

    val p = center ?: left ?: right ?: return null
    val s = left ?: p
    val t = right ?: p
    return AmbientPaletteColors(primary = p, secondary = s, tertiary = t)
}
