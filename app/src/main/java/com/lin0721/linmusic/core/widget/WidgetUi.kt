package com.lin0721.linmusic.core.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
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
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.lin0721.linmusic.MainActivity
import com.lin0721.linmusic.R
import com.lin0721.linmusic.core.player.ACTION_OPEN_PLAYER_PAGE
import com.lin0721.linmusic.core.ui.skin.resolveSkinPalette
import com.lin0721.linmusic.core.ui.theme.CornerLarge
import com.lin0721.linmusic.core.ui.theme.CornerSmall
import com.lin0721.linmusic.core.ui.theme.ThemeAccents
import com.lin0721.linmusic.core.ui.theme.melodiaColorScheme

private val WidgetPadding = 8.dp

// Android 12 以下没有动态色，回落到应用默认配色
private val legacyColors by lazy {
    ColorProviders(
        light = melodiaColorScheme(resolveSkinPalette(false, ThemeAccents.DEFAULT_ID, null, null)),
        dark = melodiaColorScheme(resolveSkinPalette(true, ThemeAccents.DEFAULT_ID, null, null))
    )
}

@Composable
internal fun WidgetTheme(content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(colors = legacyColors, content = content)
    }
}

internal fun openAppAction(context: Context, openPlayer: Boolean): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        if (openPlayer) action = ACTION_OPEN_PLAYER_PAGE
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
    }
    return actionStartActivity(intent)
}

@Composable
internal fun WidgetSurface(onClick: Action, content: @Composable () -> Unit) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(CornerLarge)
            .padding(WidgetPadding)
            .clickable(onClick),
        contentAlignment = Alignment.Center,
        content = { content() }
    )
}

@Composable
internal fun WidgetCover(
    bitmap: Bitmap?,
    size: Dp,
    @DrawableRes placeholder: Int = R.drawable.ic_music_note
) {
    Box(
        modifier = GlanceModifier
            .size(size)
            .background(GlanceTheme.colors.secondaryContainer)
            .cornerRadius(CornerSmall),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.size(size).cornerRadius(CornerSmall)
            )
        } else {
            Image(
                provider = ImageProvider(placeholder),
                contentDescription = null,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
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
    tint: ColorProvider = GlanceTheme.colors.onSurface,
    background: ColorProvider? = null
) {
    CircleIconButton(
        imageProvider = ImageProvider(icon),
        contentDescription = description,
        onClick = onClick,
        modifier = GlanceModifier.size(size),
        backgroundColor = background,
        contentColor = tint
    )
}

@Composable
internal fun PlayPauseButton(isPlaying: Boolean, size: Dp = 36.dp) {
    WidgetIconButton(
        icon = if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play,
        description = if (isPlaying) "暂停" else "播放",
        onClick = togglePlayAction(),
        size = size,
        tint = GlanceTheme.colors.onPrimary,
        background = GlanceTheme.colors.primary
    )
}

@Composable
internal fun PreviousButton(size: Dp = 36.dp) {
    WidgetIconButton(R.drawable.ic_media_previous, "上一首", previousAction(), size)
}

@Composable
internal fun NextButton(size: Dp = 36.dp) {
    WidgetIconButton(R.drawable.ic_media_next, "下一首", nextAction(), size)
}

@Composable
internal fun PrimaryText(
    text: String,
    modifier: GlanceModifier = GlanceModifier,
    size: Int = 14,
    color: ColorProvider = GlanceTheme.colors.onSurface,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight.Medium)
    )
}

@Composable
internal fun SecondaryText(text: String, modifier: GlanceModifier = GlanceModifier, size: Int = 12) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = 1,
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = size.sp)
    )
}
