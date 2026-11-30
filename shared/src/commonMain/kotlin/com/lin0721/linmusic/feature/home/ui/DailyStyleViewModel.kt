package com.lin0721.linmusic.feature.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.network.AppError
import com.lin0721.linmusic.core.network.ResourceProvider
import com.lin0721.linmusic.core.network.toUserMessage
import com.lin0721.linmusic.core.player.PlaybackController
import com.lin0721.linmusic.core.player.QueueItem
import com.lin0721.linmusic.core.source.MusicPlatform
import com.lin0721.linmusic.feature.home.data.DailySong
import com.lin0721.linmusic.feature.home.data.HomeRepository
import com.lin0721.linmusic.feature.home.domain.DailySongCategory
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

const val DAILY_STYLE_SETTLE_DEBOUNCE_MS = 600L

class DailyStyleViewModel(
    private val homeRepository: HomeRepository,
    private val userPreferences: UserPreferences,
    private val playerManager: PlaybackController,
    private val resourceProvider: ResourceProvider,
    private val debounceMs: Long = DAILY_STYLE_SETTLE_DEBOUNCE_MS
) : ViewModel() {

    private val _uiState = MutableStateFlow<DailyStyleUiState>(DailyStyleUiState.Loading)
    val uiState: StateFlow<DailyStyleUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val sessionCache = mutableMapOf<Int, DailyStylePageContentState.Success>()
    private var lastSavedPageIndex: Int? = null
    private var initJob: Job? = null
    private var settleJob: Job? = null
    private var activeRequestJob: Job? = null

    init {
        loadInitial()
    }

    fun retry() {
        loadInitial()
    }

    private fun loadInitial() {
        initJob?.cancel()
        settleJob?.cancel()
        activeRequestJob?.cancel()
        sessionCache.clear()
        lastSavedPageIndex = null

        initJob = viewModelScope.launch {
            if (!isNeteaseLoggedIn()) {
                _uiState.value = DailyStyleUiState.LoginRequired
                return@launch
            }
            _uiState.value = DailyStyleUiState.Loading

            val configsDeferred = async { homeRepository.getDailySongCategoryConfigs().first() }
            val mySongsDeferred = async { homeRepository.getCategoryDailySongs().first() }
            val configsResult = configsDeferred.await()
            val mySongsResult = mySongsDeferred.await()

            val configError = configsResult.exceptionOrNull()
            val mySongsError = mySongsResult.exceptionOrNull()
            if (isUnauthorized(configError) || isUnauthorized(mySongsError)) {
                _uiState.value = DailyStyleUiState.LoginRequired
                return@launch
            }

            if (configError != null) {
                _uiState.value = DailyStyleUiState.Error(configError.toUserMessage(resourceProvider))
                return@launch
            }

            val configs = configsResult.getOrNull().orEmpty()
            val mySongs = mySongsResult.getOrNull()
            val (pages, categories) = buildPageSequence(configs, mySongs?.selectedCategory)

            val initialStates = pages.associate<DailyStylePageMeta, Int, DailyStylePageContentState> { page ->
                page.index to DailyStylePageContentState.Idle
            }.toMutableMap()

            if (mySongs != null) {
                val content = DailyStylePageContentState.Success(
                    songs = mySongs.dailySongs,
                    videoUrl = mySongs.videoUrl
                )
                sessionCache[0] = content
                initialStates[0] = content
            } else if (mySongsError != null) {
                initialStates[0] = DailyStylePageContentState.Error(mySongsError.toUserMessage(resourceProvider))
            }

            lastSavedPageIndex = 0
            _uiState.value = DailyStyleUiState.Ready(
                pages = pages,
                categories = categories,
                pageStates = initialStates
            )
        }
    }

    fun onPageSettled(index: Int) {
        val ready = _uiState.value as? DailyStyleUiState.Ready ?: return
        if (index !in ready.pages.indices) return

        settleJob?.cancel()
        settleJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            executePageLoad(index)
        }
    }

    fun retryPage(index: Int) {
        val ready = _uiState.value as? DailyStyleUiState.Ready ?: return
        if (index !in ready.pages.indices) return

        settleJob?.cancel()
        settleJob = viewModelScope.launch {
            executePageLoad(index)
        }
    }

    // 取消前一次未完成的网络切换并等待其退出，确保最终落库的是最后一次停留页
    private suspend fun executePageLoad(index: Int) {
        activeRequestJob?.cancelAndJoin()
        val requestJob = viewModelScope.launch {
            if (!isNeteaseLoggedIn()) {
                _uiState.value = DailyStyleUiState.LoginRequired
                return@launch
            }
            val ready = _uiState.value as? DailyStyleUiState.Ready ?: return@launch
            val page = ready.pages.getOrNull(index) ?: return@launch
            val cached = sessionCache[index]

            if (cached != null) {
                updatePageState(index, cached)
                if (lastSavedPageIndex != index) {
                    if (page.categoryId > 0L && page.tagIds.isNotEmpty()) {
                        // 保存可能在服务端已生效但本地被取消，发出前先置为未知
                        lastSavedPageIndex = null
                        val saveResult = homeRepository.saveDailySongCategoryTags(page.categoryId, page.tagIds).first()
                        val saveErr = saveResult.exceptionOrNull()
                        if (isUnauthorized(saveErr)) {
                            _uiState.value = DailyStyleUiState.LoginRequired
                            return@launch
                        }
                        if (saveResult.isSuccess) {
                            lastSavedPageIndex = index
                        } else if (saveErr != null) {
                            _toastEvent.emit(saveErr.toUserMessage(resourceProvider))
                        }
                    } else {
                        lastSavedPageIndex = index
                    }
                }
                return@launch
            }

            updatePageState(index, DailyStylePageContentState.Loading)

            val shouldSave = if (page.isMyStyle) {
                page.categoryId > 0L && page.tagIds.isNotEmpty() && lastSavedPageIndex != index
            } else {
                true
            }
            if (shouldSave) {
                lastSavedPageIndex = null
                val saveResult = homeRepository.saveDailySongCategoryTags(page.categoryId, page.tagIds).first()
                val saveErr = saveResult.exceptionOrNull()
                if (saveErr != null) {
                    if (isUnauthorized(saveErr)) {
                        _uiState.value = DailyStyleUiState.LoginRequired
                    } else {
                        updatePageState(index, DailyStylePageContentState.Error(saveErr.toUserMessage(resourceProvider)))
                    }
                    return@launch
                }
                lastSavedPageIndex = index
            } else if (page.isMyStyle && page.tagIds.isEmpty()) {
                lastSavedPageIndex = index
            }

            val songsResult = homeRepository.getCategoryDailySongs().first()
            val songsErr = songsResult.exceptionOrNull()
            if (songsErr != null) {
                if (isUnauthorized(songsErr)) {
                    _uiState.value = DailyStyleUiState.LoginRequired
                } else {
                    updatePageState(index, DailyStylePageContentState.Error(songsErr.toUserMessage(resourceProvider)))
                }
                return@launch
            }

            val data = songsResult.getOrThrow()
            val successState = DailyStylePageContentState.Success(
                songs = data.dailySongs,
                videoUrl = data.videoUrl
            )
            sessionCache[index] = successState
            updatePageState(index, successState)
        }
        activeRequestJob = requestJob
        try {
            requestJob.join()
        } catch (e: CancellationException) {
            requestJob.cancel()
            throw e
        }
    }

    fun playPage(index: Int, startIndex: Int = 0) {
        val (page, songs) = readySongsAt(index) ?: return
        val items = songs.map { it.toQueueItem() }
        val context = if (page.isMyStyle) "风格日推 · 我的风格" else "风格日推 · ${page.title}"
        playerManager.playQueue(items, startIndex.coerceIn(0, items.lastIndex), playContext = context)
    }

    fun addPageToQueue(index: Int) {
        val (_, songs) = readySongsAt(index) ?: return
        playerManager.appendToQueue(songs.map { it.toQueueItem() })
        viewModelScope.launch { _toastEvent.emit("已添加到播放列表") }
    }

    fun playNextPage(index: Int) {
        val (_, songs) = readySongsAt(index) ?: return
        playerManager.addToPlayNext(songs.map { it.toQueueItem() })
        viewModelScope.launch { _toastEvent.emit("已添加至下一首播放") }
    }

    private fun readySongsAt(index: Int): Pair<DailyStylePageMeta, List<DailySong>>? {
        val ready = _uiState.value as? DailyStyleUiState.Ready ?: return null
        val page = ready.pages.getOrNull(index) ?: return null
        val success = ready.pageStates[index] as? DailyStylePageContentState.Success ?: return null
        if (success.songs.isEmpty()) return null
        return page to success.songs
    }

    private fun DailySong.toQueueItem() = QueueItem(
        songId = id,
        title = name,
        artist = ar.joinToString("/") { it.name },
        coverUrl = al.picUrl
    )

    private fun updatePageState(index: Int, state: DailyStylePageContentState) {
        val current = _uiState.value as? DailyStyleUiState.Ready ?: return
        _uiState.value = current.copy(pageStates = current.pageStates + (index to state))
    }

    private suspend fun isNeteaseLoggedIn(): Boolean {
        val account = userPreferences.activeAccountOf(MusicPlatform.NETEASE).first()
        return account != null && account.cookies.isNotBlank()
    }

    private fun isUnauthorized(error: Throwable?): Boolean = error is AppError.Unauthorized

    private fun buildPageSequence(
        configs: List<DailySongCategory>,
        selectedCategory: DailySongCategory?
    ): Pair<List<DailyStylePageMeta>, List<DailyStyleCategoryTab>> {
        val pages = mutableListOf<DailyStylePageMeta>()
        val categories = mutableListOf<DailyStyleCategoryTab>()

        pages.add(
            DailyStylePageMeta(
                index = 0,
                isMyStyle = true,
                categoryId = selectedCategory?.categoryId ?: 0L,
                categoryName = selectedCategory?.categoryName ?: "我的风格",
                title = "我的风格",
                tagIds = selectedCategory?.tags?.map { it.tagId }.orEmpty(),
                tagNames = selectedCategory?.tags?.map { it.tagName }.orEmpty(),
                categoryStartIndex = 0
            )
        )

        for (category in configs) {
            if (category.tags.isEmpty()) continue
            val startIndex = pages.size
            for (tag in category.tags) {
                pages.add(
                    DailyStylePageMeta(
                        index = pages.size,
                        isMyStyle = false,
                        categoryId = category.categoryId,
                        categoryName = category.categoryName,
                        title = tag.tagName,
                        tagIds = listOf(tag.tagId),
                        tagNames = listOf(tag.tagName),
                        categoryStartIndex = startIndex
                    )
                )
            }
            categories.add(
                DailyStyleCategoryTab(
                    categoryId = category.categoryId,
                    categoryName = category.categoryName,
                    startPageIndex = startIndex,
                    endPageIndex = pages.lastIndex
                )
            )
        }

        return pages to categories
    }
}
