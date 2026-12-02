package com.lin0721.linmusic.di

import com.lin0721.linmusic.core.auth.AccountSwitcher
import com.lin0721.linmusic.core.auth.AuthRepositoryImpl
import com.lin0721.linmusic.core.auth.SessionMonitor
import com.lin0721.linmusic.core.auth.SyncProfileAfterLoginUseCase
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.comment.data.CommentRepositoryImpl
import com.lin0721.linmusic.core.contentfilter.ContentFilter
import com.lin0721.linmusic.core.cache.MetadataCache
import com.lin0721.linmusic.core.network.NetworkStateProvider
import com.lin0721.linmusic.core.network.OnlineStateProvider
import com.lin0721.linmusic.core.offline.CachedAudioIndex
import com.lin0721.linmusic.core.offline.OfflinePlayability
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.crypto.XeapiKeyStore
import com.lin0721.linmusic.core.network.crypto.XeapiKeyStoreImpl
import com.lin0721.linmusic.core.player.PlaybackPreferences
import com.lin0721.linmusic.core.player.data.PlaybackRepositoryImpl
import com.lin0721.linmusic.core.playlistmutation.PlaylistMutationBus
import com.lin0721.linmusic.core.playlistexternal.PlaylistExternalTrackStore
import com.lin0721.linmusic.core.preferences.PreferencesStores
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.songlike.LoadLikedSongIdsUseCase
import com.lin0721.linmusic.core.songlike.SongLikeRepositoryImpl
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.userartist.UserArtistRepositoryImpl
import com.lin0721.linmusic.core.userplaylist.UserPlaylistRepositoryImpl
import com.lin0721.linmusic.feature.artist.data.ArtistRepositoryImpl
import com.lin0721.linmusic.feature.cloud.data.CloudRepositoryImpl
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadManager
import com.lin0721.linmusic.feature.cloud.upload.CloudUploadRunner
import com.lin0721.linmusic.feature.recognition.data.RecognitionRepository
import com.lin0721.linmusic.feature.create.data.CreateRepositoryImpl
import com.lin0721.linmusic.feature.home.data.HomeRepositoryImpl
import com.lin0721.linmusic.feature.library.data.LibraryRepositoryImpl
import com.lin0721.linmusic.feature.listendata.data.ListenDataRepositoryImpl
import com.lin0721.linmusic.feature.message.data.MessageRepositoryImpl
import com.lin0721.linmusic.feature.message.data.PrivateReadPreferences
import com.lin0721.linmusic.feature.message.ui.PrivateUnreadMonitor
import com.lin0721.linmusic.feature.music.data.MusicRepositoryImpl
import com.lin0721.linmusic.feature.newworks.data.NewWorksRepositoryImpl
import com.lin0721.linmusic.feature.player.data.PlayerRepositoryImpl
import com.lin0721.linmusic.feature.playlist.data.PlaylistRepositoryImpl
import com.lin0721.linmusic.feature.playlist.domain.CreatePlaylistAndAddSongUseCase
import com.lin0721.linmusic.feature.playlist.domain.SongCollectDelegate
import com.lin0721.linmusic.feature.playlist.domain.UpdatePlaylistCoverUseCase
import com.lin0721.linmusic.feature.podcast.data.PodcastRepositoryImpl
import com.lin0721.linmusic.feature.profile.data.ProfileRepositoryImpl
import com.lin0721.linmusic.feature.recent.data.RecentRepositoryImpl
import com.lin0721.linmusic.feature.podcast.data.PodcastProgressPreferences
import com.lin0721.linmusic.feature.podcast.data.PodcastSeenPreferences
import com.lin0721.linmusic.feature.search.data.SearchHistoryPreferences
import com.lin0721.linmusic.feature.search.data.SearchRepositoryImpl
import com.lin0721.linmusic.feature.settings.data.SettingsRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.File
import java.nio.file.Files

// 共享层只靠平台补齐这几项就能在纯 JVM 上组装完整的网络与仓储依赖
class SharedModulesResolveTest {

    @Test
    fun `网络与仓储模块在桌面端可完整解析`() {
        val dir: File = Files.createTempDirectory("melodia-prefs").toFile()
        fun store(name: String) = PreferencesStores.get(File(dir, "$name.preferences_pb"))
        val platformModule = module {
            single { UserPreferences(store(PreferencesStores.USER)) }
            single { SettingsPreferences(store(PreferencesStores.SETTINGS), userPreferences = get()) }
            single { PlaybackPreferences(store(PreferencesStores.PLAYBACK)) }
            single { SearchHistoryPreferences(store(PreferencesStores.SEARCH_HISTORY), userPreferences = get()) }
            single { PodcastProgressPreferences(store(PreferencesStores.PODCAST)) }
            single { PodcastSeenPreferences(store(PreferencesStores.PODCAST)) }
            single { PrivateReadPreferences(store(PreferencesStores.MESSAGE)) }
            single<XeapiKeyStore> { XeapiKeyStoreImpl(store(PreferencesStores.XEAPI_KEY)) }
            single { PlaylistExternalTrackStore(store(PreferencesStores.PLAYLIST_EXTERNAL)) }
            single(org.koin.core.qualifier.named(PreferencesStores.SONG_QUALITY)) { store(PreferencesStores.SONG_QUALITY) }
            single(org.koin.core.qualifier.named(PreferencesStores.STYLE_COVER)) { store(PreferencesStores.STYLE_COVER) }
            single { ContentFilter(get()) }
            single { ResourceProvider() }
            single<NetworkStateProvider> { NetworkStateProvider { true } }
            single<OnlineStateProvider> {
                object : OnlineStateProvider {
                    override val online = MutableStateFlow(true)
                }
            }
            single { MetadataCache(File(dir, "meta_cache")) { 0L } }
            single<CachedAudioIndex> { CachedAudioIndex { emptySet() } }
        }
        val koin = koinApplication { modules(platformModule, networkModule, repositoryModule, kugouModule) }.koin
        try {
            listOf(
                AuthRepositoryImpl::class, AccountSwitcher::class, SessionMonitor::class,
                com.lin0721.linmusic.core.librarystore.LibraryStoreCoordinator::class,
                com.lin0721.linmusic.core.librarystore.LibraryListStore::class,
                com.lin0721.linmusic.core.librarystore.PlaylistContentStore::class,
                HomeRepositoryImpl::class, MusicRepositoryImpl::class,
                com.lin0721.linmusic.feature.music.data.StyleCoverCache::class,
                com.lin0721.linmusic.feature.home.data.DailyStyleRecentPreferences::class,
                PodcastRepositoryImpl::class, SearchRepositoryImpl::class, LibraryRepositoryImpl::class,
                RecentRepositoryImpl::class, CloudRepositoryImpl::class, ListenDataRepositoryImpl::class,
                NewWorksRepositoryImpl::class, ArtistRepositoryImpl::class, CommentRepositoryImpl::class,
                SongLikeRepositoryImpl::class, UserPlaylistRepositoryImpl::class, UserArtistRepositoryImpl::class,
                PlaylistRepositoryImpl::class, PlaybackRepositoryImpl::class, PlayerRepositoryImpl::class,
                SettingsRepositoryImpl::class, CreateRepositoryImpl::class, CreatePlaylistAndAddSongUseCase::class,
                UpdatePlaylistCoverUseCase::class, SongCollectDelegate::class, SyncProfileAfterLoginUseCase::class,
                LoadLikedSongIdsUseCase::class, PlaylistMutationBus::class, ProfileRepositoryImpl::class,
                PodcastProgressPreferences::class, PodcastSeenPreferences::class, OfflinePlayability::class,
                CloudUploadManager::class, CloudUploadRunner::class, RecognitionRepository::class,
                SongQualityCache::class, MessageRepositoryImpl::class, PrivateUnreadMonitor::class,
                com.lin0721.linmusic.core.deeplink.LinkPreviewResolver::class,
                com.lin0721.linmusic.core.deeplink.SongLinkRequests::class,
                com.lin0721.linmusic.core.dislike.DislikeCache::class,
                com.lin0721.linmusic.core.kugou.KugouConfig::class,
                com.lin0721.linmusic.core.kugou.KugouDeviceStore::class,
                com.lin0721.linmusic.core.kugou.KugouGatewayClient::class,
                com.lin0721.linmusic.core.kugou.KugouAuthService::class,
                com.lin0721.linmusic.core.kugou.KugouAuthProvider::class,
                com.lin0721.linmusic.core.kugou.KugouPlaybackService::class,
                com.lin0721.linmusic.core.kugou.KugouLikeService::class,
                com.lin0721.linmusic.core.kugou.KugouPlaylistService::class,
                com.lin0721.linmusic.core.kugou.KugouSearchService::class,
                com.lin0721.linmusic.core.kugou.KugouArtistService::class,
                com.lin0721.linmusic.core.kugou.KugouAlbumService::class,
                com.lin0721.linmusic.core.kugou.KugouCommentService::class,
                com.lin0721.linmusic.core.kugou.KugouDiscoverService::class,
                com.lin0721.linmusic.core.kugou.KugouCloudService::class,
                com.lin0721.linmusic.core.platform.repository.PlatformLibraryRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformSearchRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformArtistRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformAlbumRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformCommentRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformCloudRepository::class,
                com.lin0721.linmusic.core.platform.repository.PlatformLibraryRouter::class,
                com.lin0721.linmusic.core.platform.repository.PlatformPlaylistRouter::class,
                com.lin0721.linmusic.core.platform.repository.PlatformSearchRouter::class,
                com.lin0721.linmusic.core.platform.repository.PlatformArtistRouter::class,
                com.lin0721.linmusic.core.platform.repository.PlatformAlbumRouter::class,
                com.lin0721.linmusic.core.platform.repository.PlatformCommentRouter::class,
                com.lin0721.linmusic.core.platform.repository.PlatformDiscoverRouter::class,
                com.lin0721.linmusic.core.platform.repository.PlatformCloudRouter::class,
                com.lin0721.linmusic.core.player.KugouPlaybackProvider::class,
                com.lin0721.linmusic.core.player.PlatformPlaybackRouter::class,
                com.lin0721.linmusic.core.auth.NeteaseAuthProvider::class,
                com.lin0721.linmusic.core.auth.PlatformSessionRegistry::class,
            ).forEach { assertNotNull(it.simpleName, koin.get<Any>(it)) }
        } finally {
            koin.close()
            dir.deleteRecursively()
        }
    }
}
