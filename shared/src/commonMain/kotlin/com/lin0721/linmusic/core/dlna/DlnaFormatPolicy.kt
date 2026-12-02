package com.lin0721.linmusic.core.dlna

object DlnaFormatPolicy {

    // 降级阶梯参考，实际重取地址由平台控制器完成
    val FALLBACK_QUALITY_LADDER: List<String> = listOf("flac", "mp3_320", "mp3_128")

    private val losslessMimes = setOf(
        "audio/flac",
        "audio/x-flac",
        "audio/wav",
        "audio/x-wav",
        "audio/wave",
        "audio/alac",
        "audio/x-alac"
    )

    // Sink 为空或含通配协议时返回 null，交给 SetAVTransportURI 的 714 兜底
    fun isSupported(sinkProtocols: List<String>, mimeType: String): Boolean? {
        if (sinkProtocols.isEmpty()) return null

        val targetFamily = normalizeFamily(mimeType)
        if (targetFamily.isEmpty()) return null

        val sinkMimes = mutableListOf<String>()
        for (entry in sinkProtocols) {
            val parts = entry.split(':')
            if (parts.size < 3) continue
            val protocol = parts[0].trim().lowercase()
            if (protocol != "http-get" && protocol != "*") continue
            val mime = parts[2].substringBefore(';').trim().lowercase()
            if (mime == "*") {
                return null
            }
            if (mime.isNotEmpty()) {
                sinkMimes += mime
            }
        }

        if (sinkMimes.isEmpty()) return false

        for (sinkMime in sinkMimes) {
            if (sinkMime == "audio/*" && targetFamily.startsWith("audio/")) {
                return true
            }
            if (normalizeFamily(sinkMime) == targetFamily) {
                return true
            }
        }
        return false
    }

    // m4a 分不清 AAC/ALAC，按有损处理
    fun isLossless(mimeType: String): Boolean {
        val clean = mimeType.substringBefore(';').trim().lowercase()
        return clean in losslessMimes
    }

    private fun normalizeFamily(mimeType: String): String {
        val clean = mimeType.substringBefore(';').trim().lowercase()
        return when (clean) {
            "audio/mpeg", "audio/mp3" -> "audio/mpeg"
            "audio/flac", "audio/x-flac" -> "audio/flac"
            "audio/mp4", "audio/x-m4a", "audio/m4a", "audio/aac" -> "audio/mp4"
            "audio/wav", "audio/x-wav", "audio/wave" -> "audio/wav"
            else -> clean
        }
    }
}