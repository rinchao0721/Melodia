package com.lin0721.linmusic.core.share

import com.lin0721.linmusic.core.share.ShareLinkSupport.cleanDisplayMeta
import com.lin0721.linmusic.core.share.ShareLinkSupport.cleanToken
import com.lin0721.linmusic.core.source.MusicPlatform

// 可分享的合集类型，code 同时是中转页参数 k 与 melodia:// 的 host
enum class ShareCollectionKind(val code: String) {
    PLAYLIST("playlist"),
    ALBUM("album"),
    ARTIST("artist");

    companion object {
        fun fromCode(code: String?): ShareCollectionKind? =
            entries.firstOrNull { it.code == code?.trim()?.lowercase() }
    }
}

// 构建歌单、专辑、歌手的网页链接、二维码中转链接与协议深链，仅支持网易云与酷狗
object CollectionShareLink {

    const val COLLECTION_BRIDGE_BASE_URL = "https://rinchao0721.github.io/Melodia/share/c/"
    const val MELODIA_SCHEME_PREFIX = "melodia://"

    private val KUGOU_ID_REGEX = Regex("^[A-Za-z0-9_-]+$")

    fun platformCode(platform: MusicPlatform): String? = when (platform) {
        MusicPlatform.NETEASE -> "netease"
        MusicPlatform.KUGOU -> "kugou"
        else -> null
    }

    // 网易云要求正整数，酷狗只允许字母数字与下划线、连字符（歌单 id 形如 collection_3_…）
    fun cleanId(platform: MusicPlatform, raw: String?): String? = when (platform) {
        MusicPlatform.NETEASE -> raw?.trim()?.toLongOrNull()?.takeIf { it > 0L }?.toString()
        MusicPlatform.KUGOU -> cleanToken(raw)?.takeIf { KUGOU_ID_REGEX.matches(it) }
        else -> null
    }

    private fun buildQuery(
        platform: MusicPlatform,
        id: String?,
        title: String?,
        artist: String?,
        kind: ShareCollectionKind?
    ): String? {
        val platformCode = platformCode(platform) ?: return null
        val cleanId = cleanId(platform, id) ?: return null
        val params = buildList {
            kind?.let { add("k" to it.code) }
            add("p" to platformCode)
            add("id" to cleanId)
            cleanDisplayMeta(title)?.let { add("t" to it) }
            cleanDisplayMeta(artist)?.let { add("ar" to it) }
        }
        return ShareLinkSupport.buildQuery(params)
    }

    // 二维码中转页链接；title 为合集名，artist 为创建者或歌手名
    fun qrShareUrl(
        kind: ShareCollectionKind,
        platform: MusicPlatform,
        id: String?,
        title: String? = null,
        artist: String? = null
    ): String? = buildQuery(platform, id, title, artist, kind)?.let { "$COLLECTION_BRIDGE_BASE_URL?$it" }

    // melodia://playlist|album|artist 深链，host 已表达类型故不带 k
    fun melodiaUrl(
        kind: ShareCollectionKind,
        platform: MusicPlatform,
        id: String?,
        title: String? = null,
        artist: String? = null
    ): String? = buildQuery(platform, id, title, artist, null)?.let { "$MELODIA_SCHEME_PREFIX${kind.code}?$it" }

    // 原平台网页链接。
    // 酷狗网页版（www.kugou.com）为前端渲染的壳页面：/singer/info/{任意值}/ 返回完全相同的 HTML，
    // /yy/album/single/{album_id}.html 会跳到不可由 album_id 推导的 /album/info/{编码}/，
    // 歌单 /songlist/…、/yy/special/… 直接回首页，2026-12-07 实测均无法确认可用，故一律返回 null。
    fun webUrl(kind: ShareCollectionKind, platform: MusicPlatform, id: String?): String? {
        val cleanId = cleanId(platform, id) ?: return null
        return when (platform) {
            MusicPlatform.NETEASE -> "https://music.163.com/${kind.code}?id=$cleanId"
            else -> null
        }
    }
}
