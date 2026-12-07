package com.lin0721.linmusic.core.comment.presentation

import com.lin0721.linmusic.core.comment.ui.CommentsState
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.strings.CommentStrings
import com.lin0721.linmusic.core.model.BeRepliedComment
import com.lin0721.linmusic.core.model.CommentItem

private const val PREVIEW_COUNT = 2

// 点赞数缩写，按当前语言格式化
fun formatLikedCount(count: Int, strings: CommentStrings = AppI18n.current.social.comment): String =
    strings.formatLikedCount(count)

// 评论流：热评在前，按评论 key/id 去重
fun allComments(state: CommentsState.Success): List<CommentItem> =
    (state.hotComments + state.comments).distinctBy { it.commentKey.ifBlank { it.commentId.toString() } }

// 面板预览卡里展示的前几条评论
fun previewComments(state: CommentsState.Success): List<CommentItem> = allComments(state).take(PREVIEW_COUNT)

// 被回复评论的引用文案
fun quotedReplyText(
    quoted: BeRepliedComment,
    strings: CommentStrings = AppI18n.current.social.comment
): String = strings.quotedReply(quoted.user?.nickname.orEmpty(), quoted.content.orEmpty())
