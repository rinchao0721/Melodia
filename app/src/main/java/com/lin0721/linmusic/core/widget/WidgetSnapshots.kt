package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "WidgetSnapshots"

@Serializable
data class PlaybackSnapshot(
    val mediaId: String = "",
    val title: String = "",
    val artist: String = "",
    val coverUrl: String = "",
    val coverPath: String? = null,
    val isPlaying: Boolean = false,
    val liked: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val tone: WidgetTone = FallbackWidgetTone
) {
    val hasTrack: Boolean get() = title.isNotBlank()
}

@Serializable
data class LyricSnapshot(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val previous: String = "",
    val current: String = "",
    val next: String = "",
    val afterNext: String = "",
    val tone: WidgetTone = FallbackWidgetTone
) {
    val hasTrack: Boolean get() = title.isNotBlank()
}

@Serializable
data class DailySongItem(
    val id: Long,
    val title: String,
    val artist: String,
    val coverPath: String? = null
)

@Serializable
data class DailySnapshot(
    val uid: Long = 0L,
    val accountKey: String = "",
    // 推荐日期（yyyy-MM-dd）
    val day: String = "",
    val songs: List<DailySongItem> = emptyList(),
    val tone: WidgetTone = FallbackWidgetTone,
    // 区分旧版缓存与已完成取色的快照
    val toneExtracted: Boolean = false
)

internal val widgetJson = Json { ignoreUnknownKeys = true }
internal val SnapshotKey = stringPreferencesKey("snapshot")

internal inline fun <reified T> Preferences.snapshot(): T? =
    this[SnapshotKey]?.let { raw -> runCatching { widgetJson.decodeFromString<T>(raw) }.getOrNull() }

internal suspend inline fun <reified T> writeSnapshot(context: Context, id: GlanceId, value: T) {
    val encoded = widgetJson.encodeToString(value)
    updateAppWidgetState(context, id) { it[SnapshotKey] = encoded }
}

// 写入同类组件的全部实例并触发重绘
internal suspend inline fun <reified T> GlanceAppWidget.publishSnapshot(context: Context, value: T) {
    publishToInstances(context) { id -> writeSnapshot(context, id, value) }
}

internal suspend fun GlanceAppWidget.publishToInstances(context: Context, write: suspend (GlanceId) -> Unit) {
    try {
        GlanceAppWidgetManager(context).getGlanceIds(javaClass).forEach { id ->
            write(id)
            update(context, id)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppLogger.w(TAG, "更新桌面小组件失败 ${javaClass.simpleName}", e)
    }
}
