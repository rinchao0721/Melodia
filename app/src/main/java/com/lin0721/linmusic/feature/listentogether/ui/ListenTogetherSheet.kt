package com.lin0721.linmusic.feature.listentogether.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.ResolvedLanguage
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// 播放页「一起听」弹层：未入房时发起 / 粘贴邀请加入，入房后显示成员并退出或结束
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListenTogetherSheet(
    onDismiss: () -> Unit,
    viewModel: ListenTogetherViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val lt = S.social.listenTogether

    LaunchedEffect(Unit) { viewModel.resumeExisting() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    fun copyInvite(text: String) {
        if (text.isBlank()) return
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, AppI18n.current.social.listenTogether.toastInviteCopied, Toast.LENGTH_SHORT).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.md)
        ) {
            Text(
                text = lt.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            state.message?.let {
                Text(text = it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }

            if (!state.active) {
                Text(
                    text = lt.introDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                MelodiaButton(
                    onClick = { viewModel.startRoom(::copyInvite) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(lt.startAndCopyInviteAction) }
                MelodiaButton(
                    onClick = { viewModel.joinByInvite(clipboard.getText()?.text.orEmpty()) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(lt.pasteInviteToJoinAction) }
            } else {
                Text(
                    text = if (state.isHost) lt.hostActiveHint else lt.guestActiveHint,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp
                )
                if (state.members.isNotEmpty()) {
                    val separator = if (AppI18n.currentLanguage == ResolvedLanguage.EN) ", " else "、"
                    Text(
                        text = lt.membersLine(state.members.joinToString(separator) { it.nickname.ifBlank { it.userId.toString() } }),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
                if (state.isHost) {
                    MelodiaButton(
                        onClick = { scope.launch { copyInvite(viewModel.currentInviteText()) } },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(lt.copyInviteAction) }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    MelodiaButton(
                        onClick = { viewModel.leave() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (state.isHost) lt.endRoomAction else lt.leaveRoomAction) }
                }
            }
        }
    }
}
