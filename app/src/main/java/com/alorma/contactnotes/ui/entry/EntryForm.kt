package com.alorma.contactnotes.ui.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.alorma.contactnotes.R
import com.alorma.contactnotes.data.db.EntryEntity
import com.alorma.contactnotes.data.db.PersonEntity
import com.alorma.contactnotes.data.db.color
import com.alorma.contactnotes.designsystem.components.rememberConversesHaptics
import com.alorma.contactnotes.designsystem.expressive.Expressive
import com.alorma.contactnotes.designsystem.expressive.ExpressiveFilterChip
import com.alorma.contactnotes.designsystem.expressive.ExpressiveShapes
import com.alorma.contactnotes.designsystem.expressive.ExpressiveType
import com.alorma.contactnotes.designsystem.expressive.SaveCookie
import com.alorma.contactnotes.designsystem.expressive.WhoOption
import com.alorma.contactnotes.designsystem.expressive.rememberPersonPalette
import com.alorma.contactnotes.designsystem.theme.isDarkTheme
import com.alorma.contactnotes.shared.ChannelType
import com.alorma.contactnotes.shared.EntryKind
import com.alorma.contactnotes.ui.people.label
import com.alorma.contactnotes.ui.person.channelName
import com.alorma.contactnotes.ui.person.firstName
import com.alorma.contactnotes.ui.person.initialOf
import com.alorma.contactnotes.ui.person.whoLabel

/** Estat editable d'una entrada. `whenChoice == Now` vol dir «ara» en desar. */
class EntryFormState(
  kind: EntryKind = EntryKind.SAID,
  channel: EntryChannel? = null,
  text: String = "",
  whenChoice: WhenChoice = WhenChoice.Now,
  kindTouched: Boolean = false,
) {
  var kind by mutableStateOf(kind)

  /** `null` fins que l'usuari toca «On»: mentrestant val el canal per defecte de la pantalla. */
  var channel by mutableStateOf(channel)
  var text by mutableStateOf(text)
  var whenChoice by mutableStateOf(whenChoice)

  /** `true` once the user picks «Qui» by hand, so an automatic default never overrides it. */
  var kindTouched by mutableStateOf(kindTouched)

  val occurredAt: Long? get() = whenChoice.at
  val canSave: Boolean get() = text.isNotBlank()

  companion object {
    val Saver: Saver<EntryFormState, Any> =
      listSaver(
        save = {
          listOf(
            it.kind.name,
            it.channel?.group?.name,
            it.channel?.customChannelId,
            it.text,
            WhenChoice.encode(it.whenChoice),
            it.kindTouched,
          )
        },
        restore = {
          @Suppress("UNCHECKED_CAST")
          EntryFormState(
            kind = EntryKind.valueOf(it[0] as String),
            channel = (it[1] as String?)?.let { group -> EntryChannel(ChannelType.valueOf(group), it[2] as Long?) },
            text = it[3] as String,
            whenChoice = WhenChoice.decode(it[4] as List<Any?>),
            kindTouched = it[5] as Boolean,
          )
        },
      )
  }
}

@Composable
fun rememberEntryFormState(
  initial: EntryEntity? = null,
  initialKind: EntryKind = EntryKind.SAID,
  initialText: String = "",
): EntryFormState =
  rememberSaveable(initial?.id, saver = EntryFormState.Saver) {
    EntryFormState(
      kind = initial?.kind ?: initialKind,
      channel = initial?.let(EntryChannel::of),
      text = initial?.text ?: initialText,
      whenChoice = initial?.let { WhenChoice.Stored(it.occurredAt) } ?: WhenChoice.Now,
    )
  }

/**
 * Formulari d'entrada comú (14d): Qui, text i On. «Quan» i «Desa» són a part, a [EntrySaveRow], que cada pantalla
 * deixa fix a baix. `header` va a dalt de tot (la fila «Amb qui» de la nota ràpida).
 */
@Composable
fun EntryForm(
  state: EntryFormState,
  person: PersonEntity?,
  channel: EntryChannel,
  onChannelChange: (EntryChannel) -> Unit,
  modifier: Modifier = Modifier,
  customChannels: CustomChannelsUi = CustomChannelsUi(),
  onOpenPro: () -> Unit = {},
  focusText: Boolean = false,
  onPickPerson: (() -> Unit)? = null,
  header: @Composable () -> Unit = {},
  textFooter: @Composable () -> Unit = {},
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
    header()
    WhoSelector(state, person, onPickPerson = onPickPerson)
    EntryTextField(
      state,
      placeholder = entryHint(state.kind, person?.name?.let(::firstName).orEmpty()),
      requestFocus = focusText,
      footer = textFooter,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      ChannelChips(selected = channel.group, onSelected = { onChannelChange(channel.withGroup(it)) })
      CustomChannelCard(
        channel = channel,
        customChannels = customChannels,
        onChannelChange = onChannelChange,
        onOpenPro = onOpenPro,
      )
    }
  }
}

/**
 * La fila fixa de baix de 14d: la píndola «Quan» (ocupa el que sobra) i la galeta «Desa» de 96 dp. Va fora del que
 * fa scroll, per sobre del teclat. [saveDescription] és el que llegeix TalkBack a «Desa».
 */
@Composable
fun EntrySaveRow(
  state: EntryFormState,
  canSave: Boolean,
  saveDescription: String,
  onSave: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    WhenPill(choice = state.whenChoice, onChoice = { state.whenChoice = it }, modifier = Modifier.weight(1f))
    SaveCookie(
      onClick = onSave,
      label = stringResource(R.string.save),
      contentDescription = saveDescription,
      enabled = canSave,
    )
  }
}

@Composable
internal fun FormSection(
  title: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 6.dp),
    )
    content()
  }
}

@Composable
fun entryHint(
  kind: EntryKind,
  firstName: String,
): String =
  when (kind) {
    EntryKind.SAID -> stringResource(R.string.entry_hint_me)
    EntryKind.HEARD -> stringResource(R.string.entry_hint_person, firstName)
    EntryKind.HAPPENED -> stringResource(R.string.entry_hint_note)
  }

/**
 * Selector «Qui» (14d): tres formes (Jo en cercle, la persona en trèvol amb les inicials, Apunt en galeta) en un grup
 * de ràdios. Sense persona, la del mig és un trèvol neutre «Persona» que obre el selector de persones.
 */
@Composable
fun WhoSelector(
  state: EntryFormState,
  person: PersonEntity?,
  modifier: Modifier = Modifier,
  onPickPerson: (() -> Unit)? = null,
) {
  val name = person?.let { firstName(it.name) }
  val colors = Expressive.colors
  val palette = rememberPersonPalette(person?.color)
  val groupDescription = stringResource(R.string.entry_who_title)
  val onSelect = { kind: EntryKind ->
    if (kind == EntryKind.HEARD && person == null) {
      onPickPerson?.invoke()
    } else {
      state.kind = kind
      state.kindTouched = true
    }
  }
  Row(
    modifier = modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = groupDescription },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    EntryKind.entries.forEach { kind ->
      val option = Modifier.weight(1f)
      when (kind) {
        EntryKind.SAID ->
          WhoOption(
            selected = state.kind == kind,
            onClick = { onSelect(kind) },
            shape = ExpressiveShapes.Circle,
            containerColor = colors.ink,
            contentColor = colors.background,
            label = whoLabel(kind, name.orEmpty()),
            modifier = option,
            pulseTarget = ExpressiveShapes.Cookie9Sided,
          ) { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(36.dp)) }
        EntryKind.HEARD ->
          WhoOption(
            selected = state.kind == kind && person != null,
            onClick = { onSelect(kind) },
            shape = ExpressiveShapes.Clover4Leaf,
            containerColor = if (person != null) palette.avatar else colors.neutral,
            contentColor =
              if (person !=
                null
              ) {
                (if (isDarkTheme) palette.onFeatured else palette.accent)
              } else {
                colors.ink
              },
            label = name ?: stringResource(R.string.entry_who_person),
            modifier = option,
            enabled = person != null || onPickPerson != null,
          ) {
            if (person != null) {
              Text(initialOf(person.name), style = ExpressiveType.display(26.sp))
            } else {
              Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(36.dp))
            }
          }
        EntryKind.HAPPENED ->
          WhoOption(
            selected = state.kind == kind,
            onClick = { onSelect(kind) },
            shape = ExpressiveShapes.Cookie9Sided,
            containerColor = colors.neutral,
            contentColor = colors.ink,
            label = whoLabel(kind, name.orEmpty()),
            modifier = option,
          ) { Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(36.dp)) }
      }
    }
  }
}

/** Camp de text de 14d: fons de l'app, radi 32, mínim 150 dp i text de 22 sp (pes 500, interlineat 1,35). */
@Composable
fun EntryTextField(
  state: EntryFormState,
  placeholder: String,
  modifier: Modifier = Modifier,
  requestFocus: Boolean = false,
  /** Va dins del contenidor del camp, sota el text (p. ex. el botó d'enganxar). */
  footer: @Composable () -> Unit = {},
) {
  val colors = Expressive.colors
  FormTextField(
    value = state.text,
    onValueChange = { state.text = it },
    placeholder = placeholder,
    modifier = modifier,
    requestFocus = requestFocus,
    footer = footer,
    containerColor = colors.background,
    shape = RoundedCornerShape(32.dp),
    textStyle =
      MaterialTheme.typography.bodyLarge.copy(
        fontSize = 22.sp,
        fontWeight = FontWeight(500),
        lineHeight = 1.35.em,
        color = colors.ink,
      ),
    minHeight = 150.dp,
  )
}

/** Camp de text gran dels formularis (entrada i tasca), amb [footer] dins del contenidor. */
@Composable
fun FormTextField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  requestFocus: Boolean = false,
  footer: @Composable () -> Unit = {},
  containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
  shape: Shape = RoundedCornerShape(24.dp),
  textStyle: TextStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
  minHeight: Dp = 120.dp,
) {
  val focusRequester = remember { FocusRequester() }
  if (requestFocus) LaunchedEffect(Unit) { focusRequester.requestFocus() }
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = shape,
    color = containerColor,
  ) {
    Column {
      TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight).focusRequester(focusRequester),
        textStyle = textStyle,
        placeholder = { Text(placeholder, fontSize = textStyle.fontSize) },
        shape = shape,
        colors =
          TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
          ),
      )
      footer()
    }
  }
}

/** Els 5 grups, sempre en l'ordre fix: l'entrada es pot etiquetar amb qualsevol, tingui o no la persona entrades al grup. */
@Composable
fun ChannelChips(
  selected: ChannelType,
  onSelected: (ChannelType) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = rememberConversesHaptics()
  Row(
    modifier = modifier.horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    ChannelType.entries.forEach { channel ->
      val isSelected = channel == selected
      ExpressiveFilterChip(
        label = channelName(channel),
        selected = isSelected,
        onClick = {
          if (!isSelected) haptics.segmentTick()
          onSelected(channel)
        },
      )
    }
  }
}

/** Xip de 36 dp del camp «On»: triat amb `check` i `primaryContainer` (grups i canals propis). */
@Composable
internal fun SelectableChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  /** Icona quan no està triat (p. ex. `edit_calendar` a «Tria dia…»); triat, sempre `check`. */
  leadingIcon: ImageVector? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val isSelected = selected
  val icon = if (isSelected) Icons.Rounded.Check else leadingIcon
  FilterChip(
    selected = isSelected,
    onClick = onClick,
    modifier = modifier.height(36.dp),
    label = { Text(label) },
    leadingIcon =
      icon?.let {
        {
          Icon(
            it,
            contentDescription = null,
            modifier = Modifier.size(FilterChipDefaults.IconSize),
          )
        }
      },
    shape = RoundedCornerShape(12.dp),
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = scheme.primaryContainer,
        selectedLabelColor = scheme.onPrimaryContainer,
        selectedLeadingIconColor = scheme.onPrimaryContainer,
      ),
    border = if (isSelected) null else BorderStroke(1.dp, scheme.outlineVariant),
  )
}
