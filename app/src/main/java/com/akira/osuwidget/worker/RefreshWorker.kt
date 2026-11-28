package com.akira.osuwidget.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.akira.osuwidget.AvatarLoader
import com.akira.osuwidget.OsuApi
import com.akira.osuwidget.OsuException
import com.akira.osuwidget.Prefs
import com.akira.osuwidget.widget.WidgetRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RefreshWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = Prefs(applicationContext)
        val username = prefs.username

        if (username.isNullOrBlank()) {
            WidgetRenderer.updateAll(applicationContext)
            return@withContext Result.success()
        }

        try {
            val stats = OsuApi.fetchStats(prefs.apiBase, username, prefs.mode)
            prefs.saveStats(stats)
            AvatarLoader.ensure(applicationContext, stats.avatarUrl)
            WidgetRenderer.updateAll(applicationContext)
            Result.success()
        } catch (e: OsuException) {
            WidgetRenderer.updateAll(applicationContext)
            if (e.retryable) Result.retry() else Result.failure()
        } catch (e: Exception) {
            WidgetRenderer.updateAll(applicationContext)
            Result.retry()
        }
    }
}
