package com.example.prac10.data

import android.net.Uri

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val dateAdded: Long,
    val type: MediaType
)

enum class MediaType {
    PHOTO, VIDEO
}