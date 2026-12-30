package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DnsCategory
import com.example.data.DnsProvider
import com.example.data.DnsRepository
import com.example.ui.DnsUiState
import com.example.ui.theme.LocalDnsAccents

@Composable
fun ProvidersScreen(
  state: DnsUiState,
  onSelectProvider: (DnsProvider) -> Unit,
  onCopyHost: (String) -> Unit,
  onProbeProvider: (DnsProvider) -> Unit,
  onProbeAll: () -> Unit,
  onAddCustom: () -> Unit,
  onEditCustom: (DnsProvider) -> Unit,
  onDeleteCustom: (String) -> Unit,
  onSaveCustom: (String, String, String) -> Unit,
  onDismissDialog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeFilter by remember { mutableStateOf<DnsCategory?>(null) }

  val filteredProviders =
    remember(state.providers, activeFilter) {
      if (activeFilter == null) state.providers
      else state.providers.filter { it.category == activeFilter }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.providers_title),
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = stringResource(R.string.providers_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onAddCustom,
            modifier = Modifier.weight(1f).testTag("add_custom_dns_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_add_custom))
          }
          OutlinedButton(
            onClick = onProbeAll,
            enabled = !state.isProbingAll,
            modifier = Modifier.weight(1f).testTag("probe_all_dns_button"),
          ) {
            if (state.isProbingAll) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              Spacer(Modifier.width(6.dp))
            } else {
              Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
            }
            Text(stringResource(R.string.action_test_all))
          }
        }
      }

      // Filter chips
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = activeFilter == null,
            onClick = { activeFilter = null },
            label = { Text("Todos") },
            modifier = Modifier.testTag("filter_chip_all"),
          )
          DnsCategory.entries.forEach { category ->
            FilterChip(
              selected = activeFilter == category,
              onClick = { activeFilter = if (activeFilter == category) null else category },
              label = { Text(category.label) },
              modifier = Modifier.testTag("filter_chip_${category.name.lowercase()}"),
            )
          }
        }
      }

      items(filteredProviders, key = { it.id }) { provider ->
        ProviderItemCard(
          provider = provider,
          isSelected = provider.id == state.selectedProviderId,
          onSelect = { onSelectProvider(provider) },
          onCopy = { onCopyHost(provider.hostname) },
          onProbe = { onProbeProvider(provider) },
          onEdit = { onEditCustom(provider) },
          onDelete = { onDeleteCustom(provider.id) },
        )
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }

  if (state.showProviderDialog) {
    ProviderEditorDialog(
      editing = state.editingProvider,
      onSave = onSaveCustom,
      onDismiss = onDismissDialog,
    )
  }
}

@Composable
private fun ProviderItemCard(
  provider: DnsProvider,
  isSelected: Boolean,
  onSelect: () -> Unit,
  onCopy: () -> Unit,
  onProbe: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val accents = LocalDnsAccents.current
  val borderColor = if (isSelected) accents.active else accents.hairline
  val bgColor =
    if (isSelected) accents.activeContainer.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.surface

  Surface(
    shape = MaterialTheme.shapes.large,
    color = bgColor,
    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onSelect)
        .testTag("provider_card_${provider.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = provider.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = provider.category.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = provider.hostname,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) accents.active else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (isSelected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = stringResource(R.string.badge_active),
            tint = accents.active,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(
        text = provider.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Latency badge
        val latencyText =
          when {
            provider.latencyFailed -> "Sin resp."
            provider.latencyMs != null -> "${provider.latencyMs} ms"
            else -> "Sin medir"
          }
        val latencyTint =
          when {
            provider.latencyFailed -> accents.danger
            provider.latencyMs != null && provider.latencyMs < 55 -> accents.active
            provider.latencyMs != null && provider.latencyMs < 130 -> accents.auto
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }
        Box(
          modifier =
            Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Text(
            text = latencyText,
            style = MaterialTheme.typography.labelSmall,
            color = latencyTint,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onProbe,
            modifier = Modifier.testTag("probe_provider_${provider.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Speed,
              contentDescription = stringResource(R.string.cd_test_provider),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onCopy,
            modifier = Modifier.testTag("copy_provider_${provider.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.cd_copy_host),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
          if (provider.isCustom) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier.testTag("edit_provider_${provider.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.cd_edit_provider),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier.testTag("delete_provider_${provider.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_provider),
                tint = accents.danger,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProviderEditorDialog(
  editing: DnsProvider?,
  onSave: (String, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
  var hostname by remember(editing) { mutableStateOf(editing?.hostname.orEmpty()) }
  var description by remember(editing) { mutableStateOf(editing?.description.orEmpty()) }
  var nameError by remember { mutableStateOf(false) }
  var hostError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text(
        text =
          stringResource(
            if (editing == null) R.string.dialog_add_dns_title else R.string.dialog_edit_dns_title
          ),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            nameError = false
          },
          label = { Text(stringResource(R.string.field_dns_name)) },
          isError = nameError,
          singleLine = true,
          supportingText =
            if (nameError) {
              { Text(stringResource(R.string.error_dns_name)) }
            } else null,
          modifier = Modifier.fillMaxWidth().testTag("custom_dns_name_input"),
        )
        OutlinedTextField(
          value = hostname,
          onValueChange = {
            hostname = it
            hostError = false
          },
          label = { Text(stringResource(R.string.field_dns_host)) },
          placeholder = { Text("abc123.dns.nextdns.io") },
          isError = hostError,
          singleLine = true,
          supportingText =
            if (hostError) {
              { Text(stringResource(R.string.error_dns_host)) }
            } else null,
          modifier = Modifier.fillMaxWidth().testTag("custom_dns_host_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text(stringResource(R.string.field_dns_desc)) },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("custom_dns_desc_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val validName = name.trim().isNotEmpty()
          val validHost = DnsRepository.isValidHostname(hostname)
          nameError = !validName
          hostError = !validHost
          if (validName && validHost) {
            onSave(name, hostname, description)
          }
        },
        modifier = Modifier.testTag("save_custom_dns_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}
