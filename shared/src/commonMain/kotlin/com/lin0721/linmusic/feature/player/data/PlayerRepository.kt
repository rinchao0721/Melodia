package com.lin0721.linmusic.feature.player.data

import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.feature.player.domain.SongWikiData
import kotlinx.coroutines.flow.Flow

// 播放器详情页数据仓储（player 业务域，仅服务于 PlayerViewModel）
interface PlayerRepository {

    fun getSongDetail(songId: Long): Flow<Result<Track>>

    // 批量获取歌曲详情，单次不要超过服务端约1000首的上限，调用方自行分批
    fun getSongDetails(songIds: List<Long>): Flow<Result<List<Track>>>

    // 获取合并后的歌曲详情与百科信息
    fun getSongWiki(songId: Long): Flow<Result<SongWikiData>>

    // 第一段副歌的起始时间（毫秒），没有副歌数据时为 null
    fun getChorusStartTime(songId: Long): Flow<Result<Long?>>

    // 获取歌曲动态封面视频地址，无动态封面时为 null
    fun getDynamicCover(songId: Long): Flow<Result<String?>>

    // 获取歌曲 MV 播放地址（resolution 为清晰度 480/720/1080），无 MV 时为 null
    fun getMvUrl(songId: Long, resolution: Int = 720): Flow<Result<String?>>
}
