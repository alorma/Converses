package com.alorma.contactnotes.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alorma.contactnotes.R
import com.alorma.contactnotes.data.db.EntryEntity
import com.alorma.contactnotes.data.db.PersonEntity
import com.alorma.contactnotes.data.db.color
import com.alorma.contactnotes.data.db.shape
import com.alorma.contactnotes.designsystem.components.Avatar
import com.alorma.contactnotes.designsystem.expressive.Expressive
import com.alorma.contactnotes.designsystem.expressive.rememberPersonPalette
import com.alorma.contactnotes.designsystem.theme.SheetTitleStyle
import com.alorma.contactnotes.shared.ChannelType
import com.alorma.contactnotes.shared.EntryKind
import com.alorma.contactnotes.shared.initialsOf
import com.alorma.contactnotes.ui.navigation.currentWindowIsShort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewEntrySheet(
  person: PersonEntity,
  /** Grup preseleccionat en una entrada nova (p. ex. el de l'última entrada). */
  defaultChannel: EntryChannel?,
  onDismiss: () -> Unit,
  initial: EntryEntity? = null,
  initialKind: EntryKind = EntryKind.SAID,
  onOpenPro: () -> Unit = {},
  focusText: Boolean = false,
  onSave: (kind: EntryKind, channel: EntryChannel, text: String, occurredAt: Long?) -> Unit,
) {
  val form = rememberEntryFormState(initial, initialKind)
  val customChannels = rememberCustomChannelsUi()
  val channel = form.channel ?: customChannels.defaultFor(defaultChannel) ?: EntryChannel(ChannelType.entries.first())

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = rememberPersonPalette(person.color).detailBackground,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    NewEntrySheetContent(
      person = person,
      form = form,
      channel = channel,
      isNew = initial == null,
      focusText = focusText,
      customChannels = customChannels,
      onOpenPro = onOpenPro,
      onDismiss = onDismiss,
      onSave = { onSave(form.kind, channel, form.text.trim(), form.occurredAt) },
      shortWindow = currentWindowIsShort(),
    )
  }
}

/** Contingut del full de nova entrada o d'edició; el `ModalBottomSheet` és una finestra a part. */
@Composable
fun NewEntrySheetContent(
  person: PersonEntity,
  form: EntryFormState,
  channel: EntryChannel,
  isNew: Boolean,
  onDismiss: () -> Unit,
  onSave: () -> Unit,
  focusText: Boolean = false,
  customChannels: CustomChannelsUi = CustomChannelsUi(),
  onOpenPro: () -> Unit = {},
  /** Finestra baixa: la fila de «Desa» es desplaça amb el formulari en lloc de quedar fixa a baix. */
  shortWindow: Boolean = false,
) {
  val saveRow: @Composable (Modifier) -> Unit = { modifier ->
    EntrySaveRow(
      state = form,
      canSave = form.canSave,
      saveDescription = stringResource(if (isNew) R.string.save_to_timeline else R.string.save_changes),
      onSave = onSave,
      modifier = modifier,
    )
  }
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .imePadding(),
  ) {
    Column(
      modifier =
        Modifier
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Avatar(initials = initialsOf(person.name), shape = person.shape, color = person.color, size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(stringResource(if (isNew) R.string.new_entry else R.string.edit_entry), style = SheetTitleStyle)
          Text(
            text = stringResource(R.string.with_person, person.name),
            style = MaterialTheme.typography.bodyMedium,
            color = Expressive.colors.inkSecondary,
          )
        }
        FilledTonalIconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
        }
      }
      EntryForm(
        state = form,
        person = person,
        channel = channel,
        onChannelChange = { form.channel = it },
        customChannels = customChannels,
        onOpenPro = onOpenPro,
        focusText = focusText,
      )
      if (shortWindow) saveRow(Modifier.padding(bottom = 12.dp))
    }
    // La fila de baix queda fixa, fora del que es desplaça, perquè el teclat no la tapi
    if (!shortWindow) saveRow(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp))
  }
}
