package com.lin0721.linmusic.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.Volatile

// 全局多语言状态入口，同时服务非 Compose 后台组件与 Compose UI
object AppI18n {
    @Volatile
    var current: MelodiaStrings = ZhCnStrings
        private set

    @Volatile
    var currentLanguage: ResolvedLanguage = ResolvedLanguage.ZH_CN
        private set

    private val _languageFlow = MutableStateFlow(ResolvedLanguage.ZH_CN)
    private val _stringsFlow = MutableStateFlow<MelodiaStrings>(ZhCnStrings)

    val stringsFlow: StateFlow<MelodiaStrings> = _stringsFlow.asStateFlow()
    val languageFlow: StateFlow<ResolvedLanguage> = _languageFlow.asStateFlow()

    fun stringsFor(language: ResolvedLanguage): MelodiaStrings = when (language) {
        ResolvedLanguage.ZH_CN -> ZhCnStrings
        ResolvedLanguage.EN -> EnStrings
    }

    fun update(appLanguage: AppLanguage, systemLanguageTag: String? = null): ResolvedLanguage {
        val resolved = appLanguage.resolve(systemLanguageTag)
        val strings = stringsFor(resolved)
        currentLanguage = resolved
        current = strings
        _languageFlow.value = resolved
        _stringsFlow.value = strings
        return resolved
    }
}

val LocalStrings = staticCompositionLocalOf<MelodiaStrings> { ZhCnStrings }

val S: MelodiaStrings
    @Composable
    @ReadOnlyComposable
    get() = LocalStrings.current
