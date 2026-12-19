package com.algieba.njawani.home

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.algieba.njawani.R
import com.algieba.njawani.detection.Label
import com.algieba.njawani.detection.loadLabels
import com.algieba.njawani.gallery.loadLatinName
import com.algieba.njawani.gallery.rememberGalleryImages
import com.algieba.njawani.ui.HANACARAKA
import com.algieba.njawani.ui.PageHeader
import com.algieba.njawani.ui.PhotoCard
import com.algieba.njawani.ui.rememberLabels
import com.algieba.njawani.ui.theme.HeroBottom
import com.algieba.njawani.ui.theme.HeroTop
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.Orange

// Hero card gradient, deeper than the brand Orange so white text keeps its contrast.
private val HeroGradient = Brush.linearGradient(listOf(HeroTop, HeroBottom), start = Offset(900f, 0f), end = Offset(0f, 1100f))

@Composable
fun HomeScreen(
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onOpen: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val images by rememberGalleryImages()
    val scroll = rememberScrollState()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top bar: stays put while the content below scrolls.
        PageHeader(stringResource(R.string.home_greeting_aksara), stringResource(R.string.home_greeting), elevated = scroll.canScrollBackward)
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            Spacer(Modifier.height(8.dp))
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(HeroGradient)
                .padding(24.dp),
        ) {
            Row(
                Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.25f)).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White)) // "live" dot
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_badge), color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.home_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.home_description),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.95f),
            )
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onCamera),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_camera), contentDescription = null, tint = HeroBottom)
                Text(
                    stringResource(R.string.home_start_camera),
                    color = HeroBottom,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_gallery_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onGallery) {
                Text(stringResource(R.string.home_more), color = HeroBottom, fontWeight = FontWeight.Medium)
            }
        }

        if (images.isEmpty()) {
            EmptyImages(Modifier.padding(horizontal = 20.dp).fillMaxWidth())
        } else {
            val labels = rememberLabels()
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(images.take(3), key = { it.toString() }) { uri -> PhotoCard(uri, labels, Modifier.width(170.dp)) { onOpen(uri) } }
            }
        }
        Spacer(Modifier.height(16.dp))
        }
    }
}

/** Shown while nothing is saved yet. */
@Composable
fun EmptyImages(modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(Modifier.padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(HANACARAKA, fontFamily = AksaraFontFamily, fontSize = 36.sp, color = Orange, maxLines = 1)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.no_images), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
