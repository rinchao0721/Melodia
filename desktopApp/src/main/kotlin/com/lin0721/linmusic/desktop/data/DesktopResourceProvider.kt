package com.lin0721.linmusic.desktop.data

import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.network.AppString
import com.lin0721.linmusic.core.network.ResourceProvider

class DesktopResourceProvider : ResourceProvider() {
    override fun getString(key: AppString): String {
        val err = AppI18n.current.error
        return when (key) {
            AppString.ErrorNetwork -> err.network
            AppString.ErrorRiskControl -> err.riskControl
            AppString.ErrorUnauthorized -> err.unauthorized
            AppString.ErrorParse -> err.parse
            AppString.ErrorBizDefault -> err.bizDefault
        }
    }
}
