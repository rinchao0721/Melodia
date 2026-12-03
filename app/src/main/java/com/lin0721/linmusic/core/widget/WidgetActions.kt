package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import org.koin.core.context.GlobalContext

private val SongIdKey = ActionParameters.Key<Long>("song_id")

private fun commands(): WidgetCommandHandler = GlobalContext.get().get()

internal fun togglePlayAction(): Action = actionRunCallback<TogglePlayCallback>()
internal fun previousAction(): Action = actionRunCallback<PreviousCallback>()
internal fun nextAction(): Action = actionRunCallback<NextCallback>()
internal fun toggleLikeAction(): Action = actionRunCallback<ToggleLikeCallback>()
internal fun heartModeAction(): Action = actionRunCallback<HeartModeCallback>()

// songId 为空时从第一首开始
internal fun playDailyAction(songId: Long? = null): Action = actionRunCallback<PlayDailyCallback>(
    if (songId == null) actionParametersOf() else actionParametersOf(SongIdKey to songId)
)

class TogglePlayCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        commands().togglePlay()
    }
}

class PreviousCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        commands().playPrevious()
    }
}

class NextCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        commands().playNext()
    }
}

class ToggleLikeCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        commands().toggleLike()
    }
}

class PlayDailyCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        commands().playDaily(parameters[SongIdKey])
    }
}

class HeartModeCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        commands().startHeartMode()
    }
}
