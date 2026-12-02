package com.lin0721.linmusic.feature.playlist.domain

import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.librarystore.LibraryListStore
import com.lin0721.linmusic.core.librarystore.PlaylistContentStore
import com.lin0721.linmusic.core.model.PlaylistDetail
import com.lin0721.linmusic.core.platform.AccountId
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.repository.UnifiedUserPlaylist
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationEvent
import com.lin0721.linmusic.feature.create.data.CreateRepository
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow

// 新建歌单并立即把指定歌曲（支持多首）加入其中，供 artist/library/playlist 等域共同复用
class CreatePlaylistAndAddSongUseCase(
    private val createRepository: CreateRepository,
    private val playlistRepository: PlaylistRepository,
    private val playlistMutationBus: PlaylistMutationBus,
    private val playlistContentStore: PlaylistContentStore? = null,
    private val libraryListStore: LibraryListStore? = null,
    private val userPreferences: UserPreferences? = null
) {
    operator fun invoke(name: String, songIds: List<Long>, privacy: Int = 0): Flow<Result<PlaylistDetail>> = flow {
        createRepository.createPlaylist(name, privacy).collect { createResult ->
            createResult.fold(
                onSuccess = { playlist ->
                    if (songIds.isEmpty()) {
                        notifyLibraryCreated(playlist, addedCount = 0)
                        playlistMutationBus.emit(PlaylistMutationEvent.Created(playlist.id))
                        emit(Result.success(playlist))
                    } else {
                        playlistRepository.manipulatePlaylistTracks("add", playlist.id, songIds).collect { addResult ->
                            addResult.fold(
                                onSuccess = {
                                    playlistContentStore?.markNeteasePlaylistDirty(playlist.id)
                                    notifyLibraryCreated(playlist, addedCount = songIds.size)
                                    playlistMutationBus.emit(PlaylistMutationEvent.Created(playlist.id))
                                    emit(Result.success(playlist))
                                },
                                // 透传 Repository 层的 AppError，不重新包装以免丢失错误类型
                                onFailure = { e -> emit(Result.failure(e)) }
                            )
                        }
                    }
                },
                onFailure = { e -> emit(Result.failure(e)) }
            )
        }
    }

    private suspend fun notifyLibraryCreated(playlist: PlaylistDetail, addedCount: Int) {
        val store = libraryListStore ?: return
        val uid = userPreferences?.userProfile?.firstOrNull()?.uid
            ?: playlist.creator?.userId?.takeIf { it > 0L }
            ?: return
        val accountId = AccountId.netease(uid)
        store.onPlaylistCreated(
            accountId,
            UnifiedUserPlaylist(
                id = PlaylistId.netease(playlist.id),
                name = playlist.name,
                coverUrl = playlist.coverImgUrl,
                playCount = playlist.playCount,
                trackCount = maxOf(playlist.trackCount, addedCount),
                ownerId = accountId
            )
        )
    }
}
