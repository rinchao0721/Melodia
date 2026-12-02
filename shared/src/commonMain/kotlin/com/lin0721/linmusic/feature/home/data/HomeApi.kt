package com.lin0721.linmusic.feature.home.data

import com.lin0721.linmusic.core.model.Album
import com.lin0721.linmusic.core.model.Artist
import com.lin0721.linmusic.core.model.EmptyBody
import com.lin0721.linmusic.core.model.SongPrivilege
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import retrofit2.http.Body
import retrofit2.http.POST

// 首页/发现页相关的网易云 Retrofit 接口定义。
interface HomeApi {

    // 首页区块页：服务端编排好的货架序列，支持 cursor 翻页。
    // 未登录也返回内容，只是不带个性化。必须走 eapi —— weapi 版本不下发 cursor，翻不了页。
    @POST("/eapi/homepage/block/page")
    suspend fun getHomeBlockPage(
        @Body body: HomeBlockPageRequest = HomeBlockPageRequest()
    ): HomeBlockPageResponse

    // 获取个性化推荐歌单（公开接口，无需登录）
    @POST("/eapi/personalized/playlist")
    suspend fun getPersonalizedPlaylists(
        @Body body: PersonalizedRequest = PersonalizedRequest()
    ): PersonalizedResponse

    // 获取每日推荐歌曲（需登录，每天 06:00 更新）
    @POST("/eapi/v3/discovery/recommend/songs")
    suspend fun getDailyRecommendSongs(
        @Body body: EmptyBody = EmptyBody()
    ): DailyRecommendSongsResponse

    // 日推歌曲“减少推荐”（需登录）
    @POST("/weapi/v2/discovery/recommend/dislike")
    suspend fun dislikeDailySong(
        @Body body: DislikeDailySongRequest
    ): DislikeDailySongResponse

    // 获取可用的历史日推日期列表（黑胶 VIP 功能）
    @POST("/weapi/discovery/recommend/songs/history/recent")
    suspend fun getHistoryRecommendDates(
        @Body body: EmptyBody = EmptyBody()
    ): HistoryDatesResponse

    // 获取指定日期的历史日推详情
    @POST("/weapi/discovery/recommend/songs/history/detail")
    suspend fun getHistoryRecommendDetail(
        @Body body: HistoryDetailRequest
    ): HistoryDetailResponse

    // 获取排行榜详情（含各榜单前三首歌曲）
    @POST("/eapi/toplist/detail")
    suspend fun getToplistDetail(
        @Body body: EmptyBody = EmptyBody()
    ): ToplistDetailResponse

    // 获取每日推荐风格配置列表（需登录）
    @POST("/xeapi/homepage/daily/song/config/get")
    suspend fun getDailySongCategoryConfig(
        @Body body: EmptyBody = EmptyBody()
    ): DailySongCategoryConfigResponse

    // 获取每日推荐风格歌曲列表（需登录）
    @POST("/xeapi/homepage/category/daily/song/list")
    suspend fun getCategoryDailySongs(
        @Body body: EmptyBody = EmptyBody()
    ): CategoryDailySongsResponse

    // 保存每日推荐风格标签选择（需登录）
    @POST("/xeapi/homepage/daily/song/tag/save")
    suspend fun saveDailySongTags(
        @Body body: DailySongTagSaveRequest
    ): DailySongTagSaveResponse

    // 获取用户「不感兴趣」列表（歌曲/歌手/播客 id，需登录）
    @POST("/xeapi/music/dislike/get")
    suspend fun getDislikeList(
        @Body body: EmptyBody = EmptyBody()
    ): DislikeListResponse
}

// ==================== 个性化推荐 ====================

@Serializable
data class PersonalizedRequest(
    val limit: Int = 30
)

// 个性化推荐响应
@Serializable
data class PersonalizedResponse(
    val code: Int = 0,
    val result: List<PersonalizedPlaylist> = emptyList(),
) {
    val isSuccess: Boolean get() = code == 200
}

// 个性化推荐歌单数据
@Serializable
data class PersonalizedData(
    // 推荐歌单列表
    val playlists: List<PersonalizedPlaylist> = emptyList(),
)

@Serializable
data class PersonalizedPlaylist(
    val id: Long = 0,
    val name: String = "",
    // 歌单封面
    val picUrl: String = "",
)

// ======================= 每日推荐歌曲模型 =======================

@Serializable
data class DailyRecommendSongsResponse(
    val code: Int = 0,
    val data: DailyRecommendData? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class RecommendReasonDto(
    val songId: Long = 0,
    val reason: String = ""
)

@Serializable
data class DailyRecommendData(
    val dailySongs: List<DailySong> = emptyList(),
    val recommendReasons: List<RecommendReasonDto> = emptyList()
)

@Serializable
data class DailySong(
    val id: Long = 0,
    val name: String = "",
    val ar: List<Artist> = emptyList(),
    val al: Album = Album(),
    val fee: Int = 0,
    val privilege: SongPrivilege? = null,
    val dt: Long = 0,
    // 推荐理由（例如："根据你喜欢的 xxx 推荐"）
    val reason: String? = null
)

@Serializable
data class DislikeDailySongRequest(
    val resId: Long,
    val resType: Int = 4,
    val sceneType: Int = 1
)

@Serializable
data class DislikeDailySongResponse(
    val code: Int = 0
) {
    val isSuccess: Boolean get() = code == 200
}

// ======================= 历史日推模型 =======================

@Serializable
data class HistoryDatesResponse(
    val code: Int = 0,
    val data: HistoryDatesData? = null
)

@Serializable
data class HistoryDatesData(
    @SerialName("dates")
    val list: List<String> = emptyList()
)

@Serializable
data class HistoryDetailRequest(
    val date: String
)

@Serializable
data class HistoryDetailResponse(
    val code: Int = 0,
    val data: HistoryDetailData? = null
)

@Serializable
data class HistoryDetailData(
    @SerialName("songs")
    val dailySongs: List<DailySong> = emptyList()
)

// ======================= 排行榜 DTO =======================

@Serializable
data class ToplistDetailResponse(
    val code: Int = 0,
    val list: List<ToplistDto> = emptyList()
)

@Serializable
data class ToplistDto(
    val id: Long = 0,
    val name: String = "",
    val coverImgUrl: String = "",
    val updateFrequency: String = "",
    // 部分榜单无歌曲预览数据
    val tracks: List<ToplistTrackDto>? = null
)

@Serializable
data class ToplistTrackDto(
    val first: String = "",  // 歌名
    val second: String = "" // 歌手
)

// ======================= 日推风格 DTO =======================

@Serializable
data class DailySongCategoryConfigResponse(
    val code: Int = 0,
    val data: DailySongCategoryConfigData? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class DailySongCategoryConfigData(
    val categorys: List<DailySongCategoryDto> = emptyList()
)

@Serializable
data class DailySongCategoryDto(
    val categoryId: Long = 0,
    val categoryName: String = "",
    val tagVOList: List<DailySongTagDto> = emptyList()
)

@Serializable
data class DailySongTagDto(
    val categoryId: Long = 0,
    val tagId: Long = 0,
    val tagName: String = ""
)

@Serializable
data class CategoryDailySongsResponse(
    val code: Int = 0,
    val data: CategoryDailySongsData? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class CategoryDailySongsData(
    val videoUrl: String? = null,
    val tags: DailySongCategoryDto? = null,
    val dailySongs: List<DailySong> = emptyList(),
    val alg: String? = null,
    val demote: Boolean = false
)

@Serializable
data class DailySongTagSaveRequest(
    // JSON 字符串：{"tagIds":[..],"categoryId":n}
    val tags: String
)

@Serializable
data class DailySongTagSelectionPayload(
    val tagIds: List<Long>,
    val categoryId: Long
)

@Serializable
data class DailySongTagSaveResponse(
    val code: Int = 0
) {
    val isSuccess: Boolean get() = code == 200
}

// ======================= 不感兴趣列表 DTO =======================

// 兼容服务端返回数值或字符串数字 ID
object FlexibleLongListSerializer : KSerializer<List<Long>> {
    private val delegate = ListSerializer(JsonElement.serializer())
    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun serialize(encoder: Encoder, value: List<Long>) {
        encoder.encodeSerializableValue(ListSerializer(Long.serializer()), value)
    }

    override fun deserialize(decoder: Decoder): List<Long> {
        val jsonDecoder = decoder as? JsonDecoder ?: return emptyList()
        val array = jsonDecoder.decodeJsonElement() as? JsonArray ?: return emptyList()
        return array.mapNotNull { item ->
            (item as? JsonPrimitive)?.let { prim ->
                prim.longOrNull ?: prim.content.trim().toLongOrNull()
            }
        }
    }
}

@Serializable
data class DislikeListResponse(
    val code: Int = 0,
    val data: DislikeListData? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class DislikeListData(
    @Serializable(with = FlexibleLongListSerializer::class)
    val songIdList: List<Long> = emptyList(),
    @Serializable(with = FlexibleLongListSerializer::class)
    val artistIdList: List<Long> = emptyList(),
    @Serializable(with = FlexibleLongListSerializer::class)
    val podcastIds: List<Long> = emptyList(),
    val checkPoint: Long = 0L
)
