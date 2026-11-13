package com.alorma.contactnotes.ui.sync

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.alorma.contactnotes.R
import com.alorma.contactnotes.data.sync.DeviceInfo
import com.alorma.contactnotes.data.sync.SyncAccount
import com.alorma.contactnotes.data.sync.SyncStatus
import com.alorma.contactnotes.designsystem.components.GroupedListDefaults
import com.alorma.contactnotes.designsystem.components.SettingRow
import com.alorma.contactnotes.designsystem.components.groupedItemShape
import com.alorma.contactnotes.designsystem.components.readableWidth
import com.alorma.contactnotes.ui.person.canUnlockWithDevice
import com.alorma.contactnotes.ui.person.promptUnlock

/**
 * Amb sessió i clau (13o i, amb [removed], 13o2). La fila de les paraules demana l'empremta i, si va bé, crida
 * [onWordsUnlocked]; [onSignOut] i [onDeleteAccount] es criden després de la seva confirmació.
 * [now] només es fixa a les previsualitzacions.
 */
@Composable
fun SyncReadyContent(
  account: SyncAccount,
  wordsReviewedAt: Long?,
  status: SyncStatus,
  padding: PaddingValues,
  onWordsUnlocked: () -> Unit,
  onSignOut: () -> Unit,
  /** S'està esborrant el compte: indicador de progrés i les files de «Compte» desactivades. */
  deleting: Boolean = false,
  /** «Esborra» de la confirmació; qui crida demana el full de Google. */
  onDeleteAccount: () -> Unit = {},
  devices: List<DeviceInfo> = emptyList(),
  deviceLimit: Int = FREE_DEVICE_SLOTS,
  /** Dispositiu tret (13o2): l'avís `err-c` en lloc de l'estat, i «Torna a entrar». */
  removed: Boolean = false,
  onRename: (id: String, name: String) -> Unit = { _, _ -> },
  onRemove: (id: String) -> Unit = {},
  onRejoin: () -> Unit = {},
  onOpenPro: () -> Unit = {},
  now: Long = remember { System.currentTimeMillis() },
) {
  val activity = LocalActivity.current as? FragmentActivity
  val inspection = LocalInspectionMode.current
  val bioTitle = stringResource(R.string.sync_bio_title)
  val bioSubtitle = stringResource(R.string.sync_bio_words)
  var confirmSignOut by rememberSaveable { mutableStateOf(false) }
  var confirmDelete by rememberSaveable { mutableStateOf(false) }
  // L'id del dispositiu en procés de canviar-li el nom o treure'l; l'id sobreviu a girar, el nom es busca a la llista
  var renamingId by rememberSaveable { mutableStateOf<String?>(null) }
  var removingId by rememberSaveable { mutableStateOf<String?>(null) }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(padding)
        .readableWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    if (removed) RemovedNotice(onAction = onRejoin)
    AccountCard(account)
    if (!removed) SyncStatusRow(status = status, now = now)
    if (devices.isNotEmpty()) {
      DevicesSection(
        devices = devices,
        limit = deviceLimit,
        now = now,
        onRename = { renamingId = it.id },
        onRemove = { removingId = it.id },
        onOpenPro = onOpenPro,
      )
    }
    Section(title = stringResource(R.string.sync_security)) {
      SettingRow(
        title = stringResource(R.string.sync_words_title),
        subtitle = wordsReviewedAt?.let { reviewedAgo(it, now).label() },
        shape = groupedItemShape(0, 1),
        onClick = {
          if (activity != null && !inspection) {
            if (activity.canUnlockWithDevice()) {
              activity.promptUnlock(bioTitle, bioSubtitle) { onWordsUnlocked() }
            } else {
              onWordsUnlocked()
            }
          }
        },
        trailing = { Icon(Icons.Rounded.Fingerprint, contentDescription = null) },
      )
    }
    Section(title = stringResource(R.string.sync_account)) {
      Column(verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.ItemSpacing)) {
        SettingRow(
          title = stringResource(R.string.sync_sign_out),
          subtitle = stringResource(R.string.sync_sign_out_summary),
          icon = Icons.AutoMirrored.Rounded.Logout,
          shape = groupedItemShape(0, 2),
          enabled = !deleting,
          onClick = { confirmSignOut = true },
        )
        SettingRow(
          title = stringResource(R.string.sync_delete),
          subtitle = stringResource(R.string.sync_delete_s),
          icon = Icons.Rounded.DeleteForever,
          shape = groupedItemShape(1, 2),
          accentColor = MaterialTheme.colorScheme.error,
          accentTitle = true,
          enabled = !deleting,
          onClick = { confirmDelete = true },
          trailing = if (deleting) ({ CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }) else null,
        )
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        Icons.Rounded.Lock,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = stringResource(R.string.sync_e2e),
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }

  devices.firstOrNull { it.id == renamingId }?.let { device ->
    RenameDeviceDialog(
      currentName = device.name.orEmpty(),
      onDismiss = { renamingId = null },
      onSave = {
        renamingId = null
        onRename(device.id, it)
      },
    )
  }
  devices.firstOrNull { it.id == removingId }?.let { device ->
    RemoveDeviceDialog(
      deviceName = device.displayName(),
      onDismiss = { removingId = null },
      onConfirm = {
        removingId = null
        onRemove(device.id)
      },
    )
  }

  if (confirmDelete) {
    DeleteAccountDialog(
      onDismiss = { confirmDelete = false },
      onConfirm = {
        confirmDelete = false
        onDeleteAccount()
      },
    )
  }

  if (confirmSignOut) {
    AlertDialog(
      onDismissRequest = { confirmSignOut = false },
      title = { Text(stringResource(R.string.sync_sign_out_confirm_title)) },
      text = { Text(stringResource(R.string.sync_sign_out_confirm_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            confirmSignOut = false
            onSignOut()
          },
        ) { Text(stringResource(R.string.sync_sign_out)) }
      },
      dismissButton = {
        TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.sync_cancel)) }
      },
    )
  }
}

@Composable
private fun AccountCard(account: SyncAccount) {
  val initial =
    (account.name?.firstOrNull { it.isLetterOrDigit() } ?: account.email?.firstOrNull { it.isLetterOrDigit() })
      ?.uppercaseChar()
      ?.toString()
      .orEmpty()
  Surface(shape = groupedItemShape(0, 1), color = GroupedListDefaults.containerColor) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = initial,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          fontSize = 20.sp,
          fontWeight = FontWeight.ExtraBold,
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        account.name?.let {
          Text(
            it,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
        }
        account.email?.let {
          Text(
            it,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun Section(
  title: String,
  content: @Composable () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title,
      modifier = Modifier.padding(horizontal = 6.dp),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    content()
  }
}
