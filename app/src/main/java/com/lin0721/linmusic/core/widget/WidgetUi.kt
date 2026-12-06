package com.lin0721.linmusic.core.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.LocalAppWidgetOptions
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.lin0721.linmusic.MainActivity
import com.lin0721.linmusic.R
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.player.ACTION_OPEN_PLAYER_PAGE
import com.lin0721.linmusic.core.ui.theme.CornerLarge
import com.lin0721.linmusic.core.ui.theme.CornerSmall

internal val WidgetPadding = 8.dp
// 渐变位图放大显示无损观感，限制倍率以控制传输体积
private const val BACKGROUND_MAX_DENSITY = 2f

internal fun openAppAction(context: Context, openPlayer: Boolean): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        if (openPlayer) action = ACTION_OPEN_PLAYER_PAGE
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
    }
    return actionStartActivity(intent)
}

// LocalSize 只是断点尺寸，实际尺寸从桌面下发的参数读取
@Composable
internal fun widgetSize(): DpSize {
    val fallback = LocalSize.current
    val options = LocalAppWidgetOptions.current
    val portrait = LocalContext.current.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
    val width = options.getInt(
        if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
    )
    val height = options.getInt(
        if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
    )
    return if (width > 0 && height > 0) DpSize(width.dp, height.dp) else fallback
}

@Composable
internal fun WidgetSurface(tone: WidgetTone, onClick: Action, content: @Composable () -> Unit) {
    val size = widgetSize()
    val density = LocalContext.current.resources.displayMetrics.density.coerceAtMost(BACKGROUND_MAX_DENSITY)
    val background = WidgetBitmaps.background(
        tone = tone,
        width = (size.width.value * density).toInt(),
        height = (size.height.value * density).toInt(),
        radius = CornerLarge.value * density
    )
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(CornerLarge)
            .clickable(onClick)
    ) {
        Image(
            provider = ImageProvider(background),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(WidgetPadding),
            contentAlignment = Alignment.Center,
            content = { content() }
        )
    }
}

@Composable
internal fun WidgetCover(
    bitmap: Bitmap?,
    size: Dp,
    @DrawableRes placeholder: Int = R.drawable.ic_music_note
) {
    if (bitmap != null) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.size(size).cornerRadius(CornerSmall)
        )
    } else {
        Box(
            modifier = GlanceModifier.size(size).background(ColorProvider(WidgetColors.Chip)).cornerRadius(CornerSmall),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(placeholder),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(WidgetColors.Secondary)),
                modifier = GlanceModifier.size(size / 2)
            )
        }
    }
}

@Composable
internal fun WidgetIconButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: Action,
    size: Dp,
    tint: Color = WidgetColors.Primary,
    background: Color? = null
) {
    CircleIconButton(
        imageProvider = ImageProvider(icon),
        contentDescription = description,
        onClick = onClick,
        modifier = GlanceModifier.size(size),
        backgroundColor = background?.let { ColorProvider(it) },
        contentColor = ColorProvider(tint)
    )
}

@Composable
internal fun PlayPauseButton(isPlaying: Boolean, tone: WidgetTone, size: Dp = 36.dp) {
    val system = AppI18n.current.system
    WidgetIconButton(
        icon = if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play,
        description = if (isPlaying) system.widgetPauseDesc else system.widgetPlayDesc,
        onClick = togglePlayAction(),
        size = size,
        tint = Color(tone.shade),
        background = WidgetColors.Primary
    )
}

@Composable
internal fun PreviousButton(size: Dp = 36.dp) {
    WidgetIconButton(R.drawable.ic_media_previous, AppI18n.current.system.widgetPreviousDesc, previousAction(), size)
}

@Composable
internal fun NextButton(size: Dp = 36.dp) {
    WidgetIconButton(R.drawable.ic_media_next, AppI18n.current.system.widgetNextDesc, nextAction(), size)
}

@Composable
internal fun WidgetText(
    text: String,
    modifier: GlanceModifier = GlanceModifier,
    size: Int = 14,
    color: Color = WidgetColors.Primary,
    bold: Boolean = false,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        style = TextStyle(
            color = ColorProvider(color),
            fontSize = size.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    )
}
