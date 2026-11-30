package com.lin0721.linmusic.feature.home.ui

import com.lin0721.linmusic.feature.home.data.DailySong

// 日推风格单页元数据（第 0 页为“我的风格”，第 1..N 页为各分类下的单标签页）
data class DailyStylePageMeta(
    val index: Int,
    val isMyStyle: Boolean,
    val categoryId: Long,
    val categoryName: String,
    val title: String,
    val tagIds: List<Long>,
    val tagNames: List<String>,
    val categoryStartIndex: Int
)

// 顶部类别页签及其在页面序列中的起止下标
data class DailyStyleCategoryTab(
    val categoryId: Long,
    val categoryName: String,
    val startPageIndex: Int,
    val endPageIndex: Int
)

// 单页加载状态
sealed interface DailyStylePageContentState {
    data object Idle : DailyStylePageContentState
    data object Loading : DailyStylePageContentState
    data class Success(
        val songs: List<DailySong>,
        val videoUrl: String? = null
    ) : DailyStylePageContentState
    data class Error(val message: String) : DailyStylePageContentState
}

// 日推风格页整体状态
sealed interface DailyStyleUiState {
    data object Loading : DailyStyleUiState
    data object LoginRequired : DailyStyleUiState
    data class Error(val message: String) : DailyStyleUiState
    data class Ready(
        val pages: List<DailyStylePageMeta>,
        val categories: List<DailyStyleCategoryTab>,
        val pageStates: Map<Int, DailyStylePageContentState>
    ) : DailyStyleUiState
}
