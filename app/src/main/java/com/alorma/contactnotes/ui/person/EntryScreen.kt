package com.alorma.contactnotes.ui.person

import android.content.ClipData
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.contactnotes.R
import com.alorma.contactnotes.data.db.EntryEntity
import com.alorma.contactnotes.data.db.PersonEntity
import com.alorma.contactnotes.data.db.color
import com.alorma.contactnotes.data.settings.SecureWindow
import com.alorma.contactnotes.designsystem.components.TimelineMarker
import com.alorma.contactnotes.designsystem.components.TimelineMarkerStyle
import com.alorma.contactnotes.designsystem.components.rememberConversesHaptics
import com.alorma.contactnotes.designsystem.expressive.EntryActionGrid
import com.alorma.contactnotes.designsystem.expressive.EntryGridAction
import com.alorma.contactnotes.designsystem.expressive.EntryInfoTile
import com.alorma.contactnotes.designsystem.expressive.ExpressiveType
import com.alorma.contactnotes.designsystem.expressive.PersonExpressiveTheme
import com.alorma.contactnotes.designsystem.expressive.rememberPersonPalette
import com.alorma.contactnotes.shared.EntryKind
import com.alorma.contactnotes.ui.entry.NewEntrySheet
import com.alorma.contactnotes.ui.paywall.ProBenefit
import com.alorma.contactnotes.ui.people.featuredTimeAt
import com.alorma.contactnotes.ui.tracking.Actions
import com.alorma.contactnotes.ui.tracking.EntryMode
import com.alorma.contactnotes.ui.tracking.rememberActionTracker
import java.time.Instant
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Quin diàleg de l'entrada està obert. */
private enum class EntryDialog { None, Edit, Move, ConfirmDeleteDay }

/**
 * Pantalla de l'entrada (14c) amb el seu estat: la instància de [PersonDetailViewModel] és pròpia d'aquesta ruta.
 * Esborrar, moure i esborrar el dia no fan `pop` a mà: en desaparèixer l'entrada de la persona, la pantalla torna sola.
 */
@Composable
fun EntryDetailRoute(
  personId: Long,
  entryId: Long,
  onBack: () -> Unit,
  /** L.entrada ja no existeix: treu aquesta ruta concreta de la pila, mai una altra que hi hagi a sobre. */
  onEntryGone: () -> Unit,
  onOpenPro: (ProBenefit) -> Unit,
  onPersonGone: () -> Unit,
  inPane: Boolean = false,
  viewModel: PersonDetailViewModel = koinViewModel(key = "entry-$personId", parameters = { parametersOf(personId) }),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val otherPeople by viewModel.otherPeople.collectAsStateWithLifecycle()
  val trackAction = rememberActionTracker()
  val undoBridge: EntryUndoBridge = koinInject()

  val livePerson = state.person
  val liveEntry = state.entries.firstOrNull { it.id == entryId }
  val currentOnEntryGone by rememberUpdatedState(onEntryGone)
  val currentOnPersonGone by rememberUpdatedState(onPersonGone)
  val personGone = !state.isLoading && livePerson == null
  val entryGone = !state.isLoading && livePerson != null && liveEntry == null

  // En esborrar-la o moure-la, l'entrada es continua dibuixant mentre dura l'animació de sortida
  val lastShown = remember { mutableStateOf<Pair<PersonEntity, EntryEntity>?>(null) }
  val live = if (livePerson != null && liveEntry != null) livePerson to liveEntry else null
  SideEffect { if (live != null) lastShown.value = live }
  val shown = live ?: lastShown.value
  val person = shown?.first
  val entry = shown?.second

  // De la persona que es dibuixa: si l'acaben d'esborrar, segueix protegida fins que la pantalla marxa
  val secureWindow: SecureWindow = koinInject()
  val secure = livePerson?.isProtected == true || person?.isProtected == true
  DisposableEffect(secure) {
    if (secure) secureWindow.acquire()
    onDispose { if (secure) secureWindow.release() }
  }

  LaunchedEffect(personGone) { if (personGone) currentOnPersonGone() }
  LaunchedEffect(entryGone) { if (entryGone) currentOnEntryGone() }

  // Només la primera vegada, no en girar la pantalla
  var tracked by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    if (!tracked) {
      tracked = true
      trackAction(Actions.EntryMenuOpened())
    }
  }

  var dialog by rememberSaveable { mutableStateOf(EntryDialog.None) }
  // `null` mentre es compta: el botó no surt desactivat per no saber-ho encara
  var dayCount by remember { mutableStateOf<Int?>(null) }
  // Un segon toc no repeteix l.acció: l.entrada ja se.n va
  var busy by remember { mutableStateOf(false) }
  LaunchedEffect(entry) { entry?.let { dayCount = viewModel.countDay(it) } }
  val clipboard = LocalClipboard.current
  val haptics = rememberConversesHaptics()
  val scope = rememberCoroutineScope()
  val now = remember { Instant.now() }

  if (person == null || entry == null) {
    // Encara carrega: només el fons, sense el text de «Tria una persona»
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    return
  }
  val customChannelName = entry.customChannelId?.let(state.customChannelNames::get)

  PersonExpressiveTheme(person.color) {
    EntryScreen(
      person = person,
      entry = entry,
      customChannelName = customChannelName,
      dayCount = dayCount,
      now = now,
      inPane = inPane,
      onBack = onBack,
      onEdit = {
        dialog = EntryDialog.Edit
        trackAction(Actions.EntrySheetOpened(EntryMode.EDIT))
      },
      onCopy = {
        haptics.confirm()
        trackAction(Actions.EntryCopied())
        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(person.name, entry.text))) }
      },
      onMove = { dialog = EntryDialog.Move },
      onDeleteDay = { dialog = EntryDialog.ConfirmDeleteDay },
      onDelete = {
        if (!busy) {
          busy = true
          haptics.confirm()
          viewModel.deleteEntry(entry)
          undoBridge.post(entry)
        }
      },
    )

    when (dialog) {
      EntryDialog.Edit ->
        NewEntrySheet(
          person = person,
          defaultChannel = null,
          initial = entry,
          onDismiss = { dialog = EntryDialog.None },
          onOpenPro = { onOpenPro(ProBenefit.Channels) },
          onSave = { kind, channel, text, at ->
            viewModel.updateEntry(entry, kind, channel, text, at)
            dialog = EntryDialog.None
          },
        )
      EntryDialog.Move ->
        MoveEntryDialog(
          people = otherPeople,
          onDismiss = { dialog = EntryDialog.None },
          onSelect = {
            if (!busy) {
              busy = true
              haptics.confirm()
              viewModel.moveEntry(entry, it.id)
            }
            dialog = EntryDialog.None
          },
        )
      EntryDialog.ConfirmDeleteDay ->
        dayCount?.let { count ->
          ConfirmDeleteDialog(
            title = stringResource(R.string.delete_day_title),
            text =
              pluralStringResource(
                R.plurals.entry_delete_day_summary,
                count,
                count,
                channelName(entry.channelType),
              ),
            onDismiss = { dialog = EntryDialog.None },
            onConfirm = {
              if (!busy) {
                busy = true
                viewModel.deleteDay(entry)
              }
              dialog = EntryDialog.None
            },
          )
        }
      EntryDialog.None -> Unit
    }
  }
}

/** Pantalla de l'entrada (14c), sense estat: per a les previsualitzacions i les captures. */
@Composable
fun EntryScreen(
  person: PersonEntity,
  entry: EntryEntity,
  customChannelName: String?,
  dayCount: Int?,
  now: Instant,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onCopy: () -> Unit,
  onMove: () -> Unit,
  onDeleteDay: () -> Unit,
  onDelete: () -> Unit,
  /** Panell de detall d.una pantalla gran: les accions van en una sola fila compacta. */
  inPane: Boolean = false,
) {
  val palette = rememberPersonPalette(person.color)
  val locale = LocalConfiguration.current.locales[0]
  val backDescription = stringResource(R.string.entry_back_to_person, person.name)
  Scaffold(
    containerColor = palette.detailBackground,
    contentColor = MaterialTheme.colorScheme.onSurface,
    topBar = {
      TopAppBar(
        title = {
          TextButton(
            onClick = onBack,
            modifier = Modifier.semantics { contentDescription = backDescription },
          ) {
            Text(
              text = person.name.uppercase(locale),
              style = ExpressiveType.overline,
              color = palette.accent,
              maxLines = 1,
            )
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.accent)
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
          ),
      )
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      // Només aquesta part fa scroll: les accions es queden fixes a baix
      Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
      ) {
        EntryWhoRow(person = person, kind = entry.kind)
        Text(
          text = entry.text,
          style = ExpressiveType.quote(32.sp),
          color = palette.accent,
          modifier = Modifier.fillMaxWidth(),
        )
        val timeAt = formatTime(entry.occurredAt)
        val justNow = stringResource(R.string.featured_just_now)
        val relative =
          remember(entry.occurredAt, now, justNow) {
            val at = featuredTimeAt(entry.occurredAt, now.toEpochMilli()) ?: return@remember justNow
            DateUtils
              .getRelativeTimeSpanString(
                at,
                now.toEpochMilli(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE,
              ).toString()
          }
        Row(
          modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          EntryInfoTile(
            overline = stringResource(R.string.entry_when_title).uppercase(locale),
            value = relative,
            supporting = stringResource(R.string.entry_day_at, dayLabel(entryDate(entry.occurredAt)), timeAt),
            palette = palette,
            modifier = Modifier.weight(3f).fillMaxHeight(),
          )
          EntryInfoTile(
            overline = stringResource(R.string.entry_where_title).uppercase(locale),
            value = channelName(entry.channelType),
            supporting = customChannelName,
            palette = palette,
            modifier = Modifier.weight(2f).fillMaxHeight(),
          )
        }
      }
      EntryActionGrid(
        primaryIcon = Icons.Rounded.Edit,
        primaryLabel = stringResource(R.string.entry_edit),
        onPrimary = onEdit,
        actions =
          listOf(
            EntryGridAction(Icons.Rounded.ContentCopy, stringResource(R.string.entry_copy), onClick = onCopy),
            EntryGridAction(Icons.Rounded.SwapHoriz, stringResource(R.string.entry_move), onClick = onMove),
            EntryGridAction(
              icon = Icons.Rounded.DeleteSweep,
              description = stringResource(R.string.entry_delete_day),
              enabled = dayCount == null || dayCount > 1,
              onClick = onDeleteDay,
            ),
            EntryGridAction(Icons.Rounded.Delete, stringResource(R.string.entry_delete), onClick = onDelete),
          ),
        palette = palette,
        compact = inPane,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
      )
    }
  }
}

/** Qui parla: l'avatar de la persona, el cercle de «Jo» o el marcador d'apunt, amb la frase. */
@Composable
private fun EntryWhoRow(
  person: PersonEntity,
  kind: EntryKind,
) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
      when (kind) {
        EntryKind.HEARD -> PersonInitialAvatar(person, 40.dp)
        EntryKind.SAID -> TimelineMarker(Icons.Rounded.Person, TimelineMarkerStyle.Filled)
        EntryKind.HAPPENED -> TimelineMarker(Icons.Rounded.EditNote, TimelineMarkerStyle.Outlined)
      }
    }
    Text(
      text =
        when (kind) {
          EntryKind.HEARD -> stringResource(R.string.entry_who_heard, firstName(person.name))
          EntryKind.SAID -> stringResource(R.string.entry_who_said)
          EntryKind.HAPPENED -> stringResource(R.string.entry_who_note)
        },
      style = MaterialTheme.typography.titleMedium,
    )
  }
}
