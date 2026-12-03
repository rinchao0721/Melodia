package com.lin0721.linmusic.core.widget

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.lin0721.linmusic.core.log.AppLogger
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException

private const val TAG = "WidgetPreviews"
private const val PREFERENCES = "widget_previews"

// Android 15 起组件列表可展示实际渲染的预览；系统限频，每次安装更新只生成一次
internal suspend fun publishWidgetPreviews(context: Context, includeDaily: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val receivers = buildList {
        add(PlaybackWidgetReceiver::class)
        add(LyricWidgetReceiver::class)
        if (includeDaily) add(DailyWidgetReceiver::class)
    }
    receivers.forEach { publishPreview(context, it) }
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private suspend fun publishPreview(context: Context, receiver: KClass<out GlanceAppWidgetReceiver>) {
    try {
        val name = receiver.java.name
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val installedAt = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        if (preferences.getLong(name, 0L) == installedAt) return
        val result = GlanceAppWidgetManager(context).setWidgetPreviews(receiver)
        if (result == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
            preferences.edit().putLong(name, installedAt).apply()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppLogger.w(TAG, "生成小组件预览失败 ${receiver.simpleName}", e)
    }
}
