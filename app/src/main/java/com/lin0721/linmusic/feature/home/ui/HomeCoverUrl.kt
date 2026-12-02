package com.lin0721.linmusic.feature.home.ui

import com.lin0721.linmusic.core.ui.components.toSizedCoverUrl

// 区块页下发的封面地址并不统一：仅网易云裸地址追加 ?param=，自带查询串或外部地址直接原样使用。
internal fun String.withCoverParam(param: String): String =
    toSizedCoverUrl(param) ?: this
