package com.lin0721.linmusic.feature.message.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lin0721.linmusic.LocalBottomOverlayInset
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.EmptyState
import com.lin0721.linmusic.core.ui.components.ErrorState
import com.lin0721.linmusic.core.ui.components.FilterChipsRow
import com.lin0721.linmusic.core.ui.components.SecondaryScreenScaffold
import com.lin0721.linmusic.core.ui.components.ToastManager
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons

// 消息：私信、通知、@我、评论回复
@Composable
fun MessageScreen(
    onBack: () -> Unit,
    onUserClick: (Long) -> Unit,
    onConversationClick: (Long) -> Unit,
    viewModel: MessageViewModel = koinViewModel(),
    unreadMonitor: PrivateUnreadMonitor = koinInject()
) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val songNames by viewModel.songNames.collectAsStateWithLifecycle()
    val privateUnreadCount by unreadMonitor.unreadCount.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toastEvent.collect { ToastManager.showToast(it) }
    }

    LaunchedEffect(isLoggedIn, selectedTab) {
        if (isLoggedIn == true) viewModel.ensureLoaded(selectedTab)
    }

    val m = S.social.message
    val tabTitles = remember(m) { MessageTab.entries.map { it.localizedTitle(m) } }

    SecondaryScreenScaffold(title = m.title, onBack = onBack) {
        when (isLoggedIn) {
            null -> Unit

            false -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = MelodiaIcons.Messages,
                    title = m.loginRequiredTitle,
                    subtitle = m.loginRequiredSubtitle
                )
            }

            true -> {
                FilterChipsRow(
                    items = tabTitles,
                    selectedIndex = selectedTab.ordinal,
                    onSelected = { viewModel.selectTab(MessageTab.entries[it]) },
                    badges = if (privateUnreadCount > 0) {
                        mapOf(MessageTab.PRIVATE.ordinal to privateUnreadCount)
                    } else {
                        emptyMap()
                    },
                    onBadgeDismiss = { index ->
                        if (index == MessageTab.PRIVATE.ordinal) {
                            unreadMonitor.markAllRead()
                        }
                    },
                    modifier = Modifier.padding(bottom = MelodiaSpacing.sm)
                )

                when (selectedTab) {
                    MessageTab.PRIVATE -> MessageList(
                        pager = viewModel.privatePager,
                        emptyTitle = m.emptyPrivateTitle,
                        itemKey = { it.user.uid }
                    ) { item ->
                        PrivateConversationRow(
                            item = item,
                            onClick = { onConversationClick(item.user.uid) },
                            onDismissUnread = { unreadMonitor.markConversationRead(item) }
                        )
                    }

                    MessageTab.NOTICE -> MessageList(
                        pager = viewModel.noticePager,
                        emptyTitle = m.emptyNoticeTitle,
                        itemKey = { it.id }
                    ) { item -> NoticeRow(item, songNames, onUserClick) }

                    MessageTab.FORWARD -> MessageList(
                        pager = viewModel.forwardPager,
                        emptyTitle = m.emptyForwardTitle,
                        itemKey = { it.key }
                    ) { item -> ForwardMessageRow(item, onUserClick) }

                    MessageTab.COMMENT -> MessageList(
                        pager = viewModel.commentPager,
                        emptyTitle = m.emptyCommentTitle,
                        itemKey = { it.commentId }
                    ) { item -> CommentMessageRow(item, onUserClick) }
                }
            }
        }
    }
}

@Composable
private fun <T> MessageList(
    pager: MessagePager<T>,
    emptyTitle: String,
    itemKey: (T) -> Any,
    itemContent: @Composable (T) -> Unit
) {
    val state by pager.state.collectAsStateWithLifecycle()

    when (val current = state) {
        MessageListState.Idle, MessageListState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }

        is MessageListState.Error -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            ErrorState(message = current.message, onRetry = { pager.refresh() })
        }

        is MessageListState.Success -> {
            if (current.items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(icon = MelodiaIcons.Messages, title = emptyTitle)
                }
            } else {
                val listState = rememberLazyListState()
                val shouldLoadMore by remember(current.hasMore, current.isLoadingMore, current.items.size) {
                    derivedStateOf {
                        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        lastVisible >= current.items.size - 3 && current.hasMore && !current.isLoadingMore
                    }
                }

                LaunchedEffect(shouldLoadMore) {
                    if (shouldLoadMore) pager.loadMore()
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = LocalBottomOverlayInset.current + 16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(current.items, key = { itemKey(it) }) { item -> itemContent(item) }

                    if (current.isLoadingMore) {
                        item(key = "loading_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(MelodiaSpacing.md),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
