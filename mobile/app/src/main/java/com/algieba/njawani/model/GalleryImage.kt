package com.algieba.njawani.model

import android.net.Uri

/** A saved image and the object detected in it ([label] is null when it kept none). */
data class GalleryImage(val uri: Uri, val label: Label?)
