package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DnsLogEntry
import com.example.data.DnsMode
import com.example.ui.DnsUiState
import com.example.ui.theme.LocalDnsAccents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ControlScreen(
  state: DnsUiState,
  onTogglePrimary: () -> Unit,
  onSelectMode: (DnsMode) -> Unit,
  onRefresh: () -> Unit,
  onProbeLatency: () -> Unit,
  onCopyHost: (String) -> Unit,
  onOpenSettings: () -> Unit,
  onShowAdbGuide: () -> Unit,
  onClearLogs: () -> Unit,
  onGoToProviders: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accents = LocalDnsAccents.current
  val haptics = LocalHapticFeedback.current

  val accentColor by
    animateColorAsState(
      targetValue =
        when (state.effectiveMode) {
          DnsMode.HOSTNAME -> accents.active
          DnsMode.OPPORTUNISTIC -> accents.auto
          DnsMode.OFF -> accents.off
        },
      animationSpec = tween(320),
      label = "accentColor",
    )

  val accentContainerColor by
    animateColorAsState(
      targetValue =
        when (state.effectiveMode) {
          DnsMode.HOSTNAME -> accents.activeContainer
          DnsMode.OPPORTUNISTIC -> accents.autoContainer
          DnsMode.OFF -> accents.offContainer
        },
      animationSpec = tween(320),
      label = "accentContainer",
    )

  val accentOnColor by
    animateColorAsState(
      targetValue =
        when (state.effectiveMode) {
          DnsMode.HOSTNAME -> accents.onActive
          DnsMode.OPPORTUNISTIC -> accents.onAuto
          DnsMode.OFF -> MaterialTheme.colorScheme.onBackground
        },
      animationSpec = tween(320),
      label = "accentOn",
    )

  val glowAlpha = if (accents.isDark) 0.22f else 0.14f

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .drawBehind {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.22f),
                radius = size.minDimension * 0.95f,
              )
          )
        },
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header bar
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            NetworkTransportChip(
              label = state.network.transportLabel,
              isConnected = state.network.isConnected,
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("refresh_network_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh_status),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Main Hero Power Switch
      item {
        HeroPowerToggle(
          mode = state.effectiveMode,
          providerName = state.selectedProvider.name,
          accentColor = accentColor,
          accentContainer = accentContainerColor,
          accentOnColor = accentOnColor,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onTogglePrimary()
          },
        )
      }

      // Segmented Mode Selector
      item {
        ModeSegmentedBar(
          selectedMode = state.effectiveMode,
          onSelect = { mode ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectMode(mode)
          },
        )
      }

      // Active Provider & Live DoT Latency Card
      item {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, accents.hairline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentContainerColor),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Dns,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(Modifier.width(12.dp))
              Column(
                modifier =
                  Modifier
                    .weight(1f)
                    .clickable(onClick = onGoToProviders)
                    .testTag("active_provider_card"),
              ) {
                Text(
                  text = state.selectedProvider.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = state.selectedProvider.hostname,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = { onCopyHost(state.selectedProvider.hostname) },
                modifier = Modifier.testTag("copy_active_host_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentCopy,
                  contentDescription = stringResource(R.string.cd_copy_host),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = accents.hairline)
            Spacer(Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Speed,
                  contentDescription = null,
                  tint =
                    when {
                      state.activeLatencyFailed -> accents.danger
                      state.activeLatencyMs != null && state.activeLatencyMs < 55 -> accents.active
                      state.activeLatencyMs != null && state.activeLatencyMs < 130 -> accents.auto
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                val latencyLabel =
                  when {
                    state.isProbingActive -> stringResource(R.string.checking)
                    state.activeLatencyFailed -> "Sin respuesta"
                    state.activeLatencyMs != null -> "${state.activeLatencyMs} ms (TLS 853)"
                    else -> stringResource(R.string.label_latency)
                  }
                Text(
                  text = latencyLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }

              OutlinedButton(
                onClick = onProbeLatency,
                enabled = !state.isProbingActive,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("probe_latency_button"),
              ) {
                if (state.isProbingActive) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                  )
                } else {
                  Text(
                    text = stringResource(R.string.action_test_latency),
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
            }
          }
        }
      }

      // Permission status banner
      item {
        PermissionStatusCard(
          hasDirectWrite = state.network.hasDirectWritePermission,
          onConfigureDirect = onShowAdbGuide,
          onOpenSettings = onOpenSettings,
        )
      }

      // Live Android Network Telemetry Card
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
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.network_telemetry_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("open_dns_settings_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Settings,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_open_settings))
              }
            }

            TelemetryRow(
              label = stringResource(R.string.label_system_mode),
              value = state.network.systemMode.label,
              accent =
                when (state.network.systemMode) {
                  DnsMode.HOSTNAME -> accents.active
                  DnsMode.OPPORTUNISTIC -> accents.auto
                  DnsMode.OFF -> accents.off
                },
            )
            TelemetryRow(
              label = stringResource(R.string.label_active_host),
              value =
                state.network.linkPrivateDnsServer
                  ?: state.network.systemPrivateDnsHost
                  ?: stringResource(R.string.label_default),
            )
            TelemetryRow(
              label = stringResource(R.string.label_dns_ips),
              value =
                if (state.network.linkDnsServers.isEmpty()) stringResource(R.string.label_none)
                else state.network.linkDnsServers.joinToString(", "),
            )
          }
        }
      }

      // Recent Activity Log header
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.history_title),
              style = MaterialTheme.typography.titleMedium,
            )
          }
          if (state.logs.isNotEmpty()) {
            TextButton(
              onClick = onClearLogs,
              modifier = Modifier.testTag("clear_logs_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(stringResource(R.string.history_clear))
            }
          }
        }
      }

      if (state.logs.isEmpty()) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accents.hairline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = stringResource(R.string.history_empty),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(18.dp),
            )
          }
        }
      } else {
        items(state.logs.take(8), key = { it.id }) { entry ->
          LogRowCard(entry = entry)
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun HeroPowerToggle(
  mode: DnsMode,
  providerName: String,
  accentColor: Color,
  accentContainer: Color,
  accentOnColor: Color,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.94f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "powerPressScale",
    )

  val infinite = rememberInfiniteTransition(label = "pulse")
  val pulseProgress by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "pulseProgress",
    )

  val statusTitle =
    when (mode) {
      DnsMode.HOSTNAME -> stringResource(R.string.status_on_private)
      DnsMode.OPPORTUNISTIC -> stringResource(R.string.status_on_auto)
      DnsMode.OFF -> stringResource(R.string.status_off)
    }

  val statusSub =
    when (mode) {
      DnsMode.HOSTNAME -> "$providerName · ${stringResource(R.string.tap_to_disable)}"
      DnsMode.OPPORTUNISTIC -> "${stringResource(R.string.label_default)} · ${stringResource(R.string.tap_to_enable)}"
      DnsMode.OFF -> stringResource(R.string.tap_to_enable)
    }

  val toggleCd = stringResource(R.string.cd_main_toggle)

  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(210.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.34f
        val maxExtra = size.minDimension * 0.16f

        // Static subtle instrument track ring
        drawCircle(
          color = accentColor.copy(alpha = 0.22f),
          radius = baseRadius + 14.dp.toPx(),
          center = center,
          style = Stroke(width = 1.5.dp.toPx()),
        )

        // Pulsing ring when protected or auto
        if (mode != DnsMode.OFF) {
          drawCircle(
            color = accentColor.copy(alpha = (1f - pulseProgress) * 0.38f),
            radius = baseRadius + (maxExtra * pulseProgress),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
          )
        }
      }

      // Main clickable power button
      Surface(
        modifier =
          Modifier
            .size(134.dp)
            .scale(pressScale)
            .clip(CircleShape)
            .semantics { contentDescription = toggleCd }
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              role = Role.Switch,
              onClick = onClick,
            )
            .testTag("main_dns_toggle_button"),
        shape = CircleShape,
        color = accentColor,
        border = BorderStroke(5.dp, accentContainer),
        shadowElevation = 10.dp,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              when (mode) {
                DnsMode.HOSTNAME -> Icons.Rounded.Shield
                DnsMode.OPPORTUNISTIC -> Icons.Rounded.AutoAwesome
                DnsMode.OFF -> Icons.Rounded.PowerSettingsNew
              },
            contentDescription = null,
            tint = accentOnColor,
            modifier = Modifier.size(54.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(6.dp))
    Text(
      text = statusTitle,
      style = MaterialTheme.typography.displaySmall,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = statusSub,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ModeSegmentedBar(
  selectedMode: DnsMode,
  onSelect: (DnsMode) -> Unit,
) {
  val accents = LocalDnsAccents.current
  val items =
    listOf(
      DnsMode.OFF to stringResource(R.string.status_off_short),
      DnsMode.OPPORTUNISTIC to stringResource(R.string.status_auto_short),
      DnsMode.HOSTNAME to stringResource(R.string.status_private_short),
    )

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accents.hairline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(5.dp),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      items.forEach { (mode, label) ->
        val isSelected = selectedMode == mode
        val bg by
          animateColorAsState(
            targetValue =
              when {
                !isSelected -> Color.Transparent
                mode == DnsMode.HOSTNAME -> accents.active
                mode == DnsMode.OPPORTUNISTIC -> accents.auto
                else -> accents.off
              },
            label = "segBg",
          )
        val fg by
          animateColorAsState(
            targetValue =
              when {
                !isSelected -> MaterialTheme.colorScheme.onSurfaceVariant
                mode == DnsMode.HOSTNAME -> accents.onActive
                mode == DnsMode.OPPORTUNISTIC -> accents.onAuto
                else -> MaterialTheme.colorScheme.onBackground
              },
            label = "segFg",
          )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = bg,
          modifier =
            Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelect(mode) }
              .testTag("mode_pill_${mode.systemValue}"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              color = fg,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NetworkTransportChip(
  label: String,
  isConnected: Boolean,
) {
  val accents = LocalDnsAccents.current
  val icon =
    when {
      !isConnected -> Icons.Rounded.WifiOff
      label.contains("Wi-Fi", ignoreCase = true) -> Icons.Rounded.Wifi
      else -> Icons.Rounded.SignalCellularAlt
    }
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (isConnected) accents.active else accents.off,
      modifier = Modifier.size(14.dp),
    )
    Spacer(Modifier.width(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun PermissionStatusCard(
  hasDirectWrite: Boolean,
  onConfigureDirect: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val accents = LocalDnsAccents.current
  val bg = if (hasDirectWrite) accents.activeContainer else accents.autoContainer
  val border = if (hasDirectWrite) accents.active.copy(alpha = 0.4f) else accents.auto.copy(alpha = 0.4f)
  val tint = if (hasDirectWrite) accents.active else accents.auto

  Surface(
    shape = MaterialTheme.shapes.large,
    color = bg,
    border = BorderStroke(1.dp, border),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = if (hasDirectWrite) Icons.Rounded.CheckCircle else Icons.Rounded.Terminal,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text =
            stringResource(
              if (hasDirectWrite) R.string.perm_direct_active else R.string.perm_manual_title
            ),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text =
          stringResource(
            if (hasDirectWrite) R.string.perm_direct_active_desc else R.string.perm_manual_desc
          ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!hasDirectWrite) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onConfigureDirect,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.6f)),
            modifier = Modifier.weight(1f).testTag("setup_direct_toggle_button"),
          ) {
            Text(
              text = stringResource(R.string.action_setup_direct),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
          OutlinedButton(
            onClick = onOpenSettings,
            border = BorderStroke(1.dp, accents.hairline),
            modifier = Modifier.testTag("banner_open_settings_button"),
          ) {
            Text(
              text = stringResource(R.string.action_open_settings),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TelemetryRow(
  label: String,
  value: String,
  accent: Color? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(end = 12.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelSmall,
      color = accent ?: MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LogRowCard(entry: DnsLogEntry) {
  val accents = LocalDnsAccents.current
  val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
  val dotColor =
    when (entry.mode) {
      DnsMode.HOSTNAME -> accents.active
      DnsMode.OPPORTUNISTIC -> accents.auto
      DnsMode.OFF -> accents.off
    }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accents.hairline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor)
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.providerLabel,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "${entry.source} · ${if (entry.appliedDirectly) "Directo" else "Copiado a Ajustes"}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      Text(
        text = timeFormat.format(Date(entry.timestampMs)),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
