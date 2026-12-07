package com.lin0721.linmusic.desktop.ui.local

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.desktop.app.DesktopPaths
import com.lin0721.linmusic.desktop.platform.chooseDirectory
import com.lin0721.linmusic.desktop.platform.chooseFiles
import com.lin0721.linmusic.desktop.ui.components.DesktopDialog
import com.lin0721.linmusic.desktop.ui.components.DialogButton
import com.lin0721.linmusic.desktop.ui.components.DialogTextField
import com.lin0721.linmusic.desktop.ui.theme.DesktopColors
import kotlinx.coroutines.launch
import java.io.File

private const val NAME_MAX_LENGTH = 40

private const val AUDIO_FILE_FILTER = "*.mp3;*.flac;*.m4a;*.aac;*.ogg;*.opus;*.wav;*.aif;*.aiff;*.wma;*.ape;*.dsf;*.dff;*.wv"

internal val musicHome: File get() = File(System.getProperty("user.home"), "Music").takeIf { it.isDirectory } ?: DesktopPaths.defaultDownloadDir

internal suspend fun pickMusicFolder(): File? = chooseDirectory(musicHome, AppI18n.current.desktop.pickMusicFolderTitle)

internal suspend fun pickAudioFiles(): List<File> = chooseFiles(AppI18n.current.desktop.pickAudioFilesTitle, AUDIO_FILE_FILTER)

// 添加本地歌单：可只填名称建空歌单，也可选文件夹（名称留空时取文件夹名）
@Composable
internal fun AddLocalPlaylistDialog(onDismiss: () -> Unit, onCreate: (name: String, folder: File?) -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf<File?>(null) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    val canCreate = name.isNotBlank() || folder != null
    val submit = { if (canCreate) onCreate(name.trim(), folder) }
    DesktopDialog(
        title = S.desktop.addLocalPlaylist,
        onDismiss = onDismiss,
        width = 400.dp,
        actions = {
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(S.library.createAction, submit, primary = true, enabled = canCreate)
        }
    ) {
        DialogTextField(
            value = name,
            onValueChange = { name = it.take(NAME_MAX_LENGTH) },
            placeholder = folder?.name?.let { S.desktop.localPlaylistNameDefaultPlaceholder(it) } ?: S.playlist.playlistNameLabel,
            focusRequester = focusRequester,
            onEnter = submit
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(S.desktop.localBindFolderOptional, color = DesktopColors.TextPrimary, fontSize = 13.sp)
                Text(
                    folder?.path ?: S.desktop.localBindFolderHint,
                    color = DesktopColors.TextGray,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (folder != null) DialogButton(S.desktop.hotkeyClearDesc, { folder = null })
            DialogButton(S.download.selectDesc, { scope.launch { pickMusicFolder()?.let { folder = it } } })
        }
    }
}

@Composable
internal fun RenameLocalPlaylistDialog(initialName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    val submit = { if (name.isNotBlank()) onConfirm(name.trim()) }
    DesktopDialog(
        title = S.localMusic.renamePlaylistDialogTitle,
        onDismiss = onDismiss,
        width = 360.dp,
        actions = {
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(S.common.save, submit, primary = true, enabled = name.isNotBlank())
        }
    ) {
        DialogTextField(
            value = name,
            onValueChange = { name = it.take(NAME_MAX_LENGTH) },
            placeholder = S.playlist.playlistNameLabel,
            focusRequester = focusRequester,
            onEnter = submit
        )
    }
}

@Composable
internal fun RemoveLocalPlaylistDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    DesktopDialog(
        title = S.desktop.removeLocalPlaylist,
        onDismiss = onDismiss,
        width = 360.dp,
        actions = {
            DialogButton(S.common.cancel, onDismiss)
            DialogButton(S.localMusic.removeAction, onConfirm, danger = true)
        }
    ) {
        Text(S.desktop.localRemovePlaylistConfirm(name), color = DesktopColors.TextGray, fontSize = 13.sp)
    }
}
