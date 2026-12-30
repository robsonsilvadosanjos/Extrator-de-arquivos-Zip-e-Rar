package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.OperationProgress
import com.example.service.ArchiveBackgroundCoordinator
import com.example.service.ArchiveBackgroundService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArchiveNotificationRobolectricTest {

    private lateinit var app: Application
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        notificationManager = app.getSystemService(NotificationManager::class.java)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ArchiveBackgroundCoordinator.stopOperation(app)
        ArchiveBackgroundCoordinator.dismissCompletionNotification(app)
    }

    @After
    fun tearDown() {
        ArchiveBackgroundCoordinator.stopOperation(app)
        ArchiveBackgroundCoordinator.dismissCompletionNotification(app)
    }

    @Test
    fun manifestDeclaresNotificationPermissionsAndDataSyncService() {
        val packageInfo = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES
        )
        val permissions = packageInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(permissions.contains(Manifest.permission.POST_NOTIFICATIONS))
        assertTrue(permissions.contains(Manifest.permission.FOREGROUND_SERVICE))
        assertTrue(permissions.contains(Manifest.permission.FOREGROUND_SERVICE_DATA_SYNC))

        val serviceInfo = app.packageManager.getServiceInfo(
            ComponentName(app, ArchiveBackgroundService::class.java),
            0
        )
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            serviceInfo.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    @Test
    fun ensureChannelsCreatesProgressAndResultChannels() {
        ArchiveBackgroundCoordinator.ensureChannels(app)

        val progressChannel = notificationManager.getNotificationChannel(ArchiveBackgroundCoordinator.CHANNEL_PROGRESS)
        val resultChannel = notificationManager.getNotificationChannel(ArchiveBackgroundCoordinator.CHANNEL_RESULT)

        assertNotNull(progressChannel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, progressChannel.importance)
        assertNotNull(resultChannel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, resultChannel.importance)
    }

    @Test
    fun progressNotificationIncludesPercentageCountAndCancelAction() {
        ArchiveBackgroundCoordinator.startOperation(
            context = app,
            title = "Compactando pacote…",
            isExtracting = false,
            onCancel = {}
        )
        ArchiveBackgroundCoordinator.updateProgress(
            context = app,
            progress = OperationProgress(
                isExtracting = false,
                currentFileName = "relatorio.pdf",
                processedItems = 3,
                totalItems = 6,
                processedBytes = 512L,
                totalBytes = 1024L,
                statusLabel = "Compactando pacote…"
            )
        )

        val notification = ArchiveBackgroundCoordinator.buildProgressNotification(app)
        assertEquals("Compactando pacote…", notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        assertTrue(text.contains("50%"))
        assertTrue(text.contains("3/6"))
        assertTrue(text.contains("relatorio.pdf"))
        assertEquals(1, notification.actions.size)
        assertEquals(app.getString(R.string.progress_cancel), notification.actions[0].title.toString())
    }

    @Test
    fun completeOperationPostsResultNotificationWhenBackgrounded() {
        ArchiveBackgroundCoordinator.startOperation(
            context = app,
            title = "Extraindo arquivos…",
            isExtracting = true,
            onCancel = {}
        )
        ArchiveBackgroundCoordinator.completeOperation(
            context = app,
            title = app.getString(R.string.result_extract_title),
            body = app.getString(R.string.notif_done_extract_body, "backup.zip", 12)
        )

        val shadowNm = shadowOf(notificationManager)
        val resultNotification = shadowNm.getNotification(ArchiveBackgroundCoordinator.RESULT_NOTIFICATION_ID)
        assertNotNull(resultNotification)
        assertEquals(
            app.getString(R.string.result_extract_title),
            resultNotification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        )
        assertNull(shadowNm.getNotification(ArchiveBackgroundCoordinator.PROGRESS_NOTIFICATION_ID))
    }

    @Test
    fun serviceHandlesStartCancelAndStopActions() {
        var cancelled = false
        ArchiveBackgroundCoordinator.startOperation(
            context = app,
            title = "Extraindo…",
            isExtracting = true,
            onCancel = { cancelled = true }
        )

        val controller = Robolectric.buildService(
            ArchiveBackgroundService::class.java,
            Intent(app, ArchiveBackgroundService::class.java).apply {
                action = ArchiveBackgroundService.ACTION_START
                putExtra(ArchiveBackgroundService.EXTRA_TITLE, "Extraindo…")
            }
        ).create().startCommand(0, 1)

        controller.get().onStartCommand(
            Intent(app, ArchiveBackgroundService::class.java).apply {
                action = ArchiveBackgroundService.ACTION_CANCEL
            },
            0,
            2
        )

        assertTrue(cancelled)
        assertTrue(shadowOf(controller.get()).isStoppedBySelf)
    }
}
