package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 局域网联动、DLNA 投屏与远程播放会话文案
@Immutable
interface ConnectivityStrings {
    val defaultAndroidDeviceName: String
    val defaultDesktopDeviceName: String
    val lanLinkRouteDescription: String

    val lanLinkDisabled: String
    val lanLinkNoPairedDesktop: String
    val lanLinkEnableFirst: String
    val lanLinkEnterSixDigitCode: String
    val lanLinkConnectionLost: String
    val lanLinkDesktopPairingDisabled: String
    val lanLinkDesktopUnexpectedResponse: String
    val lanLinkPairingInterrupted: String
    val lanLinkInvalidPairingResult: String
    val lanLinkPairingCodeVerifyFailed: String
    val lanLinkDesktopSignatureFailed: String
    val lanLinkPairingIncomplete: String
    val lanLinkNotConnected: String
    val lanLinkUnpaired: String
    val lanLinkNetworkLost: String
    val lanLinkPairedDesktopNotFound: String
    val lanLinkDisconnectedReconnecting: String
    val lanLinkCheckingAccount: String
    val lanLinkNotLoggedInNoSync: String
    val lanLinkAccountMismatchNoSync: String
    val lanLinkSynced: String
    val lanLinkWaitingPhone: String
    val lanLinkPortListenFailed: String
    val lanLinkDesktopPairingUnavailable: String
    val lanLinkInvalidHandshake: String
    val lanLinkTooManyAttemptsToast: String
    val lanLinkTooManyAttemptsError: String
    val lanLinkPairingExpired: String
    val lanLinkDeviceNotPaired: String
    val lanLinkInvalidCredentials: String
    val lanLinkDeviceKeyMismatch: String
    val lanLinkConnectDeviceFirst: String
    val lanLinkLocalTrackUnsupported: String
    val lanLinkSessionClosed: String
    val lanLinkPeerUnpairedReason: String

    val dlnaDeviceFallback: String
    val remoteDeviceFallback: String
    val dlnaSessionReleased: String
    val dlnaLoadCancelled: String
    val dlnaLoadFailed: String
    val dlnaCastLoadFailed: String
    val dlnaInvalidControlUrl: String
    val dlnaSoapParseFailed: String
    val dlnaSoapRequestFailed: String
    val dlnaTransportMissingState: String
    val dlnaMuteMissingField: String

    fun lanLinkPairingWith(deviceName: String): String
    fun lanLinkPairedWith(deviceName: String): String
    fun lanLinkHostPairedWith(deviceName: String): String
    fun lanLinkConnectingTo(deviceName: String): String
    fun lanLinkPeerUnpaired(peerName: String): String
    fun lanLinkPeerExited(peerName: String): String
    fun lanLinkPeerDisconnected(peerName: String): String
    fun lanLinkDiscoveryPortBusy(port: Int): String
    fun lanLinkWrongCodeRemaining(remainingAttempts: Int): String
    fun dlnaPlayingOnDevice(deviceName: String): String
    fun dlnaInvalidVolume(raw: String): String
    fun dlnaUpnpError(code: Int?, description: String?): String
}
