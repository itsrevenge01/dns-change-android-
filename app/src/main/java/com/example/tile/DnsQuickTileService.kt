package com.example.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.R
import com.example.data.DnsMode
import com.example.data.ToggleResult
import com.example.widget.DnsWidgetUpdater

class DnsQuickTileService : TileService() {

  override fun onStartListening() {
    super.onStartListening()
    refreshTile()
  }

  @SuppressLint("StartActivityAndCollapseDeprecated")
  override fun onClick() {
    super.onClick()
    val repo = DnsWidgetUpdater.repositoryOf(this)
    val result = repo.cycleMode(source = "Mosaico")
    refreshTile()
    DnsWidgetUpdater.updateAll(this)

    if (result is ToggleResult.NeedsManualSettings) {
      val launchIntent =
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra("open_dns_settings_hint", true)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val pending =
          PendingIntent.getActivity(
            this,
            301,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        startActivityAndCollapse(pending)
      } else {
        @Suppress("DEPRECATION") startActivityAndCollapse(launchIntent)
      }
    }
  }

  private fun refreshTile() {
    val tile = qsTile ?: return
    val repo = DnsWidgetUpdater.repositoryOf(this)
    val mode = repo.getEffectiveMode()
    val provider = repo.getSelectedProvider()

    tile.label = getString(R.string.tile_label)
    when (mode) {
      DnsMode.HOSTNAME -> {
        tile.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = provider.name
        }
      }
      DnsMode.OPPORTUNISTIC -> {
        tile.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = getString(R.string.status_auto_short)
        }
      }
      DnsMode.OFF -> {
        tile.state = Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = getString(R.string.status_off)
        }
      }
    }
    tile.updateTile()
  }
}
