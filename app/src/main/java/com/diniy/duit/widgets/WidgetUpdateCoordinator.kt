package com.diniy.duit.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.diniy.duit.DuitApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface WidgetUpdateCoordinator {
    fun enqueueRefresh()
    suspend fun refreshAllWidgetsNow()
}

class GlanceWidgetUpdateCoordinator(
    context: Context
) : WidgetUpdateCoordinator {

    private val appContext = context.applicationContext

    override fun enqueueRefresh() {
        val wm = runCatching { WorkManager.getInstance(appContext) }.getOrNull() ?: return
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>().build()
        wm.enqueueUniqueWork(UNIQUE_WIDGET_REFRESH, ExistingWorkPolicy.REPLACE, request)
    }

    override suspend fun refreshAllWidgetsNow() = withContext(Dispatchers.IO) {
        runCatching { DuitBalanceWidget().updateAll(appContext) }
        runCatching { DuitUpcomingPaymentsWidget().updateAll(appContext) }
        runCatching { DuitSavingsGoalsWidget().updateAll(appContext) }
        runCatching { DuitQuickAddWidget().updateAll(appContext) }
        runCatching { DuitWalletsWidget().updateAll(appContext) }
        runCatching { DuitBudgetWidget().updateAll(appContext) }
        runCatching { DuitPulseWidget().updateAll(appContext) }
        runCatching { DuitPaydayWidget().updateAll(appContext) }
        runCatching { DuitSummaryWidget().updateAll(appContext) }
        runCatching { DuitCommitmentsWidget().updateAll(appContext) }
        runCatching { DuitBuddyWidget().updateAll(appContext) }
        runCatching { DuitPrivacyWidget().updateAll(appContext) }
        // The watch gets the same (masked when needed) summary whenever widgets refresh; no extra wake-ups.
        runCatching { (appContext as? DuitApplication)?.container?.widgetDataProvider?.loadSnapshot()?.let { com.diniy.duit.wear.WearBridge.publish(appContext, it) } }
        Unit
    }

    companion object {
        private const val UNIQUE_WIDGET_REFRESH = "duit_widget_refresh_now"
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DuitApplication ?: return Result.success()
        app.container.widgetUpdateCoordinator.refreshAllWidgetsNow()
        return Result.success()
    }
}
