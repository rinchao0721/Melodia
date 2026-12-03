package com.lin0721.linmusic.core.download.data

import com.lin0721.linmusic.core.player.data.FreeTrialInfo
import com.lin0721.linmusic.core.player.data.FreeTrialPrivilege
import com.lin0721.linmusic.core.player.data.isNeteaseTrialAudio
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

interface DownloadApi {

    // 获取客户端下载直链
    @POST("/eapi/song/enhance/download/url/v1")
    suspend fun getSongDownloadUrl(
        @Body body: SongDownloadUrlRequest
    ): SongDownloadUrlResponse
}

@Serializable
data class SongDownloadUrlRequest(
    val id: Long,
    val level: String,
    val immerseType: String = "c51"
)

@Serializable
data class SongDownloadUrlResponse(
    val code: Int = 0,
    val data: SongDownloadUrlItem? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class SongDownloadUrlItem(
    val id: Long = 0,
    val url: String? = null,
    val level: String? = null,
    val encodeType: String? = null,
    val br: Long = 0,
    val size: Long = 0,
    val md5: String? = null,
    val type: String? = null,
    // 试听限制信息
    val freeTrialInfo: FreeTrialInfo? = null,
    val freeTrialPrivilege: FreeTrialPrivilege? = null,
    val time: Long = 0,
    val code: Int = 0,
    val fee: Int = 0,
    val payed: Int = 0,
    val message: String? = null,
)

// 判断下载音频是否属于试听片段或口播提示音
fun SongDownloadUrlItem.isTrialAudio(expectedDurationMs: Long = 0L): Boolean = isNeteaseTrialAudio(
    url = url,
    hasFreeTrialInfo = freeTrialInfo != null,
    cannotListenReason = freeTrialPrivilege?.cannotListenReason ?: 0,
    returnedDurationMs = time,
    expectedDurationMs = expectedDurationMs
)
