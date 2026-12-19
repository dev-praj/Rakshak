package com.rakshak.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rakshak.R

@OptIn(ExperimentalTextApi::class)
private val Unbounded = FontFamily(
    Font(R.font.unbounded, FontWeight.Normal),
    Font(R.font.unbounded, FontWeight.Medium),
    Font(R.font.unbounded, FontWeight.SemiBold),
    Font(R.font.unbounded, FontWeight.Bold),
)

@OptIn(ExperimentalTextApi::class)
private val Figtree = FontFamily(
    Font(R.font.figtree, FontWeight.Normal),
    Font(R.font.figtree, FontWeight.Medium),
    Font(R.font.figtree, FontWeight.SemiBold),
    Font(R.font.figtree, FontWeight.Bold),
)

@OptIn(ExperimentalTextApi::class)
private val OnboardingFigtree = FontFamily(
    Font(
        R.font.figtree,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        R.font.figtree,
        FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        R.font.figtree,
        FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        R.font.figtree,
        FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

@OptIn(ExperimentalTextApi::class)
object RakshakType {
    val onboardingHeadline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 40.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1).sp,
    )
    val onboardingBody = TextStyle(
        fontFamily = OnboardingFigtree,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 25.sp,
    )
    val onboardingCallout = TextStyle(
        fontFamily = OnboardingFigtree,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
    val onboardingCounterCurrent = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
    )
    val onboardingCounterTotal = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 24.sp,
    )
    val onboardingWordmark = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.3.sp,
    )
    val onboardingButton = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.2.sp,
    )
    val onboardingPermissionTitle = TextStyle(
        fontFamily = OnboardingFigtree,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    )
    val onboardingPermissionDescription = TextStyle(
        fontFamily = OnboardingFigtree,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )
}

private fun display(size: Int, line: Int, weight: FontWeight = FontWeight.ExtraBold) = TextStyle(
    fontFamily = Unbounded,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = (-0.6).sp,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Figtree,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
)

val RakshakTypography = Typography(
    displayLarge = display(56, 64),
    displayMedium = display(40, 48),
    displaySmall = display(32, 40),
    headlineLarge = display(28, 36),
    headlineMedium = display(26, 34),
    headlineSmall = display(22, 28),
    titleLarge = display(22, 28),
    titleMedium = body(16, 22, FontWeight.SemiBold),
    titleSmall = body(15, 20, FontWeight.SemiBold),
    bodyLarge = body(16, 24),
    bodyMedium = body(15, 22),
    bodySmall = body(15, 20),
    labelLarge = body(16, 20, FontWeight.Bold),
    labelMedium = body(12, 16, FontWeight.SemiBold),
    labelSmall = body(11, 14, FontWeight.SemiBold),
)
