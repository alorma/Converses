package com.alorma.contactnotes.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.alorma.contactnotes.R
import com.alorma.contactnotes.data.ConversesRepository
import com.alorma.contactnotes.data.db.EntryEntity
import com.alorma.contactnotes.data.db.PersonEntity
import com.alorma.contactnotes.data.db.color
import com.alorma.contactnotes.data.db.shape
import com.alorma.contactnotes.data.tracking.EventTracker
import com.alorma.contactnotes.designsystem.components.Avatar
import com.alorma.contactnotes.designsystem.components.GroupedListDefaults
import com.alorma.contactnotes.designsystem.expressive.Expressive
import com.alorma.contactnotes.designsystem.expressive.ExpressiveType
import com.alorma.contactnotes.designsystem.expressive.PersonExpressiveTheme
import com.alorma.contactnotes.designsystem.expressive.WideTitle
import com.alorma.contactnotes.designsystem.expressive.rememberPersonPalette
import com.alorma.contactnotes.shared.ChannelType
import com.alorma.contactnotes.shared.EntryKind
import com.alorma.contactnotes.shared.initialsOf
import com.alorma.contactnotes.ui.navigation.currentWindowIsShort
import com.alorma.contactnotes.ui.navigation.isOnlyUrl
import com.alorma.contactnotes.ui.tracking.Actions
import com.alorma.contactnotes.ui.tracking.EntryMode
import com.alorma.contactnotes.ui.tracking.rememberActionTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

data class QuickNoteUiState(
  val people: List<PersonEntity> = emptyList(),
  val selected: PersonEntity? = null,
  /** Persona protegida triada que encara no s'ha autenticat; no es tria fins que es desbloqueja. */
  val pending: PersonEntity? = null,
  /** Grup i canal propi de l'última entrada de la persona triada, per defecte a «On». */
  val lastChannel: EntryChannel? = null,
  /** `false` only before the first emission of [people]; an empty list is not «no people» until then. */
  val loaded: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class QuickNoteViewModel(
  initialPersonId: Long,
  private val repository: ConversesRepository,
  private val selectionBridge: PersonSelectionBridge,
  private val tracker: EventTracker,
) : ViewModel() {
  private val selectedId = MutableStateFlow<Long?>(null)
  private val pendingId = MutableStateFlow<Long?>(null)
  private val unlocked = MutableStateFlow<Set<Long>>(emptySet())
  private var saving = false

  init {
    if (initialPersonId > 0) request(initialPersonId)
    viewModelScope.launch {
      selectionBridge.picked.collect { pick ->
        if (pick != null) {
          // Una protegida creada ara ja s'ha autenticat a l'editor: no es demana una segona vegada
          if (pick.authenticated) unlocked.update { it + pick.personId }
          request(pick.personId)
          selectionBridge.clear()
        }
      }
    }
  }

  private val people = repository.observePeople().map { items -> items.map { it.person } }

  val uiState: StateFlow<QuickNoteUiState> =
    combine(people, selectedId, pendingId, unlocked) { people, id, pending, unlocked ->
      val selected = people.firstOrNull { it.id == id }?.takeIf { !it.isProtected || it.id in unlocked }
      Triple(people, selected, people.firstOrNull { it.id == pending })
    }.flatMapLatest { (people, selected, pending) ->
      if (selected == null) {
        flowOf(QuickNoteUiState(people = people, pending = pending))
      } else {
        repository.observeTimeline(selected.id).map { it.firstOrNull()?.let(EntryChannel::of) }.map { last ->
          QuickNoteUiState(people = people, selected = selected, pending = pending, lastChannel = last)
        }
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickNoteUiState(loaded = false))

  /** Una protegida queda pendent d'autenticar; la resta es tria a l'acte. */
  fun select(person: PersonEntity) {
    if (person.isProtected && person.id !in unlocked.value) {
      pendingId.value = person.id
    } else {
      selectedId.value = person.id
      pendingId.value = null
    }
  }

  private fun request(id: Long) {
    viewModelScope.launch { repository.observePerson(id).first()?.let(::select) }
  }

  /** L'autenticació ha anat bé: la persona protegida passa a ser la triada. */
  fun unlock(personId: Long) {
    unlocked.update { it + personId }
    selectedId.value = personId
    pendingId.value = null
  }

  /** L'autenticació s'ha cancel·lat o ha fallat: la selecció es queda com estava. */
  fun cancelPending() {
    pendingId.value = null
  }

  fun save(
    personId: Long,
    kind: EntryKind,
    channel: EntryChannel,
    text: String,
    occurredAt: Long?,
    onSaved: () -> Unit,
  ) {
    // «Desa» es pot tornar a tocar mentre s'escriu i mentre la pantalla marxa: l'entrada es desa un sol cop
    if (saving) return
    saving = true
    viewModelScope.launch {
      repository.addEntry(
        EntryEntity(
          personId = personId,
          kind = kind,
          channelType = channel.group,
          customChannelId = channel.customChannelId,
          text = text,
          occurredAt = occurredAt ?: System.currentTimeMillis(),
        ),
      )
      tracker.trackAction(Actions.EntrySaved(EntryMode.QUICK, kind, channel))
      onSaved()
    }
  }
}

/**
 * Default «Qui» of an imported text: a lone link is a note (`HAPPENED`); otherwise it is what the person
 * said (`HEARD`) once one is picked, and `SAID` before that (`HEARD` is disabled without a person).
 */
fun importedKind(
  text: String,
  hasPerson: Boolean,
): EntryKind =
  when {
    isOnlyUrl(text) -> EntryKind.HAPPENED
    hasPerson -> EntryKind.HEARD
    else -> EntryKind.SAID
  }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickNoteScreen(
  personId: Long,
  onClose: () -> Unit,
  onOpenPro: () -> Unit = {},
  onNewPerson: () -> Unit,
  sharedText: String? = null,
  viewModel: QuickNoteViewModel = koinViewModel(parameters = { parametersOf(personId) }),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val trackAction = rememberActionTracker()
  val form =
    rememberEntryFormState(
      initialKind = sharedText?.let { importedKind(it, hasPerson = false) } ?: EntryKind.SAID,
      initialText = sharedText.orEmpty(),
    )
  SecureWhile(state.selected?.isProtected == true || state.pending != null)
  PendingPersonUnlock(state.pending, onUnlock = viewModel::unlock, onCancel = viewModel::cancelPending)

  QuickNoteContent(
    state = state,
    form = form,
    importedText = sharedText,
    onClose = onClose,
    onSelectPerson = viewModel::select,
    customChannels = rememberCustomChannelsUi(),
    onOpenPro = onOpenPro,
    onNewPerson = onNewPerson,
    onPickerOpened = { trackAction(Actions.PersonPickerOpened()) },
    onSave = { person, channel ->
      viewModel.save(person.id, form.kind, channel, form.text.trim(), form.occurredAt, onClose)
    },
    shortWindow = currentWindowIsShort(),
    typing = WindowInsets.isImeVisible,
  )
}

@Composable
fun QuickNoteContent(
  state: QuickNoteUiState,
  form: EntryFormState,
  onClose: () -> Unit,
  onSelectPerson: (PersonEntity) -> Unit,
  onNewPerson: () -> Unit,
  onSave: (person: PersonEntity, channel: EntryChannel) -> Unit,
  importedText: String? = null,
  customChannels: CustomChannelsUi = CustomChannelsUi(),
  onOpenPro: () -> Unit = {},
  onPickerOpened: () -> Unit = {},
  /** Finestra baixa: el títol va a la barra i la fila de «Desa» es desplaça amb el formulari, per deixar lloc al text. */
  shortWindow: Boolean = false,
  /** Teclat obert: en una finestra baixa la barra s'amaga, perquè si no taparia el que s'escriu. */
  typing: Boolean = false,
) {
  val selected = state.selected
  val channel =
    form.channel ?: customChannels.defaultFor(state.lastChannel) ?: EntryChannel(ChannelType.entries.first())
  var showSheet by rememberSaveable { mutableStateOf(false) }
  // El xip «Persona» obre el mateix selector; en triar-ne una, el xip queda seleccionat
  var pickedFromChip by rememberSaveable { mutableStateOf(false) }

  // Sense persones el selector estaria buit: es passa directe a crear-ne una (però no mentre encara es carreguen)
  val noPeople = state.loaded && state.people.isEmpty()
  val openPicker = {
    if (noPeople) {
      onNewPerson()
    } else if (state.loaded) {
      showSheet = true
      onPickerOpened()
    }
  }

  // Quan la persona arriba (triada, creada o desbloquejada) després d'haver tocat el xip, el xip es marca
  LaunchedEffect(selected?.id) {
    if (pickedFromChip && selected != null) {
      form.kind = EntryKind.HEARD
      // L'ha triat l'usuari: el valor per defecte d'un text importat (aquí sota) no l'ha de canviar
      form.kindTouched = true
      pickedFromChip = false
    }
  }

  // Importat d'una altra app: en triar persona, «Qui» passa a la persona si l'usuari no l'havia tocat
  LaunchedEffect(selected?.id) {
    if (importedText != null && selected != null && !form.kindTouched) {
      form.kind = importedKind(importedText, hasPerson = true)
    }
  }

  PersonExpressiveTheme(selected?.color) {
    val palette = rememberPersonPalette(selected?.color)
    val title: @Composable (Modifier) -> Unit = { modifier ->
      WideTitle(
        text = stringResource(R.string.quick_note),
        modifier = modifier,
        color = Expressive.colors.ink,
        maxSize = if (shortWindow) 24.sp else 38.sp,
        minSize = if (shortWindow) 18.sp else 28.sp,
        maxLines = if (shortWindow) 1 else 2,
      )
    }
    val saveRow: @Composable (Modifier) -> Unit = { modifier ->
      EntrySaveRow(
        state = form,
        canSave = form.canSave && selected != null,
        saveDescription = stringResource(R.string.save),
        onSave = { if (selected != null) onSave(selected, channel) },
        modifier = modifier,
      )
    }
    Scaffold(
      containerColor = palette.detailBackground,
      contentColor = MaterialTheme.colorScheme.onSurface,
      contentWindowInsets = WindowInsets.navigationBars,
      topBar = topBar@{
        if (shortWindow && typing) return@topBar
        Column {
          TopAppBar(
            title = { if (shortWindow) title(Modifier.padding(start = 8.dp)) },
            navigationIcon = {
              FilledIconButton(
                onClick = onClose,
                modifier = Modifier.padding(start = 8.dp).size(48.dp),
                colors =
                  IconButtonDefaults.filledIconButtonColors(
                    containerColor = Expressive.colors.neutral,
                    contentColor = Expressive.colors.ink,
                  ),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
          if (!shortWindow) title(Modifier.padding(horizontal = 20.dp))
        }
      },
    ) { padding ->
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
            .imePadding(),
      ) {
        Column(
          modifier =
            Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState())
              .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        ) {
          EntryForm(
            state = form,
            person = selected,
            channel = channel,
            onChannelChange = { form.channel = it },
            customChannels = customChannels,
            onOpenPro = onOpenPro,
            onPickPerson = {
              pickedFromChip = true
              openPicker()
            },
            textFooter = { PasteButton(onPasted = { form.text = pasteInto(form.text, it) }, expressive = true) },
            header = {
              WithWhomRow(
                selected = selected,
                noPeople = noPeople,
                onClick = {
                  pickedFromChip = false
                  openPicker()
                },
              )
            },
          )
          if (shortWindow) saveRow(Modifier.padding(top = 16.dp, bottom = 4.dp))
        }
        if (!shortWindow) saveRow(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
      }
    }
    if (showSheet) {
      PersonPickerSheet(
        people = state.people,
        selectedId = selected?.id,
        onSelect = {
          onSelectPerson(it)
          showSheet = false
        },
        onNewPerson = {
          showSheet = false
          onNewPerson()
        },
        onDismiss = {
          pickedFromChip = false
          showSheet = false
        },
      )
    }
  }
}

/** Targeta «Amb qui» (nota ràpida i tasca): obre el selector de persones. */
@Composable
internal fun PersonPicker(
  selected: PersonEntity?,
  noPeople: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.extraLarge,
    color = GroupedListDefaults.containerColor,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (selected != null) {
        Avatar(initialsOf(selected.name), selected.shape, selected.color, size = 44.dp, locked = selected.isProtected)
      } else {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.Rounded.PersonOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.quick_with_whom).uppercase(),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = selected?.name ?: stringResource(if (noPeople) R.string.create_first_person else R.string.pick_person),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (selected == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
        )
      }
      Icon(Icons.Rounded.UnfoldMore, contentDescription = null)
    }
  }
}

/**
 * Fila «AMB QUI» de la nota ràpida (14d): 64 dp, radi 32, amb l'avatar de la persona (o un cercle amb `person_add`),
 * el nom i `unfold_more`. Obre el selector de persones. `PersonPicker` es queda per a les tasques.
 */
@Composable
internal fun WithWhomRow(
  selected: PersonEntity?,
  noPeople: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = Expressive.colors
  val palette = rememberPersonPalette(selected?.color)
  Surface(
    onClick = onClick,
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(32.dp),
    color = palette.surface,
    contentColor = colors.ink,
  ) {
    Row(
      modifier = Modifier.heightIn(min = 64.dp).padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (selected != null) {
        Avatar(initialsOf(selected.name), selected.shape, selected.color, size = 48.dp, locked = selected.isProtected)
      } else {
        Surface(shape = CircleShape, color = colors.background, modifier = Modifier.size(48.dp)) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(24.dp))
          }
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.quick_with_whom).uppercase(),
          style = ExpressiveType.overline,
          color = if (selected != null) palette.accent else colors.inkSecondary,
        )
        Text(
          text = selected?.name ?: stringResource(if (noPeople) R.string.create_first_person else R.string.pick_person),
          fontSize = 17.sp,
          fontWeight = FontWeight(800),
          color = if (selected != null) colors.ink else colors.inkSecondary,
        )
      }
      Icon(Icons.Rounded.UnfoldMore, contentDescription = null, tint = colors.inkSecondary)
    }
  }
}
