package com.lin0721.linmusic.core.i18n

// 用户可选的应用语言偏好
enum class AppLanguage(val storageKey: String) {
    SYSTEM("system"),
    ZH_CN("zh-CN"),
    EN("en");

    fun resolve(systemLanguageTag: String?): ResolvedLanguage = when (this) {
        ZH_CN -> ResolvedLanguage.ZH_CN
        EN -> ResolvedLanguage.EN
        SYSTEM -> {
            val normalized = systemLanguageTag?.trim()?.lowercase().orEmpty()
            if (normalized == "en" || normalized.startsWith("en-") || normalized.startsWith("en_")) {
                ResolvedLanguage.EN
            } else {
                ResolvedLanguage.ZH_CN
            }
        }
    }

    companion object {
        fun fromStorageKey(value: String?): AppLanguage =
            entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}

// 解析后的实际生效语言
enum class ResolvedLanguage {
    ZH_CN,
    EN
}
