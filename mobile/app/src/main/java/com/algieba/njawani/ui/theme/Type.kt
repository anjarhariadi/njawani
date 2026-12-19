package com.algieba.njawani.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.algieba.njawani.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

/** Renders aksara Jawa. Use it for every Javanese-script string. */
val AksaraFontFamily = FontFamily(Font(R.font.nykngayogyan))

private fun TextStyle.outfit() = copy(fontFamily = OutfitFontFamily)

val Typography = Typography().run {
    copy(
        displayLarge = displayLarge.outfit(),
        displayMedium = displayMedium.outfit(),
        displaySmall = displaySmall.outfit(),
        headlineLarge = headlineLarge.outfit(),
        headlineMedium = headlineMedium.outfit(),
        headlineSmall = headlineSmall.outfit(),
        titleLarge = titleLarge.outfit(),
        titleMedium = titleMedium.outfit(),
        titleSmall = titleSmall.outfit(),
        bodyLarge = bodyLarge.outfit(),
        bodyMedium = bodyMedium.outfit(),
        bodySmall = bodySmall.outfit(),
        labelLarge = labelLarge.outfit(),
        labelMedium = labelMedium.outfit(),
        labelSmall = labelSmall.outfit(),
    )
}
