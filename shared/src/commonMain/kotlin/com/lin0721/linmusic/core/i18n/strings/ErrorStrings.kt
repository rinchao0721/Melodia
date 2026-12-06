package com.lin0721.linmusic.core.i18n.strings

import androidx.compose.runtime.Immutable

// 共享网络与业务错误提示，与 AppString 一一对应
@Immutable
interface ErrorStrings {
    val network: String
    val riskControl: String
    val unauthorized: String
    val parse: String
    val bizDefault: String
}
