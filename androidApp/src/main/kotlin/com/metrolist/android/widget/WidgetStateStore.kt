/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

private const val PREFS_NAME = "widget_last_state"
private const val KEY_HAS_STATE = "has_state"
private const val KEY_TITLE = "title"
private const val KEY_ARTIST = "artist"
private const val KEY_ARTWORK_URI = "artwork_uri"
private const val KEY_IS_LIKED = "is_liked"
private const val KEY_DURATION = "duration"
private const val KEY_CURRENT_POSITION = "current_position"
private const val KEY_SAVED_ARTWORK_URI = "saved_artwork_uri"
private const val ARTWORK_FILE_NAME = "widget_last_artwork.png"
private const val ARTWORK_TEMP_FILE_NAME = "widget_last_artwork.png.tmp"
private const val MAX_ARTWORK_DIMENSION_PX = 544

internal object WidgetStateStore {
    private val artworkLock = Any()

    fun save(
        context: Context,
        state: WidgetState,
    ) {
        if (state.title.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putBoolean(KEY_HAS_STATE, true)
            putString(KEY_TITLE, state.title)
            putString(KEY_ARTIST, state.artist)
            putString(KEY_ARTWORK_URI, state.artworkUri)
            putBoolean(KEY_IS_LIKED, state.isLiked)
            putLong(KEY_DURATION, state.duration.coerceAtLeast(0L))
            putLong(KEY_CURRENT_POSITION, state.currentPosition.coerceAtLeast(0L))
        }
    }

    suspend fun saveArtwork(
        context: Context,
        artworkUri: String?,
        bitmap: Bitmap?,
    ) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(artworkLock) {
            val targetFile = File(appContext.filesDir, ARTWORK_FILE_NAME)
            if (artworkUri == null) {
                if (prefs.getString(KEY_SAVED_ARTWORK_URI, null) != null || targetFile.exists()) {
                    targetFile.delete()
                    prefs.edit { remove(KEY_SAVED_ARTWORK_URI) }
                }
                return@synchronized
            }
            if (bitmap == null) return@synchronized
            val savedUri = prefs.getString(KEY_SAVED_ARTWORK_URI, null)
            if (savedUri == artworkUri && targetFile.exists()) return@synchronized

            val tempFile = File(appContext.filesDir, ARTWORK_TEMP_FILE_NAME)
            val scaledBitmap = downscaleIfNeeded(bitmap)
            try {
                FileOutputStream(tempFile).use { stream ->
                    if (!scaledBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        Timber.w("Failed to compress widget artwork to PNG")
                        tempFile.delete()
                        return@synchronized
                    }
                    stream.flush()
                }
                if (tempFile.renameTo(targetFile)) {
                    prefs.edit { putString(KEY_SAVED_ARTWORK_URI, artworkUri) }
                } else {
                    targetFile.delete()
                    if (tempFile.renameTo(targetFile)) {
                        prefs.edit { putString(KEY_SAVED_ARTWORK_URI, artworkUri) }
                    } else {
                        Timber.w("Failed to move widget artwork temp file into place")
                        tempFile.delete()
                    }
                }
            } catch (error: Exception) {
                Timber.w(error, "Failed to persist widget artwork")
                tempFile.delete()
            } finally {
                if (scaledBitmap !== bitmap && !scaledBitmap.isRecycled) {
                    scaledBitmap.recycle()
                }
            }
        }
    }

    fun load(context: Context): WidgetState? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_STATE, false)) return null
        val title = prefs.getString(KEY_TITLE, null)?.takeIf { it.isNotBlank() } ?: return null
        val artist = prefs.getString(KEY_ARTIST, null).orEmpty()
        return WidgetState(
            title = title,
            artist = artist,
            artworkUri = prefs.getString(KEY_ARTWORK_URI, null),
            isPlaying = false,
            isLiked = prefs.getBoolean(KEY_IS_LIKED, false),
            duration = prefs.getLong(KEY_DURATION, 0L).coerceAtLeast(0L),
            currentPosition = prefs.getLong(KEY_CURRENT_POSITION, 0L).coerceAtLeast(0L),
        )
    }

    fun loadArtworkBitmap(
        context: Context,
        artworkUri: String?,
    ): Bitmap? {
        if (artworkUri == null) return null
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_SAVED_ARTWORK_URI, null) != artworkUri) return null
        return synchronized(artworkLock) {
            val file = File(appContext.filesDir, ARTWORK_FILE_NAME)
            if (!file.exists()) return@synchronized null
            try {
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (error: Exception) {
                Timber.w(error, "Failed to decode persisted widget artwork")
                null
            }
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= MAX_ARTWORK_DIMENSION_PX || maxSide <= 0) return bitmap
        val scaleFactor = MAX_ARTWORK_DIMENSION_PX.toFloat() / maxSide.toFloat()
        val targetWidth = (bitmap.width * scaleFactor).toInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * scaleFactor).toInt().coerceAtLeast(1)
        return bitmap.scale(targetWidth, targetHeight)
    }
}
