package com.algieba.njawani.home

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.algieba.njawani.R
import com.algieba.njawani.gallery.rememberGalleryImages
import com.algieba.njawani.ui.GradientButton
import com.algieba.njawani.ui.HANACARAKA
import com.algieba.njawani.ui.WaveHeader
import com.algieba.njawani.ui.pullUp
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.Orange

@Composable
fun HomeScreen(
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onOpen: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val images by rememberGalleryImages()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        WaveHeader(height = 280.dp) {
            Column(Modifier.statusBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp)) {
                Text(
                    stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.home_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
        }

        // The card overlaps the wave.
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier.pullUp(56.dp).padding(horizontal = 20.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(
                    stringResource(R.string.home_description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                GradientButton(
                    stringResource(R.string.home_start_camera),
                    onClick = onCamera,
                    icon = painterResource(R.drawable.ic_camera),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth().padding(start = 28.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.gallery_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onGallery) {
                Text(stringResource(R.string.home_more), color = Orange, fontWeight = FontWeight.Bold)
            }
        }

        if (images.isEmpty()) {
            EmptyImages(Modifier.padding(horizontal = 20.dp).fillMaxWidth())
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(images.take(3), key = { it.toString() }) { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 130.dp, height = 170.dp)
                            .shadow(6.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onOpen(uri) },
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f, fill = false).height(24.dp))
        Text(
            stringResource(R.string.home_credit),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally).navigationBarsPadding().padding(bottom = 16.dp),
        )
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


