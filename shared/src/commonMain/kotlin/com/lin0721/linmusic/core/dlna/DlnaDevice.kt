package com.lin0721.linmusic.core.dlna

data class DlnaDevice(
    val udn: String,
    val friendlyName: String,
    val manufacturer: String = "",
    val modelName: String = "",
    val deviceType: String = "",
    val location: String,
    val avTransportControlUrl: String,
    val renderingControlUrl: String? = null,
    val connectionManagerUrl: String? = null,
    val lastSeenMs: Long = 0L
)
