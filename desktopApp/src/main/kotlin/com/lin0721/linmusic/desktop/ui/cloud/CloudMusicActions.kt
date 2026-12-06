package com.lin0721.linmusic.desktop.ui.cloud

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.download.SongDownloader
import com.lin0721.linmusic.core.download.toDownloadTrackInfo
import com.lin0721.linmusic.core.download.toToastMessage
import com.lin0721.linmusic.core.librarystore.CloudStore
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.repository.PlatformCloudRouter
import com.lin0721.linmusic.core.platform.repository.UnifiedCloudTrack
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.userplaylist.UserPlaylist
import com.lin0721.linmusic.desktop.data.cloud.CloudLibrary
import com.lin0721.linmusic.desktop.data.cloud.uploadSourcesOf
import com.lin0721.linmusic.desktop.data.local.LocalLibraryRepository
import com.lin0721.linmusic.feature.cloud.domain.CloudSong
import com.lin0721.linmusic.feature.cloud.ui.PlatformCloudStateHolder
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadManager
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadRunner
import com.lin0721.linmusic.feature.playlist.domain.TrackBatchActionsDelegate
import kotlinx.coroutines.CoroutineScope
import java.io.File

// 云盘的播放与上传入口，侧栏、云盘页、本地歌单页共用
class CloudMusicActions(
    val library: CloudLibrary,
    val uploadManager: CloudUploadManager,
    val uploadRunner: CloudUploadRunner,
    private val localLibrary: LocalLibraryRepository,
    private val controller: PlaybackController,
    private val platformCloudRouter: PlatformCloudRouter? = null,
    private val settingsPreferences: SettingsPreferences? = null,
    private val resourceProvider: ResourceProvider? = null,
    private val scope: CoroutineScope? = null,
    private val trackBatchActions: TrackBatchActionsDelegate? = null,
    private val songDownloader: SongDownloader? = null,
    private val cloudStore: CloudStore? = null,
    private val userPreferences: UserPreferences? = null
) {

    val kugouCloudHolder: PlatformCloudStateHolder? by lazy {
        val router = platformCloudRouter
        val prefs = settingsPreferences
        val res = resourceProvider
        val s = scope
        if (router != null && prefs != null && res != null && s != null) {
            PlatformCloudStateHolder(
                cloudRouter = router,
                settingsPreferences = prefs,
                resourceProvider = res,
                scope = s,
                cloudStore = cloudStore,
                userPreferences = userPreferences
            ).also { it.selectPlatform(MusicPlatform.KUGOU) }
        } else {
            null
        }
    }

    fun play(songs: List<CloudSong>, startIndex: Int) {
        if (songs.isEmpty()) return
        controller.playQueue(songs.map(::toQueueItem), startIndex.coerceIn(0, songs.lastIndex), PLAY_CONTEXT)
    }

    fun addToPlayNext(songs: List<CloudSong>) {
        if (songs.isNotEmpty()) controller.addToPlayNext(songs.map(::toQueueItem))
    }

    fun playUnifiedTracks(tracks: List<UnifiedTrack>, startIndex: Int, context: String = PLAY_CONTEXT_KUGOU) {
        if (tracks.isEmpty()) return
        controller.playQueue(tracks.map(QueueItem::fromUnified), startIndex.coerceIn(0, tracks.lastIndex), context)
    }

    fun addUnifiedToPlayNext(tracks: List<UnifiedTrack>) {
        if (tracks.isNotEmpty()) controller.addToPlayNext(tracks.map(QueueItem::fromUnified))
    }

    // 返回实际加入队列的数量
    fun uploadFiles(files: Collection<File>): Int = uploadRunner.enqueue(uploadSourcesOf(files))

    suspend fun audioFilesIn(folder: File): List<File> = localLibrary.audioFilesIn(folder)

    suspend fun searchCandidates(keyword: String): Result<List<Track>> = localLibrary.searchCandidates(keyword)

    suspend fun loadTargetPlaylists(onToast: suspend (String) -> Unit): List<UserPlaylist>? =
        trackBatchActions?.loadTargetPlaylists(excludePlaylistId = null, onToast = onToast)

    suspend fun batchAddToPlaylist(targetPlaylistId: Long, tracks: List<Track>, onToast: suspend (String) -> Unit): Boolean =
        trackBatchActions?.addToPlaylist(targetPlaylistId, tracks, onToast = onToast) ?: false

    suspend fun batchCreatePlaylistAndAdd(
        name: String,
        isPrivate: Boolean,
        tracks: List<Track>,
        onToast: suspend (String) -> Unit
    ): Boolean = trackBatchActions?.createPlaylistAndAdd(
        name = name,
        privacy = if (isPrivate) 10 else 0,
        tracks = tracks,
        onToast = onToast
    ) ?: false

    suspend fun batchLike(tracks: List<Track>, onToast: suspend (String) -> Unit): Int =
        trackBatchActions?.like(tracks, onToast) ?: 0

    suspend fun loadTargetUnifiedPlaylists(onToast: suspend (String) -> Unit): List<UnifiedUserPlaylist>? =
        trackBatchActions?.loadTargetUnifiedPlaylists(excludePlaylistId = null, onToast = onToast)

    suspend fun batchAddToUnifiedPlaylist(
        targetPlaylistId: PlaylistId,
        tracks: List<Track>,
        unifiedTracks: Map<Long, UnifiedTrack>,
        onToast: suspend (String) -> Unit
    ): Boolean = trackBatchActions?.addToUnifiedPlaylist(
        targetPlaylistId = targetPlaylistId,
        tracks = tracks,
        unifiedTracks = unifiedTracks,
        onToast = onToast
    ) ?: false

    suspend fun batchCreatePlaylistAndAddUnified(
        name: String,
        isPrivate: Boolean,
        tracks: List<Track>,
        unifiedTracks: Map<Long, UnifiedTrack>,
        targetPlatform: MusicPlatform,
        onToast: suspend (String) -> Unit
    ): Boolean = trackBatchActions?.createPlaylistAndAdd(
        name = name,
        privacy = if (isPrivate) 10 else 0,
        tracks = tracks,
        unifiedTracks = unifiedTracks,
        targetPlatform = targetPlatform,
        onToast = onToast
    ) ?: false

    suspend fun batchLikeUnified(
        tracks: List<Track>,
        unifiedTracks: Map<Long, UnifiedTrack>,
        onToast: suspend (String) -> Unit
    ): Int = trackBatchActions?.like(tracks, unifiedTracks, onToast) ?: 0

    suspend fun batchDownloadNetease(songs: List<CloudSong>, level: String, onToast: suspend (String) -> Unit) {
        val downloader = songDownloader ?: return
        if (songs.isEmpty()) return
        val result = downloader.enqueueBatch(songs.map { it.toDownloadTrackInfo() }, level, "cloud_netease", "我的云盘")
        onToast(result.toToastMessage())
    }

    suspend fun batchDownloadKugou(tracks: List<UnifiedCloudTrack>, level: String, onToast: suspend (String) -> Unit) {
        val downloader = songDownloader ?: return
        if (tracks.isEmpty()) return
        val result = downloader.enqueueBatch(tracks.map { it.track.toDownloadTrackInfo() }, level, "cloud_kugou", "酷狗云盘")
        onToast(result.toToastMessage())
    }

    companion object {
        const val PLAY_CONTEXT = "cloud"
        const val PLAY_CONTEXT_KUGOU = "kugou_cloud"

        fun toQueueItem(song: CloudSong): QueueItem =
            QueueItem(song.playSongId, song.name, song.artist, song.coverUrl.orEmpty(), durationMs = song.durationMs)
    }
}
