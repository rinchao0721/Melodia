package com.lin0721.linmusic.core.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import com.lin0721.linmusic.R
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val SmallSize = DpSize(110.dp, 40.dp)
private val MediumSize = DpSize(250.dp, 40.dp)
private val LargeSize = DpSize(250.dp, 110.dp)

class PlaybackWidget : GlanceAppWidget(), KoinComponent {

    private val coordinator: WidgetUpdateCoordinator by inject()
    private val covers: WidgetCoverStore by inject()

    override val sizeMode = SizeMode.Responsive(setOf(SmallSize, MediumSize, LargeSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        coordinator.seedPlayback(context, id)
        provideContent {
            val snapshot = currentState<Preferences>().snapshot<PlaybackSnapshot>() ?: PlaybackSnapshot()
            WidgetTheme {
                PlaybackContent(snapshot, covers.bitmap(snapshot.coverPath))
            }
        }
    }
}

class PlaybackWidgetReceiver : CoordinatedWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlaybackWidget()
}

@Composable
private fun PlaybackContent(snapshot: PlaybackSnapshot, cover: Bitmap?) {
    val size = LocalSize.current
    WidgetSurface(onClick = openAppAction(LocalContext.current, snapshot.hasTrack)) {
        when {
            size.height >= LargeSize.height -> LargePlayback(snapshot, cover)
            size.width >= MediumSize.width -> MediumPlayback(snapshot, cover)
            else -> SmallPlayback(snapshot, cover)
        }
    }
}

@Composable
private fun SmallPlayback(snapshot: PlaybackSnapshot, cover: Bitmap?) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WidgetCover(cover, 40.dp)
        Spacer(GlanceModifier.defaultWeight())
        PlayPauseButton(snapshot.isPlaying, 40.dp)
    }
}

@Composable
private fun MediumPlayback(snapshot: PlaybackSnapshot, cover: Bitmap?) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WidgetCover(cover, 44.dp)
        Spacer(GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) { TrackTexts(snapshot) }
        PreviousButton()
        PlayPauseButton(snapshot.isPlaying)
        NextButton()
    }
}

@Composable
private fun LargePlayback(snapshot: PlaybackSnapshot, cover: Bitmap?) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WidgetCover(cover, 94.dp)
        Spacer(GlanceModifier.width(12.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            TrackTexts(snapshot)
            Spacer(GlanceModifier.height(6.dp))
            LinearProgressIndicator(
                progress = progressOf(snapshot),
                modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                color = GlanceTheme.colors.primary,
                backgroundColor = GlanceTheme.colors.secondaryContainer
            )
            Spacer(GlanceModifier.height(6.dp))
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                WidgetIconButton(
                    icon = if (snapshot.liked) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                    description = if (snapshot.liked) "取消喜欢" else "喜欢",
                    onClick = toggleLikeAction(),
                    size = 32.dp,
                    tint = if (snapshot.liked) GlanceTheme.colors.primary else GlanceTheme.colors.onSurface
                )
                Spacer(GlanceModifier.defaultWeight())
                PreviousButton(32.dp)
                PlayPauseButton(snapshot.isPlaying, 32.dp)
                NextButton(32.dp)
            }
        }
    }
}

@Composable
private fun TrackTexts(snapshot: PlaybackSnapshot) {
    PrimaryText(snapshot.title.ifBlank { "未在播放" })
    SecondaryText(if (snapshot.hasTrack) snapshot.artist else "点击打开 Melodia")
}

private fun progressOf(snapshot: PlaybackSnapshot): Float {
    if (snapshot.durationMs <= 0L) return 0f
    return (snapshot.positionMs.toFloat() / snapshot.durationMs).coerceIn(0f, 1f)
}
