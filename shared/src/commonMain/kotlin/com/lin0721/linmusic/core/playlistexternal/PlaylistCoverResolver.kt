package com.lin0721.linmusic.core.playlistexternal

import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedTrack

data class ResolvedPlaylistCover(
    val coverUrl: String,
    val overlayLikedHeart: Boolean = false
)

data class DetailCoverResolution(
    val resolved: ResolvedPlaylistCover,
    val meta: PlaylistCoverMeta
)

data class ExternalCoverCandidate(
    val coverUrl: String,
    val addedAt: Long
)

// 歌单混排封面解析器：统一处理云端原图与跨平台首曲封面替换判定
object PlaylistCoverResolver {

    // 网易云同一张图在不同接口会返回不同 CDN 子域与尺寸参数，按文件名归并后再比对
    fun normalizeCoverIdentity(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        val clean = trimmed.substringBefore('#').substringBefore('?').lowercase()
        val withoutScheme = clean.removePrefix("https://").removePrefix("http://")
        val slashIndex = withoutScheme.indexOf('/')
        val host = if (slashIndex >= 0) withoutScheme.substring(0, slashIndex) else withoutScheme
        if (host == "music.126.net" || host.endsWith(".126.net")) {
            val path = if (slashIndex >= 0) withoutScheme.substring(slashIndex + 1) else ""
            val fileName = path.split('/').lastOrNull { it.isNotBlank() }
            if (!fileName.isNullOrEmpty()) return fileName
        }
        return withoutScheme
    }

    fun resolveNeteaseDetailCover(
        detail: PlaylistDetail,
        mergedTracks: List<Track>,
        isLikedPlaylist: Boolean,
        cachedMeta: PlaylistCoverMeta?
    ): DetailCoverResolution {
        val observedRemoteCover = normalizeCoverIdentity(detail.coverImgUrl)
        val isCloudEmpty = detail.tracks.isEmpty() && detail.trackIds.isEmpty() && detail.trackCount == 0
        // 「我喜欢的音乐」服务端原图带合成爱心，不能靠首曲 URL 比对，强制按自动封面处理
        val isAutoCover = when {
            isLikedPlaylist -> true
            detail.coverImgUrl.isBlank() -> true
            isCloudEmpty -> {
                !(cachedMeta != null &&
                    cachedMeta.observedRemoteCover == observedRemoteCover &&
                    !cachedMeta.isAutoCover)
            }
            else -> {
                val firstPic = detail.tracks.firstOrNull()?.al?.picUrl.orEmpty()
                firstPic.isNotBlank() && observedRemoteCover == normalizeCoverIdentity(firstPic)
            }
        }

        val firstTrackId = detail.tracks.firstOrNull()?.id
        val remoteTopTrackAt = if (firstTrackId != null) {
            detail.trackIds.firstOrNull { it.id == firstTrackId }?.at
                ?: detail.trackIds.firstOrNull()?.at
                ?: 0L
        } else {
            detail.trackIds.firstOrNull()?.at ?: 0L
        }

        val meta = PlaylistCoverMeta(
            isAutoCover = isAutoCover,
            observedRemoteCover = observedRemoteCover,
            remoteTopTrackAt = remoteTopTrackAt,
            isLikedPlaylist = isLikedPlaylist
        )

        val replacementCover = if (isAutoCover) {
            val firstMerged = mergedTracks.firstOrNull()
            when {
                firstMerged != null && firstMerged.id < 0L && firstMerged.al.picUrl.isNotBlank() -> firstMerged.al.picUrl
                isCloudEmpty -> mergedTracks.firstOrNull { it.id < 0L && it.al.picUrl.isNotBlank() }?.al?.picUrl.orEmpty()
                else -> ""
            }
        } else {
            ""
        }

        val resolved = if (replacementCover.isNotBlank()) {
            ResolvedPlaylistCover(coverUrl = replacementCover, overlayLikedHeart = isLikedPlaylist)
        } else {
            ResolvedPlaylistCover(coverUrl = detail.coverImgUrl, overlayLikedHeart = false)
        }
        return DetailCoverResolution(resolved = resolved, meta = meta)
    }

    fun resolveKugouDetailCover(
        baseCoverUrl: String,
        hasCustomCover: Boolean,
        baseRemoteTracks: List<UnifiedTrack>,
        mergedTracks: List<UnifiedTrack>,
        cachedMeta: PlaylistCoverMeta?
    ): DetailCoverResolution {
        val observedRemoteCover = normalizeCoverIdentity(baseCoverUrl)
        val isCustom = hasCustomCover || (
            cachedMeta != null &&
                cachedMeta.observedRemoteCover == observedRemoteCover &&
                !cachedMeta.isAutoCover
            )
        val remoteTopTrackAt = baseRemoteTracks.firstOrNull()?.kugouMeta?.playlistAddTimeMs ?: 0L
        val meta = PlaylistCoverMeta(
            isAutoCover = !isCustom,
            observedRemoteCover = observedRemoteCover,
            remoteTopTrackAt = remoteTopTrackAt,
            isLikedPlaylist = false
        )
        val resolvedCover = if (isCustom && baseCoverUrl.isNotBlank()) {
            baseCoverUrl
        } else {
            mergedTracks.firstNotNullOfOrNull { track ->
                track.coverUrl.ifBlank { track.album?.coverUrl.orEmpty() }.takeIf { it.isNotBlank() }
            } ?: baseCoverUrl
        }
        return DetailCoverResolution(
            resolved = ResolvedPlaylistCover(coverUrl = resolvedCover, overlayLikedHeart = false),
            meta = meta
        )
    }

    fun collectNeteaseExternalCovers(
        playlistId: Long,
        uid: Long?,
        isLikedPlaylist: Boolean,
        legacyEntries: Map<Long, List<PlaylistExternalEntry>>,
        unifiedEntries: Map<PlaylistId, List<PlaylistUnifiedEntry>>
    ): List<ExternalCoverCandidate> {
        val result = ArrayList<ExternalCoverCandidate>()
        if (playlistId > 0L) {
            legacyEntries[playlistId].orEmpty().forEach { entry ->
                result += ExternalCoverCandidate(entry.track.coverUrl, entry.addedAt)
            }
            unifiedEntries[PlaylistId.netease(playlistId)].orEmpty().forEach { entry ->
                val url = entry.track.coverUrl.ifBlank { entry.track.album?.coverUrl.orEmpty() }
                result += ExternalCoverCandidate(url, entry.addedAt)
            }
        }
        if (isLikedPlaylist && uid != null) {
            legacyEntries[likedExternalKey(uid)].orEmpty().forEach { entry ->
                result += ExternalCoverCandidate(entry.track.coverUrl, entry.addedAt)
            }
        }
        return result
    }

    fun resolveNeteaseListCover(
        remoteCoverUrl: String,
        remoteTrackCount: Int,
        trackUpdateTime: Long,
        updateTime: Long,
        isLikedPlaylist: Boolean,
        externalEntries: List<ExternalCoverCandidate>,
        cachedMeta: PlaylistCoverMeta?
    ): ResolvedPlaylistCover {
        val latestExternal = externalEntries
            .filter { it.coverUrl.isNotBlank() }
            .maxByOrNull { it.addedAt }
            ?: return ResolvedPlaylistCover(remoteCoverUrl, overlayLikedHeart = false)

        val remoteIdentity = normalizeCoverIdentity(remoteCoverUrl)
        val metaMatchesCover = cachedMeta != null &&
            (isLikedPlaylist || cachedMeta.observedRemoteCover == remoteIdentity)
        val baselineRemoteTime = if (metaMatchesCover && cachedMeta!!.remoteTopTrackAt > 0L) {
            cachedMeta.remoteTopTrackAt
        } else {
            trackUpdateTime.takeIf { it > 0L } ?: updateTime
        }

        if (isLikedPlaylist) {
            return if (remoteTrackCount == 0 || remoteCoverUrl.isBlank() || latestExternal.addedAt > baselineRemoteTime) {
                ResolvedPlaylistCover(latestExternal.coverUrl, overlayLikedHeart = true)
            } else {
                ResolvedPlaylistCover(remoteCoverUrl, overlayLikedHeart = false)
            }
        }

        val cacheValid = cachedMeta != null && cachedMeta.observedRemoteCover == remoteIdentity
        if (cacheValid && !cachedMeta!!.isAutoCover) {
            return ResolvedPlaylistCover(remoteCoverUrl, overlayLikedHeart = false)
        }
        if (remoteTrackCount == 0 || remoteCoverUrl.isBlank()) {
            return ResolvedPlaylistCover(latestExternal.coverUrl, overlayLikedHeart = false)
        }
        if (cacheValid && cachedMeta!!.isAutoCover && latestExternal.addedAt > baselineRemoteTime) {
            return ResolvedPlaylistCover(latestExternal.coverUrl, overlayLikedHeart = false)
        }
        return ResolvedPlaylistCover(remoteCoverUrl, overlayLikedHeart = false)
    }

    fun resolveKugouListCover(
        remoteCoverUrl: String,
        hasCustomCover: Boolean,
        remoteTrackCount: Int,
        remoteTopTrackAt: Long,
        unifiedEntries: List<PlaylistUnifiedEntry>,
        cachedMeta: PlaylistCoverMeta?
    ): ResolvedPlaylistCover {
        val remoteIdentity = normalizeCoverIdentity(remoteCoverUrl)
        val cacheValid = cachedMeta != null && cachedMeta.observedRemoteCover == remoteIdentity
        if (hasCustomCover || (cacheValid && !cachedMeta!!.isAutoCover)) {
            return ResolvedPlaylistCover(remoteCoverUrl, overlayLikedHeart = false)
        }

        val latestExternal = unifiedEntries
            .mapNotNull { entry ->
                val url = entry.track.coverUrl.ifBlank { entry.track.album?.coverUrl.orEmpty() }
                if (url.isBlank()) null else ExternalCoverCandidate(url, entry.addedAt)
            }
            .maxByOrNull { it.addedAt }
            ?: return ResolvedPlaylistCover(remoteCoverUrl, overlayLikedHeart = false)

        val baseline = maxOf(remoteTopTrackAt, cachedMeta?.remoteTopTrackAt ?: 0L)
        return if (remoteCoverUrl.isBlank() || remoteTrackCount == 0 || latestExternal.addedAt > baseline) {
            ResolvedPlaylistCover(latestExternal.coverUrl, overlayLikedHeart = false)
        } else {
            ResolvedPlaylistCover(remoteCoverUrl, overlayLikedHeart = false)
        }
    }
}
