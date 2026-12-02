package com.lin0721.linmusic.feature.home.domain

import com.lin0721.linmusic.feature.home.data.DailySong

// 日推风格标签
data class DailySongTag(
    val categoryId: Long,
    val tagId: Long,
    val tagName: String
)

// 日推风格分类（含可选标签列表）
data class DailySongCategory(
    val categoryId: Long,
    val categoryName: String,
    val tags: List<DailySongTag>
)

// 风格日推歌曲页数据
data class CategoryDailySongs(
    val selectedCategory: DailySongCategory?,
    val dailySongs: List<DailySong>,
    val videoUrl: String? = null,
    val alg: String? = null,
    val demote: Boolean = false
)
