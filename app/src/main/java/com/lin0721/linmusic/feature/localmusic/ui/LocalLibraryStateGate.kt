package com.lin0721.linmusic.feature.localmusic.ui

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.components.MelodiaButton
import com.lin0721.linmusic.core.ui.components.SearchResultRowSkeleton
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons

private const val SKELETON_ROW_COUNT = 8

// 曲库就绪才渲染 content
@Composable
fun LocalLibraryStateGate(
    viewModel: LocalMusicViewModel,
    content: @Composable (LocalMusicUiState.Success) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.checkPermissionAndLoad() }

    LaunchedEffect(viewModel) {
        viewModel.ensureLoaded()
    }

    when (val state = uiState) {
        LocalMusicUiState.Loading -> {
            Column(modifier = Modifier.padding(top = MelodiaSpacing.sm)) {
                repeat(SKELETON_ROW_COUNT) { SearchResultRowSkeleton() }
            }
        }

        is LocalMusicUiState.NeedsPermission -> {
            val alreadyDenied = remember(state.permission) {
                ContextCompat.checkSelfPermission(context, state.permission) == PackageManager.PERMISSION_DENIED
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(
                        icon = MelodiaIcons.Library,
                        title = S.localMusic.permissionRequiredTitle,
                        subtitle = if (alreadyDenied) {
                            S.localMusic.permissionDeniedSubtitle
                        } else {
                            S.localMusic.permissionPromptSubtitle
                        }
                    )
                    MelodiaButton(onClick = { permissionLauncher.launch(state.permission) }) {
                        Text(S.localMusic.grantPermissionAction, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }

        is LocalMusicUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(message = state.message ?: S.localMusic.scanFailedError, onRetry = { viewModel.load() })
            }
        }

        is LocalMusicUiState.Success -> content(state)
    }
}
