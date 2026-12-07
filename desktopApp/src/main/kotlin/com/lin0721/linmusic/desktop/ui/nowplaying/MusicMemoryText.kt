package com.lin0721.linmusic.desktop.ui.nowplaying

import com.lin0721.linmusic.core.i18n.AppI18n
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.lin0721.linmusic.feature.player.domain.SongMusicMemory

// 日期只取「2026.08.06 22:39」的日期部分，时刻由 period 表达
fun buildMusicMemoryText(memory: SongMusicMemory, emphasis: SpanStyle): AnnotatedString =
    buildAnnotatedString {
        val date = memory.firstListenDate.substringBefore(' ').trim()
        if (date.isNotEmpty()) {
            append(date)
            val moment = listOf(memory.season, memory.period)
                .filter { it.isNotEmpty() }
                .joinToString(AppI18n.current.player.core.musicMemoryMomentJoiner)
            if (moment.isNotEmpty()) {
                append(AppI18n.current.player.core.musicMemoryMomentPrefix)
                withStyle(emphasis) { append(moment) }
            }
            append(AppI18n.current.player.core.musicMemoryFirstHeardSuffix)
        }
        if (memory.playCount > 0) {
            append(if (date.isNotEmpty()) AppI18n.current.player.core.musicMemorySinceThenPrefix else AppI18n.current.player.core.musicMemoryPlayedTotalPrefix)
            withStyle(emphasis) { append(AppI18n.current.player.core.musicMemoryPlayCountUnit(memory.playCount)) }
            val analogy = memory.playCountText.trimEnd('。', '，', '！', '.', ',', '!')
            if (analogy.isNotEmpty()) append("，$analogy")
            append("。")
        }
    }
