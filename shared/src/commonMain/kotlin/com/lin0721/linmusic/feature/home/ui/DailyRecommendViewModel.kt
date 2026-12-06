package com.lin0721.linmusic.feature.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.model.Track
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.songquality.SongQualityCache
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.data.DailyStyleRecentPreferences
import com.lin0721.linmusic.feature.home.data.HomeRepository
import com.lin0721.linmusic.feature.home.data.RecentStyleRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

const val DAILY_RECOMMEND_SWITCH_DEBOUNCE_MS = 400L

class DailyRecommendViewModel(
    private val homeRepository: HomeRepository,
    private val recentPreferences: DailyStyleRecentPreferences,
    private val userPreferences: UserPreferences,
    private val playerManager: PlaybackController,
    private val resourceProvider: ResourceProvider,
    private val songQualityCache: SongQualityCache? = null,
    private val debounceMs: Long = DAILY_RECOMMEND_SWITCH_DEBOUNCE_MS
) : ViewModel() {

    private val _uiState = MutableStateFlow<DailyRecommendUiState>(DailyRecommendUiState.Loading)
    val uiState: StateFlow<DailyRecommendUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val sessionCache = mutableMapOf<String, DailyRecommendSourceState.Success>()
    private val historyCache = mutableMapOf<String, DailyRecommendSourceState.Success>()
    private var lastSavedStyleSourceId: String? = null
    private var initJob: Job? = null
    private var switchJob: Job? = null
    private var activeRequestJob: Job? = null
    private var historyJob: Job? = null

    init {
        loadInitial()
    }

    fun retry() {
        loadInitial()
    }

    private fun loadInitial() {
        initJob?.cancel()
        switchJob?.cancel()
        activeRequestJob?.cancel()
        historyJob?.cancel()
        sessionCache.clear()
        historyCache.clear()
        lastSavedStyleSourceId = null

        initJob = viewModelScope.launch {
            if (!isNeteaseLoggedIn()) {
                _uiState.value = DailyRecommendUiState.LoginRequired
                return@launch
            }
            _uiState.value = DailyRecommendUiState.Loading

            val todayDeferred = async { homeRepository.getDailyRecommendSongs().first() }
            val configsDeferred = async { homeRepository.getDailySongCategoryConfigs().first() }
            val myStyleDeferred = async { homeRepository.getCategoryDailySongs().first() }
            val datesDeferred = async { homeRepository.getHistoryRecommendDates().first() }
            val recentDeferred = async { recentPreferences.recentStyles.first() }

            val todayResult = todayDeferred.await()
            val configsResult = configsDeferred.await()
            val myStyleResult = myStyleDeferred.await()
            val datesResult = datesDeferred.await()
            val recentRecords = recentDeferred.await()

            val todayErr = todayResult.exceptionOrNull()
            val configsErr = configsResult.exceptionOrNull()
            val myStyleErr = myStyleResult.exceptionOrNull()
            if (isUnauthorized(todayErr) || isUnauthorized(configsErr) || isUnauthorized(myStyleErr)) {
                _uiState.value = DailyRecommendUiState.LoginRequired
                return@launch
            }

            if (todayErr != null && configsErr != null) {
                _uiState.value = DailyRecommendUiState.Error(todayErr.toUserMessage(resourceProvider))
                return@launch
            }

            val myStyleData = myStyleResult.getOrNull()
            val myStyleSource = DailyRecommendSource.MyStyle(
                categoryId = myStyleData?.selectedCategory?.categoryId ?: 0L,
                categoryName = myStyleData?.selectedCategory?.categoryName ?: "我的风格",
                tagIds = myStyleData?.selectedCategory?.tags?.map { it.tagId }.orEmpty(),
                tagNames = myStyleData?.selectedCategory?.tags?.map { it.tagName }.orEmpty()
            )
            val sources = buildSources(myStyleSource, recentRecords)
            val states = sources.associate<DailyRecommendSource, String, DailyRecommendSourceState> {
                it.id to DailyRecommendSourceState.Idle
            }.toMutableMap()

            todayResult.getOrNull()?.let { songs ->
                val success = buildSuccessState(songs, styleFallback = null)
                sessionCache[DailyRecommendSource.Today.id] = success
                states[DailyRecommendSource.Today.id] = success
                prefetchQuality(songs)
            } ?: run {
                if (todayErr != null) {
                    states[DailyRecommendSource.Today.id] =
                        DailyRecommendSourceState.Error(todayErr.toUserMessage(resourceProvider))
                }
            }

            if (myStyleData != null) {
                val fallback = myStyleSource.tagNames.firstOrNull()
                    ?: myStyleSource.categoryName.takeIf { it.isNotBlank() }
                    ?: "我的风格"
                val success = buildSuccessState(myStyleData.dailySongs, styleFallback = fallback)
                sessionCache[myStyleSource.id] = success
                states[myStyleSource.id] = success
                prefetchQuality(myStyleData.dailySongs)
            } else if (myStyleErr != null) {
                states[myStyleSource.id] =
                    DailyRecommendSourceState.Error(myStyleErr.toUserMessage(resourceProvider))
            }

            lastSavedStyleSourceId = myStyleSource.id
            val catalog = configsResult.getOrNull().orEmpty()
            _uiState.value = DailyRecommendUiState.Ready(
                sources = sources,
                selectedSourceIndex = 0,
                sourceStates = states,
                styleCatalog = catalog,
                filteredStyleCatalog = catalog,
                styleSearchQuery = "",
                historyState = DailyRecommendHistoryState(
                    availableDates = datesResult.getOrNull().orEmpty()
                )
            )
        }
    }

    fun selectSource(index: Int) {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return
        if (index !in ready.sources.indices) return
        _uiState.value = ready.copy(selectedSourceIndex = index)

        val targetId = ready.sources[index].id
        switchJob?.cancel()
        switchJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            executeSourceLoad(targetId)
        }
    }

    fun retryCurrentSource() {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return
        val historyDate = ready.historyState.activeDate
        if (historyDate != null) {
            openHistory(historyDate)
            return
        }
        val sourceId = ready.currentSource?.id ?: return
        switchJob?.cancel()
        switchJob = viewModelScope.launch {
            executeSourceLoad(sourceId)
        }
    }

    fun pickStyle(categoryId: Long, tagId: Long) {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return
        val category = ready.styleCatalog.firstOrNull { it.categoryId == categoryId } ?: return
        val tag = category.tags.firstOrNull { it.tagId == tagId } ?: return

        switchJob?.cancel()
        switchJob = viewModelScope.launch {
            recentPreferences.recordStyle(
                categoryId = category.categoryId,
                tagId = tag.tagId,
                tagName = tag.tagName,
                categoryName = category.categoryName
            )
            val updatedRecent = recentPreferences.recentStyles.first()
            val currentReady = _uiState.value as? DailyRecommendUiState.Ready ?: return@launch
            val myStyle = currentReady.sources.filterIsInstance<DailyRecommendSource.MyStyle>().firstOrNull()
                ?: DailyRecommendSource.MyStyle(0L, "我的风格", emptyList(), emptyList())
            val newSources = buildSources(myStyle, updatedRecent)
            val pickedId = "style_${category.categoryId}_${tag.tagId}"
            val pickedIndex = newSources.indexOfFirst { it.id == pickedId }.coerceAtLeast(0)
            val newStates = newSources.associate { src ->
                src.id to (sessionCache[src.id] ?: currentReady.sourceStates[src.id] ?: DailyRecommendSourceState.Idle)
            }
            _uiState.value = currentReady.copy(
                sources = newSources,
                selectedSourceIndex = pickedIndex,
                sourceStates = newStates,
                historyState = currentReady.historyState.copy(activeDate = null)
            )
            executeSourceLoad(pickedId)
        }
    }

    fun searchStyles(query: String) {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            ready.styleCatalog
        } else {
            ready.styleCatalog.mapNotNull { cat ->
                val matchedTags = cat.tags.filter { it.tagName.contains(trimmed, ignoreCase = true) }
                if (matchedTags.isEmpty()) null else cat.copy(tags = matchedTags)
            }
        }
        _uiState.value = ready.copy(
            styleSearchQuery = query,
            filteredStyleCatalog = filtered
        )
    }

    fun openHistory(date: String) {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return
        historyJob?.cancel()

        val cached = historyCache[date]
        if (cached != null) {
            _uiState.value = ready.copy(
                historyState = ready.historyState.copy(activeDate = date, contentState = cached)
            )
            return
        }

        _uiState.value = ready.copy(
            historyState = ready.historyState.copy(
                activeDate = date,
                contentState = DailyRecommendSourceState.Loading
            )
        )
        historyJob = viewModelScope.launch {
            val result = homeRepository.getHistoryRecommendDetail(date).first()
            val current = _uiState.value as? DailyRecommendUiState.Ready ?: return@launch
            if (current.historyState.activeDate != date) return@launch
            result.fold(
                onSuccess = { songs ->
                    val success = buildSuccessState(songs, styleFallback = null)
                    historyCache[date] = success
                    prefetchQuality(songs)
                    _uiState.value = current.copy(
                        historyState = current.historyState.copy(contentState = success)
                    )
                },
                onFailure = { err ->
                    if (isUnauthorized(err)) {
                        _uiState.value = DailyRecommendUiState.LoginRequired
                    } else {
                        _uiState.value = current.copy(
                            historyState = current.historyState.copy(
                                contentState = DailyRecommendSourceState.Error(err.toUserMessage(resourceProvider))
                            )
                        )
                    }
                }
            )
        }
    }

    fun closeHistory() {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return
        historyJob?.cancel()
        if (!ready.historyState.isActive) return
        _uiState.value = ready.copy(
            historyState = ready.historyState.copy(activeDate = null)
        )
    }

    // 等上一次保存退出，保证最后停留的风格最终生效
    private suspend fun executeSourceLoad(sourceId: String) {
        activeRequestJob?.cancelAndJoin()
        val requestJob = viewModelScope.launch {
            if (!isNeteaseLoggedIn()) {
                _uiState.value = DailyRecommendUiState.LoginRequired
                return@launch
            }
            val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return@launch
            val source = ready.sources.firstOrNull { it.id == sourceId } ?: return@launch
            val cached = sessionCache[sourceId]

            if (source is DailyRecommendSource.Today) {
                if (cached != null) {
                    updateSourceState(sourceId, cached)
                    return@launch
                }
                updateSourceState(sourceId, DailyRecommendSourceState.Loading)
                val result = homeRepository.getDailyRecommendSongs().first()
                val err = result.exceptionOrNull()
                if (err != null) {
                    if (isUnauthorized(err)) {
                        _uiState.value = DailyRecommendUiState.LoginRequired
                    } else {
                        updateSourceState(sourceId, DailyRecommendSourceState.Error(err.toUserMessage(resourceProvider)))
                    }
                    return@launch
                }
                val songs = result.getOrThrow()
                val success = buildSuccessState(songs, styleFallback = null)
                sessionCache[sourceId] = success
                prefetchQuality(songs)
                updateSourceState(sourceId, success)
                return@launch
            }

            val (categoryId, tagIds, fallbackName) = when (source) {
                is DailyRecommendSource.MyStyle -> Triple(
                    source.categoryId,
                    source.tagIds,
                    source.tagNames.firstOrNull() ?: source.categoryName.takeIf { it.isNotBlank() } ?: "我的风格"
                )
                is DailyRecommendSource.RecentStyle -> Triple(source.categoryId, listOf(source.tagId), source.name)
                DailyRecommendSource.Today -> return@launch
            }

            if (cached != null) {
                updateSourceState(sourceId, cached)
                if (lastSavedStyleSourceId != sourceId) {
                    if (categoryId > 0L && tagIds.isNotEmpty()) {
                        lastSavedStyleSourceId = null
                        val saveRes = homeRepository.saveDailySongCategoryTags(categoryId, tagIds).first()
                        val saveErr = saveRes.exceptionOrNull()
                        if (isUnauthorized(saveErr)) {
                            _uiState.value = DailyRecommendUiState.LoginRequired
                            return@launch
                        }
                        if (saveRes.isSuccess) {
                            lastSavedStyleSourceId = sourceId
                        } else if (saveErr != null) {
                            _toastEvent.emit(saveErr.toUserMessage(resourceProvider))
                        }
                    } else {
                        lastSavedStyleSourceId = sourceId
                    }
                }
                return@launch
            }

            updateSourceState(sourceId, DailyRecommendSourceState.Loading)

            val shouldSave = if (source is DailyRecommendSource.MyStyle) {
                categoryId > 0L && tagIds.isNotEmpty() && lastSavedStyleSourceId != sourceId
            } else {
                true
            }
            if (shouldSave) {
                lastSavedStyleSourceId = null
                val saveRes = homeRepository.saveDailySongCategoryTags(categoryId, tagIds).first()
                val saveErr = saveRes.exceptionOrNull()
                if (saveErr != null) {
                    if (isUnauthorized(saveErr)) {
                        _uiState.value = DailyRecommendUiState.LoginRequired
                    } else {
                        updateSourceState(sourceId, DailyRecommendSourceState.Error(saveErr.toUserMessage(resourceProvider)))
                    }
                    return@launch
                }
                lastSavedStyleSourceId = sourceId
            } else if (source is DailyRecommendSource.MyStyle && tagIds.isEmpty()) {
                lastSavedStyleSourceId = sourceId
            }

            val songsRes = homeRepository.getCategoryDailySongs().first()
            val songsErr = songsRes.exceptionOrNull()
            if (songsErr != null) {
                if (isUnauthorized(songsErr)) {
                    _uiState.value = DailyRecommendUiState.LoginRequired
                } else {
                    updateSourceState(sourceId, DailyRecommendSourceState.Error(songsErr.toUserMessage(resourceProvider)))
                }
                return@launch
            }
            val data = songsRes.getOrThrow()
            val success = buildSuccessState(data.dailySongs, styleFallback = fallbackName)
            sessionCache[sourceId] = success
            prefetchQuality(data.dailySongs)
            updateSourceState(sourceId, success)
        }
        activeRequestJob = requestJob
        try {
            requestJob.join()
        } catch (e: CancellationException) {
            requestJob.cancel()
            throw e
        }
    }

    fun play(startIndex: Int = 0) {
        val (songs, context) = activeSongsAndContext() ?: return
        val items = songs.map { it.toQueueItem() }
        playerManager.playQueue(items, startIndex.coerceIn(0, items.lastIndex), playContext = context)
    }

    fun shuffle() {
        val (songs, context) = activeSongsAndContext() ?: return
        val items = songs.map { it.toQueueItem() }.shuffled()
        playerManager.playQueue(items, 0, playContext = context)
    }

    fun addAllToQueue() {
        val (songs, _) = activeSongsAndContext() ?: return
        playerManager.appendToQueue(songs.map { it.toQueueItem() })
        viewModelScope.launch { _toastEvent.emit(AppI18n.current.home.dailyToastAddedToQueue) }
    }

    fun playAllNext() {
        val (songs, _) = activeSongsAndContext() ?: return
        playerManager.addToPlayNext(songs.map { it.toQueueItem() })
        viewModelScope.launch { _toastEvent.emit(AppI18n.current.home.toastAddedToPlayNext) }
    }

    fun dislike(songId: Long) {
        viewModelScope.launch {
            homeRepository.dislikeDailySong(songId).first().fold(
                onSuccess = {
                    _toastEvent.emit(AppI18n.current.home.dailyToastDislikedSimilar)
                    removeSongFromCurrentState(songId)
                },
                onFailure = { err ->
                    _toastEvent.emit(err.toUserMessage(resourceProvider))
                }
            )
        }
    }

    private fun removeSongFromCurrentState(songId: Long) {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return
        val activeDate = ready.historyState.activeDate
        if (activeDate != null) {
            val current = ready.historyState.contentState as? DailyRecommendSourceState.Success ?: return
            val updated = dropSong(current, songId)
            historyCache[activeDate] = updated
            _uiState.value = ready.copy(historyState = ready.historyState.copy(contentState = updated))
            return
        }
        val source = ready.currentSource ?: return
        val current = ready.sourceStates[source.id] as? DailyRecommendSourceState.Success ?: return
        val updated = dropSong(current, songId)
        sessionCache[source.id] = updated
        updateSourceState(source.id, updated)
    }

    private fun dropSong(state: DailyRecommendSourceState.Success, songId: Long): DailyRecommendSourceState.Success {
        val filteredItems = state.items.filterNot { it.song.id == songId }
        val filteredSongs = filteredItems.map { it.song }
        return DailyRecommendSourceState.Success(
            items = filteredItems,
            coverUrls = extractCoverUrls(filteredSongs),
            songs = filteredSongs
        )
    }

    private fun activeSongsAndContext(): Pair<List<DailySong>, String>? {
        val ready = _uiState.value as? DailyRecommendUiState.Ready ?: return null
        val activeDate = ready.historyState.activeDate
        if (activeDate != null) {
            val success = ready.historyState.contentState as? DailyRecommendSourceState.Success ?: return null
            if (success.songs.isEmpty()) return null
            return success.songs to "历史日推 · $activeDate"
        }
        val source = ready.currentSource ?: return null
        val success = ready.sourceStates[source.id] as? DailyRecommendSourceState.Success ?: return null
        if (success.songs.isEmpty()) return null
        val context = when (source) {
            DailyRecommendSource.Today -> "每日推荐"
            is DailyRecommendSource.MyStyle -> "风格日推 · 我的风格"
            is DailyRecommendSource.RecentStyle -> "风格日推 · ${source.name}"
        }
        return success.songs to context
    }

    private fun buildSources(
        myStyle: DailyRecommendSource.MyStyle,
        recentRecords: List<RecentStyleRecord>
    ): List<DailyRecommendSource> {
        val recents = recentRecords.map { rec ->
            DailyRecommendSource.RecentStyle(
                categoryId = rec.categoryId,
                tagId = rec.tagId,
                name = rec.tagName,
                categoryName = rec.categoryName
            )
        }
        return listOf(DailyRecommendSource.Today, myStyle) + recents
    }

    private fun buildSuccessState(
        songs: List<DailySong>,
        styleFallback: String?
    ): DailyRecommendSourceState.Success {
        val items = songs.map { song ->
            val explicit = song.reason?.takeIf { it.isNotBlank() }
            if (explicit != null) {
                DailyRecommendTrackItem(song = song, reasonLabel = explicit, isStyleFallback = false)
            } else if (!styleFallback.isNullOrBlank()) {
                DailyRecommendTrackItem(song = song, reasonLabel = styleFallback, isStyleFallback = true)
            } else {
                DailyRecommendTrackItem(song = song, reasonLabel = null, isStyleFallback = false)
            }
        }
        return DailyRecommendSourceState.Success(
            items = items,
            coverUrls = extractCoverUrls(songs),
            songs = songs
        )
    }

    private fun extractCoverUrls(songs: List<DailySong>): List<String> =
        songs.mapNotNull { it.al.picUrl.takeIf { url -> url.isNotBlank() } }
            .distinct()
            .take(4)

    private suspend fun prefetchQuality(songs: List<DailySong>) {
        if (songQualityCache == null || songs.isEmpty()) return
        songQualityCache.prefetch(songs.map {
            Track(id = it.id, name = it.name, ar = it.ar, al = it.al, fee = it.fee, privilege = it.privilege, dt = it.dt)
        })
    }

    private fun DailySong.toQueueItem() = QueueItem(
        songId = id,
        title = name,
        artist = ar.joinToString("/") { it.name },
        coverUrl = al.picUrl
    )

    private fun updateSourceState(sourceId: String, state: DailyRecommendSourceState) {
        val current = _uiState.value as? DailyRecommendUiState.Ready ?: return
        _uiState.value = current.copy(sourceStates = current.sourceStates + (sourceId to state))
    }

    private suspend fun isNeteaseLoggedIn(): Boolean {
        val account = userPreferences.activeAccountOf(MusicPlatform.NETEASE).first()
        return account != null && account.cookies.isNotBlank()
    }

    private fun isUnauthorized(error: Throwable?): Boolean = error is AppError.Unauthorized
}
