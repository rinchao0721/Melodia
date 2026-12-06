package com.lin0721.linmusic.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.i18n.strings.PlayerAudioStrings
import com.lin0721.linmusic.core.model.PlaybackQuality
import com.lin0721.linmusic.core.model.PlaybackSourceInfo
import com.lin0721.linmusic.core.model.getQualityDisplayName
import com.lin0721.linmusic.core.model.playbackSourceLabel
import com.lin0721.linmusic.core.model.qualityBadgeOf
import com.lin0721.linmusic.core.model.resolveQualityLevel
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import kotlin.math.roundToInt

private const val QUALITY_MISSING_TEXT = "—"

// 播放页音质/来源徽标展示快照：文案、完整音质详情与播放来源；两者均可能缺失其一
data class PlaybackQualityDisplay(
    val quality: PlaybackQuality?,
    val label: String,
    val source: PlaybackSourceInfo? = null
)

// 音质详情弹窗中的单条参数行
data class PlaybackQualityDetailItem(
    val label: String,
    val value: String,
    val accentColorArgb: Long? = null
)

// 将编码 MIME 或短名转为可读展示文案
internal fun formatCodecLabel(raw: String?): String? {
    val normalized = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    return when (normalized) {
        "audio/flac", "audio/x-flac", "flac", "x-flac" -> "FLAC"
        "audio/alac", "alac" -> "ALAC"
        "audio/mpeg", "mp3" -> "MP3"
        "audio/mp4a-latm", "aac", "mp4a" -> "AAC"
        "audio/vorbis", "vorbis" -> "Vorbis"
        "audio/opus", "opus" -> "Opus"
        "audio/raw", "raw" -> "PCM"
        "audio/wav", "audio/x-wav", "audio/vnd.wave", "wav", "x-wav", "vnd.wave" -> "WAV"
        "audio/aiff", "audio/x-aiff", "aiff", "x-aiff" -> "AIFF"
        "audio/ape", "audio/x-ape", "ape", "x-ape" -> "APE"
        "audio/eac3-joc", "eac3-joc" -> "E-AC-3 JOC"
        "audio/eac3", "eac3" -> "E-AC-3"
        "audio/ac3", "ac3" -> "AC-3"
        "audio/ac4", "ac4" -> "AC-4"
        "audio/true-hd", "audio/truehd", "true-hd", "truehd" -> "Dolby TrueHD"
        else -> normalized.removePrefix("audio/").uppercase()
    }
}

internal fun formatSampleRateLabel(sampleRateHz: Int?): String? {
    val hz = sampleRateHz?.takeIf { it > 0 } ?: return null
    if (hz < 1000) return "$hz Hz"
    if (hz % 1000 == 0) return "${hz / 1000} kHz"
    val whole = hz / 1000
    val frac = (hz % 1000).toString().padStart(3, '0').trimEnd('0')
    return "$whole.$frac kHz"
}

internal fun formatBitDepthLabel(bitDepth: Int?): String? =
    bitDepth?.takeIf { it > 0 }?.let { "$it bit" }

internal fun formatBitrateLabel(bitrateBps: Int?): String? =
    bitrateBps?.takeIf { it > 0 }?.let { "${(it / 1000.0).roundToInt().coerceAtLeast(1)} kbps" }

internal fun formatChannelCountLabel(channels: Int?): String? =
    formatChannelCountLabel(channels, AppI18n.current.player.audio)

internal fun formatChannelCountLabel(
    channels: Int?,
    audioStrings: PlayerAudioStrings
): String? =
    channels?.takeIf { it > 0 }?.let { audioStrings.channelCount(it) }

// 构建音质详情弹窗展示条目列表，缺失项统一展示 "—"
fun buildPlaybackQualityDetailItems(
    quality: PlaybackQuality,
    source: PlaybackSourceInfo? = null
): List<PlaybackQualityDetailItem> =
    buildPlaybackQualityDetailItems(quality, source, AppI18n.current.player.audio)

fun buildPlaybackQualityDetailItems(
    quality: PlaybackQuality,
    source: PlaybackSourceInfo? = null,
    audioStrings: PlayerAudioStrings
): List<PlaybackQualityDetailItem> {
    val resolvedLevel = resolveQualityLevel(quality.declaredLevel, quality.stream)
    val resolvedColorArgb = resolvedLevel?.let { qualityBadgeOf(it)?.colorArgb }
    val declaredLevel = quality.declaredLevel?.trim()?.takeIf { it.isNotEmpty() }
    val stream = quality.stream

    val sourceItem = source?.let {
        PlaybackQualityDetailItem(label = audioStrings.labelSource, value = playbackSourceLabel(it))
    }

    return listOfNotNull(
        sourceItem,
        PlaybackQualityDetailItem(
            label = audioStrings.labelDetectedTier,
            value = resolvedLevel?.let(::getQualityDisplayName) ?: QUALITY_MISSING_TEXT,
            accentColorArgb = resolvedColorArgb
        ),
        PlaybackQualityDetailItem(
            label = audioStrings.labelApiTier,
            value = declaredLevel?.let(::getQualityDisplayName) ?: QUALITY_MISSING_TEXT
        ),
        PlaybackQualityDetailItem(
            label = audioStrings.labelCodec,
            value = formatCodecLabel(stream?.codec) ?: QUALITY_MISSING_TEXT
        ),
        PlaybackQualityDetailItem(
            label = audioStrings.labelSampleRate,
            value = formatSampleRateLabel(stream?.sampleRateHz) ?: QUALITY_MISSING_TEXT
        ),
        PlaybackQualityDetailItem(
            label = audioStrings.labelBitDepth,
            value = formatBitDepthLabel(stream?.bitDepth) ?: QUALITY_MISSING_TEXT
        ),
        PlaybackQualityDetailItem(
            label = audioStrings.labelBitrate,
            value = formatBitrateLabel(stream?.bitrateBps) ?: QUALITY_MISSING_TEXT
        ),
        PlaybackQualityDetailItem(
            label = audioStrings.labelChannels,
            value = formatChannelCountLabel(stream?.channels, audioStrings) ?: QUALITY_MISSING_TEXT
        ),
        PlaybackQualityDetailItem(
            label = audioStrings.labelOutputDevice,
            value = quality.output?.deviceName?.trim()?.takeIf { it.isNotEmpty() } ?: QUALITY_MISSING_TEXT
        )
    )
}

// 播放页音质详情底部弹窗：展示当前流解码参数与输出设备
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackQualityDetailSheet(
    display: PlaybackQualityDisplay,
    onDismiss: () -> Unit
) {
    val audioStrings = S.player.audio
    val qualityStrings = S.settingsDetail.qualitySources
    val items = remember(display, audioStrings, qualityStrings) {
        val quality = display.quality ?: PlaybackQuality(mediaId = display.source?.mediaId.orEmpty())
        buildPlaybackQualityDetailItems(quality, display.source, audioStrings)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nestedScrollConnection = remember(sheetState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset = Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (sheetState.targetValue == SheetValue.Expanded && available.y < 0) {
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = MelodiaSpacing.lg, end = MelodiaSpacing.lg, bottom = MelodiaSpacing.lg)
        ) {
            Text(
                text = audioStrings.qualityDetailTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = MelodiaSpacing.md)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MelodiaColors.Overlay.copy(alpha = 0.05f))
            ) {
                items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MelodiaSpacing.md, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.label,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(end = MelodiaSpacing.md)
                        )
                        Text(
                            text = item.value,
                            color = item.accentColorArgb?.let(::Color) ?: MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = MelodiaSpacing.md),
                            color = MelodiaColors.Divider
                        )
                    }
                }
            }
        }
    }
}
