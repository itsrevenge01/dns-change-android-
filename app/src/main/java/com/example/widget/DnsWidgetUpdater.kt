package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.PulsoDnsApp
import com.example.R
import com.example.data.DnsMode
import com.example.data.DnsRepository
import com.example.data.ToggleResult
import com.example.data.WidgetStyle
import com.example.tile.DnsQuickTileService

object DnsWidgetUpdater {
  const val ACTION_TOGGLE_DNS = "com.aistudio.pulsodns.ACTION_TOGGLE_DNS"
  const val ACTION_SET_MODE = "com.aistudio.pulsodns.ACTION_SET_MODE"
  const val ACTION_REFRESH_WIDGETS = "com.aistudio.pulsodns.ACTION_REFRESH_WIDGETS"
  const val EXTRA_MODE = "extra_dns_mode"

  private data class WidgetPalette(
    val bgRes: Int,
    val titleColor: Int,
    val subtitleColor: Int,
    val inactivePillBg: Int,
    val inactivePillText: Int,
    val iconTint: Int,
  )

  private fun paletteFor(style: WidgetStyle): WidgetPalette =
    when (style) {
      WidgetStyle.OBSIDIAN ->
        WidgetPalette(
          bgRes = R.drawable.widget_bg_obsidian,
          titleColor = Color.parseColor("#F1F5F9"),
          subtitleColor = Color.parseColor("#8FA3B8"),
          inactivePillBg = Color.parseColor("#1D2835"),
          inactivePillText = Color.parseColor("#9FB0C3"),
          iconTint = Color.parseColor("#8FA3B8"),
        )
      WidgetStyle.EMERALD ->
        WidgetPalette(
          bgRes = R.drawable.widget_bg_emerald,
          titleColor = Color.parseColor("#ECFDF5"),
          subtitleColor = Color.parseColor("#7BC9AC"),
          inactivePillBg = Color.parseColor("#143D30"),
          inactivePillText = Color.parseColor("#A7E3CC"),
          iconTint = Color.parseColor("#7BC9AC"),
        )
      WidgetStyle.LIGHT ->
        WidgetPalette(
          bgRes = R.drawable.widget_bg_light,
          titleColor = Color.parseColor("#0F172A"),
          subtitleColor = Color.parseColor("#546578"),
          inactivePillBg = Color.parseColor("#E9EFF5"),
          inactivePillText = Color.parseColor("#475569"),
          iconTint = Color.parseColor("#546578"),
        )
      WidgetStyle.GLASS ->
        WidgetPalette(
          bgRes = R.drawable.widget_bg_glass,
          titleColor = Color.parseColor("#FFFFFF"),
          subtitleColor = Color.parseColor("#D5E1EC"),
          inactivePillBg = Color.parseColor("#33FFFFFF"),
          inactivePillText = Color.parseColor("#E2E8F0"),
          iconTint = Color.parseColor("#D5E1EC"),
        )
    }

  private fun accentFor(mode: DnsMode): Int =
    when (mode) {
      DnsMode.HOSTNAME -> Color.parseColor("#22C58B")
      DnsMode.OPPORTUNISTIC -> Color.parseColor("#F5A623")
      DnsMode.OFF -> Color.parseColor("#64748B")
    }

  private fun accentContentFor(mode: DnsMode): Int =
    when (mode) {
      DnsMode.HOSTNAME -> Color.parseColor("#042619")
      DnsMode.OPPORTUNISTIC -> Color.parseColor("#2C1B00")
      DnsMode.OFF -> Color.parseColor("#F1F5F9")
    }

  fun repositoryOf(context: Context): DnsRepository {
    val app = context.applicationContext as? PulsoDnsApp
    return app?.repository ?: DnsRepository(context.applicationContext)
  }

  fun handleAction(context: Context, intent: Intent) {
    val repo = repositoryOf(context)
    when (intent.action) {
      ACTION_TOGGLE_DNS -> {
        val result = repo.togglePrimary(source = "Widget")
        if (result is ToggleResult.NeedsManualSettings) {
          repo.systemController.openPrivateDnsSettings(newTask = true)
        }
        updateAll(context)
      }
      ACTION_SET_MODE -> {
        val mode = DnsMode.fromSystemValue(intent.getStringExtra(EXTRA_MODE))
        val result = repo.setDnsMode(mode, source = "Widget")
        if (result is ToggleResult.NeedsManualSettings) {
          repo.systemController.openPrivateDnsSettings(newTask = true)
        }
        updateAll(context)
      }
      ACTION_REFRESH_WIDGETS -> {
        repo.refreshSystemState()
        updateAll(context)
      }
    }
  }

  fun updateAll(context: Context) {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    val compactIds =
      appWidgetManager.getAppWidgetIds(
        ComponentName(context, DnsCompactWidgetProvider::class.java)
      )
    compactIds.forEach { id -> updateCompact(context, appWidgetManager, id) }

    val dashboardIds =
      appWidgetManager.getAppWidgetIds(
        ComponentName(context, DnsDashboardWidgetProvider::class.java)
      )
    dashboardIds.forEach { id -> updateDashboard(context, appWidgetManager, id) }

    runCatching {
      TileService.requestListeningState(
        context,
        ComponentName(context, DnsQuickTileService::class.java),
      )
    }
  }

  fun updateCompact(context: Context, manager: AppWidgetManager, widgetId: Int) {
    val repo = repositoryOf(context)
    val mode = repo.getEffectiveMode()
    val provider = repo.getSelectedProvider()
    val palette = paletteFor(repo.getWidgetStyle())
    val accent = accentFor(mode)
    val accentText = accentContentFor(mode)

    val statusText =
      when (mode) {
        DnsMode.HOSTNAME -> context.getString(R.string.status_on_private)
        DnsMode.OPPORTUNISTIC -> context.getString(R.string.status_on_auto)
        DnsMode.OFF -> context.getString(R.string.status_off)
      }

    val views = RemoteViews(context.packageName, R.layout.widget_dns_compact)
    views.setInt(R.id.widget_compact_root, "setBackgroundResource", palette.bgRes)
    views.setTextViewText(R.id.widget_compact_status, statusText)
    views.setTextColor(R.id.widget_compact_status, palette.titleColor)
    views.setTextViewText(
      R.id.widget_compact_provider,
      if (mode == DnsMode.OFF) context.getString(R.string.tap_to_enable) else provider.name,
    )
    views.setTextColor(R.id.widget_compact_provider, palette.subtitleColor)
    views.setInt(R.id.widget_compact_dot, "setColorFilter", accent)
    views.setInt(R.id.widget_compact_toggle_bg, "setColorFilter", accent)
    views.setInt(R.id.widget_compact_toggle_icon, "setColorFilter", accentText)

    views.setOnClickPendingIntent(
      R.id.widget_compact_toggle,
      broadcastIntent(context, DnsCompactWidgetProvider::class.java, ACTION_TOGGLE_DNS, 100),
    )
    views.setOnClickPendingIntent(
      R.id.widget_compact_info,
      openAppIntent(context, 101),
    )

    manager.updateAppWidget(widgetId, views)
  }

  fun updateDashboard(context: Context, manager: AppWidgetManager, widgetId: Int) {
    val repo = repositoryOf(context)
    val mode = repo.getEffectiveMode()
    val provider = repo.getSelectedProvider()
    val palette = paletteFor(repo.getWidgetStyle())
    val accent = accentFor(mode)
    val accentText = accentContentFor(mode)

    val statusText =
      when (mode) {
        DnsMode.HOSTNAME -> context.getString(R.string.status_on_private)
        DnsMode.OPPORTUNISTIC -> context.getString(R.string.status_on_auto)
        DnsMode.OFF -> context.getString(R.string.status_off)
      }

    val subtitle =
      when (mode) {
        DnsMode.HOSTNAME -> "${provider.name} · ${provider.hostname}"
        DnsMode.OPPORTUNISTIC -> context.getString(R.string.label_default)
        DnsMode.OFF -> context.getString(R.string.tap_to_enable)
      }

    val views = RemoteViews(context.packageName, R.layout.widget_dns_dashboard)
    views.setInt(R.id.widget_dash_root, "setBackgroundResource", palette.bgRes)
    views.setTextViewText(R.id.widget_dash_title, statusText)
    views.setTextColor(R.id.widget_dash_title, palette.titleColor)
    views.setTextViewText(R.id.widget_dash_provider, subtitle)
    views.setTextColor(R.id.widget_dash_provider, palette.subtitleColor)
    views.setInt(R.id.widget_dash_dot, "setColorFilter", accent)
    views.setInt(R.id.widget_dash_toggle_bg, "setColorFilter", accent)
    views.setInt(R.id.widget_dash_toggle_icon, "setColorFilter", accentText)
    views.setInt(R.id.widget_dash_refresh_icon, "setColorFilter", palette.iconTint)

    bindModePill(
      views = views,
      bgId = R.id.widget_dash_mode_off_bg,
      textId = R.id.widget_dash_mode_off_text,
      active = mode == DnsMode.OFF,
      activeBg = accentFor(DnsMode.OFF),
      activeText = accentContentFor(DnsMode.OFF),
      palette = palette,
    )
    bindModePill(
      views = views,
      bgId = R.id.widget_dash_mode_auto_bg,
      textId = R.id.widget_dash_mode_auto_text,
      active = mode == DnsMode.OPPORTUNISTIC,
      activeBg = accentFor(DnsMode.OPPORTUNISTIC),
      activeText = accentContentFor(DnsMode.OPPORTUNISTIC),
      palette = palette,
    )
    bindModePill(
      views = views,
      bgId = R.id.widget_dash_mode_private_bg,
      textId = R.id.widget_dash_mode_private_text,
      active = mode == DnsMode.HOSTNAME,
      activeBg = accentFor(DnsMode.HOSTNAME),
      activeText = accentContentFor(DnsMode.HOSTNAME),
      palette = palette,
    )

    views.setOnClickPendingIntent(
      R.id.widget_dash_toggle,
      broadcastIntent(context, DnsDashboardWidgetProvider::class.java, ACTION_TOGGLE_DNS, 200),
    )
    views.setOnClickPendingIntent(
      R.id.widget_dash_refresh,
      broadcastIntent(context, DnsDashboardWidgetProvider::class.java, ACTION_REFRESH_WIDGETS, 201),
    )
    views.setOnClickPendingIntent(
      R.id.widget_dash_header,
      openAppIntent(context, 202),
    )
    views.setOnClickPendingIntent(
      R.id.widget_dash_mode_off,
      setModeIntent(context, DnsMode.OFF, 203),
    )
    views.setOnClickPendingIntent(
      R.id.widget_dash_mode_auto,
      setModeIntent(context, DnsMode.OPPORTUNISTIC, 204),
    )
    views.setOnClickPendingIntent(
      R.id.widget_dash_mode_private,
      setModeIntent(context, DnsMode.HOSTNAME, 205),
    )

    manager.updateAppWidget(widgetId, views)
  }

  private fun bindModePill(
    views: RemoteViews,
    bgId: Int,
    textId: Int,
    active: Boolean,
    activeBg: Int,
    activeText: Int,
    palette: WidgetPalette,
  ) {
    views.setInt(bgId, "setColorFilter", if (active) activeBg else palette.inactivePillBg)
    views.setTextColor(textId, if (active) activeText else palette.inactivePillText)
  }

  private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun broadcastIntent(
    context: Context,
    target: Class<*>,
    actionName: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, target).apply { action = actionName }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun setModeIntent(context: Context, mode: DnsMode, requestCode: Int): PendingIntent {
    val intent =
      Intent(context, DnsDashboardWidgetProvider::class.java).apply {
        action = ACTION_SET_MODE
        putExtra(EXTRA_MODE, mode.systemValue)
      }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
