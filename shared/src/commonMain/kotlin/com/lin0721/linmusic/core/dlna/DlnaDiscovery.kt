package com.lin0721.linmusic.core.dlna

import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.DatagramPacket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

private const val TAG = "DlnaDiscovery"
private const val SSDP_ADDRESS = "239.255.255.250"
private const val SSDP_PORT = 1900
private const val DEVICE_EXPIRE_MS = 180_000L
private const val DESCRIPTION_FETCH_COOLDOWN_MS = 10_000L
private const val REJECTED_LOCATION_COOLDOWN_MS = 600_000L
private const val MSEARCH_REPEAT_INTERVAL_MS = 300L
private const val UNICAST_LISTEN_MS = 2_500L

// 平台组播钩子，安卓用于持有 MulticastLock
interface DlnaMulticastHook {
    fun acquire()
    fun release()
}

object NoOpDlnaMulticastHook : DlnaMulticastHook {
    override fun acquire() = Unit
    override fun release() = Unit
}

internal data class SsdpPacketInfo(
    val isSearchResponse: Boolean,
    val nts: String?,
    val location: String?,
    val usn: String?,
    val st: String?,
    val nt: String?
)

internal data class NetworkInterfaceCandidate(
    val networkInterface: NetworkInterface,
    val ipv4Address: Inet4Address
)

class DlnaDiscovery(
    private val httpClient: OkHttpClient = defaultDiscoveryHttpClient(),
    private val multicastHook: DlnaMulticastHook = NoOpDlnaMulticastHook,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val _devices = MutableStateFlow<List<DlnaDevice>>(emptyList())
    val devices: StateFlow<List<DlnaDevice>> = _devices.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val deviceMap = ConcurrentHashMap<String, DlnaDevice>()
    private val locationFetchTimeMap = ConcurrentHashMap<String, Long>()
    private val activeSockets = CopyOnWriteArrayList<MulticastSocket>()

    // 非渲染器（路由器、NAS 等）的描述地址，冷却期内不再重复拉取
    private val rejectedLocationMap = ConcurrentHashMap<String, Long>()

    @Volatile
    private var hookAcquired = false

    @Volatile
    private var rootScope: CoroutineScope? = null
    private var notifyJob: Job? = null
    private var cleanupJob: Job? = null
    private var scanJob: Job? = null

    fun start(scope: CoroutineScope) {
        stop()
        rootScope = scope
        try {
            multicastHook.acquire()
            hookAcquired = true
        } catch (e: Exception) {
            AppLogger.w(TAG, "获取组播锁失败", e)
        }

        notifyJob = scope.launch(Dispatchers.IO) {
            listenNotifyLoop()
        }
        cleanupJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(30_000L)
                pruneExpiredDevices()
            }
        }
        refresh()
    }

    fun refresh() {
        val scope = rootScope ?: return
        scanJob?.cancel()
        scanJob = scope.launch(Dispatchers.IO) {
            _scanning.value = true
            try {
                performMSearch()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "SSDP M-SEARCH 扫描异常", e)
            } finally {
                _scanning.value = false
            }
        }
    }

    fun stop() {
        scanJob?.cancel()
        scanJob = null
        notifyJob?.cancel()
        notifyJob = null
        cleanupJob?.cancel()
        cleanupJob = null
        rootScope = null
        _scanning.value = false

        closeActiveSockets()
        // 安卓 MulticastLock 未持有时 release 会抛异常，只释放自己拿到的
        if (!hookAcquired) return
        hookAcquired = false
        try {
            multicastHook.release()
        } catch (e: Exception) {
            AppLogger.w(TAG, "释放组播锁失败", e)
        }
    }

    private suspend fun performMSearch() = withContext(Dispatchers.IO) {
        val candidates = findEligibleInterfaces()
        if (candidates.isEmpty()) {
            AppLogger.d(TAG, "未找到可用的局域网物理网卡")
            return@withContext
        }

        val groupAddr = InetAddress.getByName(SSDP_ADDRESS)
        val searchTargets = listOf(
            "urn:schemas-upnp-org:device:MediaRenderer:1",
            "ssdp:all"
        )

        val jobs = candidates.map { candidate ->
            launch {
                val socket = try {
                    MulticastSocket(InetSocketAddress(candidate.ipv4Address, 0)).apply {
                        networkInterface = candidate.networkInterface
                        timeToLive = 4
                        soTimeout = 600
                    }
                } catch (e: Exception) {
                    AppLogger.w(TAG, "创建 M-SEARCH socket 失败: ${candidate.networkInterface.name}", e)
                    return@launch
                }

                activeSockets += socket
                try {
                    val receiver = launch {
                        val deadline = clockMs() + UNICAST_LISTEN_MS + searchTargets.size * 2 * MSEARCH_REPEAT_INTERVAL_MS
                        val buf = ByteArray(4096)
                        while (isActive && clockMs() < deadline) {
                            try {
                                val packet = DatagramPacket(buf, buf.size)
                                socket.receive(packet)
                                val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                                handleSsdpRawMessage(raw)
                            } catch (_: SocketTimeoutException) {
                                continue
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                if (isActive) {
                                    AppLogger.d(TAG, "接收 M-SEARCH 回复异常", e)
                                }
                                break
                            }
                        }
                    }

                    for (st in searchTargets) {
                        val payload = buildMSearchPayload(st).toByteArray(Charsets.UTF_8)
                        repeat(2) { attempt ->
                            if (!isActive) return@repeat
                            try {
                                socket.send(DatagramPacket(payload, payload.size, groupAddr, SSDP_PORT))
                            } catch (e: Exception) {
                                AppLogger.d(TAG, "发送 M-SEARCH 失败 (${candidate.networkInterface.name})", e)
                            }
                            if (attempt == 0) {
                                delay(MSEARCH_REPEAT_INTERVAL_MS)
                            }
                        }
                    }
                    receiver.join()
                } finally {
                    activeSockets -= socket
                    runCatching { socket.close() }
                }
            }
        }
        jobs.forEach { it.join() }
    }

    private suspend fun listenNotifyLoop() = withContext(Dispatchers.IO) {
        val candidates = findEligibleInterfaces()
        if (candidates.isEmpty()) return@withContext

        val groupSocketAddr = InetSocketAddress(InetAddress.getByName(SSDP_ADDRESS), SSDP_PORT)
        val jobs = candidates.map { candidate ->
            launch {
                val socket = try {
                    MulticastSocket(null).apply {
                        reuseAddress = true
                        bind(InetSocketAddress(SSDP_PORT))
                        networkInterface = candidate.networkInterface
                        soTimeout = 1500
                        joinGroup(groupSocketAddr, candidate.networkInterface)
                    }
                } catch (e: Exception) {
                    AppLogger.d(TAG, "监听 NOTIFY 绑定失败 (${candidate.networkInterface.name}): ${e.message}")
                    return@launch
                }

                activeSockets += socket
                val buf = ByteArray(4096)
                try {
                    while (isActive) {
                        try {
                            val packet = DatagramPacket(buf, buf.size)
                            socket.receive(packet)
                            val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                            handleSsdpRawMessage(raw)
                        } catch (_: SocketTimeoutException) {
                            continue
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            if (isActive) {
                                AppLogger.d(TAG, "NOTIFY 接收异常 (${candidate.networkInterface.name})", e)
                            }
                            break
                        }
                    }
                } finally {
                    activeSockets -= socket
                    runCatching { socket.leaveGroup(groupSocketAddr, candidate.networkInterface) }
                    runCatching { socket.close() }
                }
            }
        }
        jobs.forEach { it.join() }
    }

    private fun handleSsdpRawMessage(raw: String) {
        val info = parseSsdpPacket(raw) ?: return
        val now = clockMs()

        if (!info.isSearchResponse) {
            val nts = info.nts?.lowercase()
            if (nts == "ssdp:byebye") {
                val udn = extractUdnFromUsn(info.usn)
                if (udn != null && deviceMap.remove(udn) != null) {
                    emitDevices()
                }
                return
            }
            if (nts != null && nts != "ssdp:alive") {
                return
            }
        }

        val location = info.location?.takeIf { it.isNotBlank() } ?: return
        val rejectedAt = rejectedLocationMap[location]
        if (rejectedAt != null && now - rejectedAt < REJECTED_LOCATION_COOLDOWN_MS) return
        val udn = extractUdnFromUsn(info.usn)

        // 若该设备刚拉取过描述，直接续期 lastSeenMs 避免频繁请求 XML
        if (udn != null) {
            val existing = deviceMap[udn]
            val lastFetched = locationFetchTimeMap[location] ?: 0L
            if (existing != null && now - lastFetched < DESCRIPTION_FETCH_COOLDOWN_MS) {
                deviceMap[udn] = existing.copy(lastSeenMs = now)
                emitDevices()
                return
            }
        }

        val scope = rootScope ?: return
        locationFetchTimeMap[location] = now
        scope.launch(Dispatchers.IO) {
            fetchAndRegisterDevice(location, udn)
        }
    }

    private fun fetchAndRegisterDevice(location: String, udnFallback: String?) {
        val xml = try {
            val request = Request.Builder().url(location).get().build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return
                resp.body?.string()
            }
        } catch (e: Exception) {
            AppLogger.d(TAG, "拉取设备描述失败: $location (${e.message})")
            return
        } ?: return

        val device = DlnaDeviceDescription.parse(
            xml = xml,
            location = location,
            udnFallback = udnFallback,
            nowMs = clockMs()
        )
        if (device == null) {
            rejectedLocationMap[location] = clockMs()
            return
        }

        deviceMap[device.udn] = device
        emitDevices()
    }

    private fun pruneExpiredDevices() {
        val now = clockMs()
        var removed = false
        val iterator = deviceMap.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value.lastSeenMs > DEVICE_EXPIRE_MS) {
                iterator.remove()
                removed = true
            }
        }
        if (removed) {
            emitDevices()
        }
    }

    private fun emitDevices() {
        _devices.value = deviceMap.values.sortedBy { it.friendlyName.lowercase() }
    }

    private fun closeActiveSockets() {
        activeSockets.forEach { socket ->
            runCatching { socket.close() }
        }
        activeSockets.clear()
    }

    private fun buildMSearchPayload(st: String): String =
        "M-SEARCH * HTTP/1.1\r\n" +
            "HOST: $SSDP_ADDRESS:$SSDP_PORT\r\n" +
            "MAN: \"ssdp:discover\"\r\n" +
            "MX: 2\r\n" +
            "ST: $st\r\n" +
            "\r\n"

    companion object {
        private val VIRTUAL_INTERFACE_KEYWORDS = listOf(
            "vethernet",
            "wsl",
            "hyper-v",
            "vmware",
            "virtualbox",
            "tap",
            "tun",
            "wireguard",
            "clash",
            "meta",
            "docker",
            "utun",
            "zerotier",
            "tailscale"
        )

        fun defaultDiscoveryHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build()

        internal fun findEligibleInterfaces(): List<NetworkInterfaceCandidate> {
            val interfaces = try {
                NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            } catch (e: Exception) {
                AppLogger.w(TAG, "枚举网卡失败", e)
                return emptyList()
            }

            return interfaces.mapNotNull { netIf ->
                try {
                    if (!netIf.isUp || netIf.isLoopback || !netIf.supportsMulticast()) {
                        return@mapNotNull null
                    }
                    if (isVirtualNetworkInterface(netIf.name, netIf.displayName)) {
                        return@mapNotNull null
                    }
                    val ipv4 = netIf.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .firstOrNull { isPrivateIpv4(it) }
                        ?: return@mapNotNull null
                    NetworkInterfaceCandidate(netIf, ipv4)
                } catch (_: Exception) {
                    null
                }
            }
        }

        internal fun isVirtualNetworkInterface(name: String?, displayName: String?): Boolean {
            val combined = "${name.orEmpty()} ${displayName.orEmpty()}".lowercase()
            return VIRTUAL_INTERFACE_KEYWORDS.any { keyword -> combined.contains(keyword) }
        }

        internal fun isPrivateIpv4(address: InetAddress): Boolean {
            if (address !is Inet4Address || address.isLoopbackAddress || address.isLinkLocalAddress) {
                return false
            }
            val bytes = address.address
            if (bytes.size != 4) return false
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            return when {
                b0 == 10 -> true
                b0 == 172 && b1 in 16..31 -> true
                b0 == 192 && b1 == 168 -> true
                else -> false
            }
        }

        internal fun parseSsdpPacket(raw: String): SsdpPacketInfo? {
            val lines = raw.split("\r\n", "\n")
            val firstLine = lines.firstOrNull()?.trim() ?: return null
            val isSearchResponse = firstLine.startsWith("HTTP/1.", ignoreCase = true) &&
                firstLine.contains("200")
            val isNotify = firstLine.startsWith("NOTIFY", ignoreCase = true)
            if (!isSearchResponse && !isNotify) {
                return null
            }

            val headers = HashMap<String, String>()
            for (i in 1 until lines.size) {
                val line = lines[i]
                if (line.isBlank()) break
                val colon = line.indexOf(':')
                if (colon <= 0) continue
                val key = line.substring(0, colon).trim().lowercase()
                val value = line.substring(colon + 1).trim()
                headers[key] = value
            }

            return SsdpPacketInfo(
                isSearchResponse = isSearchResponse,
                nts = headers["nts"],
                location = headers["location"],
                usn = headers["usn"],
                st = headers["st"],
                nt = headers["nt"]
            )
        }

        internal fun extractUdnFromUsn(usn: String?): String? {
            val trimmed = usn?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val sep = trimmed.indexOf("::")
            return if (sep > 0) trimmed.substring(0, sep).trim() else trimmed
        }
    }
}
