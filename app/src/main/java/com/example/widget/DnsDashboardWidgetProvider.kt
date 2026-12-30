package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class DnsDashboardWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    appWidgetIds.forEach { id ->
      DnsWidgetUpdater.updateDashboard(context, appWidgetManager, id)
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (
      intent.action == DnsWidgetUpdater.ACTION_TOGGLE_DNS ||
        intent.action == DnsWidgetUpdater.ACTION_SET_MODE ||
        intent.action == DnsWidgetUpdater.ACTION_REFRESH_WIDGETS
    ) {
      DnsWidgetUpdater.handleAction(context, intent)
    }
  }
}
