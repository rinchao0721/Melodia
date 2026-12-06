package com.lin0721.linmusic.core.plugin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

private const val TAG = "PluginSettings"

sealed interface PluginImportStep {
    data object Idle : PluginImportStep
    data object Working : PluginImportStep

    // existing 为已安装的同 id 插件，此时确认即升级；unreviewed 表示来自自定义目录
    data class Preview(val staged: StagedPlugin, val existing: InstalledPlugin?, val unreviewed: Boolean = false) : PluginImportStep {
        // 升级时比已确认的多出来的权限，需要重点提示
        val newPermissions: Set<PluginPermission>
            get() = existing?.let { old -> staged.manifest.permissions.filterTo(LinkedHashSet()) { it.key !in old.state.granted } }
                ?: staged.manifest.permissions
    }

    data class Failed(val message: String) : PluginImportStep
}

// 双端插件设置共用的流程：导入先解包预览权限，确认后安装并启用；取消时清理临时目录
@Stable
class PluginSettingsController(
    private val repository: PluginRepository,
    private val scope: CoroutineScope
) {
    val installed: StateFlow<List<InstalledPlugin>> = repository.installed
    val status: StateFlow<Map<String, PluginRuntimeStatus>> = repository.status
    val layouts: StateFlow<PlayerLayoutState> = repository.layouts
    val pages: StateFlow<List<ActivePluginPage>> = repository.pages

    var step: PluginImportStep by mutableStateOf(PluginImportStep.Idle)
        private set

    // 导出等操作的结果提示；null 表示无提示
    var message: String? by mutableStateOf(null)
        private set

    fun refresh() {
        scope.launch { repository.refresh() }
    }

    val backdrops: StateFlow<BackdropState> = repository.backdrops

    fun chooseBackdrop(choice: String?) {
        scope.launch { repository.chooseBackdrop(choice) }
    }

    val nativeSupported: Boolean = repository.nativeSupported
    val nativeAllowed: StateFlow<Boolean> = repository.nativeAllowed

    fun setNativeAllowed(allowed: Boolean) {
        scope.launch { repository.setNativeAllowed(allowed) }
    }

    // open 在 IO 线程调用，返回 null 视为用户取消；sourceName 在 open 成功后读取
    fun import(sourceName: () -> String? = { null }, open: suspend () -> InputStream?) {
        if (step == PluginImportStep.Working) return
        scope.launch {
            step = PluginImportStep.Working
            val input = try {
                withContext(Dispatchers.IO) { open() }
            } catch (e: IOException) {
                AppLogger.w(TAG, "打开插件文件失败", e)
                step = PluginImportStep.Failed(AppI18n.current.settingsDetail.plugins.ctrlOpenFileFailed)
                return@launch
            } catch (e: SecurityException) {
                AppLogger.w(TAG, "没有读取插件文件的权限", e)
                step = PluginImportStep.Failed(AppI18n.current.settingsDetail.plugins.ctrlNoReadPermission)
                return@launch
            }
            if (input == null) {
                step = PluginImportStep.Idle
                return@launch
            }
            step = when (val result = repository.stage(input, sourceName())) {
                is PluginStageResult.Failure -> PluginImportStep.Failed(result.reason)
                is PluginStageResult.Success -> PluginImportStep.Preview(
                    result.staged,
                    repository.installedVersion(result.staged.manifest.id)
                )
            }
        }
    }

    val catalog: StateFlow<PluginCatalogState> = repository.catalog.state

    // 下载进度 0–1，没有在下载时为 null
    var downloadProgress: Float? by mutableStateOf(null)
        private set

    // 正在从目录下载的插件 id
    var downloadingId: String? by mutableStateOf(null)
        private set

    fun loadCatalog() {
        scope.launch { repository.catalog.load() }
    }

    fun setCatalogUrl(url: String?) {
        scope.launch { repository.catalog.setUrl(url)?.let { message = it } }
    }

    fun installFromCatalog(entry: PluginCatalogEntry) {
        if (step == PluginImportStep.Working) return
        if (entry.isNative && !repository.nativeAllowed.value) {
            step = PluginImportStep.Failed(AppI18n.current.settingsDetail.plugins.ctrlNativeNotEnabled)
            return
        }
        scope.launch {
            step = PluginImportStep.Working
            val unreviewed = repository.catalog.isCustom()
            downloadProgress = 0f
            downloadingId = entry.id
            val file = try {
                repository.catalog.download(entry) { done -> downloadProgress = done.toFloat() / entry.download.size }
            } catch (e: PluginCatalogException) {
                step = PluginImportStep.Failed(e.message.orEmpty())
                return@launch
            } finally {
                downloadProgress = null
                downloadingId = null
            }
            val result = try {
                repository.stage(withContext(Dispatchers.IO) { file.inputStream() }, entry.download.url.substringAfterLast('/'))
            } catch (e: IOException) {
                AppLogger.w(TAG, "打开下载的插件包失败", e)
                PluginStageResult.Failure(AppI18n.current.settingsDetail.plugins.ctrlReadDownloadedFailed)
            } finally {
                withContext(Dispatchers.IO) { file.delete() }
            }
            step = when (result) {
                is PluginStageResult.Failure -> PluginImportStep.Failed(result.reason)
                is PluginStageResult.Success -> {
                    val mismatch = pluginCatalogMismatch(entry, result.staged.manifest)
                    if (mismatch != null) {
                        repository.discard(result.staged)
                        PluginImportStep.Failed(mismatch)
                    } else {
                        PluginImportStep.Preview(result.staged, repository.installedVersion(entry.id), unreviewed)
                    }
                }
            }
        }
    }

    fun rollback(plugin: InstalledPlugin) {
        scope.launch {
            val restored = repository.rollback(plugin.id)
            val p = AppI18n.current.settingsDetail.plugins
            val restart = if (restored?.manifest?.kind == PluginKind.NATIVE) p.ctrlRollbackRestartSuffix else ""
            message = if (restored != null) {
                p.ctrlRolledBack(restored.manifest?.version ?: plugin.previousVersion.orEmpty(), restart)
            } else {
                p.ctrlRollbackFailed
            }
        }
    }

    fun confirmImport() {
        val preview = step as? PluginImportStep.Preview ?: return
        scope.launch {
            step = PluginImportStep.Working
            val plugin = repository.install(preview.staged)
            val p = AppI18n.current.settingsDetail.plugins
            if (plugin == null) {
                step = PluginImportStep.Failed(p.ctrlInstallFailed)
            } else {
                step = PluginImportStep.Idle
                val restart = if (plugin.manifest?.kind == PluginKind.NATIVE) p.ctrlRollbackRestartSuffix else ""
                message = if (preview.existing != null) {
                    p.ctrlUpgraded(plugin.name, restart)
                } else {
                    p.ctrlInstalled(plugin.name, restart)
                }
            }
        }
    }

    fun cancelImport() {
        val preview = step as? PluginImportStep.Preview
        step = PluginImportStep.Idle
        if (preview != null) scope.launch { repository.discard(preview.staged) }
    }

    fun dismissFailure() {
        if (step is PluginImportStep.Failed) step = PluginImportStep.Idle
    }

    fun setEnabled(id: String, enabled: Boolean) {
        scope.launch { repository.setEnabled(id, enabled) }
    }

    fun delete(id: String) {
        scope.launch { repository.delete(id) }
    }

    fun chooseLayout(area: PlayerLayoutArea, choice: String?) {
        scope.launch { repository.chooseLayout(area, choice) }
    }

    // open 在 IO 线程调用，返回 null 视为用户取消
    fun export(plugin: InstalledPlugin, open: suspend () -> OutputStream?) {
        scope.launch {
            val p = AppI18n.current.settingsDetail.plugins
            val output = try {
                withContext(Dispatchers.IO) { open() }
            } catch (e: IOException) {
                AppLogger.w(TAG, "创建导出文件失败", e)
                null.also { message = p.ctrlWriteLocationFailed }
            } catch (e: SecurityException) {
                AppLogger.w(TAG, "没有写入导出文件的权限", e)
                null.also { message = p.ctrlNoWritePermission }
            } ?: return@launch
            message = if (repository.export(plugin.id, output)) p.ctrlExported(plugin.name) else p.ctrlExportFailed
        }
    }

    fun dismissMessage() {
        message = null
    }
}

@Composable
fun rememberPluginSettingsController(repository: PluginRepository): PluginSettingsController {
    val scope = rememberCoroutineScope()
    return remember(repository, scope) { PluginSettingsController(repository, scope) }
}

fun pluginExportFileName(plugin: InstalledPlugin): String = "${plugin.id}.$PLUGIN_FILE_EXTENSION"

// 导入预览里的高风险提示
fun pluginRiskWarning(manifest: PluginManifest): String? = when {
    manifest.kind == PluginKind.NATIVE -> AppI18n.current.settingsDetail.plugins.ctrlRiskNative
    PluginPermission.NETEASE_WRITE in manifest.permissions -> AppI18n.current.settingsDetail.plugins.ctrlRiskNeteaseWrite
    else -> null
}

// 列表与预览里的能力摘要
fun pluginFeatureSummary(manifest: PluginManifest): String {
    val contributes = manifest.contributes
    val p = AppI18n.current.settingsDetail.plugins
    return buildList {
        if (contributes.playerLayouts.isNotEmpty()) add(p.featPlayerLayouts(contributes.playerLayouts.size))
        if (contributes.pages.isNotEmpty()) add(p.featPages(contributes.pages.size))
        if (contributes.audioSources.isNotEmpty()) add(p.featAudioSources(contributes.audioSources.size))
        if (contributes.lyricsSources.isNotEmpty()) add(p.featLyricsSources(contributes.lyricsSources.size))
        if (contributes.events.isNotEmpty()) add(p.featEvents)
        if (contributes.commands.isNotEmpty()) add(p.featCommands(contributes.commands.size))
        if (contributes.settings.isNotEmpty()) add(p.featSettings(contributes.settings.size))
        if (contributes.contentSources.isNotEmpty()) add(p.featContentSources(contributes.contentSources.size))
        if (contributes.downloadSources.isNotEmpty()) add(p.featDownloadSources(contributes.downloadSources.size))
        if (contributes.backdrops.isNotEmpty()) add(p.featBackdrops(contributes.backdrops.size))
    }.joinToString(AppI18n.current.settings.listSeparator)
}


data class PluginStatusLine(val text: String, val isError: Boolean)

// 插件列表里的状态说明
fun pluginStatusLine(plugin: InstalledPlugin, status: PluginRuntimeStatus?): PluginStatusLine {
    val manifest = plugin.manifest
    val p = AppI18n.current.settingsDetail.plugins
    return when {
        manifest == null || plugin.loadError != null ->
            PluginStatusLine(p.statusLoadFailed(plugin.loadError ?: p.statusInvalidManifest), true)
        plugin.missingPermissions.isNotEmpty() -> PluginStatusLine(p.statusMissingPermissions, true)
        !plugin.state.enabled -> PluginStatusLine(plugin.state.disabledReason ?: p.statusDisabledDefault, plugin.state.disabledReason != null)
        manifest.kind == PluginKind.NATIVE && status == null -> PluginStatusLine(p.statusRestartRequired, false)
        manifest.kind == PluginKind.SANDBOX && !manifest.contributes.needsScript -> PluginStatusLine(p.statusEnabled, false)
        status?.running == true && status.lastError != null -> PluginStatusLine(p.statusRunningError(status.lastError), true)
        status?.running == true -> PluginStatusLine(p.statusRunning, false)
        status?.lastError != null -> PluginStatusLine(status.lastError, true)
        else -> PluginStatusLine(p.statusStarting, false)
    }
}

// 布局来源选项；choice 为 null 表示自动选最近启用的插件
data class PlayerLayoutOption(val choice: String?, val label: String)

fun backdropOptions(state: BackdropState): List<PlayerLayoutOption> {
    val p = AppI18n.current.settingsDetail.plugins
    return listOf(PlayerLayoutOption(null, p.layoutAutoOption), PlayerLayoutOption(LAYOUT_CHOICE_DEFAULT, p.layoutDisabledOption)) +
        state.candidates.map { PlayerLayoutOption(it.key, "${it.pluginName} · ${it.entry.name}") }
}

fun currentBackdropOption(state: BackdropState): PlayerLayoutOption {
    val options = backdropOptions(state)
    return options.firstOrNull { it.choice != null && it.choice == state.choice } ?: options.first()
}

// 本端有插件布局候选的区域，platformPrefix 为 android. 或 desktop.
fun layoutAreasWithCandidates(state: PlayerLayoutState, platformPrefix: String): List<PlayerLayoutArea> =
    PlayerLayoutArea.entries.filter { it.key.startsWith(platformPrefix) && !state.candidates[it].isNullOrEmpty() }

fun playerLayoutOptions(area: PlayerLayoutArea, state: PlayerLayoutState): List<PlayerLayoutOption> {
    val p = AppI18n.current.settingsDetail.plugins
    return listOf(PlayerLayoutOption(null, p.layoutAutoOption), PlayerLayoutOption(LAYOUT_CHOICE_DEFAULT, p.layoutBuiltinOption)) +
        state.candidates[area].orEmpty().map { PlayerLayoutOption(it.id, it.name) }
}

fun currentPlayerLayoutOption(area: PlayerLayoutArea, state: PlayerLayoutState): PlayerLayoutOption {
    val options = playerLayoutOptions(area, state)
    return options.firstOrNull { it.choice != null && it.choice == state.choices[area] } ?: options.first()
}

fun playerLayoutSummary(area: PlayerLayoutArea, state: PlayerLayoutState): String {
    val p = AppI18n.current.settingsDetail.plugins
    return state.active[area]?.let { p.activePluginLayout(it.pluginName) } ?: p.activeBuiltinLayout
}
