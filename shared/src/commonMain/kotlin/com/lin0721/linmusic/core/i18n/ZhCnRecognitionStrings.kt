package com.lin0721.linmusic.core.i18n

import com.lin0721.linmusic.core.i18n.strings.RecognitionStrings

internal object ZhCnRecognitionStrings : RecognitionStrings {
    override val title = "听歌识曲"
    override val resultTitle = "识别结果"
    override val collapseDesc = "收起"
    override val historyTitle = "识别历史"

    override val modeMicTitle = "麦克风"
    override val modeMicSubtitle = "识别身边外放的声音"
    override val modePlaybackTitle = "内录"
    override val modePlaybackSubtitle = "识别手机里其他 App 正在放的歌"
    override val chooseModeTitle = "选择识别方式"
    override val chooseModeSubtitle = "点选后立即开始，识别中也可以在顶部切换"
    override val playbackCaptureHint = "内录需要授权屏幕录制；部分 App 禁止被内录，会录到静音"
    override val lastUsedBadge = "上次使用"

    override val listeningTitle = "正在聆听"
    override val playbackBackgroundHint = "可以切回正在播放的 App，识别在后台继续，结果会以通知提醒"
    override val cancelRecognitionDesc = "取消识别"
    override val matchProgressTitle = "匹配进度"
    override val otherMatchesTitle = "其他可能"
    override val identifyAgainButton = "再识别一次"
    override val bestMatchLabel = "最可能是"
    override val statusPlaying = "正在播放"
    override val statusPaused = "已暂停"
    override val retryTips = "可以试试：靠近音源、调大音量，或等到副歌再识别"
    override val viewHistoryButton = "查看历史"
    override val retryButton = "重试"

    override val failedNotFoundTitle = "未识别到"
    override val failedTitle = "识别失败"
    override val failedStoppedTitle = "识别已停止"
    override val failedStoppedSubtitle = "已开始播放所选歌曲"
    override val failedNetworkSubtitle = "网络异常，请检查网络后重试"
    override val failedEngineSubtitle = "识别组件加载失败，请确认系统 WebView 可用"
    override val failedPlaybackRecorderSubtitle = "内录启动失败，请重试"
    override val failedMicRecorderSubtitle = "麦克风不可用，可能正被其他应用占用"
    override val failedPlaybackSilentSubtitle = "没有录到声音，可能是对方 App 禁止了内录，可改用麦克风重试"
    override val failedMicSilentSubtitle = "没有采集到声音，请靠近音源或检查麦克风"
    override val failedUnknownSubtitle = "出现未知错误，请重试"

    override val micPermissionTitle = "需要麦克风权限"
    override val micPermissionDeniedSubtitle = "麦克风权限已被拒绝，请在系统设置中开启后再识别"
    override val micPermissionRationaleSubtitle = "听歌识曲需要用麦克风录一小段声音，录音只用于本次识别"
    override val openSettingsButton = "去设置"
    override val grantMicPermissionButton = "授权麦克风"

    override val clearHistoryButton = "清空"
    override val historyEmptyTitle = "还没有识别记录"
    override val historyEmptySubtitle = "识别成功的歌曲会保存在这里"
    override val clearHistoryDialogTitle = "清空识别历史"
    override val clearHistoryConfirmYes = "是的"
    override val sectionToday = "今天"
    override val sectionYesterday = "昨天"
    override val sectionEarlier = "更早"

    override val toastNeedRecordPermission = "需要录音权限才能识曲，可在 Melodia 设置中开启"
    override val toastPlaybackRequiresAndroid10 = "内录识曲需要 Android 10 及以上"
    override val toastPlaybackUnsupported = "系统不支持内录"
    override val toastCannotOpenProjectionConsent = "无法打开录屏授权"

    override val errorPcmEmpty = "PCM 为空"
    override val errorFingerprintPageTimeout = "指纹页面加载超时"
    override val errorFingerprintEngineReleased = "指纹引擎已释放"
    override val errorFingerprintComputeTimeout = "指纹计算超时"
    override val errorWebViewUnavailable = "系统 WebView 不可用"
    override val errorFingerprintEmpty = "指纹为空"
    override val errorFingerprintFailed = "指纹计算失败"
    override val errorRecorderBusy = "录音被占用，未能启动"
    override val errorNoRecorderConfig = "没有可用的录音配置"
    override val errorMicPermissionDenied = "麦克风权限未授予"
    override val errorRecordPermissionDenied = "录音权限未授予"
    override val errorNoCaptureConfig = "没有可用的内录配置"
    override val errorMatchRequestFailed = "识别请求失败"
    override val errorMatchRequestTimeout = "识别请求超时"

    override fun recordedSeconds(seconds: Int) = "已录 $seconds 秒"
    override fun recordedWaitWindow(seconds: Int, windowSeconds: Int) =
        "已录 $seconds 秒 · 满 $windowSeconds 秒开始匹配"

    override fun recordedMatchingAttempt(seconds: Int, attemptNumber: Int) =
        "已录 $seconds 秒 · 正在匹配第 $attemptNumber 个片段"

    override fun roundProgress(round: Int, detail: String) = "第 $round 轮 · $detail"
    override fun playbackListeningSubtitle(roundDetail: String) = "识别手机正在播放的声音 · $roundDetail"
    override fun attemptRangeSeconds(startSecond: Int, endSecond: Int) = "${startSecond}–${endSecond} 秒"
    override fun attemptMatching(rangeText: String) = "$rangeText 匹配中"
    override fun attemptMissed(rangeText: String) = "$rangeText 未命中"
    override fun attemptSilent(rangeText: String) = "$rangeText 没有声音"
    override fun attemptHit(rangeText: String) = "$rangeText 命中"
    override fun hitAtSecond(hitSecond: Int, windowStartSecond: Int) =
        "第 $hitSecond 秒命中 · 匹配片段 ${windowStartSecond}–$hitSecond 秒"

    override fun candidateSubtitle(artists: String, position: String) = "$artists · 命中 $position"
    override fun playCandidateFromDesc(position: String, title: String) = "从 $position 播放 $title"
    override fun coverContentDesc(title: String) = "$title 封面"
    override fun matchedPosition(position: String) = "命中位置 $position"
    override fun playFromPosition(position: String) = "从 $position 开始播放"
    override fun notFoundMultiRound(rounds: Int, maxSeconds: Int) =
        "录了 $rounds 轮，每轮 $maxSeconds 秒，都没有匹配结果"

    override fun notFoundSingleRound(maxSeconds: Int, attemptCount: Int) =
        "录满 $maxSeconds 秒，$attemptCount 个片段都没有匹配结果"

    override fun clearHistoryDialogMessage(count: Int) = "确定要清空全部 $count 条识别记录吗？"
    override fun historyFooterNote(maxEntries: Int) =
        "只保存识别成功的记录，最多 $maxEntries 条 · 左滑删除单条"

    override fun formatHistoryDate(year: Int?, month: Int, day: Int): String =
        if (year == null) "${month}月${day}日" else "${year}年${month}月${day}日"

    override fun errorRecorderReadFailed(code: Int) = "录音读取失败: $code"
    override fun errorMatchServerCode(code: Int) = "识别服务返回 $code"
}
