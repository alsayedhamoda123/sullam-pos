package com.sullam.sullumpos.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sullam.sullumpos.R

/**
 * Modern Arabic Fintech/POS Typography Pairing with REAL bundled static weights:
 * - Alexandria (400/500/600/700/800) for Display, Headlines, Hero KPI numbers, and Brand titles.
 * - IBM Plex Sans Arabic (400/500/600/700) for Body, Lists, Tables, Buttons, Chips, and Inputs.
 */
val AlexandriaFontFamily = FontFamily(
    Font(R.font.alexandria_400, FontWeight.Normal),
    Font(R.font.alexandria_500, FontWeight.Medium),
    Font(R.font.alexandria_600, FontWeight.SemiBold),
    Font(R.font.alexandria_700, FontWeight.Bold),
    Font(R.font.alexandria_800, FontWeight.ExtraBold)
)

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_400, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_500, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_600, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_700, FontWeight.Bold),
    Font(R.font.ibm_plex_sans_arabic_700, FontWeight.ExtraBold)
)

fun buildSullamTypography(scale: Float = 1.0f): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = AlexandriaFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = (34f * scale).sp,
        lineHeight = (44f * scale).sp
    ),
    displayMedium = TextStyle(
        fontFamily = AlexandriaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scale).sp,
        lineHeight = (38f * scale).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = AlexandriaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (24f * scale).sp,
        lineHeight = (34f * scale).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AlexandriaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (20f * scale).sp,
        lineHeight = (29f * scale).sp
    ),
    titleLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (19f * scale).sp,
        lineHeight = (27f * scale).sp
    ),
    titleMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (17f * scale).sp,
        lineHeight = (24f * scale).sp
    ),
    titleSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (15f * scale).sp,
        lineHeight = (22f * scale).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * scale).sp,
        lineHeight = (23f * scale).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (13.5f * scale).sp,
        lineHeight = (20f * scale).sp
    ),
    labelLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (15f * scale).sp,
        lineHeight = (21f * scale).sp
    ),
    labelMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (13f * scale).sp,
        lineHeight = (18f * scale).sp
    ),
    labelSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11.5f * scale).sp,
        lineHeight = (16f * scale).sp
    )
)

val Typography = buildSullamTypography(1.0f)
