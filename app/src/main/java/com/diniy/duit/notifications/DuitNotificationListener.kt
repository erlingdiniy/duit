package com.diniy.duit.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.diniy.duit.DuitApplication
import com.diniy.duit.domain.automation.Providers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Optional Smart Automation input. Android only binds it after the user grants Notification Access.
 * Only notifications from known bank / e-wallet apps are read, parsed on the device, and then dropped:
 * raw text is never stored, logged or sent anywhere.
 */
class DuitNotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (Providers.forPackage(sbn.packageName) == null) return
        val app = application as? DuitApplication ?: return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
        // notification.when stays the same when an app re-posts or updates a notification, so updates dedupe cleanly.
        val at = sbn.notification.`when`.takeIf { it > 0 } ?: sbn.postTime
        scope.launch { runCatching { app.container.automationRepository.ingest(sbn.packageName, title, text, at) } }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
