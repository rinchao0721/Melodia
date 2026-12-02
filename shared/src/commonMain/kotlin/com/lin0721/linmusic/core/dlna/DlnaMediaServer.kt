package com.lin0721.linmusic.core.dlna

import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "DlnaMediaServer"
private const val MAX_HEADER_BYTES = 16 * 1024
private const val COPY_BUFFER_BYTES = 64 * 1024
private const val MAX_REGISTERED_ENTRIES = 4

sealed interface DlnaMediaSource {
    data class Remote(val url: String, val headers: Map<String, String> = emptyMap()) : DlnaMediaSource
    data class LocalFile(val path: String) : DlnaMediaSource
    data class Platform(val uri: String) : DlnaMediaSource
}

interface DlnaStreamOpener {
    // 返回总长度（未知为 -1）、MIME（可空）和从 offset 开始的输入流；打不开返回 null
    fun open(uri: String, offset: Long): DlnaOpenedStream?
}

data class DlnaOpenedStream(
    val totalLength: Long,
    val mimeType: String?,
    val input: InputStream
)

// 电视普遍不支持 HTTPS、302 和鉴权头，经本机转成局域网 http 地址
class DlnaMediaServer(
    private val streamOpener: DlnaStreamOpener? = null,
    private val httpClient: OkHttpClient = defaultMediaHttpClient(),
    private val portRange: IntRange = 18900..18910
) {
    private data class RegisteredEntry(
        val source: DlnaMediaSource,
        val mimeHint: String?,
        val ext: String,
        val requestCount: AtomicInteger = AtomicInteger(0)
    )

    private data class ByteRange(
        val start: Long,
        val end: Long?
    )

    private data class HttpRequestHead(
        val method: String,
        val path: String,
        val headers: Map<String, String>
    )

    private val lock = Any()
    private val entries = LinkedHashMap<String, RegisteredEntry>()
    private val secureRandom = SecureRandom()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var serverScope: CoroutineScope? = null

    @Volatile
    private var advertiseHost: String = "127.0.0.1"

    val port: Int
        get() = serverSocket?.localPort ?: -1

    val isRunning: Boolean
        get() = serverSocket?.let { !it.isClosed } == true

    fun start(advertiseIp: String = "127.0.0.1"): Int {
        synchronized(lock) {
            advertiseHost = advertiseIp.ifBlank { "127.0.0.1" }
            val existing = serverSocket
            if (existing != null && !existing.isClosed) {
                return existing.localPort
            }

            val socket = bindServerSocket()
            serverSocket = socket
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            serverScope = scope
            scope.launch {
                acceptLoop(socket, scope)
            }
            return socket.localPort
        }
    }

    fun stop() {
        val scopeToCancel: CoroutineScope?
        val socketToClose: ServerSocket?
        synchronized(lock) {
            scopeToCancel = serverScope
            socketToClose = serverSocket
            serverScope = null
            serverSocket = null
            entries.clear()
        }
        scopeToCancel?.cancel()
        runCatching { socketToClose?.close() }
    }

    fun register(source: DlnaMediaSource, mimeHint: String? = null, ext: String = ""): String {
        val cleanExt = ext.trim().trimStart('.').filter { it.isLetterOrDigit() }.lowercase()
        val token = generateToken()
        val boundPort: Int
        val host: String
        synchronized(lock) {
            entries[token] = RegisteredEntry(source = source, mimeHint = mimeHint, ext = cleanExt)
            while (entries.size > MAX_REGISTERED_ENTRIES) {
                val eldestKey = entries.entries.firstOrNull()?.key ?: break
                entries.remove(eldestKey)
            }
            boundPort = serverSocket?.localPort ?: -1
            host = advertiseHost
        }
        val suffix = if (cleanExt.isNotEmpty()) ".$cleanExt" else ""
        return "http://$host:$boundPort/m/$token$suffix"
    }

    fun unregisterAll() {
        synchronized(lock) {
            entries.clear()
        }
    }

    fun requestCount(token: String): Int =
        synchronized(lock) { entries[token] }?.requestCount?.get() ?: 0

    suspend fun probeMimeType(source: DlnaMediaSource): String? = withContext(Dispatchers.IO) {
        when (source) {
            is DlnaMediaSource.LocalFile -> guessMimeFromPath(source.path)
            is DlnaMediaSource.Platform -> {
                val openerMime = runCatching {
                    streamOpener?.open(source.uri, 0L)?.let { opened ->
                        opened.input.use { opened.mimeType }
                    }
                }.getOrNull()?.takeIf { it.isNotBlank() }
                openerMime ?: guessMimeFromPath(source.uri)
            }
            is DlnaMediaSource.Remote -> probeRemoteMime(source)
        }
    }

    private fun probeRemoteMime(source: DlnaMediaSource.Remote): String? {
        return try {
            val builder = Request.Builder().url(source.url).get()
            applySourceHeaders(builder, source.headers)
            builder.header("Range", "bytes=0-0")
            httpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) return null
                resp.header("Content-Type")
                    ?.substringBefore(';')
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.d(TAG, "探测远程 MIME 失败: ${e.message}")
            null
        }
    }

    private fun bindServerSocket(): ServerSocket {
        val bindAddr = InetAddress.getByName("0.0.0.0")
        for (candidatePort in portRange) {
            val socket = runCatching { ServerSocket(candidatePort, 50, bindAddr) }.getOrNull()
            if (socket != null) return socket
        }
        return ServerSocket(0, 50, bindAddr)
    }

    private suspend fun acceptLoop(socket: ServerSocket, scope: CoroutineScope) {
        while (scope.isActive && !socket.isClosed) {
            val client = try {
                socket.accept()
            } catch (_: IOException) {
                break
            }
            scope.launch(Dispatchers.IO) {
                handleClient(client)
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            try {
                socket.soTimeout = 15_000
                val head = readHttpRequestHead(socket.getInputStream()) ?: return
                val method = head.method.uppercase()
                if (method != "GET" && method != "HEAD") {
                    writeSimpleResponse(socket.getOutputStream(), 405, "Method Not Allowed")
                    return
                }
                val path = head.path.substringBefore('?')
                if (!path.startsWith("/m/")) {
                    writeSimpleResponse(socket.getOutputStream(), 404, "Not Found")
                    return
                }
                val token = path.removePrefix("/m/").substringBefore('.')
                val entry = synchronized(lock) { entries[token] }
                if (entry == null) {
                    writeSimpleResponse(socket.getOutputStream(), 404, "Not Found")
                    return
                }
                entry.requestCount.incrementAndGet()

                val rangeHeader = head.headers["range"]
                val parsedRange = if (rangeHeader != null) {
                    parseRangeHeader(rangeHeader) ?: run {
                        writeSimpleResponse(socket.getOutputStream(), 416, "Range Not Satisfiable")
                        return
                    }
                } else {
                    null
                }

                val isHead = method == "HEAD"
                val out = socket.getOutputStream()
                when (val src = entry.source) {
                    is DlnaMediaSource.LocalFile -> serveLocalFile(src, entry, parsedRange, isHead, out)
                    is DlnaMediaSource.Platform -> servePlatform(src, entry, parsedRange, isHead, out)
                    is DlnaMediaSource.Remote -> serveRemote(src, entry, parsedRange, isHead, out)
                }
            } catch (_: IOException) {
                // 电视中途断开（Broken pipe / Connection reset）属常态，静默结束
            } catch (e: Exception) {
                AppLogger.d(TAG, "处理媒体请求异常: ${e.message}")
            }
        }
    }

    private fun serveLocalFile(
        source: DlnaMediaSource.LocalFile,
        entry: RegisteredEntry,
        range: ByteRange?,
        isHead: Boolean,
        out: OutputStream
    ) {
        val file = File(source.path)
        if (!file.exists() || !file.isFile || !file.canRead()) {
            writeSimpleResponse(out, 404, "Not Found")
            return
        }
        val totalLength = file.length()
        val mime = resolveMime(entry.mimeHint, null, entry.ext, source.path)

        if (range == null) {
            writeMediaHeaders(
                out = out,
                statusCode = 200,
                statusText = "OK",
                mimeType = mime,
                contentLength = totalLength,
                contentRange = null
            )
            if (!isHead && totalLength > 0L) {
                RandomAccessFile(file, "r").use { raf ->
                    copyFromRandomAccess(raf, 0L, totalLength, out)
                }
            }
            return
        }

        val start = range.start
        val end = (range.end ?: (totalLength - 1)).coerceAtMost(totalLength - 1)
        if (totalLength <= 0L || start >= totalLength || start > end) {
            writeRangeNotSatisfiable(out, totalLength)
            return
        }
        val partLen = end - start + 1
        writeMediaHeaders(
            out = out,
            statusCode = 206,
            statusText = "Partial Content",
            mimeType = mime,
            contentLength = partLen,
            contentRange = "bytes $start-$end/$totalLength"
        )
        if (!isHead) {
            RandomAccessFile(file, "r").use { raf ->
                copyFromRandomAccess(raf, start, partLen, out)
            }
        }
    }

    private fun servePlatform(
        source: DlnaMediaSource.Platform,
        entry: RegisteredEntry,
        range: ByteRange?,
        isHead: Boolean,
        out: OutputStream
    ) {
        val opener = streamOpener
        if (opener == null) {
            writeSimpleResponse(out, 404, "Not Found")
            return
        }
        val offset = range?.start ?: 0L
        val opened = opener.open(source.uri, offset)
        if (opened == null) {
            writeSimpleResponse(out, 404, "Not Found")
            return
        }

        opened.input.use { input ->
            val totalLength = opened.totalLength
            val mime = resolveMime(entry.mimeHint, opened.mimeType, entry.ext, source.uri)

            if (range == null) {
                writeMediaHeaders(
                    out = out,
                    statusCode = 200,
                    statusText = "OK",
                    mimeType = mime,
                    contentLength = totalLength.takeIf { it >= 0L },
                    contentRange = null
                )
                if (!isHead) {
                    copyStream(input, out, limit = null)
                }
                return
            }

            if (totalLength >= 0L) {
                val end = (range.end ?: (totalLength - 1)).coerceAtMost(totalLength - 1)
                if (totalLength == 0L || offset >= totalLength || offset > end) {
                    writeRangeNotSatisfiable(out, totalLength)
                    return
                }
                val partLen = end - offset + 1
                writeMediaHeaders(
                    out = out,
                    statusCode = 206,
                    statusText = "Partial Content",
                    mimeType = mime,
                    contentLength = partLen,
                    contentRange = "bytes $offset-$end/$totalLength"
                )
                if (!isHead) {
                    copyStream(input, out, limit = partLen)
                }
            } else {
                val requestedEnd = range.end
                if (requestedEnd != null) {
                    val partLen = requestedEnd - offset + 1
                    if (partLen <= 0L) {
                        writeSimpleResponse(out, 416, "Range Not Satisfiable")
                        return
                    }
                    writeMediaHeaders(
                        out = out,
                        statusCode = 206,
                        statusText = "Partial Content",
                        mimeType = mime,
                        contentLength = partLen,
                        contentRange = "bytes $offset-$requestedEnd/*"
                    )
                    if (!isHead) {
                        copyStream(input, out, limit = partLen)
                    }
                } else {
                    writeMediaHeaders(
                        out = out,
                        statusCode = 206,
                        statusText = "Partial Content",
                        mimeType = mime,
                        contentLength = null,
                        contentRange = "bytes $offset-*/*"
                    )
                    if (!isHead) {
                        copyStream(input, out, limit = null)
                    }
                }
            }
        }
    }

    private fun serveRemote(
        source: DlnaMediaSource.Remote,
        entry: RegisteredEntry,
        range: ByteRange?,
        isHead: Boolean,
        out: OutputStream
    ) {
        if (range != null) {
            serveRemoteWithRange(source, entry, range, isHead, out)
            return
        }

        val reqBuilder = Request.Builder().url(source.url)
        applySourceHeaders(reqBuilder, source.headers)
        if (isHead) reqBuilder.head() else reqBuilder.get()

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                val code = if (resp.code == 404) 404 else 502
                writeSimpleResponse(out, code, if (code == 404) "Not Found" else "Bad Gateway")
                return
            }
            val upstreamLen = parseContentLength(resp)
            val upstreamMime = resp.header("Content-Type")?.substringBefore(';')?.trim()
            val mime = resolveMime(entry.mimeHint, upstreamMime, entry.ext, source.url)

            if (upstreamLen >= 0L) {
                writeMediaHeaders(
                    out = out,
                    statusCode = 200,
                    statusText = "OK",
                    mimeType = mime,
                    contentLength = upstreamLen,
                    contentRange = null
                )
                if (!isHead) {
                    resp.body?.byteStream()?.use { bodyStream ->
                        copyStream(bodyStream, out, limit = null)
                    }
                }
                return
            }
        }

        // 上游未返回 Content-Length 时，先用 Range: bytes=0-0 探测总长
        val probed = probeRemoteLength(source)
        val totalLen = probed?.first ?: -1L
        val probedMime = probed?.second
        val mime = resolveMime(entry.mimeHint, probedMime, entry.ext, source.url)

        if (totalLen >= 0L) {
            if (isHead) {
                writeMediaHeaders(
                    out = out,
                    statusCode = 200,
                    statusText = "OK",
                    mimeType = mime,
                    contentLength = totalLen,
                    contentRange = null
                )
                return
            }
            val fullReq = Request.Builder().url(source.url).get()
            applySourceHeaders(fullReq, source.headers)
            if (totalLen > 0L) {
                fullReq.header("Range", "bytes=0-${totalLen - 1}")
            }
            httpClient.newCall(fullReq.build()).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) {
                    writeSimpleResponse(out, 502, "Bad Gateway")
                    return
                }
                writeMediaHeaders(
                    out = out,
                    statusCode = 200,
                    statusText = "OK",
                    mimeType = mime,
                    contentLength = totalLen,
                    contentRange = null
                )
                resp.body?.byteStream()?.use { bodyStream ->
                    copyStream(bodyStream, out, limit = totalLen)
                }
            }
            return
        }

        // 兜底：整段无长度流式返回并记日志
        AppLogger.d(TAG, "上游未提供 Content-Length 且 0-0 探测失败，降级无长度流式传输: ${source.url}")
        val fallbackReq = Request.Builder().url(source.url)
        applySourceHeaders(fallbackReq, source.headers)
        if (isHead) fallbackReq.head() else fallbackReq.get()
        httpClient.newCall(fallbackReq.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                writeSimpleResponse(out, 502, "Bad Gateway")
                return
            }
            val fallbackMime = resolveMime(
                entry.mimeHint,
                resp.header("Content-Type")?.substringBefore(';')?.trim(),
                entry.ext,
                source.url
            )
            writeMediaHeaders(
                out = out,
                statusCode = 200,
                statusText = "OK",
                mimeType = fallbackMime,
                contentLength = null,
                contentRange = null
            )
            if (!isHead) {
                resp.body?.byteStream()?.use { bodyStream ->
                    copyStream(bodyStream, out, limit = null)
                }
            }
        }
    }

    private fun serveRemoteWithRange(
        source: DlnaMediaSource.Remote,
        entry: RegisteredEntry,
        range: ByteRange,
        isHead: Boolean,
        out: OutputStream
    ) {
        val rangeValue = if (range.end != null) {
            "bytes=${range.start}-${range.end}"
        } else {
            "bytes=${range.start}-"
        }
        val reqBuilder = Request.Builder().url(source.url)
        applySourceHeaders(reqBuilder, source.headers)
        reqBuilder.header("Range", rangeValue)
        if (isHead) reqBuilder.head() else reqBuilder.get()

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (resp.code == 416) {
                writeSimpleResponse(out, 416, "Range Not Satisfiable")
                return
            }
            if (!resp.isSuccessful && resp.code != 206) {
                val code = if (resp.code == 404) 404 else 502
                writeSimpleResponse(out, code, if (code == 404) "Not Found" else "Bad Gateway")
                return
            }

            val upstreamMime = resp.header("Content-Type")?.substringBefore(';')?.trim()
            val mime = resolveMime(entry.mimeHint, upstreamMime, entry.ext, source.url)
            val upstreamLen = parseContentLength(resp)

            if (resp.code == 206) {
                val contentRange = resp.header("Content-Range")
                    ?: if (upstreamLen >= 0L) {
                        val end = range.start + upstreamLen - 1
                        "bytes ${range.start}-$end/*"
                    } else {
                        null
                    }
                val finalLen = upstreamLen.takeIf { it >= 0L }
                    ?: parsePartLengthFromContentRange(contentRange)
                writeMediaHeaders(
                    out = out,
                    statusCode = 206,
                    statusText = "Partial Content",
                    mimeType = mime,
                    contentLength = finalLen,
                    contentRange = contentRange
                )
                if (!isHead) {
                    resp.body?.byteStream()?.use { bodyStream ->
                        copyStream(bodyStream, out, limit = finalLen)
                    }
                }
                return
            }

            // 上游忽略 Range 返回 200
            if (upstreamLen >= 0L) {
                val end = (range.end ?: (upstreamLen - 1)).coerceAtMost(upstreamLen - 1)
                if (upstreamLen == 0L || range.start >= upstreamLen || range.start > end) {
                    writeRangeNotSatisfiable(out, upstreamLen)
                    return
                }
                val partLen = end - range.start + 1
                writeMediaHeaders(
                    out = out,
                    statusCode = 206,
                    statusText = "Partial Content",
                    mimeType = mime,
                    contentLength = partLen,
                    contentRange = "bytes ${range.start}-$end/$upstreamLen"
                )
                if (!isHead) {
                    resp.body?.byteStream()?.use { bodyStream ->
                        skipFully(bodyStream, range.start)
                        copyStream(bodyStream, out, limit = partLen)
                    }
                }
            } else {
                AppLogger.d(TAG, "上游忽略 Range 且无 Content-Length，降级 200 无长度返回: ${source.url}")
                writeMediaHeaders(
                    out = out,
                    statusCode = 200,
                    statusText = "OK",
                    mimeType = mime,
                    contentLength = null,
                    contentRange = null
                )
                if (!isHead) {
                    resp.body?.byteStream()?.use { bodyStream ->
                        copyStream(bodyStream, out, limit = null)
                    }
                }
            }
        }
    }

    private fun probeRemoteLength(source: DlnaMediaSource.Remote): Pair<Long, String?>? {
        return try {
            val builder = Request.Builder().url(source.url).get()
            applySourceHeaders(builder, source.headers)
            builder.header("Range", "bytes=0-0")
            httpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) return null
                val mime = resp.header("Content-Type")?.substringBefore(';')?.trim()
                val totalFromRange = parseTotalFromContentRange(resp.header("Content-Range"))
                if (totalFromRange != null && totalFromRange >= 0L) {
                    return totalFromRange to mime
                }
                val len = parseContentLength(resp)
                if (resp.code == 200 && len >= 0L) len to mime else null
            }
        } catch (e: Exception) {
            AppLogger.d(TAG, "Range 0-0 探测总长失败: ${e.message}")
            null
        }
    }

    private fun readHttpRequestHead(input: InputStream): HttpRequestHead? {
        val buffer = ByteArrayOutputStream(1024)
        var state = 0
        var totalRead = 0
        while (totalRead < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return null
            buffer.write(b)
            totalRead++
            state = when (state) {
                0 -> if (b == '\r'.code) 1 else if (b == '\n'.code) 2 else 0
                1 -> if (b == '\n'.code) 2 else 0
                2 -> if (b == '\r'.code) 3 else if (b == '\n'.code) 4 else 0
                3 -> if (b == '\n'.code) 4 else 0
                else -> 0
            }
            if (state == 4) break
        }
        if (state != 4) return null

        val raw = buffer.toString(Charsets.ISO_8859_1.name())
        val lines = raw.split("\r\n", "\n")
        val requestLine = lines.firstOrNull()?.trim().orEmpty()
        val parts = requestLine.split(' ')
        if (parts.size < 3 || !parts[2].startsWith("HTTP/", ignoreCase = true)) {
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

        return HttpRequestHead(
            method = parts[0].trim(),
            path = parts[1].trim(),
            headers = headers
        )
    }

    private fun parseRangeHeader(raw: String): ByteRange? {
        val value = raw.trim().lowercase()
        if (!value.startsWith("bytes=")) return null
        val spec = value.removePrefix("bytes=").trim()
        if (spec.contains(',')) return null
        val dash = spec.indexOf('-')
        if (dash <= 0) return null
        val start = spec.substring(0, dash).trim().toLongOrNull() ?: return null
        if (start < 0L) return null
        val endStr = spec.substring(dash + 1).trim()
        val end = if (endStr.isEmpty()) {
            null
        } else {
            val parsedEnd = endStr.toLongOrNull() ?: return null
            if (parsedEnd < start) return null
            parsedEnd
        }
        return ByteRange(start, end)
    }

    private fun writeMediaHeaders(
        out: OutputStream,
        statusCode: Int,
        statusText: String,
        mimeType: String,
        contentLength: Long?,
        contentRange: String?
    ) {
        val dlnaFeatures = DlnaDidl.protocolInfoFor(mimeType).split(':').getOrNull(3) ?: "*"
        val headerText = buildString {
            append("HTTP/1.1 $statusCode $statusText\r\n")
            append("Accept-Ranges: bytes\r\n")
            append("Content-Type: $mimeType\r\n")
            if (contentLength != null && contentLength >= 0L) {
                append("Content-Length: $contentLength\r\n")
            }
            if (!contentRange.isNullOrBlank()) {
                append("Content-Range: $contentRange\r\n")
            }
            append("transferMode.dlna.org: Streaming\r\n")
            append("contentFeatures.dlna.org: $dlnaFeatures\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        out.write(headerText.toByteArray(Charsets.ISO_8859_1))
        out.flush()
    }

    private fun writeRangeNotSatisfiable(out: OutputStream, totalLength: Long) {
        val headerText = buildString {
            append("HTTP/1.1 416 Range Not Satisfiable\r\n")
            append("Content-Range: bytes */$totalLength\r\n")
            append("Content-Length: 0\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        out.write(headerText.toByteArray(Charsets.ISO_8859_1))
        out.flush()
    }

    private fun writeSimpleResponse(out: OutputStream, code: Int, message: String) {
        val headerText = "HTTP/1.1 $code $message\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        out.write(headerText.toByteArray(Charsets.ISO_8859_1))
        out.flush()
    }

    private fun copyFromRandomAccess(raf: RandomAccessFile, offset: Long, length: Long, out: OutputStream) {
        raf.seek(offset)
        val buf = ByteArray(COPY_BUFFER_BYTES)
        var remaining = length
        while (remaining > 0L) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = raf.read(buf, 0, toRead)
            if (read <= 0) break
            out.write(buf, 0, read)
            remaining -= read
        }
        out.flush()
    }

    private fun copyStream(input: InputStream, out: OutputStream, limit: Long?) {
        val buf = ByteArray(COPY_BUFFER_BYTES)
        var remaining = limit ?: Long.MAX_VALUE
        while (remaining > 0L) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = input.read(buf, 0, toRead)
            if (read <= 0) break
            out.write(buf, 0, read)
            if (limit != null) remaining -= read
        }
        out.flush()
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val skipBuf = ByteArray(8192)
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
                continue
            }
            val read = input.read(skipBuf, 0, minOf(skipBuf.size.toLong(), remaining).toInt())
            if (read <= 0) break
            remaining -= read
        }
    }

    private fun applySourceHeaders(builder: Request.Builder, headers: Map<String, String>) {
        for ((key, value) in headers) {
            if (key.equals("Range", ignoreCase = true) || key.equals("Host", ignoreCase = true)) {
                continue
            }
            builder.header(key, value)
        }
    }

    private fun parseContentLength(resp: Response): Long {
        val headerLen = resp.header("Content-Length")?.trim()?.toLongOrNull()
        if (headerLen != null && headerLen >= 0L) return headerLen
        return resp.body?.contentLength()?.takeIf { it >= 0L } ?: -1L
    }

    private fun parseTotalFromContentRange(header: String?): Long? {
        val slash = header?.substringAfter('/', "")?.trim() ?: return null
        if (slash.isEmpty() || slash == "*") return null
        return slash.toLongOrNull()
    }

    private fun parsePartLengthFromContentRange(header: String?): Long? {
        val rangePart = header?.substringAfter("bytes ", "")?.substringBefore('/')?.trim() ?: return null
        val dash = rangePart.indexOf('-')
        if (dash <= 0) return null
        val start = rangePart.substring(0, dash).trim().toLongOrNull() ?: return null
        val end = rangePart.substring(dash + 1).trim().toLongOrNull() ?: return null
        return if (end >= start) end - start + 1 else null
    }

    private fun resolveMime(
        mimeHint: String?,
        detectedMime: String?,
        ext: String,
        pathOrUrl: String
    ): String {
        val fromHint = mimeHint?.substringBefore(';')?.trim()?.takeIf { it.isNotEmpty() }
        if (fromHint != null) return fromHint
        val fromDetected = detectedMime?.substringBefore(';')?.trim()?.takeIf { it.isNotEmpty() }
        if (fromDetected != null) return fromDetected
        return guessMimeFromExt(ext) ?: guessMimeFromPath(pathOrUrl) ?: "application/octet-stream"
    }

    private fun generateToken(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun defaultMediaHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        internal fun guessMimeFromPath(pathOrUrl: String): String? {
            val cleanPath = pathOrUrl.substringBefore('?').substringBefore('#')
            val ext = cleanPath.substringAfterLast('.', "").lowercase()
            return guessMimeFromExt(ext)
        }

        internal fun guessMimeFromExt(ext: String): String? = when (ext.trimStart('.').lowercase()) {
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "wav" -> "audio/wav"
            "ogg", "opus" -> "audio/ogg"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> null
        }
    }
}