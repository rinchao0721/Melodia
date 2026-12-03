package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.components.OutlineButton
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
import com.lin0721.linmusic.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val SmallSize = DpSize(110.dp, 110.dp)
private val MediumSize = DpSize(250.dp, 110.dp)
private val LargeSize = DpSize(250.dp, 250.dp)

private const val MEDIUM_ROWS = 3
internal const val DAILY_WIDGET_SONGS = 6

class DailyWidget : GlanceAppWidget(), KoinComponent {

    private val updater: DailyWidgetUpdater by inject()
    private val covers: WidgetCoverStore by inject()

    override val sizeMode = SizeMode.Responsive(setOf(SmallSize, MediumSize, LargeSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        updater.seed(id)
        updater.refreshIfStale()
        provideContent {
            val snapshot = currentState<Preferences>().snapshot<DailySnapshot>() ?: DailySnapshot()
            WidgetTheme { DailyContent(snapshot, covers) }
        }
    }
}

class DailyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyWidget()
}

@Composable
private fun DailyContent(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    val size = LocalSize.current
    val isSmall = size.width < MediumSize.width
    val onClick = if (isSmall) playDailyAction() else openAppAction(LocalContext.current, openPlayer = false)
    WidgetSurface(onClick = onClick) {
        when {
            isSmall -> SmallDaily(snapshot, covers)
            size.height >= LargeSize.height -> LargeDaily(snapshot, covers)
            else -> MediumDaily(snapshot, covers)
        }
    }
}

@Composable
private fun SmallDaily(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        WidgetCover(covers.bitmap(snapshot.songs.firstOrNull()?.coverPath), 58.dp, R.drawable.ic_calendar)
        Spacer(GlanceModifier.height(4.dp))
        PrimaryText("每日推荐", size = 13)
        SecondaryText(dateLabel(snapshot.day), size = 11)
    }
}

@Composable
private fun MediumDaily(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            CoverCollage(snapshot, covers)
            Spacer(GlanceModifier.width(8.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                if (snapshot.songs.isEmpty()) {
                    PrimaryText("每日推荐", size = 13)
                    SecondaryText("点击下方按钮开始播放")
                } else {
                    snapshot.songs.take(MEDIUM_ROWS).forEach { song ->
                        SecondaryText(songLine(song), GlanceModifier.fillMaxWidth())
                    }
                }
            }
        }
        DailyButtons()
    }
}

@Composable
private fun LargeDaily(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PrimaryText("每日推荐", GlanceModifier.defaultWeight())
            SecondaryText(dateLabel(snapshot.day))
        }
        Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            if (snapshot.songs.isEmpty()) SecondaryText("点击下方按钮开始播放")
            snapshot.songs.take(DAILY_WIDGET_SONGS).forEach { song ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().height(28.dp).clickable(playDailyAction(song.id)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetCover(covers.bitmap(song.coverPath), 24.dp)
                    Spacer(GlanceModifier.width(8.dp))
                    PrimaryText(songLine(song), GlanceModifier.defaultWeight(), size = 13)
                }
            }
        }
        DailyButtons()
    }
}

@Composable
private fun CoverCollage(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    Column {
        repeat(2) { row ->
            Row {
                repeat(2) { column ->
                    WidgetCover(
                        covers.bitmap(snapshot.songs.getOrNull(row * 2 + column)?.coverPath),
                        26.dp,
                        R.drawable.ic_calendar
                    )
                    if (column == 0) Spacer(GlanceModifier.width(2.dp))
                }
            }
            if (row == 0) Spacer(GlanceModifier.height(2.dp))
        }
    }
}

@Composable
private fun DailyButtons() {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FilledButton(
            text = "播放日推",
            onClick = playDailyAction(),
            icon = ImageProvider(R.drawable.ic_media_play),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1
        )
        Spacer(GlanceModifier.width(8.dp))
        OutlineButton(
            text = "心动模式",
            contentColor = GlanceTheme.colors.primary,
            onClick = heartModeAction(),
            icon = ImageProvider(R.drawable.ic_heart_mode),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1
        )
    }
}

private fun songLine(song: DailySongItem): String =
    if (song.artist.isBlank()) song.title else "${song.title} - ${song.artist}"

private fun dateLabel(day: String): String =
    runCatching { LocalDate.parse(day).format(DateTimeFormatter.ofPattern("M月d日")) }.getOrDefault("")
