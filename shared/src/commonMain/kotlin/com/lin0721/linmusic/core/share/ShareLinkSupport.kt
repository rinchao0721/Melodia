package com.lin0721.linmusic.core.share

import java.net.URLEncoder

// 单曲与合集分享链接共用的参数清洗工具
internal object ShareLinkSupport {

    // 控制中文 UTF-8 编码后的中转链接长度，避免小尺寸二维码过密难扫
    private const val MAX_DISPLAY_META_LENGTH = 18
    private val INVALID_URL_SEGMENT_CHARS = charArrayOf('#', '?', '&', '/')

    fun cleanToken(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value.any { it.isWhitespace() || it in INVALID_URL_SEGMENT_CHARS }) return null
        return value
    }

    // 截断标题与歌手避免二维码过密，注意不拆断代理对
    fun cleanDisplayMeta(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.length <= MAX_DISPLAY_META_LENGTH) return trimmed
        val end = if (Character.isHighSurrogate(trimmed[MAX_DISPLAY_META_LENGTH - 1])) {
            MAX_DISPLAY_META_LENGTH - 1
        } else {
            MAX_DISPLAY_META_LENGTH
        }
        return trimmed.substring(0, end).trimEnd().takeIf { it.isNotEmpty() }
    }

    fun buildQuery(params: List<Pair<String, String>>): String =
        params.joinToString("&") { (k, v) -> "$k=${encodeQueryValue(v)}" }

    private fun encodeQueryValue(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
