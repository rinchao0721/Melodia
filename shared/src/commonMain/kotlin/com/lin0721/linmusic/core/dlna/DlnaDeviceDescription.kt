package com.lin0721.linmusic.core.dlna

import java.net.URI

object DlnaDeviceDescription {

    // 只接受带 AVTransport 服务的设备，否则返回 null
    fun parse(
        xml: String,
        location: String,
        udnFallback: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): DlnaDevice? {
        val root = DlnaXml.parse(xml) ?: return null
        val urlBase = root.childText("URLBase") ?: location.trim().takeIf { extractOriginBase(it) != null } ?: return null

        val allDevices = collectDevices(root)
        val candidates = allDevices.mapNotNull { deviceElem ->
            val services = deviceElem.firstChild("serviceList")?.childrenNamed("service").orEmpty()
            val avTransport = services.firstOrNull { svc ->
                svc.childText("serviceType")?.contains("AVTransport", ignoreCase = true) == true &&
                    !svc.childText("controlURL").isNullOrBlank()
            } ?: return@mapNotNull null

            val rendering = services.firstOrNull { svc ->
                svc.childText("serviceType")?.contains("RenderingControl", ignoreCase = true) == true &&
                    !svc.childText("controlURL").isNullOrBlank()
            }
            val connMgr = services.firstOrNull { svc ->
                svc.childText("serviceType")?.contains("ConnectionManager", ignoreCase = true) == true &&
                    !svc.childText("controlURL").isNullOrBlank()
            }
            DeviceCandidate(deviceElem, avTransport, rendering, connMgr)
        }

        if (candidates.isEmpty()) return null

        val chosen = candidates.firstOrNull {
            it.device.childText("deviceType")?.contains("MediaRenderer", ignoreCase = true) == true
        } ?: candidates.first()

        val avControlUrl = resolveUrl(urlBase, chosen.avTransport.childText("controlURL").orEmpty())
            ?: return null
        val renderingUrl = chosen.rendering?.childText("controlURL")?.let { resolveUrl(urlBase, it) }
        val connectionUrl = chosen.connectionManager?.childText("controlURL")?.let { resolveUrl(urlBase, it) }

        val udn = chosen.device.childText("UDN")
            ?: udnFallback?.takeIf { it.isNotBlank() }
            ?: location
        val friendlyName = chosen.device.childText("friendlyName")
            ?: extractHost(location)
            ?: "DLNA Device"

        return DlnaDevice(
            udn = udn,
            friendlyName = friendlyName,
            manufacturer = chosen.device.childText("manufacturer").orEmpty(),
            modelName = chosen.device.childText("modelName").orEmpty(),
            deviceType = chosen.device.childText("deviceType").orEmpty(),
            location = location,
            avTransportControlUrl = avControlUrl,
            renderingControlUrl = renderingUrl,
            connectionManagerUrl = connectionUrl,
            lastSeenMs = nowMs
        )
    }

    private data class DeviceCandidate(
        val device: DlnaXmlElement,
        val avTransport: DlnaXmlElement,
        val rendering: DlnaXmlElement?,
        val connectionManager: DlnaXmlElement?
    )

    private fun collectDevices(root: DlnaXmlElement): List<DlnaXmlElement> {
        val result = mutableListOf<DlnaXmlElement>()
        val topDevice = if (root.localName.equals("device", ignoreCase = true)) {
            root
        } else {
            root.firstChild("device")
        }
        if (topDevice != null) {
            collectDeviceTree(topDevice, result)
        }
        return result
    }

    private fun collectDeviceTree(device: DlnaXmlElement, out: MutableList<DlnaXmlElement>) {
        out += device
        val nestedDevices = device.firstChild("deviceList")?.childrenNamed("device").orEmpty()
        for (child in nestedDevices) {
            collectDeviceTree(child, out)
        }
    }

    internal fun extractOriginBase(location: String): String? {
        return try {
            val uri = URI(location.trim())
            val scheme = uri.scheme ?: return null
            val host = uri.host ?: return null
            if (uri.port > 0) "$scheme://$host:${uri.port}/" else "$scheme://$host/"
        } catch (_: Exception) {
            null
        }
    }

    private fun extractHost(location: String): String? {
        return try {
            URI(location.trim()).host
        } catch (_: Exception) {
            null
        }
    }

    internal fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String? {
        val target = relativeOrAbsolute.trim()
        if (target.isEmpty()) return null
        if (target.startsWith("http://", ignoreCase = true) ||
            target.startsWith("https://", ignoreCase = true)
        ) {
            return target
        }

        return try {
            // URLBase 常省略结尾斜杠（如 http://ip:port），只有不带路径时才补，带文件名的描述地址按原样解析
            val baseUri = URI(baseUrl.trim())
            val normalizedBase = if (baseUri.path.isNullOrEmpty()) URI("${baseUrl.trim()}/") else baseUri
            normalizedBase.resolve(target).toString()
        } catch (_: Exception) {
            val cleanBase = baseUrl.trimEnd('/')
            val cleanPath = if (target.startsWith("/")) target else "/$target"
            "$cleanBase$cleanPath"
        }
    }
}
