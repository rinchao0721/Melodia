package com.lin0721.linmusic.core.deeplink

import com.lin0721.linmusic.core.share.CollectionShareLink
import com.lin0721.linmusic.core.share.ShareCollectionKind
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.core.source.SourceHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.util.concurrent.TimeUnit

// 外链可能指向的具体目标
sealed interface SongLinkTarget {
    data class Song(val id: Long) : SongLinkTarget
    data class ExternalSong(
        val platform: MusicPlatform,
        val id: String,
        val albumId: String? = null,
        val title: String? = null,
        val artist: String? = null
    ) : SongLinkTarget
    data class Playlist(val id: Long, val isAlbum: Boolean) : SongLinkTarget
    data class Artist(val id: Long) : SongLinkTarget
    // 酷狗等非网易云平台的歌单、专辑、歌手，id 为平台原始标识
    data class ExternalCollection(
        val platform: MusicPlatform,
        val kind: ShareCollectionKind,
        val id: String,
        val title: String? = null,
        val artist: String? = null
    ) : SongLinkTarget
}

val SongLinkTarget.typeLabel: String
    get() {
        val common = com.lin0721.linmusic.core.i18n.AppI18n.current.common
        return when (this) {
            is SongLinkTarget.Song,
            is SongLinkTarget.ExternalSong -> common.linkTypeSong
            is SongLinkTarget.Playlist -> if (isAlbum) common.linkTypeAlbum else common.linkTypePlaylist
            is SongLinkTarget.Artist -> common.linkTypeArtist
            is SongLinkTarget.ExternalCollection -> when (kind) {
                ShareCollectionKind.PLAYLIST -> common.linkTypePlaylist
                ShareCollectionKind.ALBUM -> common.linkTypeAlbum
                ShareCollectionKind.ARTIST -> common.linkTypeArtist
            }
        }
    }

val SongLinkTarget.isSongTarget: Boolean
    get() = this is SongLinkTarget.Song || this is SongLinkTarget.ExternalSong

// 网易云、QQ 音乐、酷狗单曲链接，以及 Melodia 中转页与 melodia://song 协议解析
object NeteaseLink {

    private const val MAX_REDIRECT_HOPS = 5
    private const val SHORT_LINK_UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    private val shortLinkClient by lazy {
        SourceHttpClient.client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    // 域名后可带 /m/ 与 /#/ 前缀，类型关键字必须在 ? 之前，禁止跨越 ? 匹配查询参数名
    private val QUERY_LINK = Regex(
        """(?:^|[^A-Za-z0-9.])(?:https?://)?(?:y\.)?music\.163\.com/(?:m/)?(?:#/)?(?:m/)?(song|playlist|album|artist)(?:/[^\s?#]*)?\?(?:[^\s#]*&)?id=(\d+)""",
        RegexOption.IGNORE_CASE
    )

    // RESTful 路径形式：music.163.com/song/12345、music.163.com/m/song/12345、y.music.163.com/m/playlist/12345?xxx
    private val PATH_LINK = Regex(
        """(?:^|[^A-Za-z0-9.])(?:https?://)?(?:y\.)?music\.163\.com/(?:m/)?(?:#/)?(?:m/)?(song|playlist|album|artist)/(\d+)(?=$|[^0-9])""",
        RegexOption.IGNORE_CASE
    )

    private val SHORT_LINK = Regex("""https?://163cn\.tv/[A-Za-z0-9]+""", RegexOption.IGNORE_CASE)

    // 网页上「打开 App」按钮用的私有协议，形如 orpheus://song/411314657
    private val ORPHEUS_LINK = Regex("""orpheus://(song|playlist|album|artist)/(\d+)""", RegexOption.IGNORE_CASE)

    private val MELODIA_SHARE_BRIDGE_LINK = Regex(
        """(?:^|[^A-Za-z0-9.])((?:https?://)?rinchao0721\.github\.io/Melodia/share/?\?[^\s#]+)""",
        RegexOption.IGNORE_CASE
    )

    // 合集中转页 share/c/，与 share/? 互不包含
    private val MELODIA_COLLECTION_BRIDGE_LINK = Regex(
        """(?:^|[^A-Za-z0-9.])((?:https?://)?rinchao0721\.github\.io/Melodia/share/c/?\?[^\s#]+)""",
        RegexOption.IGNORE_CASE
    )

    private val MELODIA_COLLECTION_SCHEME_LINK = Regex(
        """melodia://(playlist|album|artist)/?(\?[^\s#]+)""",
        RegexOption.IGNORE_CASE
    )

    private val MELODIA_SCHEME_LINK = Regex(
        """(melodia://song/?\?[^\s#]+)""",
        RegexOption.IGNORE_CASE
    )

    private val QQ_SONG_LINK = Regex(
        """(?:^|[^A-Za-z0-9.])(?:https?://)?y\.qq\.com/n/ryqq/songDetail/([A-Za-z0-9_-]+)(?=$|[/?#\s])""",
        RegexOption.IGNORE_CASE
    )

    private val KUGOU_SONG_LINK = Regex(
        """(?:^|[^A-Za-z0-9.])(?:https?://)?(?:www\.)?kugou\.com/song/?(?:\?[^\s#]*)?#([^\s]+)""",
        RegexOption.IGNORE_CASE
    )

    private val ALLOWED_SCHEMES = setOf("http", "https", "orpheus", "melodia")

    private fun toTarget(type: String, id: Long): SongLinkTarget = when (type.lowercase()) {
        "song" -> SongLinkTarget.Song(id)
        "album" -> SongLinkTarget.Playlist(id, isAlbum = true)
        "playlist" -> SongLinkTarget.Playlist(id, isAlbum = false)
        else -> SongLinkTarget.Artist(id)
    }

    private fun parseBridgeUrl(httpUrl: HttpUrl?): SongLinkTarget? {
        if (httpUrl == null) return null
        val platformKey = httpUrl.queryParameter("p")?.trim()?.lowercase() ?: return null
        val rawId = httpUrl.queryParameter("id")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val albumId = httpUrl.queryParameter("a")?.trim()?.takeIf { it.isNotEmpty() && it != "0" }
        val title = httpUrl.queryParameter("t")?.trim()?.takeIf { it.isNotEmpty() }
        val artist = httpUrl.queryParameter("ar")?.trim()?.takeIf { it.isNotEmpty() }
        return when (platformKey) {
            "netease" -> rawId.toLongOrNull()?.takeIf { it > 0L }?.let { SongLinkTarget.Song(it) }
            "qq" -> SongLinkTarget.ExternalSong(
                platform = MusicPlatform.QQ,
                id = rawId,
                albumId = albumId,
                title = title,
                artist = artist
            )
            "kugou" -> SongLinkTarget.ExternalSong(
                platform = MusicPlatform.KUGOU,
                id = rawId,
                albumId = albumId,
                title = title,
                artist = artist
            )
            else -> null
        }
    }

    // 合集中转链接与深链：k 取自参数，深链则取自 host；网易云复用既有目标，其余仅支持酷狗
    private fun parseCollectionUrl(httpUrl: HttpUrl?, kindOverride: ShareCollectionKind? = null): SongLinkTarget? {
        if (httpUrl == null) return null
        val kind = kindOverride ?: ShareCollectionKind.fromCode(httpUrl.queryParameter("k")) ?: return null
        val platform = when (httpUrl.queryParameter("p")?.trim()?.lowercase()) {
            "netease" -> MusicPlatform.NETEASE
            "kugou" -> MusicPlatform.KUGOU
            else -> return null
        }
        val id = CollectionShareLink.cleanId(platform, httpUrl.queryParameter("id")) ?: return null
        val title = httpUrl.queryParameter("t")?.trim()?.takeIf { it.isNotEmpty() }
        val artist = httpUrl.queryParameter("ar")?.trim()?.takeIf { it.isNotEmpty() }
        if (platform == MusicPlatform.NETEASE) {
            val numericId = id.toLongOrNull() ?: return null
            return when (kind) {
                ShareCollectionKind.PLAYLIST -> SongLinkTarget.Playlist(numericId, isAlbum = false)
                ShareCollectionKind.ALBUM -> SongLinkTarget.Playlist(numericId, isAlbum = true)
                ShareCollectionKind.ARTIST -> SongLinkTarget.Artist(numericId)
            }
        }
        return SongLinkTarget.ExternalCollection(platform, kind, id, title, artist)
    }

    private fun parseKugouFragment(fragment: String): SongLinkTarget.ExternalSong? {
        val parsed = "https://kugou.local/song?$fragment".toHttpUrlOrNull() ?: return null
        val hash = parsed.queryParameter("hash")
            ?.trim()
            ?.trimEnd { !it.isLetterOrDigit() && it != '_' && it != '-' }
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        val albumId = parsed.queryParameter("album_id")
            ?.trim()
            ?.trimEnd { !it.isLetterOrDigit() && it != '_' && it != '-' }
            ?.takeIf { it.isNotEmpty() && it != "0" }
        return SongLinkTarget.ExternalSong(
            platform = MusicPlatform.KUGOU,
            id = hash,
            albumId = albumId
        )
    }

    private fun hasSupportedSchemeOrBareDomain(text: String): Boolean {
        val schemeMatch = Regex("""([A-Za-z][A-Za-z0-9+.-]*):""").find(text)
        // 如果文本本身以某私有 scheme 开头（例如 javascript: 或 intent:），仅允许 http/https/orpheus/melodia
        // 但整段分享文案可能包含 "《歌名》: ..."，因此重点校验 URL 自身的 scheme
        val candidateUrlScheme = Regex("""([A-Za-z][A-Za-z0-9+.-]*)://""").findAll(text)
            .map { it.groupValues[1].lowercase() }
            .toList()
        if (candidateUrlScheme.isEmpty()) {
            // 无 scheme 仅接受 domain 形式（如 music.163.com/song?id=123），排除 javascript: 等
            return schemeMatch == null || !schemeMatch.groupValues[1].equals("javascript", ignoreCase = true)
        }
        return candidateUrlScheme.any { it in ALLOWED_SCHEMES }
    }

    // 从链接或整段分享文案里取歌曲 id，取不到说明不是网易云单曲链接
    fun songId(text: String?): Long? = (target(text) as? SongLinkTarget.Song)?.id

    // 解析链接或分享文案中的目标（支持网易云、QQ、酷狗、单曲与合集中转页、melodia:// 深链）
    fun target(text: String?): SongLinkTarget? {
        if (text.isNullOrBlank()) return null
        if (!hasSupportedSchemeOrBareDomain(text)) return null

        MELODIA_COLLECTION_SCHEME_LINK.find(text)?.let { match ->
            val kind = ShareCollectionKind.fromCode(match.groupValues[1])
            val url = "https://melodia.local/collection${match.groupValues[2]}".toHttpUrlOrNull()
            parseCollectionUrl(url, kind)?.let { return it }
        }
        MELODIA_COLLECTION_BRIDGE_LINK.find(text)?.let { match ->
            val rawUrl = match.groupValues[1]
            val normalized = if (rawUrl.contains("://")) rawUrl else "https://$rawUrl"
            parseCollectionUrl(normalized.toHttpUrlOrNull())?.let { return it }
        }
        MELODIA_SCHEME_LINK.find(text)?.let { match ->
            val normalized = match.groupValues[1].replaceFirst(
                Regex("""^melodia://song/?""", RegexOption.IGNORE_CASE),
                "https://melodia.local/song"
            )
            parseBridgeUrl(normalized.toHttpUrlOrNull())?.let { return it }
        }
        MELODIA_SHARE_BRIDGE_LINK.find(text)?.let { match ->
            val rawUrl = match.groupValues[1]
            val normalized = if (rawUrl.contains("://")) rawUrl else "https://$rawUrl"
            parseBridgeUrl(normalized.toHttpUrlOrNull())?.let { return it }
        }
        QQ_SONG_LINK.find(text)?.let { match ->
            val mid = match.groupValues[1].trim().takeIf { it.isNotEmpty() }
            if (mid != null) return SongLinkTarget.ExternalSong(MusicPlatform.QQ, mid)
        }
        KUGOU_SONG_LINK.find(text)?.let { match ->
            parseKugouFragment(match.groupValues[1])?.let { return it }
        }

        ORPHEUS_LINK.find(text)?.let { match ->
            val id = match.groupValues[2].toLongOrNull() ?: return null
            return toTarget(match.groupValues[1], id)
        }
        PATH_LINK.find(text)?.let { match ->
            val id = match.groupValues[2].toLongOrNull() ?: return null
            return toTarget(match.groupValues[1], id)
        }
        QUERY_LINK.find(text)?.let { match ->
            val id = match.groupValues[2].toLongOrNull() ?: return null
            return toTarget(match.groupValues[1], id)
        }
        return null
    }

    fun shortLink(text: String?): String? = text?.let { SHORT_LINK.find(it)?.value }

    // 判断文本是否包含直接可识别链接或待解析短链
    fun containsRecognizableLink(text: String?): Boolean =
        target(text) != null || shortLink(text) != null

    // 短链本身不含 id，跟随重定向最多 5 跳拿最终地址
    suspend fun resolve(shortLink: String): SongLinkTarget? = withContext(Dispatchers.IO) {
        runCatching {
            var currentUrl = shortLink
            repeat(MAX_REDIRECT_HOPS) {
                target(currentUrl)?.let { return@runCatching it }
                val parsed = currentUrl.toHttpUrlOrNull() ?: return@runCatching null
                if (parsed.scheme.lowercase() !in setOf("http", "https")) {
                    return@runCatching null
                }
                val request = Request.Builder()
                    .url(parsed)
                    .header("User-Agent", SHORT_LINK_UA)
                    .get()
                    .build()
                val location = shortLinkClient.newCall(request).execute().use { response ->
                    val finalUrl = response.request.url.toString()
                    target(finalUrl)?.let { return@runCatching it }
                    if (response.code in 300..399) {
                        response.header("Location")
                    } else {
                        null
                    }
                } ?: return@runCatching target(currentUrl)

                if (location.startsWith("orpheus://", ignoreCase = true) ||
                    location.startsWith("melodia://", ignoreCase = true)
                ) {
                    return@runCatching target(location)
                }
                val resolved = parsed.resolve(location) ?: return@runCatching null
                if (resolved.scheme.lowercase() !in setOf("http", "https")) {
                    return@runCatching null
                }
                currentUrl = resolved.toString()
            }
            target(currentUrl)
        }.getOrNull()
    }
}
