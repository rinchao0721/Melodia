package com.lin0721.linmusic.core.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.lin0721.linmusic.core.log.AppLogger

private const val TAG = "WidgetInstances"

internal fun isWidgetPlaced(context: Context, receiver: Class<*>): Boolean = runCatching {
    AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, receiver))?.isNotEmpty() == true
}.onFailure { AppLogger.w(TAG, "查询小组件实例失败 ${receiver.simpleName}", it) }
    .getOrDefault(false)
