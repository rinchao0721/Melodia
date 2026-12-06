package com.lin0721.linmusic.di

import com.lin0721.linmusic.core.lanlink.RoutingPlaybackController
import com.lin0721.linmusic.core.player.PlayerManager
import com.lin0721.linmusic.core.widget.DailyWidgetUpdater
import com.lin0721.linmusic.core.widget.WidgetAvailabilityController
import com.lin0721.linmusic.core.widget.WidgetCommandHandler
import com.lin0721.linmusic.core.widget.WidgetCoverStore
import com.lin0721.linmusic.core.widget.WidgetUpdateCoordinator
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val widgetModule = module {
    single { WidgetCoverStore(androidContext()) }
    single { WidgetUpdateCoordinator(androidContext(), get(), get<PlayerManager>(), get(), get(), get(), get()) }
    single { DailyWidgetUpdater(androidContext(), get(), get(), get(), getOrNull(), getOrNull()) }
    single { WidgetAvailabilityController(androidContext(), get(), get()) }
    single {
        WidgetCommandHandler(
            context = androidContext(),
            controller = get<RoutingPlaybackController>(),
            playerManager = get<PlayerManager>(),
            currentTrackLike = get(),
            homeRepository = get(),
            userPreferences = get(),
            startIntelligenceMode = get(),
            resourceProvider = get(),
            platformDiscoverRouter = getOrNull(),
            settingsPreferences = getOrNull()
        )
    }
}
