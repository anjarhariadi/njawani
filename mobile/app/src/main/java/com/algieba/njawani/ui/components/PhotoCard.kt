package com.algieba.njawani.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algieba.njawani.model.GalleryImage
import com.algieba.njawani.ui.theme.AksaraFontFamily

/** Clean photo on top; aksara and Latin name below when the image kept its label. */
@Composable
fun PhotoCard(image: GalleryImage, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column {
            AsyncImage(
                model = image.uri,
                contentDescription = image.label?.latin,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(150.dp),
            )
            image.label?.let { label ->
                Column(Modifier.padding(14.dp)) {
                    // No line limit: a long aksara name wraps instead of being cut off.
                    Text(label.aksara, fontFamily = AksaraFontFamily, fontSize = 24.sp)
                    Text(
                        label.latin.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
