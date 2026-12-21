package dev.cluvex.zedsecure.core

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import dev.cluvex.zedsecure.ZedSecureApp
import dev.cluvex.zedsecure.core.AppLog as Log
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.absolutePanelUrl
import dev.cluvex.zedsecure.platform.AndroidPlatform
import dev.cluvex.zedsecure.platform.AppInfo
import dev.cluvex.zedsecure.ui.account.AccountAlertReader
import dev.cluvex.zedsecure.ui.account.panelSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Schedules the periodic background check for account alerts while the user is signed in. */
object PanelAlertScheduler {
    private const val JOB_ID = 0x9A1E
    private const val TAG = "PanelAlertScheduler"
    private const val PERIOD_MS = 15 * 60_000L

    fun sync(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        val scheduler = app.getSystemService(JobScheduler::class.java) ?: return
        if (!enabled) {
            if (scheduler.getPendingJob(JOB_ID) != null) scheduler.cancel(JOB_ID)
            return
        }
        if (scheduler.getPendingJob(JOB_ID) != null) return
        val job = JobInfo.Builder(JOB_ID, ComponentName(app, PanelAlertJobService::class.java))
            .setPersisted(true)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(PERIOD_MS, PERIOD_MS / 3)
            .build()
        val result = runCatching { scheduler.schedule(job) }.getOrDefault(JobScheduler.RESULT_FAILURE)
        if (result != JobScheduler.RESULT_SUCCESS) Log.w(TAG, "could not schedule the account alert job")
    }
}

/**
 * Checks the panel for new notices and volume warnings while the app is closed,
 * posts them on the alert channel, and records them as seen so they are not repeated.
 */
class PanelAlertJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as ZedSecureApp
        val ctx = applicationContext
        val platform = AndroidPlatform(ctx, filePicker = { null })
        if (!platform.hasAlertPermission()) return false
        running = scope.launch {
            try {
                val session = panelSession(app.container.configRepository, platform)
                if (session.signedIn) {
                    WalletTopUpNotification.showDaily(ctx)
                    val client = PanelClient(AppInfo.accountUrl, session)
                    val alerts = AccountAlertReader.collect(client, session)
                    alerts.forEach { alert ->
                        AlertNotifications.post(
                            ctx,
                            alert.id,
                            alert.title,
                            alert.body,
                            absolutePanelUrl(AppInfo.accountUrl, alert.image).orEmpty(),
                        )
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "account alert check failed", e)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "PanelAlertJob"
    }
}
