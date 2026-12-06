package com.lin0721.linmusic.core.player

import com.lin0721.linmusic.core.i18n.AppI18n

// 播放来源的标题与名称；名称为空时只显示标题
fun playSourceText(playContext: String?, podcastRadioName: String): Pair<String, String?> {
    val p = AppI18n.current.player.core
    return when (playContext) {
        null -> p.playingFromNowPlaying to null
        "搜索" -> p.playingFromPrefix to p.sourceSearch
        "每日推荐" -> p.playingFromPrefix to p.sourceDailyRecommend
        "历史日推" -> p.playingFromPrefix to p.sourceDailyHistory
        "intelligence" -> p.playingFromPrefix to p.sourceHeartMode
        PlaybackController.CONTEXT_PERSONAL_FM -> p.playingFromPrefix to p.sourcePersonalFm
        PlaybackController.CONTEXT_PODCAST -> p.playingFromPodcastPrefix to podcastRadioName.ifBlank { p.sourcePodcastFallback }
        else -> when {
            playContext.startsWith("风格日推") ->
                p.playingFromPrefix to (p.sourceStyleMix + playContext.removePrefix("风格日推"))
            playContext.startsWith("历史日推") ->
                p.playingFromPrefix to (p.sourceDailyHistory + playContext.removePrefix("历史日推"))
            else -> p.playingFromPlaylistPrefix to playContext
        }
    }
}
