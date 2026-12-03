package com.lin0721.linmusic.core.widget

import android.content.Context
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
import androidx.glance.layout.width
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val SmallSize = DpSize(250.dp, 40.dp)
private val MediumSize = DpSize(250.dp, 110.dp)
private val LargeSize = DpSize(250.dp, 180.dp)

class LyricWidget : GlanceAppWidget(), KoinComponent {

    private val coordinator: WidgetUpdateCoordinator by inject()

    override val sizeMode = SizeMode.Responsive(setOf(SmallSize, MediumSize, LargeSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        coordinator.seedLyric(context, id)
        provideContent {
            val snapshot = currentState<Preferences>().snapshot<LyricSnapshot>() ?: LyricSnapshot()
            WidgetTheme { LyricContent(snapshot) }
        }
    }
}

class LyricWidgetReceiver : CoordinatedWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LyricWidget()
}

@Composable
private fun LyricContent(snapshot: LyricSnapshot) {
    val size = LocalSize.current
    WidgetSurface(onClick = openAppAction(LocalContext.current, snapshot.hasTrack)) {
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
        PrimaryText(currentLine(snapshot), GlanceModifier.defaultWeight(), maxLines = 2)
        Spacer(GlanceModifier.width(8.dp))
        PlayPauseButton(snapshot.isPlaying)
    }
}

@Composable
private fun MediumLyric(snapshot: LyricSnapshot) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        SecondaryText(songLine(snapshot), GlanceModifier.fillMaxWidth())
        Spacer(GlanceModifier.defaultWeight())
        PrimaryText(
            currentLine(snapshot),
            GlanceModifier.fillMaxWidth(),
            size = 16,
            color = GlanceTheme.colors.primary,
            maxLines = 2
        )
        Spacer(GlanceModifier.height(4.dp))
        SecondaryText(snapshot.next, GlanceModifier.fillMaxWidth(), size = 13)
        Spacer(GlanceModifier.defaultWeight())
    }
}

@Composable
private fun LargeLyric(snapshot: LyricSnapshot) {
    Column(modifier = GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        SecondaryText(songLine(snapshot))
        Spacer(GlanceModifier.defaultWeight())
        SecondaryText(snapshot.previous, size = 13)
        PrimaryText(currentLine(snapshot), size = 17, color = GlanceTheme.colors.primary, maxLines = 2)
        SecondaryText(snapshot.next, size = 13)
        SecondaryText(snapshot.afterNext, size = 13)
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.CenterVertically) {
            PreviousButton()
            Spacer(GlanceModifier.width(16.dp))
            PlayPauseButton(snapshot.isPlaying)
            Spacer(GlanceModifier.width(16.dp))
            NextButton()
        }
    }
}

private fun currentLine(snapshot: LyricSnapshot): String = snapshot.current.ifBlank { "未在播放" }

private fun songLine(snapshot: LyricSnapshot): String = when {
    !snapshot.hasTrack -> "Melodia"
    snapshot.artist.isBlank() -> snapshot.title
    else -> "${snapshot.title} · ${snapshot.artist}"
}
