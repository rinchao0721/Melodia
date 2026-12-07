package com.lin0721.linmusic.core.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.lin0721.linmusic.MainActivity
import com.lin0721.linmusic.R
import com.lin0721.linmusic.core.i18n.AppI18n
import com.lin0721.linmusic.core.i18n.ResolvedLanguage
import com.lin0721.linmusic.core.log.AppLogger

private const val TAG = "DownloadNotification"
private const val CHANNEL_ID = "song_download"
private const val NOTIFICATION_ID_BASE = 9000
// 结果通知与前台通知使用不同 ID 区间
private const val TERMINAL_NOTIFICATION_ID_BASE = 19000
private const val BATCH_NOTIFICATION_ID_BASE = 29000
private const val BATCH_TERMINAL_NOTIFICATION_ID_BASE = 39000
private const val NOTIFICATION_ID_SLOTS = 1000

// 歌曲下载通知管理
class DownloadNotificationHelper(private val context: Context) {

    private val notificationManager = NotificationManagerCompat.from(context)
    private var lastChannelLanguage: ResolvedLanguage? = null

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        val currentLang = AppI18n.currentLanguage
        if (lastChannelLanguage == currentLang) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val strings = AppI18n.current.download
            val channel = NotificationChannel(
                CHANNEL_ID,
                strings.notificationChannelName,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = strings.notificationChannelDesc
                setShowBadge(false)
            }
            val systemManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            systemManager?.createNotificationChannel(channel)
        }
        lastChannelLanguage = currentLang
    }

    fun notificationIdFor(songId: Long): Int =
        NOTIFICATION_ID_BASE + (songId % NOTIFICATION_ID_SLOTS).toInt()

    private fun terminalNotificationIdFor(songId: Long): Int =
        TERMINAL_NOTIFICATION_ID_BASE + (songId % NOTIFICATION_ID_SLOTS).toInt()

    fun batchNotificationIdFor(batchTag: String): Int =
        BATCH_NOTIFICATION_ID_BASE + (Math.floorMod(batchTag.hashCode(), NOTIFICATION_ID_SLOTS))

    private fun batchTerminalNotificationIdFor(batchTag: String): Int =
        BATCH_TERMINAL_NOTIFICATION_ID_BASE + (Math.floorMod(batchTag.hashCode(), NOTIFICATION_ID_SLOTS))

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
    )

    fun buildProgressNotification(songName: String, progress: Int): android.app.Notification {
        ensureNotificationChannel()
        val strings = AppI18n.current.download
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(strings.notificationDownloadingTitle(songName))
            .setContentText(if (progress > 0) strings.notificationProgressText(progress) else strings.notificationPreparing)
            .setProgress(100, progress, progress <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent())
            .build()
    }

    // 批量下载聚合进度通知
    fun buildBatchProgressNotification(batchLabel: String, settled: Int, total: Int): android.app.Notification {
        ensureNotificationChannel()
        val strings = AppI18n.current.download
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(strings.notificationDownloadingTitle(batchLabel))
            .setContentText(strings.notificationBatchProgressText(settled, total))
            .setProgress(total.coerceAtLeast(1), settled, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent())
            .build()
    }

    fun showSuccess(songId: Long, songName: String) {
        if (!notificationManager.areNotificationsEnabled()) return
        ensureNotificationChannel()
        val strings = AppI18n.current.download
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(strings.notificationSuccessTitle(songName))
            .setContentText(strings.notificationSavedDefault)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(contentIntent())
            .build()
        notify(terminalNotificationIdFor(songId), notification)
    }

    fun showAlreadyDownloaded(songId: Long, songName: String) {
        if (!notificationManager.areNotificationsEnabled()) return
        ensureNotificationChannel()
        val strings = AppI18n.current.download
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(strings.notificationAlreadyDownloadedTitle(songName))
            .setContentText(strings.notificationAlreadyDownloadedText)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(contentIntent())
            .build()
        notify(terminalNotificationIdFor(songId), notification)
    }

    fun showFailed(songId: Long, songName: String, reason: String) {
        if (!notificationManager.areNotificationsEnabled()) return
        ensureNotificationChannel()
        val strings = AppI18n.current.download
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(strings.notificationFailedTitle(songName))
            .setContentText(reason)
            .setOngoing(false)
            .setAutoCancel(true)
            .build()
        notify(terminalNotificationIdFor(songId), notification)
    }

    // 批量下载完成汇总通知
    fun showBatchSummary(batchTag: String, batchLabel: String, total: Int) {
        if (!notificationManager.areNotificationsEnabled()) return
        ensureNotificationChannel()
        val strings = AppI18n.current.download
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(strings.notificationSuccessTitle(batchLabel))
            .setContentText(strings.notificationBatchSummaryText(total, batchLabel))
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(contentIntent())
            .build()
        notify(batchTerminalNotificationIdFor(batchTag), notification)
    }

    private fun notify(id: Int, notification: android.app.Notification) {
        try {
            notificationManager.notify(id, notification)
        } catch (e: SecurityException) {
            AppLogger.e(TAG, "发送下载通知无权限", e)
        }
    }
}
