package com.algieba.njawani.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algieba.njawani.R
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.Orange

/** "Hanacaraka", the first five aksara Jawa letters; used as decoration. */
private const val HANACARAKA = "ꦲꦤꦕꦫꦏ"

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
