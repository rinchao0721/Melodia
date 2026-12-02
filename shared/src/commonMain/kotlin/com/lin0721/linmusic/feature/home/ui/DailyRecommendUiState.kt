package com.lin0721.linmusic.feature.home.ui

import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.domain.DailySongCategory

// 每日推荐页横向可切换的来源
sealed interface DailyRecommendSource {
    val id: String
    val label: String

    data object Today : DailyRecommendSource {
        override val id: String = "today"
        override val label: String = "今日推荐"
    }

    data class MyStyle(
        val categoryId: Long,
        val categoryName: String,
        val tagIds: List<Long>,
        val tagNames: List<String>
    ) : DailyRecommendSource {
        override val id: String = "my_style"
        override val label: String = "我的风格"
    }

    data class RecentStyle(
        val categoryId: Long,
        val tagId: Long,
        val name: String,
        val categoryName: String = ""
    ) : DailyRecommendSource {
        override val id: String = "style_${categoryId}_$tagId"
        override val label: String = name
    }
}

// 单首日推曲目及其推荐理由展示模型
data class DailyRecommendTrackItem(
    val song: DailySong,
    val reasonLabel: String?,
    val isStyleFallback: Boolean
)

// 推荐理由无框轻文字的视觉弱化分级：个人品味类用主色轻提亮，泛统计类用弱灰降噪
enum class DailyRecommendReasonTone {
    ACCENT,
    MUTED
}

private val GenericStatReasonKeywords = listOf(
    "人播放",
    "人收藏",
    "人喜欢",
    "人点赞",
    "万播放",
    "万收藏",
    "万评论",
    "万红心",
    "飙升",
    "爆火"
)

fun resolveDailyRecommendReasonTone(
    reason: String,
    isStyleFallback: Boolean = false
): DailyRecommendReasonTone {
    if (isStyleFallback) return DailyRecommendReasonTone.ACCENT
    val text = reason.trim()
    val isGenericStat = '%' in text || GenericStatReasonKeywords.any { it in text }
    return if (isGenericStat) DailyRecommendReasonTone.MUTED else DailyRecommendReasonTone.ACCENT
}

// 单组来源或历史日期的列表状态
sealed interface DailyRecommendSourceState {
    data object Idle : DailyRecommendSourceState
    data object Loading : DailyRecommendSourceState
    data class Success(
        val items: List<DailyRecommendTrackItem>,
        val coverUrls: List<String>,
        val songs: List<DailySong> = items.map { it.song }
    ) : DailyRecommendSourceState
    data class Error(val message: String) : DailyRecommendSourceState
}

// 历史日推模式状态（独立于横向来源序列）
data class DailyRecommendHistoryState(
    val activeDate: String? = null,
    val availableDates: List<String> = emptyList(),
    val datesLoading: Boolean = false,
    val contentState: DailyRecommendSourceState = DailyRecommendSourceState.Idle
) {
    val isActive: Boolean get() = activeDate != null
}

// 每日推荐页整体状态
sealed interface DailyRecommendUiState {
    data object Loading : DailyRecommendUiState
    data object LoginRequired : DailyRecommendUiState
    data class Error(val message: String) : DailyRecommendUiState
    data class Ready(
        val sources: List<DailyRecommendSource>,
        val selectedSourceIndex: Int,
        val sourceStates: Map<String, DailyRecommendSourceState>,
        val styleCatalog: List<DailySongCategory>,
        val filteredStyleCatalog: List<DailySongCategory>,
        val styleSearchQuery: String,
        val historyState: DailyRecommendHistoryState
    ) : DailyRecommendUiState {
        val currentSource: DailyRecommendSource?
            get() = sources.getOrNull(selectedSourceIndex)
        val currentSourceState: DailyRecommendSourceState
            get() = currentSource?.let { sourceStates[it.id] } ?: DailyRecommendSourceState.Idle
    }
}
