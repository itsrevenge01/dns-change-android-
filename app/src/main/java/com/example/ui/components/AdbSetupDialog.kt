package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalDnsAccents

@Composable
fun AdbSetupDialog(
  adbCommand: String,
  hasPermission: Boolean,
  onCopyCommand: () -> Unit,
  onVerify: () -> Unit,
  onDismiss: () -> Unit,
) {
  val accents = LocalDnsAccents.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = if (hasPermission) Icons.Rounded.CheckCircle else Icons.Rounded.Terminal,
          contentDescription = null,
          tint = if (hasPermission) accents.active else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = stringResource(R.string.dialog_adb_title),
          style = MaterialTheme.typography.titleLarge,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.dialog_adb_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.background,
          border = BorderStroke(1.dp, accents.hairline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = adbCommand,
            style = MaterialTheme.typography.labelSmall,
            color = accents.active,
            modifier = Modifier.padding(14.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onCopyCommand,
            modifier = Modifier.weight(1f).testTag("adb_copy_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(text = stringResource(R.string.action_copy_command), maxLines = 1)
          }
        }

        OutlinedButton(
          onClick = onVerify,
          modifier = Modifier.fillMaxWidth().testTag("adb_verify_button"),
        ) {
          Text(text = stringResource(R.string.action_verify_permission))
        }

        Spacer(Modifier.height(2.dp))
        Text(
          text = stringResource(R.string.dialog_adb_note),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("adb_dialog_close")) {
        Text(stringResource(R.string.dialog_close))
      }
    },
  )
}
