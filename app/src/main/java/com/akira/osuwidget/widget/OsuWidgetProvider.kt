package com.akira.osuwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.akira.osuwidget.WorkScheduler

class OsuWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetRenderer.updateAll(context)
        WorkScheduler.refreshNow(context)
    }

    override fun onEnabled(context: Context) {
        WorkScheduler.schedulePeriodic(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            WorkScheduler.refreshNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.akira.osuwidget.ACTION_REFRESH"
    }
}
