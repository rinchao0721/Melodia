package com.lin0721.linmusic.feature.search.data.dto

import com.lin0721.linmusic.core.model.Track
import kotlinx.serialization.Serializable

// /eapi/search/suggest/keyword/get 新版移动端搜索联想（含直达歌曲卡与标签高亮）
@Serializable
data class SearchSuggestMobileRequest(
    val keyword: String
)

@Serializable
data class SearchSuggestMobileResponse(
    val code: Int = 0,
    val data: SearchSuggestMobileData? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class SearchSuggestMobileData(
    val recTitle: String? = null,
    val suggests: List<SearchSuggestMobileItem> = emptyList(),
    val recs: List<SearchSuggestMobileItem> = emptyList(),
    val demote: Boolean = false
)

@Serializable
data class SearchSuggestMobileItem(
    val keyword: String = "",
    // 服务端下发为 JSON 字符串，需二次反序列化为 SearchSuggestHighlightDto 列表
    val highLightInfo: String? = null,
    val tag: String? = null,
    val skinType: String? = null,
    val tagUrl: String? = null,
    val resourceType: String? = null,
    val relatedResource: SearchSuggestRelatedResource? = null
)

@Serializable
data class SearchSuggestRelatedResource(
    val resourceType: String? = null,
    val resourceId: String? = null,
    val baseInfo: SearchSuggestBaseInfo? = null,
    val extInfo: SearchSuggestExtInfo? = null,
    val action: String? = null
)

@Serializable
data class SearchSuggestBaseInfo(
    val simpleSongData: Track? = null
)

@Serializable
data class SearchSuggestExtInfo(
    val artistTns: List<String> = emptyList()
)

@Serializable
data class SearchSuggestHighlightDto(
    val text: String = "",
    val highLighted: Boolean = false
)

// /weapi/search/suggest/keyword 真机核实：无结果时 result 为空对象，allMatch 字段缺省
@Serializable
data class SearchSuggestResponse(
    val code: Int = 0,
    val result: SearchSuggestResult? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class SearchSuggestResult(
    val allMatch: List<SearchSuggestKeyword>? = null
)

@Serializable
data class SearchSuggestKeyword(
    val keyword: String = ""
)

@Serializable
data class SearchSuggestRequest(
    val s: String
)

// /weapi/search/suggest/web 真机核实：专辑只有 picId，没有封面地址
@Serializable
data class SearchSuggestWebResponse(
    val code: Int = 0,
    val result: SearchSuggestWebResult? = null
) {
    val isSuccess: Boolean get() = code == 200
}

@Serializable
data class SearchSuggestWebResult(
    val artists: List<SuggestArtist>? = null,
    val albums: List<SuggestAlbum>? = null
)

@Serializable
data class SuggestArtist(
    val id: Long = 0,
    val name: String = "",
    val picUrl: String? = null,
    val img1v1Url: String? = null
)

@Serializable
data class SuggestAlbum(
    val id: Long = 0,
    val name: String = "",
    val artist: SuggestArtist? = null
)
