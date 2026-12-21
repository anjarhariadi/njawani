package com.algieba.njawani.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algieba.njawani.R
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.HeroBottom
import com.algieba.njawani.ui.theme.HeroTop

/** Page top bar: aksara title in orange, Latin subtitle below, mega mendung behind, optional [trailing] text at the end. */
@Composable
fun PageHeader(aksara: String, subtitle: String, modifier: Modifier = Modifier, elevated: Boolean = false, trailing: String? = null, color: Color = MaterialTheme.colorScheme.background, onColor: Color? = null) {
    Surface(modifier, color = color, shadowElevation = if (elevated) 4.dp else 0.dp) {
        Box(Modifier.fillMaxWidth()) {
            Image(
                painterResource(R.drawable.ic_mega_mendung),
                contentDescription = null,
                alpha = if (onColor == null) 0.22f else 0.35f,
                colorFilter = onColor?.let { ColorFilter.tint(it) },
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(width = 150.dp, height = 94.dp),
            )
            Column(Modifier.statusBarsPadding().padding(start = 24.dp, top = 16.dp, bottom = 16.dp)) {
                Text(aksara, fontFamily = AksaraFontFamily, fontSize = 34.sp, color = onColor ?: HeroTop, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.titleMedium, color = onColor ?: MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (trailing != null) {
                Text(
                    trailing,
                    style = MaterialTheme.typography.titleSmall,
                    color = onColor ?: HeroBottom,
                    modifier = Modifier.align(Alignment.CenterEnd).statusBarsPadding().padding(end = 24.dp),
                )
            }
        }
    }
}
