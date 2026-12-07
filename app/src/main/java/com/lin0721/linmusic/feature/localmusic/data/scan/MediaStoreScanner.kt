package com.lin0721.linmusic.feature.localmusic.data.scan

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.localmusic.db.LocalTrackEntity
import com.lin0721.linmusic.feature.localmusic.data.metadata.WavMetadata
import com.lin0721.linmusic.feature.localmusic.data.metadata.mergeWavMetadata
import com.lin0721.linmusic.feature.localmusic.data.metadata.readWavTags
import com.lin0721.linmusic.feature.localmusic.domain.LocalTrackSource
import com.lin0721.linmusic.feature.localmusic.domain.UNKNOWN_ARTIST_NAME
import com.lin0721.linmusic.feature.localmusic.domain.folderPathOf

private const val TAG = "MediaStoreScanner"

class MediaStoreScanner(private val context: Context) {

    private val albumReader = MediaStoreAlbumReader(context)

    // 失败返回 null 而非空列表，否则同步会误删整库
    fun scan(existingByUri: Map<String, LocalTrackEntity> = emptyMap()): List<LocalTrackEntity>? {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK
        ) + if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            arrayOf(MediaStore.Audio.Media.ALBUM_ARTIST, MediaStore.Audio.Media.BITRATE)
        } else {
            emptyArray()
        }
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val results = mutableListOf<LocalTrackEntity>()
        return runCatching {
            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                null
            ) ?: return null
            cursor.use {
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dateModifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val albumArtistCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)
                } else {
                    -1
                }
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else {
                    -1
                }
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val uriString = uri.toString()
                    val path = cursor.getString(dataCol)
                    val displayName = cursor.getString(nameCol)
                    val mimeType = cursor.getString(mimeCol)
                    val durationMs = cursor.getLong(durationCol)
                    val sizeBytes = cursor.getLong(sizeCol)
                    val dateModifiedMs = cursor.getLong(dateModifiedCol) * 1000
                    val systemAlbum = cursor.getString(albumCol)
                    val embedded = readWavTags(context, uri, displayName, mimeType)
                    val metadata = mergeWavMetadata(
                        system = WavMetadata(
                            title = cursor.getString(titleCol),
                            artist = cursor.getString(artistCol),
                            album = systemAlbum,
                            albumArtist = albumArtistCol.takeIf { it >= 0 }?.let { cursor.getString(it) }?.trim()?.takeIf { it.isNotEmpty() },
                            year = cursor.getIntOrNull(yearCol)?.takeIf { it > 0 },
                            trackNumber = cursor.getIntOrNull(trackCol)?.takeIf { it > 0 }
                        ),
                        embedded = embedded
                    )
                    // WAV 已读到的专辑是真实标签，其余情况仍要排除文件夹占位
                    val album = embedded?.album ?: resolveMediaStoreAlbum(systemAlbum, folderPathOf(path)) {
                        albumReader.readAlbum(uri)
                    }
                    val (artist, title) = resolveArtistAndTitle(
                        rawArtist = metadata.artist.orEmpty(),
                        rawTitle = metadata.title ?: AppI18n.current.localMusic.unknownTrack
                    )
                    val cachedQuality = existingByUri[uriString]?.takeIf {
                        !it.qualityLevel.isNullOrBlank() &&
                            it.dateModifiedMs == dateModifiedMs &&
                            it.sizeBytes == sizeBytes
                    }?.qualityLevel
                    val mediaStoreBitrateKbps = bitrateCol.takeIf { it >= 0 }
                        ?.let { cursor.getIntOrNull(it) }
                        ?.takeIf { it > 0 }
                        ?.let { it / 1000 } ?: 0
                    val qualityLevel = cachedQuality ?: resolveMediaStoreQualityLevel(
                        context = context,
                        uri = uri,
                        path = path,
                        displayName = displayName,
                        mimeType = mimeType,
                        sizeBytes = sizeBytes,
                        durationMs = durationMs,
                        mediaStoreBitrateKbps = mediaStoreBitrateKbps
                    )
                    results += LocalTrackEntity(
                        location = uriString,
                        mediaStoreId = id,
                        songId = null,
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = durationMs,
                        sizeBytes = sizeBytes,
                        path = path,
                        dateAddedMs = cursor.getLong(dateAddedCol) * 1000,
                        dateModifiedMs = dateModifiedMs,
                        source = LocalTrackSource.EXTERNAL.name,
                        albumArtist = metadata.albumArtist,
                        year = metadata.year,
                        trackNumber = metadata.trackNumber,
                        qualityLevel = qualityLevel
                    )
                }
            }
            results.toList()
        }.onFailure { AppLogger.e(TAG, "MediaStore 音频扫描失败", it) }.getOrNull()
    }
}

private fun Cursor.getIntOrNull(index: Int): Int? = if (isNull(index)) null else getInt(index)

// 歌手缺失且标题形如"歌手 - 歌名"时，从标题拆出歌手
internal fun resolveArtistAndTitle(rawArtist: String, rawTitle: String): Pair<String, String> {
    val artistMissing = rawArtist.isBlank() || rawArtist == "<unknown>" || rawArtist == UNKNOWN_ARTIST_NAME
    if (artistMissing && rawTitle.contains(" - ")) {
        val parts = rawTitle.split(" - ", limit = 2)
        return parts[0].trim().ifBlank { UNKNOWN_ARTIST_NAME } to parts[1].trim().ifBlank { rawTitle }
    }
    return rawArtist.ifBlank { UNKNOWN_ARTIST_NAME } to rawTitle
}
