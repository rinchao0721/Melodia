package com.lin0721.linmusic.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

// 跨业务域共享的网易云基础数据模型，被 playlist/player/artist/library/home/search 等多个域的接口响应体引用。

// 空请求体，用于不需要参数的 POST 接口
@Serializable
class EmptyBody

@Serializable
data class Artist(
    val id: Long = 0,
    val name: String = "",
    val picUrl: String = "",
    val img1v1Url: String = "",
)

@Serializable
data class Album(
    val id: Long = 0,
    val name: String = "",
    val picUrl: String = "",
    // 仅专辑搜索结果（cloudsearch type=10）下发，歌曲内嵌 al 字段中不含此二项，已真机核实
    val artists: List<Artist> = emptyList(),
    val publishTime: Long = 0
)

@Serializable
data class Track(
    val id: Long = 0,
    val name: String = "",
    // 同时兼容 "ar" (常规接口) 和 "artists" (相似歌曲接口)
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @JsonNames("ar", "artists")
    val ar: List<Artist> = emptyList(),
    // 同时兼容 "al" (常规接口) 和 "album" (相似歌曲接口)
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @JsonNames("al", "album")
    val al: Album = Album(),
    val fee: Int = 0,
    val mv: Long = 0,
    val publishTime: Long = 0,
    // 同时兼容 "dt" (常规接口) 和 "duration" (旧式接口)
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @JsonNames("dt", "duration")
    val dt: Long = 0,
    // 歌曲播放与下载权限信息
    val privilege: SongPrivilege? = null,
    // 各档位文件信息，歌单详情、song/detail 等列表普遍下发，没有该档位时为 null
    val hr: SongFileInfo? = null,
    val sq: SongFileInfo? = null,
    val h: SongFileInfo? = null,
    val m: SongFileInfo? = null,
    val l: SongFileInfo? = null
)

@Serializable
data class SongFileInfo(
    val br: Int = 0,
    val sr: Int = 0
)

// 歌曲权限详情
@Serializable
data class SongPrivilege(
    // song/detail 顶层 privileges 数组靠它对应歌曲
    val id: Long = 0,
    val dlLevel: String? = null,
    val plLevel: String? = null,
    val flLevel: String? = null,
    val maxBrLevel: String? = null,
    val st: Int = 0 // 小于 0 为无版权或需解锁
)

// 把顶层 privileges 按歌曲 id 合并进 Track.privilege：已有 privilege 的保留，缺的补上
fun List<Track>.mergePrivileges(privileges: List<SongPrivilege>): List<Track> {
    if (isEmpty() || privileges.isEmpty()) return this
    val byId = HashMap<Long, SongPrivilege>(privileges.size)
    for (p in privileges) {
        if (p.id > 0) byId.putIfAbsent(p.id, p)
    }
    if (byId.isEmpty()) return this
    return map { track -> track.mergePrivilege(byId) }
}

// 补全单首歌曲的 privilege：已有 privilege 的保留，缺的按 id 从顶层 privileges 补上
fun Track.mergePrivilege(privileges: List<SongPrivilege>): Track {
    if (privilege != null || privileges.isEmpty() || id <= 0) return this
    val matched = privileges.firstOrNull { it.id == id } ?: return this
    return copy(privilege = matched)
}

private fun Track.mergePrivilege(byId: Map<Long, SongPrivilege>): Track {
    if (privilege != null || id <= 0) return this
    val matched = byId[id] ?: return this
    return copy(privilege = matched)
}

@Serializable
data class PlaylistCreator(
    val userId: Long = 0,
    val nickname: String = "",
    val avatarUrl: String = "",
)

// 歌单/专辑统一详情模型，playlist 域产出，create 域新建歌单后同样返回该结构
@Serializable
data class PlaylistDetail(
    val id: Long = 0,
    val name: String = "",
    val coverImgUrl: String = "",
    val description: String? = null,
    val playCount: Long = 0,
    val subscribed: Boolean = false,
    val creator: PlaylistCreator? = null,
    val tracks: List<Track> = emptyList(),
    // 仅歌单搜索结果（cloudsearch type=1000）下发，详情接口里 tracks 本身已能反映曲目数，此字段该场景不下发，已真机核实
    val trackCount: Int = 0,
    // 完整曲目 id 顺序表；playlist/detail 的 tracks 字段服务端会截断（约1000首），超出部分需按此列表分批用 song/detail 补全
    val trackIds: List<PlaylistTrackId> = emptyList(),
    // 仅专辑详情填充：专辑署名歌手
    val artists: List<Artist> = emptyList(),
    // 歌单可见性：0 公开，10 隐私；专辑无此字段
    val privacy: Int = 0
)

@Serializable
data class PlaylistTrackId(
    val id: Long = 0,
    // 加入歌单的时间戳（毫秒），专辑与部分接口不下发
    val at: Long = 0
)

// "我喜欢的音乐"是网易云的系统歌单，不能改名/改简介/换封面/删除/手动调整曲目顺序。
fun isLikedSongsPlaylist(name: String, playlistId: Long, uid: Long?): Boolean =
    name.contains("喜欢的音乐") || (uid != null && playlistId == uid)

// 歌手领域模型，artist/player/home 等多域共用
@Serializable
data class ArtistInfo(
    val id: Long,
    val name: String,
    val avatarUrl: String
)

// ======================= 歌手载荷模型（artist 域产出，player 域同样消费）=======================

@Serializable
data class ArtistDetailInfo(
    val id: Long = 0,
    val name: String = "",
    val cover: String = "",
    val avatar: String = "",
    val briefDesc: String = "",
    val albumSize: Int = 0,
    val musicSize: Int = 0,
    val identifyTag: List<String>? = null,
    val trans: String? = null, // 翻译名称
    val alias: List<String>? = null // 别名列表
)

@Serializable
data class ArtistAlbum(
    val id: Long = 0,
    val name: String = "",
    val picUrl: String = "",
    val publishTime: Long = 0,
    val size: Int = 0
)

// ======================= 评论载荷模型（core/comment 产出，player/playlist 消费）=======================

@Serializable
data class CommentItem(
    val commentId: Long = 0,
    val user: CommentUser = CommentUser(),
    val content: String = "",
    val time: Long = 0,
    val timeStr: String? = null,
    val likedCount: Int = 0,
    val liked: Boolean = false,
    val beReplied: List<BeRepliedComment>? = null,
    // 该评论下的子回复总数，用于"展开 N 条回复"入口的显示条件
    val replyCount: Int = 0,
    val parentCommentId: Long = 0,
    // 跨平台评论原始字符串 ID 与父评论 ID（酷狗评论需保留原始 ID 用于楼层/回复/删除）
    val commentKey: String = "",
    val parentCommentKey: String = ""
)

@Serializable
data class CommentUser(
    val userId: Long = 0,
    val nickname: String = "",
    val avatarUrl: String = "",
    val platform: com.lin0721.linmusic.core.source.MusicPlatform = com.lin0721.linmusic.core.source.MusicPlatform.NETEASE
)

@Serializable
data class BeRepliedComment(
    val user: CommentUser? = null,
    val content: String? = null,
    val beRepliedCommentId: Long? = null
)
