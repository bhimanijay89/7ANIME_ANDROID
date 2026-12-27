package com.bhimanijay.sevenanime.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bhimanijay.sevenanime.R

enum class MobileFontChoice(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    JAKARTA(
        id = "jakarta",
        label = "Plus Jakarta Sans / Inter",
        shortLabel = "Plus Jakarta Sans",
        description = "Clean geometric UI (Default)"
    ),
    GROTESK(
        id = "grotesk",
        label = "Space Grotesk / Outfit",
        shortLabel = "Space Grotesk",
        description = "Sculpted display & studio curves"
    ),
    SORA(
        id = "sora",
        label = "Sora / Poppins",
        shortLabel = "Sora",
        description = "Soft modern crystal clarity"
    ),
    JP(
        id = "jp",
        label = "Zen Kaku Gothic New / Noto Sans JP",
        shortLabel = "Zen Kaku Gothic New",
        description = "Crisp anime editorial typography"
    ),
    MONO(
        id = "mono",
        label = "JetBrains Mono",
        shortLabel = "JetBrains Mono",
        description = "Precision technical terminal"
    );

    companion object {
        fun fromId(raw: String?): MobileFontChoice {
            return entries.firstOrNull { it.id == raw } ?: JAKARTA
        }
    }
}

val JakartaFontFamily = FontFamily(
    Font(R.font.font_jakarta_regular, FontWeight.Normal),
    Font(R.font.font_jakarta_medium, FontWeight.Medium),
    Font(R.font.font_jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.font_jakarta_bold, FontWeight.Bold)
)

val GroteskFontFamily = FontFamily(
    Font(R.font.font_grotesk_regular, FontWeight.Normal),
    Font(R.font.font_grotesk_medium, FontWeight.Medium),
    Font(R.font.font_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.font_grotesk_bold, FontWeight.Bold)
)

val SoraFontFamily = FontFamily(
    Font(R.font.font_sora_regular, FontWeight.Normal),
    Font(R.font.font_sora_medium, FontWeight.Medium),
    Font(R.font.font_sora_semibold, FontWeight.SemiBold),
    Font(R.font.font_sora_bold, FontWeight.Bold)
)

val JpFontFamily = FontFamily(
    Font(R.font.font_jp_regular, FontWeight.Normal),
    Font(R.font.font_jp_medium, FontWeight.Medium),
    Font(R.font.font_jp_bold, FontWeight.SemiBold),
    Font(R.font.font_jp_bold, FontWeight.Bold)
)

val MonoFontFamily = FontFamily(
    Font(R.font.font_mono_regular, FontWeight.Normal),
    Font(R.font.font_mono_medium, FontWeight.Medium),
    Font(R.font.font_mono_semibold, FontWeight.SemiBold),
    Font(R.font.font_mono_bold, FontWeight.Bold)
)

fun fontFamilyForChoice(choice: MobileFontChoice): FontFamily = when (choice) {
    MobileFontChoice.JAKARTA -> JakartaFontFamily
    MobileFontChoice.GROTESK -> GroteskFontFamily
    MobileFontChoice.SORA -> SoraFontFamily
    MobileFontChoice.JP -> JpFontFamily
    MobileFontChoice.MONO -> MonoFontFamily
}

/**
 * TV-preserved typography using system sans-serif.
 */
val Typography = Typography(

    // =====================================================
    // Large display text
    // =====================================================

    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.5).sp
    ),

    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.25).sp
    ),

    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.sp
    ),

    // =====================================================
    // Headlines
    // =====================================================

    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),

    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),

    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),

    // =====================================================
    // Titles
    // =====================================================

    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),

    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),

    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),

    // =====================================================
    // Body
    // =====================================================

    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),

    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),

    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),

    // =====================================================
    // Labels / Buttons
    // =====================================================

    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),

    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),

    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)

/**
 * Mobile typography built dynamically from the user's selected SIL-OFL font family (`jakarta` default).
 */
fun mobileTypographyFor(choice: MobileFontChoice): Typography {
    val family = fontFamilyForChoice(choice)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.5).sp
        ),
        displayMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.3).sp
        ),
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.25).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.4).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.3).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.2).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.1.sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.2.sp
        )
    )
}