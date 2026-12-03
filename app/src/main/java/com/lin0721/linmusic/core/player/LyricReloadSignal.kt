package com.lin0721.linmusic.core.player

import com.lin0721.linmusic.core.preferences.SettingsPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

// 歌词来源开关变化信号，供 FloatingLyricSession 重新拉取
fun SettingsPreferences.lyricSourceChanges(): Flow<Any> =
    combine(amllLyricsEnabled, qqLyricsEnabled, neteaseLyricsEnabled) { amll, qq, netease ->
        Triple(amll, qq, netease)
    }.distinctUntilChanged()
