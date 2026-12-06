package com.lin0721.linmusic.feature.player.ui

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.core.dlna.DlnaCastManager
import com.lin0721.linmusic.core.dlna.DlnaDevice
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.PlayerAudioStrings
import com.lin0721.linmusic.core.lanlink.LanLinkAndroidClient
import com.lin0721.linmusic.core.lanlink.PlaybackTarget
import com.lin0721.linmusic.core.lanlink.RoutingPlaybackController
import com.lin0721.linmusic.core.player.PlayerManager
import com.lin0721.linmusic.core.player.formatOutputDeviceLabel
import com.lin0721.linmusic.core.player.listOutputDevices
import com.lin0721.linmusic.core.player.resolveEffectiveDeviceId
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Bluetooth
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.Computer
import com.lin0721.linmusic.core.ui.icons.Headphones
import com.lin0721.linmusic.core.ui.icons.Phone
import com.lin0721.linmusic.core.ui.icons.Refresh
import com.lin0721.linmusic.core.ui.icons.Speaker
import com.lin0721.linmusic.core.ui.icons.Tv
import com.lin0721.linmusic.core.ui.icons.WifiOff
import kotlin.math.roundToInt

private const val REMOTE_VOLUME_THROTTLE_MS = 100L
private const val REMOTE_VOLUME_HOLD_MS = 450L

@Composable
private fun rememberOutputDevices(): List<AudioDeviceInfo> {
    val context = LocalContext.current
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var devices by remember { mutableStateOf(listOutputDevices(audioManager)) }

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                devices = listOutputDevices(audioManager)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                devices = listOutputDevices(audioManager)
            }
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose {
            audioManager.unregisterAudioDeviceCallback(callback)
        }
    }

    return devices
}

@Composable
internal fun rememberCurrentOutputDevice(): AudioDeviceInfo? {
    val playerManager = koinInject<PlayerManager>()
    val preferredId by playerManager.preferredOutputDeviceId.collectAsStateWithLifecycle()
    val devices = rememberOutputDevices()

    return remember(devices, preferredId) {
        val id = resolveEffectiveDeviceId(devices, preferredId)
        devices.firstOrNull { it.id == id }?.takeIf { it.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
    }
}

internal fun deviceIcon(type: Int): ImageVector = when (type) {
    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> MelodiaIcons.Phone
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET -> MelodiaIcons.Bluetooth
    else -> MelodiaIcons.Headphones
}

internal fun deviceLabel(device: AudioDeviceInfo): String = formatOutputDeviceLabel(device)

// 名称之下的设备类型子标题
private fun deviceTypeLabel(type: Int, audio: PlayerAudioStrings): String = when (type) {
    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> audio.deviceTypeSpeaker
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET -> audio.deviceTypeBluetooth
    AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> audio.deviceTypeWired
    AudioDeviceInfo.TYPE_USB_HEADSET -> audio.deviceTypeUsb
    else -> audio.deviceTypeGeneric
}

private fun openBluetoothSettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
}

// "连接设备"输出切换弹层：顶部展示当前播放设备，下方统一列出可切换的对端设备、本机输出与离线已配对设备
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutputDeviceSheet(
    onDeviceSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playerManager = koinInject<PlayerManager>()
    val routingController = koinInject<RoutingPlaybackController>()
    val lanLinkClient = koinInject<LanLinkAndroidClient>()
    val dlnaCastManager = koinInject<DlnaCastManager>()

    val preferredId by playerManager.preferredOutputDeviceId.collectAsStateWithLifecycle()
    val lanLinkEnabled by lanLinkClient.enabled.collectAsStateWithLifecycle()
    val connectedPeer by lanLinkClient.connectedDevice.collectAsStateWithLifecycle()
    val pairedDevices by lanLinkClient.pairedDevices.collectAsStateWithLifecycle()
    val activeTarget by routingController.activeTarget.collectAsStateWithLifecycle()
    val remoteVolume by routingController.coordinator.remoteController.volume.collectAsStateWithLifecycle()

    val dlnaDevices by dlnaCastManager.devices.collectAsStateWithLifecycle()
    val dlnaScanning by dlnaCastManager.scanning.collectAsStateWithLifecycle()
    val dlnaTarget by dlnaCastManager.target.collectAsStateWithLifecycle()
    val dlnaSession by dlnaCastManager.session.collectAsStateWithLifecycle()
    val dlnaVolume by (dlnaSession?.volume ?: remember { MutableStateFlow(-1) }).collectAsStateWithLifecycle()

    DisposableEffect(dlnaCastManager) {
        dlnaCastManager.startDiscovery(scope)
        onDispose {
            dlnaCastManager.stopDiscovery()
        }
    }

    val peerForSwitch = connectedPeer?.takeIf { lanLinkEnabled }
    val activeRemotePeer = (activeTarget as? PlaybackTarget.Remote)?.peer
    val activeDlnaDevice = (dlnaTarget as? DlnaCastManager.CastTarget.Dlna)?.device
    val isRemote = activeRemotePeer != null
    val isDlna = activeDlnaDevice != null
    val isNonLocal = isRemote || isDlna
    val offlinePaired = pairedDevices.filter { paired -> peerForSwitch == null || paired.deviceId != peerForSwitch.deviceId }

    val devices = rememberOutputDevices()
    val effectiveSelectedId = remember(devices, preferredId) { resolveEffectiveDeviceId(devices, preferredId) }
    val currentLocalDevice = remember(devices, effectiveSelectedId) {
        devices.firstOrNull { it.id == effectiveSelectedId }
    }
    val listedLocalDevices = remember(devices, isNonLocal, effectiveSelectedId) {
        if (isNonLocal) devices else devices.filter { it.id != effectiveSelectedId }
    }

    var connectingDeviceId by remember { mutableStateOf<String?>(null) }
    var connectingDlnaUdn by remember { mutableStateOf<String?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nestedScrollConnection = remember(sheetState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (sheetState.targetValue == SheetValue.Expanded && available.y < 0) {
                    return Offset.Zero
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (sheetState.targetValue == SheetValue.Expanded && available.y < 0) {
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val audio = S.player.audio
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
        ) {
            Text(
                text = audio.connectDeviceTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
            )

            Text(
                text = audio.currentOutputDeviceGroup,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.xs)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
            ) {
                if (activeRemotePeer != null) {
                    PlaybackTargetRow(
                        icon = MelodiaIcons.Computer,
                        title = activeRemotePeer.deviceName,
                        subtitle = audio.statusPlaying,
                        selected = true,
                        onClick = {}
                    )
                    RemoteVolumeCard(
                        volume = remoteVolume,
                        onVolumeChange = { routingController.coordinator.remoteController.setVolume(it) }
                    )
                } else if (activeDlnaDevice != null) {
                    PlaybackTargetRow(
                        icon = dlnaDeviceIcon(activeDlnaDevice),
                        title = activeDlnaDevice.friendlyName,
                        subtitle = audio.dlnaPlayingOnDevice(activeDlnaDevice.friendlyName),
                        selected = true,
                        onClick = {}
                    )
                    if (dlnaVolume >= 0) {
                        RemoteVolumeCard(
                            title = audio.deviceVolumeTitle,
                            volume = dlnaVolume,
                            onVolumeChange = { dlnaSession?.setVolume(it) }
                        )
                    }
                } else if (currentLocalDevice != null) {
                    PlaybackTargetRow(
                        icon = deviceIcon(currentLocalDevice.type),
                        title = deviceLabel(currentLocalDevice),
                        subtitle = audio.deviceTypeOutputting(deviceTypeLabel(currentLocalDevice.type, audio)),
                        selected = true,
                        onClick = {}
                    )
                } else {
                    PlaybackTargetRow(
                        icon = MelodiaIcons.Phone,
                        title = audio.thisDeviceTitle,
                        subtitle = audio.statusOutputting,
                        selected = true,
                        onClick = {}
                    )
                }
            }

            Text(
                text = audio.otherDevicesGroup,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.xs)
            )

            Column(verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)) {
                if (!isRemote && peerForSwitch != null) {
                    PlaybackTargetRow(
                        icon = MelodiaIcons.Computer,
                        title = peerForSwitch.deviceName,
                        subtitle = audio.lanLinkedDeviceSubtitle,
                        selected = false,
                        onClick = {
                            scope.launch {
                                dlnaCastManager.stopCasting()
                                routingController.coordinator.switchToRemote()
                            }
                        }
                    )
                }
                if (isNonLocal && devices.isEmpty()) {
                    PlaybackTargetRow(
                        icon = MelodiaIcons.Phone,
                        title = audio.thisDeviceTitle,
                        subtitle = audio.switchToThisDeviceSubtitle,
                        selected = false,
                        onClick = {
                            scope.launch {
                                dlnaCastManager.stopCasting()
                                routingController.coordinator.switchToLocal()
                            }
                        }
                    )
                }
                listedLocalDevices.forEach { device ->
                    PlaybackTargetRow(
                        icon = deviceIcon(device.type),
                        title = deviceLabel(device),
                        subtitle = deviceTypeLabel(device.type, audio),
                        selected = false,
                        onClick = {
                            scope.launch {
                                dlnaCastManager.stopCasting()
                                if (routingController.coordinator.switchToLocal()) {
                                    onDeviceSelected(device.id)
                                }
                            }
                        }
                    )
                }
                offlinePaired.forEach { paired ->
                    val isConnecting = connectingDeviceId == paired.deviceId
                    PlaybackTargetRow(
                        icon = MelodiaIcons.WifiOff,
                        title = paired.deviceName,
                        subtitle = if (isConnecting) audio.connectingEllipsis else audio.notOnCurrentNetwork,
                        selected = false,
                        dimmed = !isConnecting,
                        onClick = {
                            if (connectingDeviceId == null) {
                                scope.launch {
                                    connectingDeviceId = paired.deviceId
                                    try {
                                        val connected = lanLinkClient.connectToPairedDevice(paired.deviceId)
                                        if (connected) {
                                            dlnaCastManager.stopCasting()
                                            routingController.coordinator.switchToRemote()
                                        } else {
                                            routingController.coordinator.emitMessage(AppI18n.current.player.audio.sameWifiLanRequiredToast)
                                        }
                                    } finally {
                                        connectingDeviceId = null
                                    }
                                }
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { openBluetoothSettings(context) }
                        .padding(horizontal = MelodiaSpacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MelodiaColors.Fill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MelodiaIcons.Plus,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
                    Text(
                        text = audio.addNewDeviceTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(MelodiaSpacing.md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = MelodiaSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs)
                ) {
                    Text(
                        text = audio.dlnaSectionTitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (dlnaScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.6.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { dlnaCastManager.refresh() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MelodiaIcons.Refresh,
                        contentDescription = audio.refreshDlnaDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            val listedDlnaDevices = remember(dlnaDevices, activeDlnaDevice) {
                dlnaDevices.filter { it.udn != activeDlnaDevice?.udn }
            }
            Column(verticalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm)) {
                if (listedDlnaDevices.isEmpty() && activeDlnaDevice == null) {
                    Text(
                        text = audio.dlnaSameWifiHint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MelodiaColors.Overlay.copy(alpha = 0.05f))
                            .padding(horizontal = MelodiaSpacing.md, vertical = 12.dp)
                    )
                } else {
                    listedDlnaDevices.forEach { device ->
                        val isConnecting = connectingDlnaUdn == device.udn
                        PlaybackTargetRow(
                            icon = dlnaDeviceIcon(device),
                            title = device.friendlyName,
                            subtitle = when {
                                isConnecting -> audio.dlnaConnectingStatus
                                device.modelName.isNotBlank() -> device.modelName
                                else -> audio.dlnaDeviceFallback
                            },
                            selected = false,
                            onClick = {
                                if (connectingDlnaUdn == null) {
                                    scope.launch {
                                        connectingDlnaUdn = device.udn
                                        try {
                                            dlnaCastManager.startCasting(device)
                                        } finally {
                                            connectingDlnaUdn = null
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun dlnaDeviceIcon(device: DlnaDevice): ImageVector {
    val text = "${device.friendlyName} ${device.modelName} ${device.deviceType}".lowercase()
    return if (text.contains("speaker") || text.contains("sound") || text.contains("audio") || text.contains("音箱")) {
        MelodiaIcons.Speaker
    } else {
        MelodiaIcons.Tv
    }
}

@Composable
private fun RemoteVolumeCard(
    volume: Int,
    onVolumeChange: (Int) -> Unit,
    title: String = S.player.audio.peerVolumeTitle
) {
    var dragVolume by remember { mutableStateOf<Int?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSentAtMs by remember { mutableStateOf(0L) }
    var pendingEmitVolume by remember { mutableStateOf<Int?>(null) }
    var holdGeneration by remember { mutableStateOf(0) }

    val displayVolume = dragVolume ?: volume
    val currentOnVolumeChange by rememberUpdatedState(onVolumeChange)

    LaunchedEffect(isDragging, volume, dragVolume) {
        if (!isDragging && dragVolume != null && volume == dragVolume) {
            dragVolume = null
        }
    }

    LaunchedEffect(holdGeneration, isDragging) {
        if (!isDragging && dragVolume != null) {
            delay(REMOTE_VOLUME_HOLD_MS)
            dragVolume = null
        }
    }

    LaunchedEffect(pendingEmitVolume, isDragging) {
        val pending = pendingEmitVolume ?: return@LaunchedEffect
        if (!isDragging) return@LaunchedEffect
        val waitMs = (REMOTE_VOLUME_THROTTLE_MS - (System.currentTimeMillis() - lastSentAtMs)).coerceAtLeast(0L)
        if (waitMs > 0L) delay(waitMs)
        if (isDragging && pendingEmitVolume != null) {
            val latest = pendingEmitVolume!!
            pendingEmitVolume = null
            lastSentAtMs = System.currentTimeMillis()
            currentOnVolumeChange(latest)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MelodiaColors.Overlay.copy(alpha = 0.05f))
            .padding(horizontal = MelodiaSpacing.md, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$displayVolume%",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = displayVolume.toFloat(),
            onValueChange = { value ->
                val target = value.roundToInt().coerceIn(0, 100)
                isDragging = true
                dragVolume = target
                val now = System.currentTimeMillis()
                if (now - lastSentAtMs >= REMOTE_VOLUME_THROTTLE_MS) {
                    lastSentAtMs = now
                    pendingEmitVolume = null
                    currentOnVolumeChange(target)
                } else {
                    pendingEmitVolume = target
                }
            },
            onValueChangeFinished = {
                val finalVol = pendingEmitVolume ?: dragVolume
                pendingEmitVolume = null
                isDragging = false
                holdGeneration++
                if (finalVol != null) {
                    lastSentAtMs = System.currentTimeMillis()
                    currentOnVolumeChange(finalVol)
                }
            },
            valueRange = 0f..100f
        )
    }
}

@Composable
private fun PlaybackTargetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    dimmed: Boolean = false,
    onClick: () -> Unit
) {
    val rowBackground = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        MelodiaColors.Overlay.copy(alpha = 0.05f)
    }
    val badgeBackground = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    } else {
        MelodiaColors.Overlay.copy(alpha = 0.08f)
    }
    val iconTint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBackground)
            .clickable(onClick = onClick)
            .alpha(if (dimmed) 0.55f else 1f)
            .padding(horizontal = MelodiaSpacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(badgeBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(MelodiaSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        if (selected) {
            Icon(
                imageVector = MelodiaIcons.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
