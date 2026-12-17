package com.lordreset.glasswidgets.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.core.content.ContextCompat

/** The folder Google's glasses companion imports photos and videos into. */
const val GLASSES_RELATIVE_PATH = "DCIM/Glasses"

fun hasMediaPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val images = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
        val video = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        // Android 14+ lets the user share only selected photos; that still gives us media to show.
        val selected = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        (images && video) || selected
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

/** True for media living in the glasses import folder (trailing slash or not). */
fun isGlassesPath(relativePath: String): Boolean {
    val normalized = relativePath.trimEnd('/')
    return normalized == GLASSES_RELATIVE_PATH || normalized.startsWith("$GLASSES_RELATIVE_PATH/")
}

/** Newest-first merge of image and video lists, capped to [limit]. Pure so ordering is unit-tested. */
fun mergeRecent(images: List<MediaItem>, videos: List<MediaItem>, limit: Int): List<MediaItem> =
    (images + videos).sortedByDescending { it.dateAddedEpochSec }.take(limit.coerceAtLeast(0))

/** Drops the glasses' own imports from the overall list so they only show in the glasses section. */
fun withoutGlassesImports(recent: List<MediaItem>, glasses: List<MediaItem>): List<MediaItem> {
    if (glasses.isEmpty()) return recent
    val glassesUris = glasses.mapTo(HashSet()) { it.uri }
    return recent.filterNot { it.uri in glassesUris }
}

/**
 * Photos and videos from the media store: the newest imports overall, and the
 * ones that came from the glasses (DCIM/Glasses).
 */
class MediaRepository(private val context: Context) {

    fun recentMedia(limit: Int): List<MediaItem> {
        if (!hasMediaPermission(context)) return emptyList()
        return mergeRecent(
            images = query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false, limit = limit),
            videos = query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true, limit = limit),
            limit = limit,
        )
    }

    fun glassesMedia(limit: Int): List<MediaItem> {
        if (!hasMediaPermission(context)) return emptyList()
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?" to arrayOf("$GLASSES_RELATIVE_PATH%")
        } else {
            "${MediaStore.MediaColumns.DATA} LIKE ?" to arrayOf("%/$GLASSES_RELATIVE_PATH/%")
        }
        return mergeRecent(
            images = query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false, limit = limit, selection = selection.first, selectionArgs = selection.second),
            videos = query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true, limit = limit, selection = selection.first, selectionArgs = selection.second),
            limit = limit,
        )
    }

    fun thumbnail(uri: Uri, sizePx: Int): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Thumbnails.getThumbnail(
                context.contentResolver,
                ContentUris.parseId(uri),
                MediaStore.Images.Thumbnails.MINI_KIND,
                null,
            )
        }
    }.getOrNull()

    private fun query(
        collection: Uri,
        isVideo: Boolean,
        limit: Int,
        selection: String? = null,
        selectionArgs: Array<String>? = null,
    ): List<MediaItem> {
        if (limit <= 0) return emptyList()
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.SIZE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.MediaColumns.RELATIVE_PATH)
            else add(MediaStore.MediaColumns.DATA)
            if (isVideo) add(MediaStore.Video.Media.DURATION)
        }.toTypedArray()
        val sort = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        return runCatching {
            context.contentResolver.query(collection, projection, selection, selectionArgs, sort)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                } else {
                    cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
                }
                val durationColumn = if (isVideo) cursor.getColumnIndex(MediaStore.Video.Media.DURATION) else -1
                buildList {
                    while (cursor.moveToNext() && size < limit) {
                        val rawPath = cursor.getString(pathColumn) ?: ""
                        val relative = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            rawPath
                        } else {
                            rawPath.substringBeforeLast('/', "")
                        }
                        add(
                            MediaItem(
                                uri = ContentUris.withAppendedId(collection, cursor.getLong(idColumn)).toString(),
                                isVideo = isVideo,
                                dateAddedEpochSec = cursor.getLong(dateColumn),
                                relativePath = relative,
                                displayName = cursor.getString(nameColumn) ?: "",
                                sizeBytes = cursor.getLong(sizeColumn),
                                durationMs = if (durationColumn >= 0) cursor.getLong(durationColumn) else 0,
                            ),
                        )
                    }
                }
            } ?: emptyList()
        }.getOrDefault(emptyList())
    }
}
