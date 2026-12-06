package com.lin0721.linmusic.core.network

import android.content.Context
import com.lin0721.linmusic.core.i18n.AppI18n

// 从全局多语言状态读取错误提示，确保应用内切换语言即时生效
class AndroidResourceProvider(
    @Suppress("UNUSED_PARAMETER") private val context: Context
) : ResourceProvider() {
    override fun getString(key: AppString): String {
        val error = AppI18n.current.error
        return when (key) {
            AppString.ErrorNetwork -> error.network
            AppString.ErrorRiskControl -> error.riskControl
            AppString.ErrorUnauthorized -> error.unauthorized
            AppString.ErrorParse -> error.parse
            AppString.ErrorBizDefault -> error.bizDefault
        }
    }
}
