package com.vanilletee.kanso.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font as ResourceFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.vanilletee.kanso.R

// Google Sans Flex font configuration for downloadable fonts (fallback)
val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

val googleSansFlexFontName = GoogleFont("Google Sans Flex")

val GoogleSansFlex = FontFamily(
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.Thin),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.ExtraLight),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.Light),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.Normal),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.Medium),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.SemiBold),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.Bold),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.ExtraBold),
    Font(googleFont = googleSansFlexFontName, fontProvider = provider, weight = FontWeight.Black),
)

// Google Sans Flex Variable Font for clock display
// Custom axes: width 25, weight 1000, grad 0, rond 100, slant 0
@OptIn(ExperimentalTextApi::class)
val GoogleSansFlexClockFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        ResourceFont(
            R.font.google_sans_flex_variable,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(1000),
                FontVariation.width(25f),
                FontVariation.Setting("GRAD", 0f),
                FontVariation.Setting("ROND", 100f),
                FontVariation.Setting("slnt", 0f)
            )
        )
    )
} else {
    // Fallback for older Android versions
    GoogleSansFlex
}

// Clock text style with variable font settings
// Semi-transparent color should be applied in the composable
val ClockTextStyle = TextStyle(
    fontFamily = GoogleSansFlexClockFamily,
    fontWeight = FontWeight.Black,
    fontSize = 160.sp,
    lineHeight = 150.sp,
    letterSpacing = (-8).sp
)

/**
 * Creates a dynamic clock font family with custom variable font axes.
 * @param weight Font weight (100-1000)
 * @param width Font width (25-151)
 * @param slant Font slant (-10 to 0)
 * @param grad Font grade (-200 to 150)
 * @param rond Font roundness (0-100)
 */
@OptIn(ExperimentalTextApi::class)
fun createClockFontFamily(
    weight: Int = 1000,
    width: Int = 25,
    slant: Int = 0,
    grad: Int = 0,
    rond: Int = 100
): FontFamily {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        FontFamily(
            ResourceFont(
                R.font.google_sans_flex_variable,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight),
                    FontVariation.width(width.toFloat()),
                    FontVariation.Setting("GRAD", grad.toFloat()),
                    FontVariation.Setting("ROND", rond.toFloat()),
                    FontVariation.Setting("slnt", slant.toFloat())
                )
            )
        )
    } else {
        GoogleSansFlex
    }
}

/**
 * Creates a dynamic clock text style with custom variable font axes.
 * Use this in composables to create reactive clock styles.
 */
@Composable
fun rememberClockTextStyle(
    weight: Int = 1000,
    width: Int = 25,
    slant: Int = 0,
    grad: Int = 0,
    rond: Int = 100
): TextStyle {
    val fontFamily = remember(weight, width, slant, grad, rond) {
        createClockFontFamily(weight, width, slant, grad, rond)
    }

    return TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 160.sp,
        lineHeight = 150.sp,
        letterSpacing = (-8).sp
    )
}

// Material You 3 Expressive Typography Scale with Google Sans Flex
val GoogleSansFlexTypography = Typography(
    // Display - Large, expressive headlines
    displayLarge = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp
    ),

    // Headline - Section headers
    headlineLarge = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),

    // Title - Subheaders, card titles
    titleLarge = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),

    // Body - Long-form text, paragraphs
    bodyLarge = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),

    // Label - Buttons, tabs, captions
    labelLarge = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)
