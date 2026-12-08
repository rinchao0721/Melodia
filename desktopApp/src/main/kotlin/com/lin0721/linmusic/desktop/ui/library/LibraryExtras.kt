package com.lin0721.linmusic.desktop.ui.library

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.icons.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.DpOffset
import com.lin0721.linmusic.desktop.data.cloud.CloudLibraryState
import com.lin0721.linmusic.desktop.ui.cloud.CloudMusicActions
import com.lin0721.linmusic.desktop.ui.cloud.uploadFilesFromPicker
import com.lin0721.linmusic.desktop.ui.cloud.uploadFolderFromPicker
import com.lin0721.linmusic.desktop.ui.components.DesktopMenu
import com.lin0721.linmusic.desktop.ui.components.MenuDivider
import com.lin0721.linmusic.desktop.ui.components.MenuItem
import com.lin0721.linmusic.desktop.ui.local.LocalMusicActions
import com.lin0721.linmusic.desktop.ui.shell.LocalDesktopNavigator
import com.lin0721.linmusic.feature.cloud.domain.formatFileSize
import com.lin0721.linmusic.feature.library.ui.LibraryItem
import com.lin0721.linmusic.feature.library.ui.LibraryItemType
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Play
import com.lin0721.linmusic.core.ui.icons.Queue
import com.lin0721.linmusic.core.ui.icons.Refresh
import com.lin0721.linmusic.core.ui.icons.Upload

// 桌面端独有的音乐库胶囊，选中时共享筛选为空
enum class LibraryExtraFilter { LOCAL, CLOUD }

internal val CLOUD_FILTER_LABEL: String get() = AppI18n.current.desktop.shortcutCloud
internal const val CLOUD_ITEM_ID = "cloud:"
internal val CLOUD_TITLE: String get() = AppI18n.current.nav.tabCloud

// 音乐库侧栏里的本地歌单与云盘入口：胶囊选中态、打开与播放；按需懒取动作对象以避免首帧主线程初始化
@Stable
class LibraryExtrasEntry(
    private val localProvider: () -> LocalMusicActions,
    private val cloudProvider: () -> CloudMusicActions,
    val selected: LibraryExtraFilter?,
    val onToggle: (LibraryExtraFilter) -> Unit,
    val onOpenLocal: (id: Long, name: String) -> Unit,
    val onOpenCloud: () -> Unit
) {
    constructor(
        local: LocalMusicActions,
        cloud: CloudMusicActions,
        selected: LibraryExtraFilter?,
        onToggle: (LibraryExtraFilter) -> Unit,
        onOpenLocal: (id: Long, name: String) -> Unit,
        onOpenCloud: () -> Unit
    ) : this({ local }, { cloud }, selected, onToggle, onOpenLocal, onOpenCloud)

    val local: LocalMusicActions get() = localProvider()
    val cloud: CloudMusicActions get() = cloudProvider()
}

internal val LibraryItem.isCloud: Boolean get() = id == CLOUD_ITEM_ID

// 本地歌单与云盘条目由桌面端自己打开，其余交给共享的打开逻辑
internal fun LibraryExtrasEntry.open(item: LibraryItem, fallback: (LibraryItem) -> Unit) {
    val localId = item.localPlaylistId()
    when {
        item.isCloud -> onOpenCloud()
        localId != null -> onOpenLocal(localId, item.title)
        else -> fallback(item)
    }
}

internal fun cloudSummaryText(state: CloudLibraryState): String {
    val quota = state.quota ?: return if (state.failed) AppI18n.current.desktop.pluginNativeLoadFailed else AppI18n.current.desktop.shortcutCloud
    return AppI18n.current.desktop.librarySongCountQuota(quota.totalCount, formatFileSize(quota.usedBytes), formatFileSize(quota.maxBytes))
}

internal fun cloudLibraryItem(state: CloudLibraryState): LibraryItem = LibraryItem(
    id = CLOUD_ITEM_ID,
    title = CLOUD_TITLE,
    subtitle = cloudSummaryText(state),
    coverUrl = state.songs.firstNotNullOfOrNull { it.coverUrl }.orEmpty(),
    type = LibraryItemType.PLAYLIST,
    trackCount = state.quota?.totalCount ?: state.songs.size,
    isOwnedByMe = true
)

@Composable
internal fun CloudLibraryItemMenu(
    expanded: Boolean,
    offset: DpOffset,
    cloud: CloudMusicActions,
    state: CloudLibraryState,
    onDismiss: () -> Unit
) {
    val navigator = LocalDesktopNavigator.current
    val scope = rememberCoroutineScope()
    DesktopMenu(expanded = expanded, onDismiss = onDismiss, offset = offset) {
        MenuItem(S.playlist.playDesc, icon = MelodiaIcons.Play, onClick = {
            onDismiss()
            if (state.songs.isEmpty()) navigator.showMessage(AppI18n.current.desktop.cloudEmptyToast) else cloud.play(state.songs, 0)
        })
        MenuItem(S.desktop.playAllNextAction, icon = MelodiaIcons.Queue, onClick = {
            onDismiss()
            cloud.addToPlayNext(state.songs)
            navigator.showMessage(if (state.songs.isEmpty()) AppI18n.current.desktop.cloudEmptyToast else AppI18n.current.playlist.toastAddedToPlayNext)
        })
        MenuDivider()
        MenuItem(S.desktop.cloudUploadSongButton, icon = MelodiaIcons.Upload, onClick = {
            onDismiss()
            uploadFilesFromPicker(scope, cloud, navigator)
        })
        MenuItem(S.desktop.cloudUploadFolderButton, icon = MelodiaIcons.Upload, onClick = {
            onDismiss()
            uploadFolderFromPicker(scope, cloud, navigator)
        })
        MenuItem(S.playlist.refreshAction, icon = MelodiaIcons.Refresh, onClick = {
            onDismiss()
            cloud.library.refresh()
        })
    }
}
