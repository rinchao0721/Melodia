package com.lin0721.linmusic.di

import com.lin0721.linmusic.core.download.data.DownloadApi
import com.lin0721.linmusic.core.download.data.DownloadUrlResolver
import com.lin0721.linmusic.core.download.data.SongDownloadUrlRequest
import com.lin0721.linmusic.core.platform.UnifiedAudioQuality
import com.lin0721.linmusic.core.plugin.PlayerCardSource
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.PlaybackTrackMeta
import com.lin0721.linmusic.core.player.PlatformPlaybackRouter
import com.lin0721.linmusic.core.player.data.PlaybackApi
import com.lin0721.linmusic.core.player.data.PlaybackRepository
import com.lin0721.linmusic.core.player.data.SongUrlRequest
import com.lin0721.linmusic.core.plugin.PluginAudioSourceProvider
import com.lin0721.linmusic.core.plugin.PluginCommands
import com.lin0721.linmusic.core.plugin.PluginDownloadSources
import com.lin0721.linmusic.core.plugin.PluginConfirmations
import com.lin0721.linmusic.core.plugin.PluginNeteaseApi
import com.lin0721.linmusic.core.plugin.RepositoryPluginNeteaseBackend
import com.lin0721.linmusic.core.plugin.PluginEventDispatcher
import com.lin0721.linmusic.core.plugin.PluginHostApi
import com.lin0721.linmusic.core.plugin.PluginLinks
import com.lin0721.linmusic.core.plugin.PluginLyricsSource
import com.lin0721.linmusic.core.plugin.PluginNotices
import com.lin0721.linmusic.core.plugin.PluginPageHost
import com.lin0721.linmusic.core.plugin.PluginTrackQuery
import com.lin0721.linmusic.core.plugin.PluginRepository
import com.lin0721.linmusic.core.plugin.PluginRuntime
import com.lin0721.linmusic.core.plugin.PluginStore
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.source.AudioSourceProvider
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.source.SourcePreferences
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.core.scope.Scope
import org.koin.dsl.module
import java.io.File

// 插件系统依赖注入，插件目录与 ScriptSandboxFactory 由各端提供
fun pluginModule(directory: Scope.() -> File): Module = module {
    single { PluginStore(directory()) }
    single { PluginNotices() }
    single { PluginConfirmations() }
    single { PluginLinks() }
    single {
        val scope = this
        val backend = RepositoryPluginNeteaseBackend(
            user = { scope.get() },
            player = { scope.get() },
            playback = { scope.get() },
            search = { scope.get() },
            playlists = { scope.get() },
            artists = { scope.get() },
            userPlaylists = { scope.get() },
            likes = { scope.get() },
            create = { scope.get() },
            mutations = { scope.get() },
            libraryListStore = { scope.getOrNull() }
        )
        PluginNeteaseApi(backend, get(), get())
    }
    single {
        val scope = this
        PluginHostApi(
            get(),
            playback = { scope.getOrNull<PlaybackController>() },
            notices = get(),
            netease = get(),
            content = get(),
            confirmations = get(),
            links = get()
        )
    }
    single { PluginRuntime(get(), get(), registry = get()) }
    single { PluginRepository(get(), get(), get(), get(), getOrNull(), notices = get()) }
    single { PluginPageHost(get(), get()) }
    single { PluginCommands(get(), get(), confirmations = get(), content = get(), links = get()) }
    single { PlayerCardSource(get(), get<PluginRepository>().pages) }
    single {
        val scope = this
        PluginEventDispatcher(get(), playback = { scope.getOrNull<PlaybackController>() })
    }
    single<AudioSourceProvider>(named("plugin")) { PluginAudioSourceProvider(get()) }
    single { PluginDownloadSources(get()) }
    single {
        val scope = this
        DownloadUrlResolver(
            official = { id, level -> scope.get<DownloadApi>().getSongDownloadUrl(SongDownloadUrlRequest(id = id, level = level)) },
            fallbackEnabled = { scope.get<SourcePreferences>().fallbackEnabled.first() },
            plugins = scope.get<PluginDownloadSources>()::resolve,
            platformResolver = { trackId, level, kugouMeta, query ->
                val router = scope.getOrNull<PlatformPlaybackRouter>()
                if (router != null && router.supports(trackId.platform)) {
                    val quality = UnifiedAudioQuality.fromCode(level, trackId.platform) ?: UnifiedAudioQuality.EXHIGH
                    router.resolvePlayback(
                        trackId = trackId,
                        preferredQuality = quality,
                        meta = PlaybackTrackMeta(
                            title = query.title,
                            artists = query.artists,
                            albumName = query.album,
                            durationMs = query.durationMs,
                            kugouMeta = kugouMeta
                        )
                    ).getOrNull()
                } else {
                    null
                }
            },
            isPlatformEnabled = { platform ->
                if (platform == MusicPlatform.KUGOU) {
                    scope.getOrNull<SettingsPreferences>()?.kugouPlatformEnabled?.first() ?: true
                } else {
                    true
                }
            },
            playerUrlFallback = { id, level ->
                runCatching {
                    scope.get<PlaybackApi>().getSongUrl(SongUrlRequest(ids = "[$id]", level = level))
                        .takeIf { it.isSuccess }?.data?.firstOrNull()
                }.getOrNull()
            },
            downgradeFallbackEnabled = {
                scope.getOrNull<SettingsPreferences>()?.downloadFallbackHighestQuality?.first() ?: false
            }
        )
    }
    single {
        val scope = this
        PluginLyricsSource(get()) { songId ->
            scope.get<PlaybackRepository>().getSongDetail(songId).first().getOrNull()?.let { track ->
                PluginTrackQuery(songId.toString(), track.name, track.ar.joinToString("/") { it.name }, track.al.name, track.dt, MusicPlatform.NETEASE)
            }
        }
    }
}
