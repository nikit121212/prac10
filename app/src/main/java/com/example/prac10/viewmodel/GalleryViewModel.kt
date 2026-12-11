package com.example.prac10.viewmodel

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.prac10.data.MediaItem
import com.example.prac10.data.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GalleryViewModel : ViewModel() {

    private val _mediaItems = MutableStateFlow<List<MediaItem>>(emptyList())
    val mediaItems: StateFlow<List<MediaItem>> = _mediaItems.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    fun setTab(index: Int) {
        _selectedTab.value = index
    }

    // Задание 2.3: обновление списка при открытии экрана
    fun loadMedia(context: Context) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val items = mutableListOf<MediaItem>()
                val projection = arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.MIME_TYPE,
                    MediaStore.MediaColumns.DATE_ADDED
                )

                // Загрузка фото
                val photoUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }

                context.contentResolver.query(
                    photoUri, projection, null, null,
                    "${MediaStore.MediaColumns.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val uri = ContentUris.withAppendedId(photoUri, id)
                        items.add(
                            MediaItem(
                                id = id,
                                uri = uri,
                                displayName = cursor.getString(nameCol) ?: "",
                                mimeType = cursor.getString(mimeCol) ?: "",
                                dateAdded = cursor.getLong(dateCol),
                                type = MediaType.PHOTO
                            )
                        )
                    }
                }

                // Загрузка видео
                val videoUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }

                context.contentResolver.query(
                    videoUri, projection, null, null,
                    "${MediaStore.MediaColumns.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val uri = ContentUris.withAppendedId(videoUri, id)
                        items.add(
                            MediaItem(
                                id = id,
                                uri = uri,
                                displayName = cursor.getString(nameCol) ?: "",
                                mimeType = cursor.getString(mimeCol) ?: "",
                                dateAdded = cursor.getLong(dateCol),
                                type = MediaType.VIDEO
                            )
                        )
                    }
                }

                _mediaItems.value = items.sortedByDescending { it.dateAdded }
            }
        }
    }

    // Задание 3.3: удаление медиафайла
    fun deleteMedia(context: Context, item: MediaItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.delete(item.uri, null, null)
                    loadMedia(context)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    // Задание 3.3: копирование медиафайла
    fun copyMedia(context: Context, item: MediaItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val inputStream = context.contentResolver.openInputStream(item.uri)
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, "copy_${item.displayName}")
                        put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(
                                MediaStore.MediaColumns.RELATIVE_PATH,
                                Environment.DIRECTORY_PICTURES + "/Copied"
                            )
                        }
                    }
                    val collection = if (item.type == MediaType.PHOTO) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                        } else {
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        }
                    } else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                        } else {
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        }
                    }
                    val newUri = context.contentResolver.insert(collection, values)
                    newUri?.let { uri ->
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            inputStream?.copyTo(out)
                        }
                    }
                    inputStream?.close()
                    loadMedia(context)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}