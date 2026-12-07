package com.lin0721.linmusic.feature.localmusic.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.feature.localmusic.data.DEFAULT_MIN_DURATION_SEC
import com.lin0721.linmusic.feature.localmusic.data.LocalLibraryRepository
import com.lin0721.linmusic.feature.localmusic.data.LocalMusicSettings
import com.lin0721.linmusic.feature.localmusic.data.LocalPlaylistRepository
import com.lin0721.linmusic.feature.localmusic.domain.AuthorizedFolder
import com.lin0721.linmusic.feature.localmusic.domain.LocalFolder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "LocalMusicSettingsVM"

class LocalMusicSettingsViewModel(
    private val repository: LocalLibraryRepository,
    private val playlistRepository: LocalPlaylistRepository,
    private val settings: LocalMusicSettings
) : ViewModel() {

    val minDurationSec: StateFlow<Int> = settings.scanFilter
        .map { it.minDurationSec }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_MIN_DURATION_SEC)

    val folders: StateFlow<List<LocalFolder>> = repository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hiddenCount: StateFlow<Int> = repository.hiddenCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _authorizedFolders = MutableStateFlow<List<AuthorizedFolder>>(emptyList())
    val authorizedFolders: StateFlow<List<AuthorizedFolder>> = _authorizedFolders.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    init {
        refreshAuthorizedFolders()
    }

    fun setMinDurationSec(seconds: Int) {
        viewModelScope.launch { settings.setMinDurationSec(seconds) }
    }

    fun setFolderIncluded(folder: LocalFolder, included: Boolean) {
        viewModelScope.launch { settings.setFolderExcluded(folder.path, !included) }
    }

    fun addAuthorizedFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            runCatching {
                val result = repository.importFolder(treeUri)
                val (name, existed) = playlistRepository.findOrCreateFolderPlaylist(treeUri.toString()) {
                    repository.folderDisplayName(treeUri)
                }
                Triple(name, result, existed)
            }
                .onSuccess { (playlistName, result, existed) ->
                    val strings = AppI18n.current.localMusic
                    val tip = if (existed) {
                        strings.toastAuthorizedFolderImportedToExisting(result.addedCount, playlistName)
                    } else {
                        strings.toastAuthorizedFolderCreatedPlaylist(result.addedCount, playlistName)
                    }
                    _toastEvent.emit(tip)
                }
                .onFailure {
                    AppLogger.e(TAG, "授权文件夹导入失败", it)
                    _toastEvent.emit(AppI18n.current.localMusic.toastImportFailed(it.message))
                }
            _isImporting.value = false
            refreshAuthorizedFolders()
        }
    }

    fun removeAuthorizedFolder(folder: AuthorizedFolder) {
        viewModelScope.launch {
            runCatching {
                playlistRepository.playlists.first()
                    .filter { !it.isSystem && folder.treeUri in it.folderSources }
                    .forEach { playlist ->
                        if (playlist.folderSources.size == 1) {
                            playlistRepository.delete(playlist.id)
                        } else {
                            playlistRepository.removeFolderSource(playlist.id, folder.treeUri)
                        }
                    }
                repository.removeAuthorizedFolder(folder.treeUri)
            }
                .onSuccess { _toastEvent.emit(AppI18n.current.localMusic.toastRemovedFolder(folder.name)) }
                .onFailure {
                    AppLogger.e(TAG, "移除授权文件夹失败", it)
                    _toastEvent.emit(AppI18n.current.localMusic.toastRemoveFailed)
                }
            refreshAuthorizedFolders()
        }
    }

    private fun refreshAuthorizedFolders() {
        viewModelScope.launch {
            _authorizedFolders.value = runCatching { repository.listAuthorizedFolders() }
                .onFailure { AppLogger.w(TAG, "读取授权文件夹失败", it) }
                .getOrDefault(emptyList())
        }
    }
}
