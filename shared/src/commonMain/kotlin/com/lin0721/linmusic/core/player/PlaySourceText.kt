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
        "听歌排行" -> p.playingFromPrefix to AppI18n.current.playlist.listenRankTitle
        "听歌数据" -> p.playingFromPrefix to AppI18n.current.social.listenData.title
        "私信" -> p.playingFromPrefix to AppI18n.current.social.message.title
        "音乐新作" -> p.playingFromPrefix to AppI18n.current.explore.newWorks.sourceName
        "最近播放" -> p.playingFromPrefix to AppI18n.current.explore.recent.title
        "我的云盘" -> p.playingFromPrefix to AppI18n.current.cloud.title
        "酷狗云盘" -> p.playingFromPrefix to AppI18n.current.cloud.kugouCloudTitle
        "链接" -> p.playingFromPrefix to AppI18n.current.common.linkSourceLabel
        "style_favourite" -> p.playingFromPrefix to AppI18n.current.explore.music.favouriteInStyle
        "intelligence" -> p.playingFromPrefix to p.sourceHeartMode
        PlaybackController.CONTEXT_PERSONAL_FM -> p.playingFromPrefix to p.sourcePersonalFm
        PlaybackController.CONTEXT_PODCAST -> p.playingFromPodcastPrefix to podcastRadioName.ifBlank { p.sourcePodcastFallback }
        else -> when {
            playContext.startsWith("风格日推") ->
                p.playingFromPrefix to (p.sourceStyleMix + playContext.removePrefix("风格日推"))
            playContext.startsWith("历史日推") ->
                p.playingFromPrefix to (p.sourceDailyHistory + playContext.removePrefix("历史日推"))
            playContext.startsWith("style_") -> {
                val styleName = playContext.removePrefix("style_").let {
                    if (it == "曲风") AppI18n.current.explore.music.styleEyebrow else it
                }
                p.playingFromPrefix to styleName
            }
            else -> p.playingFromPlaylistPrefix to playContext
        }
    }
}
