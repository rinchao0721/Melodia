package com.lin0721.linmusic.core.dlna

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import android.provider.OpenableColumns
import com.lin0721.linmusic.core.log.AppLogger
import java.io.File
import java.io.InputStream

private const val TAG = "AndroidDlnaPlatform"

// 不持有组播锁时系统会丢弃 SSDP 组播包
class AndroidDlnaMulticastHook(context: Context) : DlnaMulticastHook {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    @Volatile
    private var multicastLock: WifiManager.MulticastLock? = null

    @Synchronized
    override fun acquire() {
        if (multicastLock?.isHeld == true) return
        multicastLock = runCatching {
            wifiManager?.createMulticastLock("melodia_dlna")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.onFailure {
            AppLogger.w(TAG, "获取 DLNA MulticastLock 失败", it)
        }.getOrNull()
    }

    @Synchronized
    override fun release() {
        val lock = multicastLock
        multicastLock = null
        runCatching {
            if (lock?.isHeld == true) {
                lock.release()
            }
        }.onFailure {
            AppLogger.w(TAG, "释放 DLNA MulticastLock 失败", it)
        }
    }
}

class AndroidDlnaStreamOpener(context: Context) : DlnaStreamOpener {

    private val contentResolver: ContentResolver = context.applicationContext.contentResolver

    override fun open(uri: String, offset: Long): DlnaOpenedStream? {
        val parsedUri = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val mimeType = runCatching { contentResolver.getType(parsedUri) }.getOrNull()
        val totalLength = resolveTotalLength(parsedUri)
        val input = runCatching { contentResolver.openInputStream(parsedUri) }
            .onFailure { AppLogger.w(TAG, "打开媒体流失败 uri=$uri", it) }
            .getOrNull() ?: return null

        if (offset > 0L) {
            val skippedOk = runCatching { skipFully(input, offset) }
                .onFailure { AppLogger.w(TAG, "跳过媒体流偏移失败 offset=$offset uri=$uri", it) }
                .isSuccess
            if (!skippedOk) {
                runCatching { input.close() }
                return null
            }
        }

        return DlnaOpenedStream(
            totalLength = totalLength,
            mimeType = mimeType,
            input = input
        )
    }

    private fun resolveTotalLength(uri: Uri): Long {
        val afdLength = runCatching {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length.takeIf { it >= 0L }
            }
        }.getOrNull()
        if (afdLength != null) return afdLength

        val queriedSize = runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (col >= 0 && !cursor.isNull(col)) cursor.getLong(col) else null
                } else {
                    null
                }
            }
        }.getOrNull()
        if (queriedSize != null && queriedSize >= 0L) return queriedSize

        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            val fileLen = uri.path?.let { File(it).takeIf { f -> f.isFile }?.length() }
            if (fileLen != null && fileLen >= 0L) return fileLen
        }
        return -1L
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val buf = ByteArray(8192)
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
                continue
            }
            val read = input.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
            if (read <= 0) break
            remaining -= read
        }
    }
}
