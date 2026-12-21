package com.algieba.njawani.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.math.hypot

// Brand colors from the original app (mobile.old res/values/colors.xml).
val Orange = Color(0xFFFBA260)
val Dark = Color(0xFF1C1D31)
val Background = Color(0xFFF8F8F8)
val SemiDark = Color(0xFF646464)
val Red = Color(0xFFEE6C74)

// Tonal container pair for Orange (M3 tones 90 / 10), used by FABs and other "container" parts.
val OrangeContainer = Color(0xFFFFDCC4)
val OnOrangeContainer = Color(0xFF301400)

// Warm neutral surface containers around Background, for bars and other default M3 surfaces.
val SurfaceContainerLowest = Color(0xFFFFFFFF)
val SurfaceContainerLow = Color(0xFFF6F3F1)
val SurfaceContainer = Color(0xFFF1EDEA)
val SurfaceContainerHigh = Color(0xFFEBE7E4)
val SurfaceContainerHighest = Color(0xFFE5E1DE)

// Deeper oranges for the home/gallery accents: the brand Orange is too light for text and white-on-orange.
val HeroTop = Color(0xFFE8703F)
val HeroBottom = Color(0xFFB84A25)

/** Orange-to-red circular gradient: Orange at the top right corner, Red at the far corner. Scales with the shape it fills. */
val BrandGradient = object : ShaderBrush() {
    override fun createShader(size: Size): Shader =
        RadialGradientShader(Offset(size.width, 0f), hypot(size.width, size.height), listOf(Orange, Red))
}
