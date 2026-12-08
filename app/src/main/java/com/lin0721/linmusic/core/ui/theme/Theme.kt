package com.lin0721.linmusic.core.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lin0721.linmusic.core.preferences.ThemeSettings
import com.lin0721.linmusic.core.ui.font.LocalMelodiaFonts
import com.lin0721.linmusic.core.ui.font.ResolvedFonts
import com.lin0721.linmusic.core.ui.interaction.MelodiaPressIndication
import com.lin0721.linmusic.core.ui.skin.CoverGroup
import com.lin0721.linmusic.core.ui.skin.LocalCoverPolicy
import com.lin0721.linmusic.core.ui.skin.LocalImmersiveBasePalette
import com.lin0721.linmusic.core.ui.skin.Skin
import com.lin0721.linmusic.core.ui.skin.coverPolicy
import com.lin0721.linmusic.core.ui.skin.immersiveBasePalette
import com.lin0721.linmusic.core.ui.skin.resolveSkinPalette
import com.lin0721.linmusic.core.ui.skin.withBackdrop

// 深色错误态固定用品牌红，不随主色变化
private val ErrorRed = Color(0xFFC20C0C)

// Melodia 应用的全局 Material3 主题配置
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MelodiaTheme(
    themeSettings: ThemeSettings = ThemeSettings(),
    skin: Skin? = null,
    backdropImage: ImageBitmap? = null,
    resolvedFonts: ResolvedFonts = ResolvedFonts(),
    content: @Composable () -> Unit
) {
    val basePalette = rememberMelodiaPalette(themeSettings, skin)
    val backdropHost = remember(backdropImage) { backdropImage?.let(::SkinBackdropHost) }
    val palette = remember(basePalette, backdropHost, skin) {
        if (backdropHost == null) basePalette else basePalette.withBackdrop(skin?.background)
    }
    val colorScheme = remember(palette) { melodiaColorScheme(palette) }
    val style = skin?.style ?: MelodiaStyle.Default
    val typography = remember(resolvedFonts) { Typography.withFont(resolvedFonts) }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = MelodiaShapes
    ) {
        CompositionLocalProvider(
            LocalMelodiaPalette provides palette,
            LocalMelodiaStyle provides style,
            LocalMelodiaFonts provides resolvedFonts,
            LocalSkinBackdrop provides backdropHost?.takeIf { palette.backdrop != null },
            LocalCoverPolicy provides skin.coverPolicy(palette.isDark, backdropReady = backdropHost != null && palette.backdrop != null),
            LocalImmersiveBasePalette provides remember(skin) { immersiveBasePalette(skin) },
            LocalIndication provides MelodiaPressIndication.Default,
            LocalRippleConfiguration provides null,
            content = content
        )
    }
}

// 沉浸区内按皮肤深色配色取色；base 为封面原色，透出背景图时传 null
@Composable
fun ImmersiveTheme(base: Color?, content: @Composable () -> Unit) {
    ImmersiveTheme(base = base, fraction = 1f, content = content)
}

@Composable
fun ImmersiveTheme(base: Color?, fraction: Float, content: @Composable () -> Unit) {
    val midTone = LocalImmersiveMidTone.current || !LocalMelodiaPalette.current.isDark
    val text = LocalImmersiveBasePalette.current.textPrimary
    // 不计光斑，否则强调色会被推成纯白
    val backgrounds = remember(base, midTone, text) {
        base?.let { listOf(immersiveColors(it, midTone, text).fill) }.orEmpty()
    }
    ImmersiveTheme(backgrounds = backgrounds, fraction = fraction, content = content)
}

// backgrounds 为实际铺底色，主色与次要、辅助文字按其调到对比度达标；
// 带上背景图参数，内部 playerBackdrop 才能画出背景
@Composable
fun ImmersiveTheme(backgrounds: List<Color>, content: @Composable () -> Unit) {
    ImmersiveTheme(backgrounds = backgrounds, fraction = 1f, content = content)
}

@Composable
fun ImmersiveTheme(backgrounds: List<Color>, fraction: Float, content: @Composable () -> Unit) {
    val t = fraction.coerceIn(0f, 1f)
    val current = LocalMelodiaPalette.current
    val immersiveBase = LocalImmersiveBasePalette.current
    val playerBackdrop = LocalCoverPolicy.current.isBackdrop(CoverGroup.PLAYER)
    val midTone = LocalImmersiveMidTone.current || !current.isDark
    val source = remember(current, immersiveBase, playerBackdrop) {
        if (current.isDark) current else immersiveBase.copy(backdrop = if (playerBackdrop) current.backdrop else null)
    }
    val onCover = rememberOnCoverColors(backgrounds, source, current.accent)
    val targetPalette = remember(current, source, onCover) {
        // 深色且无需调整时原样沿用，保留皮肤写的主色衍生项
        if (current.isDark && onCover.accent == current.accent &&
            onCover.textSecondary == current.textSecondary && onCover.textTertiary == current.textTertiary
        ) {
            current
        } else {
            val accented = if (current.isDark && onCover.accent == current.accent) source else source.withAccent(onCover.accent)
            accented.copy(textSecondary = onCover.textSecondary, textTertiary = onCover.textTertiary)
        }
    }
    val palette = remember(current, targetPalette, t) { lerp(current, targetPalette, t) }
    val outerOnCover = LocalOnCoverColors.current
    val fallbackContent = MelodiaColors.OnPlayer
    val effectiveOnCover = remember(t, onCover, outerOnCover, current, fallbackContent) {
        when {
            t >= 1f -> onCover
            t <= 0f -> outerOnCover
            else -> {
                val start = outerOnCover ?: OnCoverColors(
                    content = fallbackContent,
                    contentSecondary = fallbackContent.copy(alpha = 0.75f),
                    accent = current.accent,
                    textSecondary = current.textSecondary,
                    textTertiary = current.textTertiary
                )
                lerp(start, onCover, t)
            }
        }
    }
    val effectiveMidTone = if (t <= 0f) LocalImmersiveMidTone.current else midTone
    val colorScheme = remember(palette) { melodiaColorScheme(palette) }
    MaterialTheme(colorScheme = colorScheme, typography = MaterialTheme.typography, shapes = MelodiaShapes) {
        CompositionLocalProvider(
            LocalMelodiaPalette provides palette,
            LocalImmersiveMidTone provides effectiveMidTone,
            LocalOnCoverColors provides effectiveOnCover,
            content = content
        )
    }
}

// 浅色主题下，有色铺底的页面盖住状态栏期间把状态栏图标切为浅色，离开时恢复
@Composable
fun LightStatusBarIconsWhile(active: Boolean) {
    val isDark = MelodiaColors.IsDark
    val view = LocalView.current
    DisposableEffect(view, active, isDark) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val override = active && !isDark && controller != null
        if (override) controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (override) controller?.isAppearanceLightStatusBars = true
        }
    }
}

// 停留在需要常亮的界面期间保持屏幕常亮，离开或销毁时自动恢复
@Composable
fun KeepScreenOnWhile(active: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, active) {
        val window = view.context.findActivity()?.window
        if (active && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (active && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun melodiaColorScheme(palette: MelodiaPalette): ColorScheme {
    val base = if (palette.isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentContainer,
        onPrimaryContainer = palette.accentText,
        secondary = palette.accent,
        onSecondary = palette.onAccent,
        secondaryContainer = palette.accentContainer,
        onSecondaryContainer = palette.accentText,
        background = palette.pane,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceLight,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.outline,
        outlineVariant = palette.divider,
        error = if (palette.isDark) ErrorRed else palette.error,
        onError = Color.White
    ).let { if (palette.isDark) it else it.withLightContainers(palette) }
}

// 浅色下 M3 组件的容器色、遮罩改取色板；深色保持原有取值不变
private fun ColorScheme.withLightContainers(palette: MelodiaPalette): ColorScheme = copy(
    surfaceContainerLowest = palette.pane,
    surfaceContainerLow = palette.cardSurface,
    surfaceContainer = palette.surface,
    surfaceContainerHigh = palette.popupSurface,
    surfaceContainerHighest = palette.surfaceLight,
    scrim = palette.scrim
)

@Composable
fun rememberMelodiaPalette(themeSettings: ThemeSettings, skin: Skin?): MelodiaPalette {
    val isDark = themeSettings.mode.isDark(isSystemInDarkTheme())
    val accentId = themeSettings.accentId(isDark)
    val customHex = themeSettings.customHex(isDark)
    val context = LocalContext.current
    val dynamicAccent = remember(context, isDark, accentId) {
        if (accentId != ThemeAccents.DYNAMIC_ID || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            null
        } else if (isDark) {
            dynamicDarkColorScheme(context).primary
        } else {
            dynamicLightColorScheme(context).primary
        }
    }
    return remember(isDark, accentId, customHex, dynamicAccent, skin) {
        resolveSkinPalette(isDark, accentId, customHex, skin, dynamicAccent)
    }
}

private fun Typography.withFont(fonts: ResolvedFonts): Typography {
    val global = fonts.global
    val title = fonts.title ?: global
    if (global == null && title == null) return this
    return Typography(
        displayLarge = title?.let { displayLarge.copy(fontFamily = it) } ?: displayLarge,
        displayMedium = title?.let { displayMedium.copy(fontFamily = it) } ?: displayMedium,
        displaySmall = title?.let { displaySmall.copy(fontFamily = it) } ?: displaySmall,
        headlineLarge = title?.let { headlineLarge.copy(fontFamily = it) } ?: headlineLarge,
        headlineMedium = title?.let { headlineMedium.copy(fontFamily = it) } ?: headlineMedium,
        headlineSmall = title?.let { headlineSmall.copy(fontFamily = it) } ?: headlineSmall,
        titleLarge = title?.let { titleLarge.copy(fontFamily = it) } ?: titleLarge,
        titleMedium = title?.let { titleMedium.copy(fontFamily = it) } ?: titleMedium,
        titleSmall = title?.let { titleSmall.copy(fontFamily = it) } ?: titleSmall,
        bodyLarge = global?.let { bodyLarge.copy(fontFamily = it) } ?: bodyLarge,
        bodyMedium = global?.let { bodyMedium.copy(fontFamily = it) } ?: bodyMedium,
        bodySmall = global?.let { bodySmall.copy(fontFamily = it) } ?: bodySmall,
        labelLarge = global?.let { labelLarge.copy(fontFamily = it) } ?: labelLarge,
        labelMedium = global?.let { labelMedium.copy(fontFamily = it) } ?: labelMedium,
        labelSmall = global?.let { labelSmall.copy(fontFamily = it) } ?: labelSmall
    )
}

@Composable
fun melodiaNumberStyle(base: androidx.compose.ui.text.TextStyle = LocalTextStyle.current): androidx.compose.ui.text.TextStyle {
    val numbersFamily = LocalMelodiaFonts.current.numbers
    return base.copy(
        fontFamily = numbersFamily ?: base.fontFamily,
        fontFeatureSettings = "tnum"
    )
}
