package com.lin0721.linmusic.feature.search.domain

import com.lin0721.linmusic.core.model.Track

// 联想词高亮片段
data class SuggestionHighlightSpan(
    val text: String,
    val highlighted: Boolean
)

// 联想条目：实体类直接跳详情/播放，关键词类进结果页
sealed interface SearchSuggestion {
    val text: String

    data class Keyword(
        override val text: String,
        val tag: String? = null,
        val tagUrl: String? = null,
        val highlights: List<SuggestionHighlightSpan> = emptyList()
    ) : SearchSuggestion

    data class SongMatch(
        val track: Track,
        override val text: String = track.name,
        val tag: String? = null,
        val highlights: List<SuggestionHighlightSpan> = emptyList()
    ) : SearchSuggestion

    data class ArtistMatch(val id: Long, override val text: String, val avatarUrl: String) : SearchSuggestion

    data class AlbumMatch(val id: Long, override val text: String, val artistName: String) : SearchSuggestion
}
