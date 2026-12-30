package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DnsMode
import com.example.data.WidgetStyle
import com.example.ui.DnsUiState
import com.example.ui.theme.LocalDnsAccents
import com.example.ui.theme.OnSignalAmber
import com.example.ui.theme.OnSignalEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalSlate

@Composable
fun WidgetsScreen(
  state: DnsUiState,
  onSelectStyle: (WidgetStyle) -> Unit,
  onTogglePreview: () -> Unit,
  onSelectModePreview: (DnsMode) -> Unit,
  onPinCompact: () -> Unit,
  onPinDashboard: () -> Unit,
  onShowAdbGuide: () -> Unit,
  onVerifyPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accents = LocalDnsAccents.current
  val haptics = LocalHapticFeedback.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.widgets_title),
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = stringResource(R.string.widgets_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Style selector
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.widget_style_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WidgetStyle.entries.forEach { style ->
              val selected = state.widgetStyle == style
              val swatchColor =
                when (style) {
                  WidgetStyle.OBSIDIAN -> Color(0xFF131B24)
                  WidgetStyle.EMERALD -> Color(0xFF0D2D23)
                  WidgetStyle.LIGHT -> Color(0xFFFFFFFF)
                  WidgetStyle.GLASS -> Color(0x99334155)
                }
              Surface(
                shape = RoundedCornerShape(14.dp),
                color =
                  if (selected) accents.activeContainer
                  else MaterialTheme.colorScheme.surface,
                border =
                  BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accents.active else accents.hairline,
                  ),
                modifier =
                  Modifier
                    .weight(1f)
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectStyle(style) }
                    .testTag("widget_style_${style.id}"),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Box(
                    modifier =
                      Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                  )
                  Spacer(Modifier.height(5.dp))
                  Text(
                    text = style.label,
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (selected) accents.active else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      // Live Interactive Preview Stage (Compact 2x1)
      item {
        WallpaperPreviewStage(
          title = stringResource(R.string.widget_compact_label),
          description = stringResource(R.string.widget_compact_description),
          onPin = onPinCompact,
          pinTag = "pin_compact_widget_button",
        ) {
          CompactWidgetMock(
            mode = state.effectiveMode,
            providerName = state.selectedProvider.name,
            style = state.widgetStyle,
            onToggle = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onTogglePreview()
            },
          )
        }
      }

      // Live Interactive Preview Stage (Dashboard 4x2)
      item {
        WallpaperPreviewStage(
          title = stringResource(R.string.widget_dashboard_label),
          description = stringResource(R.string.widget_dashboard_description),
          onPin = onPinDashboard,
          pinTag = "pin_dashboard_widget_button",
        ) {
          DashboardWidgetMock(
            mode = state.effectiveMode,
            providerName = state.selectedProvider.name,
            hostname = state.selectedProvider.hostname,
            style = state.widgetStyle,
            onToggle = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onTogglePreview()
            },
            onSelectMode = { mode ->
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectModePreview(mode)
            },
          )
        }
      }

      // Quick Settings Tile info card
      item {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, accents.hairline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(
              modifier =
                Modifier
                  .size(42.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(accents.activeContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = null,
                tint = accents.active,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = stringResource(R.string.tile_card_title),
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = stringResource(R.string.tile_card_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Direct Toggle Permission Card
      item {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, accents.hairline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector =
                  if (state.network.hasDirectWritePermission) Icons.Rounded.CheckCircle
                  else Icons.Rounded.Terminal,
                contentDescription = null,
                tint =
                  if (state.network.hasDirectWritePermission) accents.active else accents.auto,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text =
                  stringResource(
                    if (state.network.hasDirectWritePermission) R.string.perm_direct_active
                    else R.string.dialog_adb_title
                  ),
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Text(
              text =
                stringResource(
                  if (state.network.hasDirectWritePermission) R.string.perm_direct_active_desc
                  else R.string.perm_manual_desc
                ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = onShowAdbGuide,
                modifier = Modifier.weight(1f).testTag("widgets_open_adb_dialog"),
              ) {
                Text(stringResource(R.string.action_setup_direct), maxLines = 1)
              }
              OutlinedButton(
                onClick = onVerifyPermission,
                modifier = Modifier.testTag("widgets_verify_perm_button"),
              ) {
                Text("Verificar")
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun WallpaperPreviewStage(
  title: String,
  description: String,
  onPin: () -> Unit,
  pinTag: String,
  content: @Composable () -> Unit,
) {
  val accents = LocalDnsAccents.current
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accents.hairline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Stylized abstract wallpaper backdrop so glass/light/dark widgets pop realistically
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .drawBehind {
              drawRect(
                brush =
                  Brush.linearGradient(
                    colors =
                      listOf(
                        Color(0xFF1A2A3D),
                        Color(0xFF103135),
                        Color(0xFF28203E),
                      ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                  )
              )
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(Color(0x4022C58B), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.3f),
                    radius = size.minDimension * 0.9f,
                  )
              )
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(Color(0x353B82F6), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.75f),
                    radius = size.minDimension * 0.9f,
                  )
              )
            }
            .padding(horizontal = 18.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
      ) {
        content()
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.preview_interactive_hint),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Button(
          onClick = onPin,
          modifier = Modifier.testTag(pinTag),
        ) {
          Icon(
            imageVector = Icons.Rounded.AddToHomeScreen,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.action_pin_widget), maxLines = 1)
        }
      }
    }
  }
}

private data class PreviewPalette(
  val bg: Color,
  val border: Color,
  val title: Color,
  val subtitle: Color,
  val inactivePill: Color,
  val inactivePillText: Color,
)

private fun previewPalette(style: WidgetStyle): PreviewPalette =
  when (style) {
    WidgetStyle.OBSIDIAN ->
      PreviewPalette(
        bg = Color(0xFF101720),
        border = Color(0xFF263342),
        title = Color(0xFFF1F5F9),
        subtitle = Color(0xFF8FA3B8),
        inactivePill = Color(0xFF1D2835),
        inactivePillText = Color(0xFF9FB0C3),
      )
    WidgetStyle.EMERALD ->
      PreviewPalette(
        bg = Color(0xFF0A241C),
        border = Color(0xFF1E6B50),
        title = Color(0xFFECFDF5),
        subtitle = Color(0xFF7BC9AC),
        inactivePill = Color(0xFF143D30),
        inactivePillText = Color(0xFFA7E3CC),
      )
    WidgetStyle.LIGHT ->
      PreviewPalette(
        bg = Color(0xFFFFFFFF),
        border = Color(0xFFD6E0EA),
        title = Color(0xFF0F172A),
        subtitle = Color(0xFF546578),
        inactivePill = Color(0xFFE9EFF5),
        inactivePillText = Color(0xFF475569),
      )
    WidgetStyle.GLASS ->
      PreviewPalette(
        bg = Color(0xB3101822),
        border = Color(0x55FFFFFF),
        title = Color(0xFFFFFFFF),
        subtitle = Color(0xFFD5E1EC),
        inactivePill = Color(0x33FFFFFF),
        inactivePillText = Color(0xFFE2E8F0),
      )
  }

@Composable
private fun CompactWidgetMock(
  mode: DnsMode,
  providerName: String,
  style: WidgetStyle,
  onToggle: () -> Unit,
) {
  val palette = previewPalette(style)
  val accent =
    when (mode) {
      DnsMode.HOSTNAME -> SignalEmerald
      DnsMode.OPPORTUNISTIC -> SignalAmber
      DnsMode.OFF -> SignalSlate
    }
  val accentText =
    when (mode) {
      DnsMode.HOSTNAME -> OnSignalEmerald
      DnsMode.OPPORTUNISTIC -> OnSignalAmber
      DnsMode.OFF -> Color.White
    }
  val statusLabel =
    when (mode) {
      DnsMode.HOSTNAME -> stringResource(R.string.status_on_private)
      DnsMode.OPPORTUNISTIC -> stringResource(R.string.status_on_auto)
      DnsMode.OFF -> stringResource(R.string.status_off)
    }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = palette.bg,
    border = BorderStroke(1.dp, palette.border),
    modifier =
      Modifier
        .width(210.dp)
        .height(74.dp)
        .clip(RoundedCornerShape(24.dp))
        .clickable(onClick = onToggle)
        .testTag("compact_widget_preview"),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
          Spacer(Modifier.width(6.dp))
          Text(
            text = statusLabel,
            color = palette.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = if (mode == DnsMode.OFF) stringResource(R.string.tap_to_enable) else providerName,
          color = palette.subtitle,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Box(
        modifier = Modifier.size(44.dp).clip(CircleShape).background(accent),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.PowerSettingsNew,
          contentDescription = null,
          tint = accentText,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
private fun DashboardWidgetMock(
  mode: DnsMode,
  providerName: String,
  hostname: String,
  style: WidgetStyle,
  onToggle: () -> Unit,
  onSelectMode: (DnsMode) -> Unit,
) {
  val palette = previewPalette(style)
  val accent =
    when (mode) {
      DnsMode.HOSTNAME -> SignalEmerald
      DnsMode.OPPORTUNISTIC -> SignalAmber
      DnsMode.OFF -> SignalSlate
    }
  val accentText =
    when (mode) {
      DnsMode.HOSTNAME -> OnSignalEmerald
      DnsMode.OPPORTUNISTIC -> OnSignalAmber
      DnsMode.OFF -> Color.White
    }
  val statusLabel =
    when (mode) {
      DnsMode.HOSTNAME -> stringResource(R.string.status_on_private)
      DnsMode.OPPORTUNISTIC -> stringResource(R.string.status_on_auto)
      DnsMode.OFF -> stringResource(R.string.status_off)
    }
  val sub =
    when (mode) {
      DnsMode.HOSTNAME -> "$providerName · $hostname"
      DnsMode.OPPORTUNISTIC -> stringResource(R.string.label_default)
      DnsMode.OFF -> stringResource(R.string.tap_to_enable)
    }

  Surface(
    shape = RoundedCornerShape(26.dp),
    color = palette.bg,
    border = BorderStroke(1.dp, palette.border),
    modifier = Modifier.fillMaxWidth().testTag("dashboard_widget_preview"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(6.dp))
            Text(
              text = statusLabel,
              color = palette.title,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
          Spacer(Modifier.height(2.dp))
          Text(
            text = sub,
            color = palette.subtitle,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = null,
          tint = palette.subtitle,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(accent)
              .clickable(onClick = onToggle),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PowerSettingsNew,
            contentDescription = stringResource(R.string.cd_main_toggle),
            tint = accentText,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf(
          DnsMode.OFF to stringResource(R.string.status_off_short),
          DnsMode.OPPORTUNISTIC to stringResource(R.string.status_auto_short),
          DnsMode.HOSTNAME to stringResource(R.string.status_private_short),
        ).forEach { (itemMode, label) ->
          val active = mode == itemMode
          val pillBg =
            if (active) {
              when (itemMode) {
                DnsMode.HOSTNAME -> SignalEmerald
                DnsMode.OPPORTUNISTIC -> SignalAmber
                DnsMode.OFF -> SignalSlate
              }
            } else palette.inactivePill
          val pillText =
            if (active) {
              when (itemMode) {
                DnsMode.HOSTNAME -> OnSignalEmerald
                DnsMode.OPPORTUNISTIC -> OnSignalAmber
                DnsMode.OFF -> Color.White
              }
            } else palette.inactivePillText

          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(pillBg)
                .clickable { onSelectMode(itemMode) },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              color = pillText,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
