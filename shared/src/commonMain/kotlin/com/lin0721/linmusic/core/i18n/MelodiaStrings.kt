package com.lin0721.linmusic.core.i18n

import androidx.compose.runtime.Immutable
import com.lin0721.linmusic.core.i18n.strings.ArtistStrings
import com.lin0721.linmusic.core.i18n.strings.AuthUiStrings
import com.lin0721.linmusic.core.i18n.strings.CloudStrings
import com.lin0721.linmusic.core.i18n.strings.CommonStrings
import com.lin0721.linmusic.core.i18n.strings.ConnectivityStrings
import com.lin0721.linmusic.core.i18n.strings.CoreUiStrings
import com.lin0721.linmusic.core.i18n.strings.DesktopStrings
import com.lin0721.linmusic.core.i18n.strings.DownloadStrings
import com.lin0721.linmusic.core.i18n.strings.ErrorStrings
import com.lin0721.linmusic.core.i18n.strings.ExploreStrings
import com.lin0721.linmusic.core.i18n.strings.HomeStrings
import com.lin0721.linmusic.core.i18n.strings.LibraryStrings
import com.lin0721.linmusic.core.i18n.strings.LocalMusicStrings
import com.lin0721.linmusic.core.i18n.strings.NavStrings
import com.lin0721.linmusic.core.i18n.strings.PlayerStrings
import com.lin0721.linmusic.core.i18n.strings.PlaylistStrings
import com.lin0721.linmusic.core.i18n.strings.PodcastStrings
import com.lin0721.linmusic.core.i18n.strings.RecognitionStrings
import com.lin0721.linmusic.core.i18n.strings.SearchStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsDetailStrings
import com.lin0721.linmusic.core.i18n.strings.SettingsStrings
import com.lin0721.linmusic.core.i18n.strings.SocialStrings
import com.lin0721.linmusic.core.i18n.strings.SourceStrings
import com.lin0721.linmusic.core.i18n.strings.SystemStrings

// 应用全量强类型字符串表聚合根
@Immutable
interface MelodiaStrings {
    val common: CommonStrings
    val error: ErrorStrings
    val nav: NavStrings
    val settings: SettingsStrings
    val settingsDetail: SettingsDetailStrings
    val home: HomeStrings
    val library: LibraryStrings
    val search: SearchStrings
    val playlist: PlaylistStrings
    val artist: ArtistStrings
    val podcast: PodcastStrings
    val explore: ExploreStrings
    val player: PlayerStrings
    val social: SocialStrings
    val localMusic: LocalMusicStrings
    val download: DownloadStrings
    val cloud: CloudStrings
    val recognition: RecognitionStrings
    val source: SourceStrings
    val connectivity: ConnectivityStrings
    val auth: AuthUiStrings
    val coreUi: CoreUiStrings
    val system: SystemStrings
    val desktop: DesktopStrings
}
