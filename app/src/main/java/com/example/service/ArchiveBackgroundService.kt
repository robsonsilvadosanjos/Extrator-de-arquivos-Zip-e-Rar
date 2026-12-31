package com.example.service

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.OperationProgress
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

object ArchiveBackgroundCoordinator {
    const val CHANNEL_PROGRESS = "archive_progress_channel"
    const val CHANNEL_RESULT = "archive_result_channel"
    const val PROGRESS_NOTIFICATION_ID = 4101
    const val RESULT_NOTIFICATION_ID = 4102

    private val lifecycleInitialized = AtomicBoolean(false)
    private val startedActivities = AtomicInteger(0)

    @Volatile
    private var currentTitle: String = ""

    @Volatile
    private var currentProgress: OperationProgress? = null

    @Volatile
    private var operationActive: Boolean = false

    @Volatile
    private var cancelCallback: (() -> Unit)? = null

    @Volatile
    private var lastNotifyElapsedMs: Long = 0L

    val isAppInForeground: Boolean
        get() = startedActivities.get() > 0

    fun initLifecycleTracking(application: Application) {
        if (!lifecycleInitialized.compareAndSet(false, true)) return
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                startedActivities.incrementAndGet()
            }
            override fun onActivityResumed(activity: Activity) {
                dismissCompletionNotification(activity)
            }
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                val updated = startedActivities.decrementAndGet()
                if (updated < 0) startedActivities.set(0)
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun hasRuntimePostNotificationsGrant(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val progressChannel = NotificationChannel(
            CHANNEL_PROGRESS,
            context.getString(R.string.notif_channel_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_progress_desc)
            setShowBadge(false)
        }

        val resultChannel = NotificationChannel(
            CHANNEL_RESULT,
            context.getString(R.string.notif_channel_result_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_result_desc)
            setShowBadge(true)
        }

        nm.createNotificationChannel(progressChannel)
        nm.createNotificationChannel(resultChannel)
    }

    fun startOperation(
        context: Context,
        title: String,
        isExtracting: Boolean,
        onCancel: () -> Unit
    ) {
        ensureChannels(context)
        dismissCompletionNotification(context)
        currentTitle = title
        cancelCallback = onCancel
        operationActive = true
        lastNotifyElapsedMs = 0L
        currentProgress = OperationProgress(
            isExtracting = isExtracting,
            currentFileName = title,
            processedItems = 0,
            totalItems = 0,
            processedBytes = 0L,
            totalBytes = 0L,
            statusLabel = title
        )

        val intent = Intent(context, ArchiveBackgroundService::class.java).apply {
            action = ArchiveBackgroundService.ACTION_START
            putExtra(ArchiveBackgroundService.EXTRA_TITLE, title)
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun updateProgress(context: Context, progress: OperationProgress) {
        if (!operationActive) return
        currentProgress = progress
        val resolvedTitle = progress.statusLabel ?: currentTitle
        if (resolvedTitle.isNotBlank()) currentTitle = resolvedTitle

        val now = SystemClock.elapsedRealtime()
        val isComplete = progress.totalItems > 0 && progress.processedItems >= progress.totalItems
        if (!isComplete && now - lastNotifyElapsedMs < 250L) return
        lastNotifyElapsedMs = now

        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val notification = buildProgressNotification(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                NotificationManagerCompat.from(context).notify(PROGRESS_NOTIFICATION_ID, notification)
            }
        }
    }

    fun completeOperation(
        context: Context,
        title: String,
        body: String,
        isError: Boolean = false,
        forceNotifyInForeground: Boolean = false
    ) {
        val shouldNotify = !isAppInForeground || forceNotifyInForeground
        stopOperation(context)
        if (!shouldNotify || !hasNotificationPermission(context)) return

        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            RESULT_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_stat_archive)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(if (isError) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .build()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                NotificationManagerCompat.from(context).notify(RESULT_NOTIFICATION_ID, notification)
            }
        }
    }

    fun stopOperation(context: Context) {
        operationActive = false
        cancelCallback = null
        currentProgress = null
        val stopIntent = Intent(context, ArchiveBackgroundService::class.java).apply {
            action = ArchiveBackgroundService.ACTION_STOP
        }
        runCatching {
            context.stopService(stopIntent)
        }
        runCatching {
            NotificationManagerCompat.from(context).cancel(PROGRESS_NOTIFICATION_ID)
        }
    }

    fun dismissCompletionNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(RESULT_NOTIFICATION_ID)
        }
    }

    fun requestCancel() {
        val cb = cancelCallback
        operationActive = false
        cancelCallback = null
        cb?.invoke()
    }

    fun buildProgressNotification(context: Context, fallbackTitle: String? = null): Notification {
        ensureChannels(context)
        val snapshot = currentProgress
        val title = fallbackTitle?.takeIf { it.isNotBlank() }
            ?: snapshot?.statusLabel?.takeIf { it.isNotBlank() }
            ?: currentTitle.ifBlank {
                context.getString(
                    if (snapshot?.isExtracting == true) R.string.progress_extracting
                    else R.string.progress_compressing
                )
            }

        val fraction = snapshot?.fraction
        val percent = fraction?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
        val fileText = snapshot?.currentFileName.orEmpty().takeIf { it.isNotBlank() && it != title }
        val countText = if (snapshot != null && snapshot.totalItems > 0) {
            "${snapshot.processedItems}/${snapshot.totalItems}"
        } else null

        val contentText = buildString {
            if (percent != null) append("$percent%")
            if (countText != null) {
                if (isNotEmpty()) append(" · ")
                append(countText)
            }
            if (fileText != null) {
                if (isNotEmpty()) append(" · ")
                append(fileText)
            }
        }.ifBlank { title }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            PROGRESS_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(context, ArchiveBackgroundService::class.java).apply {
            action = ArchiveBackgroundService.ACTION_CANCEL
        }
        val cancelPendingIntent = PendingIntent.getService(
            context,
            PROGRESS_NOTIFICATION_ID + 10,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_archive)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, percent ?: 0, fraction == null)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.getString(R.string.progress_cancel),
                cancelPendingIntent
            )
            .build()
    }
}

class ArchiveBackgroundService : Service() {

    private var foregroundStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                ArchiveBackgroundCoordinator.requestCancel()
                stopForegroundCleanly()
            }
            ACTION_STOP -> {
                stopForegroundCleanly()
            }
            else -> {
                val title = intent?.getStringExtra(EXTRA_TITLE)
                val notification = ArchiveBackgroundCoordinator.buildProgressNotification(this, title)
                promoteToForeground(notification)
            }
        }
        return START_NOT_STICKY
    }

    private fun promoteToForeground(notification: Notification) {
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                ArchiveBackgroundCoordinator.PROGRESS_NOTIFICATION_ID,
                notification,
                fgType
            )
            foregroundStarted = true
        }
    }

    private fun stopForegroundCleanly() {
        if (foregroundStarted) {
            runCatching {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            }
            foregroundStarted = false
        }
        stopSelf()
    }

    override fun onDestroy() {
        foregroundStarted = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.ARCHIVE_BG_START"
        const val ACTION_STOP = "com.example.action.ARCHIVE_BG_STOP"
        const val ACTION_CANCEL = "com.example.action.ARCHIVE_BG_CANCEL"
        const val EXTRA_TITLE = "extra_title"
    }
}
