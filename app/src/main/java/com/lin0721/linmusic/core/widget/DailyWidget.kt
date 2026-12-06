package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import com.lin0721.linmusic.R
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.ResolvedLanguage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val SmallSize = DpSize(110.dp, 110.dp)
private val MediumSize = DpSize(250.dp, 110.dp)
private val LargeSize = DpSize(250.dp, 250.dp)

private val CollageRadius = 12.dp
private val CollageGap = 2.dp
private val SmallCollageMin = 48.dp
private val SmallCollageMax = 96.dp
// 小尺寸里拼图下方两行文字的高度
private val SmallCaptionHeight = 34.dp

private const val COLLAGE_SONGS = 4
private const val MEDIUM_ROWS = 3
internal const val DAILY_WIDGET_SONGS = 6

class DailyWidget : GlanceAppWidget(), KoinComponent {

    private val updater: DailyWidgetUpdater by inject()
    private val covers: WidgetCoverStore by inject()

    override val sizeMode = SizeMode.Responsive(setOf(SmallSize, MediumSize, LargeSize))
    override val previewSizeMode = SizeMode.Responsive(setOf(MediumSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = updater.seed(id)
        updater.refreshIfStale()
        provideContent {
            // 首次添加组件时 Glance 在 provideGlance 之前已读完空状态，此处用 initial 兜底首帧显示
            DailyContent(currentState<Preferences>().snapshot<DailySnapshot>() ?: initial, covers)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val snapshot = updater.preview()
        provideContent { DailyContent(snapshot, covers) }
    }
}

class DailyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyWidget()
}

@Composable
private fun DailyContent(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    val size = LocalSize.current
    val isSmall = size.width < MediumSize.width
    val onClick: Action = if (isSmall) playDailyAction() else openAppAction(LocalContext.current, openPlayer = false)
    WidgetSurface(snapshot.tone, onClick) {
        when {
            isSmall -> SmallDaily(snapshot, covers)
            size.height >= LargeSize.height -> LargeDaily(snapshot, covers)
            else -> MediumDaily(snapshot, covers)
        }
    }
}

@Composable
private fun SmallDaily(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    val actual = widgetSize()
    val collage = (min(actual.width, actual.height - SmallCaptionHeight) - WidgetPadding * 2)
        .coerceIn(SmallCollageMin, SmallCollageMax)
    Column(modifier = GlanceModifier.fillMaxSize()) {
        CoverCollage(snapshot, covers, collage)
        Spacer(GlanceModifier.defaultWeight())
        WidgetText(AppI18n.current.system.widgetDailyLabel, size = 13, bold = true)
        WidgetText(dateLabel(snapshot.day), size = 11, color = WidgetColors.Secondary)
    }
}

@Composable
private fun MediumDaily(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    val system = AppI18n.current.system
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            CoverCollage(snapshot, covers, 52.dp)
            Spacer(GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                if (snapshot.songs.isEmpty()) {
                    WidgetText(system.widgetDailyLabel, size = 13, bold = true)
                    WidgetText(system.widgetTapButtonsToPlay, size = 12, color = WidgetColors.Secondary)
                } else {
                    snapshot.songs.take(MEDIUM_ROWS).forEach { song ->
                        WidgetText(songLine(song), GlanceModifier.fillMaxWidth(), size = 12)
                    }
                }
            }
        }
        DailyButtons()
    }
}

@Composable
private fun LargeDaily(snapshot: DailySnapshot, covers: WidgetCoverStore) {
    val system = AppI18n.current.system
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CoverCollage(snapshot, covers, 48.dp)
            Spacer(GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                WidgetText(system.widgetDailyLabel, size = 15, bold = true)
                WidgetText(dateLabel(snapshot.day), size = 12, color = WidgetColors.Secondary)
            }
        }
        Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            if (snapshot.songs.isEmpty()) {
                WidgetText(system.widgetTapButtonsToPlay, size = 12, color = WidgetColors.Secondary)
            }
            snapshot.songs.take(DAILY_WIDGET_SONGS).forEach { song ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().height(24.dp).clickable(playDailyAction(song.id)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetText(songLine(song), GlanceModifier.defaultWeight(), size = 13)
                }
            }
        }
        DailyButtons()
    }
}

@Composable
private fun CoverCollage(snapshot: DailySnapshot, covers: WidgetCoverStore, size: Dp) {
    val paths = snapshot.songs.take(COLLAGE_SONGS).map { it.coverPath }
    val density = LocalContext.current.resources.displayMetrics.density
    val bitmap = covers.collage(
        paths = paths,
        size = (size.value * density).toInt(),
        radius = CollageRadius.value * density,
        gap = (CollageGap.value * density).toInt()
    )
    if (bitmap != null) {
        Image(provider = ImageProvider(bitmap), contentDescription = null, modifier = GlanceModifier.size(size))
    } else {
        WidgetCover(null, size, R.drawable.ic_calendar)
    }
}

@Composable
private fun DailyButtons() {
    val system = AppI18n.current.system
    val colors = ButtonDefaults.buttonColors(
        backgroundColor = ColorProvider(WidgetColors.Chip),
        contentColor = ColorProvider(WidgetColors.Primary)
    )
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FilledButton(
            text = system.widgetDailyPlay,
            onClick = playDailyAction(),
            icon = ImageProvider(R.drawable.ic_media_play),
            modifier = GlanceModifier.defaultWeight(),
            colors = colors,
            maxLines = 1
        )
        Spacer(GlanceModifier.width(8.dp))
        FilledButton(
            text = system.widgetDailyHeart,
            onClick = heartModeAction(),
            icon = ImageProvider(R.drawable.ic_heart_mode),
            modifier = GlanceModifier.defaultWeight(),
            colors = colors,
            maxLines = 1
        )
    }
}

private fun songLine(song: DailySongItem): String =
    if (song.artist.isBlank()) song.title else "${song.title} - ${song.artist}"

private fun dateLabel(day: String): String {
    val locale = if (AppI18n.currentLanguage == ResolvedLanguage.EN) Locale.ENGLISH else Locale.SIMPLIFIED_CHINESE
    val pattern = AppI18n.current.system.widgetDailyDatePattern
    return runCatching { LocalDate.parse(day).format(DateTimeFormatter.ofPattern(pattern, locale)) }.getOrDefault("")
}
