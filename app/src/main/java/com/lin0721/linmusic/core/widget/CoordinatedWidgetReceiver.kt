package com.lin0721.linmusic.core.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

// 实例增减时通知刷新协调器
abstract class CoordinatedWidgetReceiver : GlanceAppWidgetReceiver(), KoinComponent {

    private val coordinator: WidgetUpdateCoordinator by inject()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        coordinator.onWidgetsChanged()
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        coordinator.onWidgetsChanged()
    }
}
