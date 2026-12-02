package com.lin0721.linmusic.feature.search.data.dto

import com.lin0721.linmusic.core.model.Track
import kotlinx.serialization.Serializable

@Serializable
data class LyricSearchRequest(
    val keyword: String,
    val limit: Int = 30,
    val offset: Int = 0
)

// /weapi/search/resource/lyric 无结果时 data.resources 为 null
@Serializable
data class LyricSearchResponse(
    val code: Int = 0,
    val data: LyricSearchData? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class LyricSearchData(
    val resources: List<LyricSearchResource>? = null,
    val totalCount: Int = 0,
    val more: Boolean = false
)

@Serializable
data class LyricSearchResource(
    val song: Track? = null,
    val lyric: String = "",
    val matchedLyric: String = "",
    val highlightText: String = ""
)
