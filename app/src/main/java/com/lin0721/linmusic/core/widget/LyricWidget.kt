package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import com.lin0721.linmusic.core.i18n.AppI18n
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val SmallSize = DpSize(250.dp, 40.dp)
private val MediumSize = DpSize(250.dp, 110.dp)
private val LargeSize = DpSize(250.dp, 180.dp)

class LyricWidget : GlanceAppWidget(), KoinComponent {

    private val coordinator: WidgetUpdateCoordinator by inject()

    override val sizeMode = SizeMode.Responsive(setOf(SmallSize, MediumSize, LargeSize))
    override val previewSizeMode = SizeMode.Responsive(setOf(MediumSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = coordinator.seedLyric(context, id)
        provideContent {
            LyricContent(currentState<Preferences>().snapshot<LyricSnapshot>() ?: initial)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val snapshot = coordinator.previewLyric()
        provideContent { LyricContent(snapshot) }
    }
}

class LyricWidgetReceiver : CoordinatedWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LyricWidget()
}

@Composable
private fun LyricContent(snapshot: LyricSnapshot) {
    val size = LocalSize.current
    WidgetSurface(snapshot.tone, onClick = openAppAction(LocalContext.current, snapshot.hasTrack)) {
        when {
            size.height >= LargeSize.height -> LargeLyric(snapshot)
            size.height >= MediumSize.height -> MediumLyric(snapshot)
            else -> SmallLyric(snapshot)
        }
    }
}

@Composable
private fun SmallLyric(snapshot: LyricSnapshot) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WidgetText(currentLine(snapshot), GlanceModifier.defaultWeight(), size = 16, bold = true, maxLines = 2)
        Spacer(GlanceModifier.width(8.dp))
        PlayPauseButton(snapshot.isPlaying, snapshot.tone)
    }
}

@Composable
private fun MediumLyric(snapshot: LyricSnapshot) {
    Column(modifier = GlanceModifier.fillMaxSize().padding(4.dp)) {
        WidgetText(songLine(snapshot), GlanceModifier.fillMaxWidth(), size = 12, color = WidgetColors.Secondary)
        Spacer(GlanceModifier.defaultWeight())
        WidgetText(currentLine(snapshot), GlanceModifier.fillMaxWidth(), size = 16, bold = true, maxLines = 2)
        Spacer(GlanceModifier.height(4.dp))
        WidgetText(snapshot.next, GlanceModifier.fillMaxWidth(), size = 13, color = WidgetColors.Faint)
        Spacer(GlanceModifier.defaultWeight())
    }
}

@Composable
private fun LargeLyric(snapshot: LyricSnapshot) {
    Column(modifier = GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        WidgetText(songLine(snapshot), size = 12, color = WidgetColors.Secondary)
        Spacer(GlanceModifier.defaultWeight())
        WidgetText(snapshot.previous, size = 13, color = WidgetColors.Faint)
        WidgetText(currentLine(snapshot), size = 18, color = Color(snapshot.tone.highlight), bold = true, maxLines = 2)
        WidgetText(snapshot.next, size = 13, color = WidgetColors.Faint)
        WidgetText(snapshot.afterNext, size = 13, color = WidgetColors.Faint)
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.CenterVertically) {
            PreviousButton(32.dp)
            Spacer(GlanceModifier.width(20.dp))
            PlayPauseButton(snapshot.isPlaying, snapshot.tone, 32.dp)
            Spacer(GlanceModifier.width(20.dp))
            NextButton(32.dp)
        }
    }
}

private fun currentLine(snapshot: LyricSnapshot): String = snapshot.current.ifBlank { AppI18n.current.system.widgetNotPlaying }

private fun songLine(snapshot: LyricSnapshot): String = when {
    !snapshot.hasTrack -> AppI18n.current.common.appName
    snapshot.artist.isBlank() -> snapshot.title
    else -> "${snapshot.title} · ${snapshot.artist}"
}
