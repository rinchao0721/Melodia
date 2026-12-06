package com.lin0721.linmusic.core.widget

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.source.MusicPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val TAG = "WidgetAvailability"

// 所有平台均未登录时从组件列表撤下每日推荐
class WidgetAvailabilityController(
    private val context: Context,
    private val userPreferences: UserPreferences,
    private val dailyUpdater: DailyWidgetUpdater
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        scope.launch {
            combine(
                userPreferences.activeAccountOf(MusicPlatform.NETEASE),
                userPreferences.activeAccountOf(MusicPlatform.KUGOU),
                userPreferences.currentPlatform
            ) { netease, kugou, platform ->
                Triple(netease != null || kugou != null, platform, "${netease?.uid ?: 0L}:${kugou?.platformUid.orEmpty()}")
            }
                .distinctUntilChanged()
                .catch { AppLogger.e(TAG, "监听登录状态失败", it) }
                .collect { (loggedIn, _, _) -> apply(loggedIn = loggedIn) }
        }
    }

    private suspend fun apply(loggedIn: Boolean) {
        setDailyEnabled(loggedIn)
        if (loggedIn) {
            DailyWidgetRefreshWorker.schedulePeriodic(context)
            dailyUpdater.refreshIfStale()
        } else {
            DailyWidgetRefreshWorker.cancel(context)
            dailyUpdater.clear()
        }
        publishWidgetPreviews(context, includeDaily = loggedIn)
    }

    private fun setDailyEnabled(enabled: Boolean) {
        runCatching {
            val component = ComponentName(context, DailyWidgetReceiver::class.java)
            val target = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val manager = context.packageManager
            if (manager.getComponentEnabledSetting(component) != target) {
                manager.setComponentEnabledSetting(component, target, PackageManager.DONT_KILL_APP)
            }
        }.onFailure { AppLogger.w(TAG, "切换日推小组件可用状态失败", it) }
    }
}
