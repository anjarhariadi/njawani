package com.algieba.njawani.gallery

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.algieba.njawani.R
import com.algieba.njawani.home.EmptyImages
import com.algieba.njawani.ui.PageHeader
import com.algieba.njawani.ui.PhotoCard
import com.algieba.njawani.ui.rememberLabels

@Composable
fun GalleryScreen(onOpen: (Uri) -> Unit, modifier: Modifier = Modifier) {
    val images by rememberGalleryImages()
    val labels = rememberLabels()
    val grid = rememberLazyGridState()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PageHeader(
            stringResource(R.string.gallery_aksara),
            stringResource(R.string.gallery_title),
            elevated = grid.canScrollBackward,
            color = MaterialTheme.colorScheme.primary,
            onColor = MaterialTheme.colorScheme.onPrimary,
            trailing = stringResource(R.string.gallery_count, images.size),
        )
        if (images.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.TopCenter) {
                EmptyImages(Modifier.fillMaxWidth())
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                state = grid,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(images, key = { it.toString() }) { uri -> PhotoCard(uri, labels) { onOpen(uri) } }
            }
        }
    }
}
