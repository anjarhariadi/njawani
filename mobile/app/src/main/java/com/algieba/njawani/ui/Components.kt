package com.algieba.njawani.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.Orange
import com.algieba.njawani.ui.theme.Red

/** The old app's orange-to-red gradient. */
val BrandGradient = Brush.linearGradient(listOf(Orange, Red))

/** "Hanacaraka", the first five aksara Jawa letters; used as decoration. */
const val HANACARAKA = "ꦲꦤꦕꦫꦏ"

/** A rectangle whose bottom edge is a soft wave, like the old home background. */
private object WaveShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        return Outline.Generic(
            Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.80f)
                cubicTo(w * 0.72f, h * 0.78f, w * 0.52f, h * 1.02f, w * 0.26f, h * 0.95f)
                quadraticTo(w * 0.08f, h * 0.90f, 0f, h * 0.84f)
                close()
            },
        )
    }
}

/** Gradient header with a wave bottom and a faint aksara watermark. Add `statusBarsPadding()` to [content]. */
@Composable
fun WaveHeader(height: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth().height(height).clip(WaveShape).background(BrandGradient)) {
        Text(
            HANACARAKA,
            fontFamily = AksaraFontFamily,
            fontSize = 60.sp,
            color = Color.White.copy(alpha = 0.14f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 28.dp, y = (-24).dp),
        )
        content()
    }
}

/** Pill button filled with [BrandGradient]. */
@Composable
fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: Painter? = null) {
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(50))
            .background(BrandGradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = Color.White)
        Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

/** Lets a child overlap the element above it by [amount] without leaving a gap below. */
fun Modifier.pullUp(amount: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val px = amount.roundToPx()
    layout(placeable.width, placeable.height - px) { placeable.place(0, -px) }
}

/** Makes the status bar icons white while a dark screen is shown, and restores them on leaving. */
@Composable
fun WhiteStatusBarIcons() {
    val view = LocalView.current
    val window = LocalActivity.current?.window
    DisposableEffect(window) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (wasLight != null) controller.isAppearanceLightStatusBars = wasLight }
    }
}
