package com.lin0721.linmusic

import com.lin0721.linmusic.feature.settings.ui.PluginConfirmDialog
import com.lin0721.linmusic.core.plugin.LocalPluginCommands
import com.lin0721.linmusic.core.plugin.PluginCommands
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.ui.components.LocalCurrentAccountPlatform
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.feature.settings.ui.AndroidPluginPageUi
import com.lin0721.linmusic.core.plugin.PluginPageHost
import com.lin0721.linmusic.core.plugin.PluginCardContext
import com.lin0721.linmusic.core.plugin.PlayerCardSource
import com.lin0721.linmusic.core.plugin.LocalPluginCards
import com.lin0721.linmusic.core.plugin.PluginRepository
import com.lin0721.linmusic.core.plugin.LocalPlayerLayouts
import android.Manifest
import android.app.UiModeManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.service.quicksettings.TileService
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalUriHandler
import com.lin0721.linmusic.core.preferences.ThemeMode
import com.lin0721.linmusic.core.preferences.ThemeSettings
import com.lin0721.linmusic.core.ui.skin.SkinImageCodec
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.AppLanguage
import com.lin0721.linmusic.core.i18n.LocalStrings
import com.lin0721.linmusic.core.ui.font.FontRepository
import com.lin0721.linmusic.core.ui.font.FontRole
import java.util.Locale
import com.lin0721.linmusic.core.ui.skin.SkinRepository
import com.lin0721.linmusic.core.ui.skin.ActiveSkin
import com.lin0721.linmusic.core.ui.skin.withBackdrop
import com.lin0721.linmusic.core.ui.theme.LocalSkinBackdrop
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaPalette
import com.lin0721.linmusic.core.ui.theme.ThemeRevealHost
import com.lin0721.linmusic.feature.recognition.service.ACTION_OPEN_RECOGNITION_RESULT
import com.lin0721.linmusic.feature.recognition.service.PlaybackRecognitionState
import com.lin0721.linmusic.feature.recognition.service.RecognitionTileService
import com.lin0721.linmusic.core.deeplink.NeteaseLink
import com.lin0721.linmusic.core.deeplink.ClipboardLink
import com.lin0721.linmusic.core.deeplink.SongLinkRequests
import android.content.ClipboardManager
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.feature.onboarding.OnboardingScreen
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.lin0721.linmusic.core.player.ACTION_OPEN_PLAYER_PAGE
import com.lin0721.linmusic.core.player.ACTION_OPEN_SLEEP_TIMER_FROM_NOTIFICATION
import com.lin0721.linmusic.core.player.PlayerPageRequests
import com.lin0721.linmusic.core.player.FloatingLyricService
import com.lin0721.linmusic.core.player.SleepTimerRequests
import com.lin0721.linmusic.core.player.floatinglyric.ACTION_OPEN_LYRIC_SETTINGS
import com.lin0721.linmusic.core.player.floatinglyric.FloatingLyricRequests
import com.lin0721.linmusic.core.preferences.SettingsPreferences
import com.lin0721.linmusic.core.preferences.UiScale
import com.lin0721.linmusic.core.ui.back.LocalPredictiveBackEnabled
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaTheme
import com.lin0721.linmusic.core.ui.theme.UiMotion
import com.lin0721.linmusic.core.ui.theme.scaledBy
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {

    private val settingsPreferences: SettingsPreferences by inject()
    private val skinRepository: SkinRepository by inject()
    private val fontRepository: FontRepository by inject()
    private val pluginRepository: PluginRepository by inject()
    private val playerCardSource: PlayerCardSource by inject()
    private val pluginPageHost: PluginPageHost by inject()
    private val pluginCommands: PluginCommands by inject()
    private val skinImageCodec: SkinImageCodec by inject()
    private val playbackRecognitionState: PlaybackRecognitionState by inject()
    private val floatingLyricRequests: FloatingLyricRequests by inject()
    private val sleepTimerRequests: SleepTimerRequests by inject()
    private val playerPageRequests: PlayerPageRequests by inject()
    private val songLinkRequests: SongLinkRequests by inject()
    private val userPreferences: UserPreferences by inject()

    // 仅在 onStart 后重新获得窗口焦点时查剪贴板，避免弹窗/输入法关闭反复读取
    private var checkClipboardOnNextFocus = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // 本次创建时已应用的缩放百分比；偏好里的值与它不一致就重建界面
    private var appliedUiScalePercent = UiScale.DEFAULT_PERCENT

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // Activity 创建时 Koin 已由 Application 启动；读取失败按不缩放处理
        appliedUiScalePercent = runCatching {
            runBlocking { GlobalContext.get().get<SettingsPreferences>().uiScalePercent.first() }
        }.getOrDefault(UiScale.DEFAULT_PERCENT)
        val factor = UiScale.toFactor(appliedUiScalePercent)
        if (factor != 1f) applyOverrideConfiguration(newBase.resources.configuration.scaledBy(factor))
    }

    // 覆盖配置里的 dp 尺寸是创建时的快照，旋转等配置变化后会过期，重建以按新配置重新换算
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val systemTag = newConfig.locales.get(0)?.toLanguageTag() ?: Locale.getDefault().toLanguageTag()
        lifecycleScope.launch {
            val language = runCatching { settingsPreferences.appLanguage.first() }.getOrDefault(AppLanguage.SYSTEM)
            AppI18n.update(language, systemTag)
        }
        if (appliedUiScalePercent != UiScale.DEFAULT_PERCENT) recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 开启宽色域，提升暗部与渐变渲染位深
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.colorMode = ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT
        }
        applySystemBarStyle(isDark = true)
        requestNotificationPermissionIfNeeded()
        handleLaunchIntent(intent)

        // 监听悬浮歌词开关
        lifecycleScope.launch {
            settingsPreferences.showDesktopLrc.collectLatest { enabled ->
                if (enabled) {
                    startFloatingLyricOrRequestPermission()
                } else {
                    stopService(Intent(this@MainActivity, FloatingLyricService::class.java))
                }
            }
        }

        // 设置页松手后写入新缩放，重建界面让它落到 Activity 配置上
        lifecycleScope.launch {
            settingsPreferences.uiScalePercent.collect { percent ->
                if (percent != appliedUiScalePercent) recreate()
            }
        }

        // 应用内深浅模式同步给系统，冷启动时系统启动页据此取 values / values-night
        lifecycleScope.launch {
            settingsPreferences.themeSettings.map { it.mode }.distinctUntilChanged().collect(::syncSystemNightMode)
        }

        // 首帧即按已存主题渲染，避免先以深色绘制再跳变
        val initialThemeSettings = runCatching {
            runBlocking { settingsPreferences.themeSettings.first() }
        }.getOrDefault(ThemeSettings())
        val initialSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val initialDark = initialThemeSettings.mode.isDark(initialSystemDark)
        skinRepository.updateSystemDark(initialSystemDark)
        val initialSkin = runCatching { runBlocking { skinRepository.load(initialThemeSettings.skinId(initialDark), initialDark) } }.getOrNull()

        setContent {
            val currentStrings by AppI18n.stringsFlow.collectAsState()
            val themeSettings by settingsPreferences.themeSettings.collectAsState(initial = initialThemeSettings)
            val onboardingCompleted by remember {
                userPreferences.onboardingCompleted.map<Boolean, Boolean?> { it }
            }.collectAsState(initial = null)
            val systemDark = isSystemInDarkTheme()
            LaunchedEffect(systemDark) { skinRepository.updateSystemDark(systemDark) }
            val activeSkinFlow = remember { skinRepository.activeSkin.withBackdrop(skinImageCodec) }
            val activeSkin by activeSkinFlow.collectAsState(initial = ActiveSkin(initialSkin, null))
            val uiAnimationsEnabled by settingsPreferences.uiAnimationsEnabled.collectAsState(initial = true)
            val predictiveBackEnabled by settingsPreferences.predictiveBackEnabled.collectAsState(initial = false)
            val isPredictiveBackEnabled = predictiveBackEnabled && uiAnimationsEnabled && Build.VERSION.SDK_INT >= 34
            val uiMotion = remember { UiMotion() }
            LaunchedEffect(uiAnimationsEnabled) { uiMotion.enabled = uiAnimationsEnabled }
            val currentAccountPlatform by userPreferences.currentPlatform.collectAsState(initial = MusicPlatform.NETEASE)
            val pluginLayouts by pluginRepository.layouts.collectAsState()
            val resolvedFonts by fontRepository.resolvedFonts.collectAsState()
            val pluginCards = remember { PluginCardContext(playerCardSource, pluginPageHost, AndroidPluginPageUi) }
            LaunchedEffect(Unit) { pluginCommands.notices.messages.collect(ToastManager::showToast) }
            LaunchedEffect(Unit) {
                fontRepository.fallbackEvents.collect { event ->
                    val strings = AppI18n.current
                    val roleLabel = when (event.role) {
                        FontRole.GLOBAL -> strings.settings.fontRoleGlobal
                        FontRole.TITLE -> strings.settings.fontRoleTitle
                        FontRole.LYRICS -> strings.settings.fontRoleLyrics
                        FontRole.NUMBERS -> strings.settings.fontRoleNumbers
                    }
                    ToastManager.showToast(
                        strings.common.fontFallbackToast(roleLabel, event.fontName ?: event.fontId, event.reason)
                    )
                }
            }
            val uriHandler = LocalUriHandler.current
            LaunchedEffect(Unit) {
                pluginCommands.links.opens.collect { url ->
                    runCatching { uriHandler.openUri(url) }.onFailure {
                        ToastManager.showToast(AppI18n.current.common.cannotOpenBrowser)
                    }
                }
            }
            CompositionLocalProvider(
                LocalStrings provides currentStrings,
                LocalCurrentAccountPlatform provides currentAccountPlatform,
                LocalUiMotion provides uiMotion,
                LocalPredictiveBackEnabled provides isPredictiveBackEnabled,
                LocalPlayerLayouts provides pluginLayouts.specs,
                LocalPluginCards provides pluginCards,
                LocalPluginCommands provides pluginCommands
            ) {
                MelodiaTheme(themeSettings, activeSkin.skin, activeSkin.backdrop, resolvedFonts) {
                    val palette = LocalMelodiaPalette.current
                    // 系统栏图标与窗口底色随主题深浅切换
                    LaunchedEffect(palette.isDark, palette.pane) {
                        applySystemBarStyle(palette.isDark)
                        window.setBackgroundDrawable(ColorDrawable(palette.pane.toArgb()))
                    }
                    ThemeRevealHost(themeKey = palette to LocalSkinBackdrop.current, enabled = uiMotion.enabled) {
                        // 首次启动页走完前不进主界面；偏好未读出时先铺黑底
                        when (onboardingCompleted) {
                            true -> MelodiaApp()
                            false -> OnboardingScreen()
                            null -> Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black))
                        }
                    }
                    PluginConfirmDialog(pluginCommands.confirmations)
                }
            }
        }
    }

    private fun applySystemBarStyle(isDark: Boolean) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (isDark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onStart() {
        super.onStart()
        checkClipboardOnNextFocus = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    // 识曲结果通知、快捷设置磁贴长按、悬浮歌词设置、通知栏定时关闭按钮与桌面小组件拉起：交给界面层打开对应页面
    private fun handleLaunchIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_OPEN_RECOGNITION_RESULT -> playbackRecognitionState.requestOpenResult()
            TileService.ACTION_QS_TILE_PREFERENCES -> handleTilePreferencesIntent(intent)
            ACTION_OPEN_LYRIC_SETTINGS -> floatingLyricRequests.requestOpenSettings()
            ACTION_OPEN_SLEEP_TIMER_FROM_NOTIFICATION -> sleepTimerRequests.requestOpenTimer()
            ACTION_OPEN_PLAYER_PAGE -> playerPageRequests.requestOpenPlayer()
            Intent.ACTION_VIEW, Intent.ACTION_SEND -> handleSongLink(intent)
        }
    }

    private fun handleTilePreferencesIntent(intent: Intent) {
        val component = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_COMPONENT_NAME)
        }
        val matchesTile = component == null ||
            (component.packageName == packageName && component.className == RecognitionTileService::class.java.name)
        if (matchesTile) {
            playbackRecognitionState.requestOpenPage()
        }
    }

    // 浏览器点开网易云链接、或别的应用把分享文案发进来：认出目标交给界面层
    private fun handleSongLink(intent: Intent) {
        val text = if (intent.action == Intent.ACTION_SEND) {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            intent.dataString
        }
        NeteaseLink.target(text)?.let { target ->
            if (!text.isNullOrBlank()) {
                songLinkRequests.markSelfHandled(text)
                lifecycleScope.launch { settingsPreferences.setLastHandledClipboardLink(text) }
            }
            songLinkRequests.request(target)
            return
        }
        val shortLink = NeteaseLink.shortLink(text)
        if (shortLink == null) {
            ToastManager.showToast(AppI18n.current.common.unsupportedOrExpiredLink)
            return
        }
        lifecycleScope.launch {
            val target = NeteaseLink.resolve(shortLink)
            if (target != null) {
                if (!text.isNullOrBlank()) {
                    songLinkRequests.markSelfHandled(text)
                    settingsPreferences.setLastHandledClipboardLink(text)
                }
                songLinkRequests.request(target)
            } else {
                ToastManager.showToast(AppI18n.current.common.unsupportedOrExpiredLink)
            }
        }
    }

    // 复制链接再点图标进来时系统不会给 Intent，只能读剪贴板兜一次
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Android 10 起剪贴板只对有焦点的应用开放，仅在切回前台后拿回焦点时读取一次
        if (hasFocus && checkClipboardOnNextFocus) {
            checkClipboardOnNextFocus = false
            promptClipboardLink()
        }
    }

    private fun promptClipboardLink() {
        val clipboard = getSystemService(ClipboardManager::class.java) ?: return
        if (!clipboard.hasPrimaryClip()) return
        val description = clipboard.primaryClipDescription
        if (description != null && !description.hasMimeType("text/*")) return

        lifecycleScope.launch {
            if (!settingsPreferences.clipboardLinkEnabled.first()) return@launch
            val text = clipboard.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(this@MainActivity)
                ?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: return@launch

            if (songLinkRequests.isRecentlyHandled(text) ||
                text == settingsPreferences.lastHandledClipboardLink.first()
            ) {
                return@launch
            }

            val direct = NeteaseLink.target(text)
            val shortLink = if (direct == null) NeteaseLink.shortLink(text) else null
            if (direct == null && shortLink == null) return@launch

            if (direct != null) {
                songLinkRequests.offerClipboard(ClipboardLink(direct, text))
                settingsPreferences.setLastHandledClipboardLink(text)
                return@launch
            }

            // 短链解析成功后再标记为已处理，避免弱网/断网失败被永久跳过
            val target = NeteaseLink.resolve(shortLink!!) ?: return@launch
            songLinkRequests.offerClipboard(ClipboardLink(target, text))
            settingsPreferences.setLastHandledClipboardLink(text)
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val enabled = settingsPreferences.showDesktopLrc.first()
            if (enabled && android.provider.Settings.canDrawOverlays(this@MainActivity)) {
                startService(Intent(this@MainActivity, FloatingLyricService::class.java))
            }
        }
    }

    // 应用级夜间模式 API 31 起才有，更低版本启动页只能跟随系统
    private fun syncSystemNightMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val uiModeManager = getSystemService(UiModeManager::class.java) ?: return
        val nightMode = when (mode) {
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
        }
        runCatching { uiModeManager.setApplicationNightMode(nightMode) }
    }

    // Android 13+ 需要运行时授权才能显示系统通知
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // 有悬浮窗权限则直接启动桌面歌词，否则需要前往系统设置授权
    private fun startFloatingLyricOrRequestPermission() {
        if (android.provider.Settings.canDrawOverlays(this)) {
            startService(Intent(this, FloatingLyricService::class.java))
            return
        }
        android.widget.Toast.makeText(
            this,
            AppI18n.current.common.overlayPermissionRequiredForDesktopLyric,
            android.widget.Toast.LENGTH_LONG
        ).show()
        startActivity(
            Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")
            )
        )
    }
}

