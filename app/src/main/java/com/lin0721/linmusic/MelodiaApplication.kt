package com.lin0721.linmusic

import android.app.Application
import android.app.NotificationManager
import android.content.ComponentCallbacks2
import androidx.work.Configuration
import androidx.work.WorkManager
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.lin0721.linmusic.core.download.DownloadWorkerFactory
import com.lin0721.linmusic.core.AppEnvironment
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.log.CrashHandler
import com.lin0721.linmusic.core.log.init
import com.lin0721.linmusic.core.lanlink.AndroidLanNetworkMonitor
import com.lin0721.linmusic.core.lanlink.LanLinkAndroidClient
import com.lin0721.linmusic.core.lanlink.LanLinkPreferences
import com.lin0721.linmusic.core.lanlink.LanLinkRemoteCoordinator
import com.lin0721.linmusic.core.player.LanLinkMediaRouteCoordinator
import com.lin0721.linmusic.core.player.MelodiaPlaybackService
import com.lin0721.linmusic.core.player.PlayerManager
import com.lin0721.linmusic.core.player.ffmpeg.FfmpegComponentManager
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.update.UpdateChecker
import com.lin0721.linmusic.core.vehicle.LeapmotorMediaClaim
import com.lin0721.linmusic.core.vehicle.LeapmotorSteeringControl
import com.lin0721.linmusic.core.widget.WidgetAvailabilityController
import com.lin0721.linmusic.di.widgetModule
import com.lin0721.linmusic.di.downloadModule
import com.lin0721.linmusic.di.kugouModule
import com.lin0721.linmusic.di.localModule
import com.lin0721.linmusic.di.localMusicModule
import com.lin0721.linmusic.di.lxPluginModule
import com.lin0721.linmusic.di.listenTogetherModule
import com.lin0721.linmusic.di.networkModule
import com.lin0721.linmusic.di.playerModule
import com.lin0721.linmusic.di.pluginModule
import com.lin0721.linmusic.di.recognitionModule
import com.lin0721.linmusic.di.repositoryModule
import com.lin0721.linmusic.di.sourceModule
import com.lin0721.linmusic.core.source.LxPluginManager
import com.lin0721.linmusic.core.plugin.PluginHostInfo
import com.lin0721.linmusic.core.plugin.PluginRepository
import com.lin0721.linmusic.di.updateModule
import com.lin0721.linmusic.di.viewModelModule
import com.lin0721.linmusic.feature.source.plugin.LxPluginEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import okio.Path.Companion.toOkioPath
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.android.ext.android.inject
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import java.io.File

class MelodiaApplication : Application() {

    private val updateChecker: UpdateChecker by inject()
    private val downloadWorkerFactory: DownloadWorkerFactory by inject()
    private val localPlayerManager = inject<PlayerManager>()
    private val settingsPreferences: SettingsPreferences by inject()
    private val lxPluginEngine: LxPluginEngine by inject()
    private val lanLinkAndroidClient: LanLinkAndroidClient by inject()
    private val lanLinkPreferences: LanLinkPreferences by inject()
    private val androidLanNetworkMonitor: AndroidLanNetworkMonitor by inject()
    private val remoteCoordinator: LanLinkRemoteCoordinator by inject()
    private val mediaRouteCoordinator: LanLinkMediaRouteCoordinator by inject()
    private val dlnaCastManager: com.lin0721.linmusic.core.dlna.DlnaCastManager by inject()
    private val widgetAvailabilityController: WidgetAvailabilityController by inject()

    override fun onCreate() {
        super.onCreate()
        // 尽早初始化，覆盖 Koin/Coil 启动阶段的崩溃与日志
        AppEnvironment.isDebug = BuildConfig.DEBUG
        AppLogger.init(this)
        CrashHandler.init(this)
        androidx.media3.decoder.ffmpeg.FfmpegLibrary.setLibraryPath(
            FfmpegComponentManager.defaultLibraryFile(this).absolutePath
        )

        val imageLoader = ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(this, 0.10)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizePercent(0.02)
                    .build()
            }
            .decoderCoroutineContext(Dispatchers.IO.limitedParallelism(4))
            .fetcherCoroutineContext(Dispatchers.IO.limitedParallelism(8))
            .crossfade(true)
            .build()
        SingletonImageLoader.setSafe { imageLoader }
        // 在后台线程强制触发 DiskLruCache.initialize()，避免首次图片加载时锁竞争
        Thread { imageLoader.diskCache }.start()

        PluginHostInfo.appVersion = BuildConfig.VERSION_NAME.takeUnless { BuildConfig.DEBUG }
        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.ERROR)
            androidContext(this@MelodiaApplication)
            modules(
                networkModule, localModule, repositoryModule, kugouModule, sourceModule, lxPluginModule, viewModelModule, playerModule,
                updateModule(BuildConfig.VERSION_CODE), downloadModule, localMusicModule, recognitionModule,
                pluginModule { File(androidContext().filesDir, "plugins") },
                listenTogetherModule(Dispatchers.Main), widgetModule
            )
        }

        // 异步预加载已保存启用的 LX 音源插件
        val lxPluginManager: LxPluginManager by inject()
        CoroutineScope(Dispatchers.IO).launch {
            lxPluginManager.warmUp()
        }

        // 异步拉起已启用的插件
        val pluginRepository: PluginRepository by inject()
        CoroutineScope(Dispatchers.IO).launch {
            pluginRepository.warmUp()
        }

        // 初始化 WorkManager 并注入自定义 WorkerFactory
        WorkManager.initialize(
            this,
            Configuration.Builder()
                .setWorkerFactory(downloadWorkerFactory)
                .build()
        )

        // 依赖 WorkManager，须在其初始化之后
        widgetAvailabilityController.start()

        // 零跑车机方向盘：必须进程级注册，任何入口启动都要生效
        val mediaClaim = LeapmotorMediaClaim(this, localPlayerManager, settingsPreferences)
        mediaClaim.start()
        LeapmotorSteeringControl(this, localPlayerManager, onKeyReceived = mediaClaim::publishNow).register()

        // 延迟几秒后台检查更新，避开启动关键路径；进程生命周期内只检查这一次
        CoroutineScope(Dispatchers.IO).launch {
            launch { updateChecker.messages.collect(ToastManager::showToast) }
            delay(3000)
            updateChecker.checkForUpdate(manual = false)
        }
        // 启动局域网联动客户端、Wi-Fi 监听、双向遥控协调器与系统输出路由协调器（开关关闭时保持静默）
        lanLinkAndroidClient.start()
        androidLanNetworkMonitor.start()
        remoteCoordinator.start()
        mediaRouteCoordinator.start()
        CoroutineScope(Dispatchers.IO).launch {
            launch { lanLinkAndroidClient.messages.collect(ToastManager::showToast) }
            launch { remoteCoordinator.messages.collect(ToastManager::showToast) }
            launch { dlnaCastManager.messages.collect(ToastManager::showToast) }
            launch {
                remoteCoordinator.activeTarget.collect { target ->
                    if (target is com.lin0721.linmusic.core.lanlink.PlaybackTarget.Remote &&
                        dlnaCastManager.target.value is com.lin0721.linmusic.core.dlna.DlnaCastManager.CastTarget.Dlna
                    ) {
                        dlnaCastManager.stopCasting()
                    }
                }
            }
            launch {
                combine(
                    settingsPreferences.lanLinkEnabled,
                    settingsPreferences.lanLinkBackgroundKeepalive,
                    lanLinkPreferences.pairedDevices
                ) { on, keepalive, paired ->
                    on && keepalive && paired.isNotEmpty()
                }.distinctUntilChanged().collect { shouldWake ->
                    if (shouldWake) {
                        MelodiaPlaybackService.wakeForLanLink(this@MelodiaApplication)
                    }
                }
            }
            launch {
                combine(
                    lanLinkAndroidClient.enabled,
                    settingsPreferences.lanLinkBackgroundKeepalive,
                    lanLinkAndroidClient.connectedDevice
                ) { enabled, keepalive, peer ->
                    enabled && keepalive && peer != null
                }.distinctUntilChanged().collect { connected ->
                    if (connected) {
                        MelodiaPlaybackService.startForLanLinkKeepalive(this@MelodiaApplication)
                    }
                }
            }
        }
        // 旧版内置下载遗留的更新通知渠道
        getSystemService(NotificationManager::class.java)?.deleteNotificationChannel(LEGACY_UPDATE_CHANNEL_ID)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN || level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching { SingletonImageLoader.get(this).memoryCache?.clear() }
            runCatching { lxPluginEngine.trimIdleSandboxes() }
        }
    }

    private companion object {
        const val LEGACY_UPDATE_CHANNEL_ID = "app_update"
    }
}
