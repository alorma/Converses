package com.alorma.contactnotes.ui.person

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.contactnotes.R
import com.alorma.contactnotes.data.db.EntryEntity
import com.alorma.contactnotes.data.db.PersonEntity
import com.alorma.contactnotes.data.db.PinnedFactEntity
import com.alorma.contactnotes.data.db.TaskEntity
import com.alorma.contactnotes.data.db.color
import com.alorma.contactnotes.data.db.shape
import com.alorma.contactnotes.data.pro.rememberIsPro
import com.alorma.contactnotes.data.settings.SecureWindow
import com.alorma.contactnotes.designsystem.components.Avatar
import com.alorma.contactnotes.designsystem.components.ConversesMenuItem
import com.alorma.contactnotes.designsystem.components.DashedHintRow
import com.alorma.contactnotes.designsystem.components.EmptyState
import com.alorma.contactnotes.designsystem.components.ProBadge
import com.alorma.contactnotes.designsystem.components.rememberConversesHaptics
import com.alorma.contactnotes.designsystem.expressive.BubbleStyle
import com.alorma.contactnotes.designsystem.expressive.ChannelPill
import com.alorma.contactnotes.designsystem.expressive.CountTile
import com.alorma.contactnotes.designsystem.expressive.CountTiles
import com.alorma.contactnotes.designsystem.expressive.ExpressiveShapes
import com.alorma.contactnotes.designsystem.expressive.ExpressiveType
import com.alorma.contactnotes.designsystem.expressive.FactLine
import com.alorma.contactnotes.designsystem.expressive.FactsLine
import com.alorma.contactnotes.designsystem.expressive.GroupHeader
import com.alorma.contactnotes.designsystem.expressive.PersonExpressiveTheme
import com.alorma.contactnotes.designsystem.expressive.PersonPalette
import com.alorma.contactnotes.designsystem.expressive.ShapeButton
import com.alorma.contactnotes.designsystem.expressive.ShapeFab
import com.alorma.contactnotes.designsystem.expressive.TimelineBubble
import com.alorma.contactnotes.designsystem.expressive.WideTitle
import com.alorma.contactnotes.designsystem.expressive.rememberPersonPalette
import com.alorma.contactnotes.designsystem.expressive.rememberReduceMotion
import com.alorma.contactnotes.designsystem.theme.SectionTitleStyle
import com.alorma.contactnotes.shared.ChannelType
import com.alorma.contactnotes.shared.EntryKind
import com.alorma.contactnotes.shared.initialsOf
import com.alorma.contactnotes.ui.edit.EditFocus
import com.alorma.contactnotes.ui.entry.EntryChannel
import com.alorma.contactnotes.ui.entry.NewEntrySheet
import com.alorma.contactnotes.ui.navigation.EmptyDetailPane
import com.alorma.contactnotes.ui.paywall.ProBenefit
import com.alorma.contactnotes.ui.people.hiddenInPlaceholder
import com.alorma.contactnotes.ui.task.TasksSection
import com.alorma.contactnotes.ui.tracking.Actions
import com.alorma.contactnotes.ui.tracking.EntryMode
import com.alorma.contactnotes.ui.tracking.rememberActionTracker
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ScreenMargin = 16.dp
private const val UndoWindowMillis = 5_000L

private sealed interface TimelineItem {
  data class Day(
    val date: LocalDate,
    val count: Int,
  ) : TimelineItem

  data class Entry(
    val entry: EntryEntity,
  ) : TimelineItem
}

private fun List<EntryEntity>.toTimelineItems(): List<TimelineItem> {
  val counts = groupingBy { entryDate(it.occurredAt) }.eachCount()
  return buildList {
    var currentDay: LocalDate? = null
    for (entry in this@toTimelineItems) {
      val day = entryDate(entry.occurredAt)
      if (day != currentDay) {
        currentDay = day
        add(TimelineItem.Day(day, counts.getValue(day)))
      }
      add(TimelineItem.Entry(entry))
    }
  }
}

/** Quina acció d'una entrada està oberta. */
private enum class EntryAction { None, Menu, Edit, Move, ConfirmDeleteDay }

@Composable
fun PersonDetailRoute(
  personId: Long,
  onBack: () -> Unit,
  onEdit: (EditFocus?) -> Unit,
  onOpenPro: (ProBenefit) -> Unit = {},
  openNewEntry: Boolean = false,
  onNewTask: () -> Unit = {},
  onOpenTask: (TaskEntity) -> Unit = {},
  /** Pantalla gran: és el panell de detall al costat del llistat, sense fletxa enrere. */
  inPane: Boolean = false,
  /** La persona ja no existeix (esborrada aquí o des d'un altre dispositiu): cal treure-la de la navegació. */
  onPersonGone: () -> Unit = onBack,
  /** És el panell que fa de buit a pantalla gran: si la persona és protegida o arxivada, no en mostra res. */
  placeholder: Boolean = false,
  // La clau: sense ella, un panell que passa a una altra persona reaprofitaria el ViewModel de l'anterior
  viewModel: PersonDetailViewModel = koinViewModel(key = "person-$personId", parameters = { parametersOf(personId) }),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  // Sense això la pantalla es quedaria en blanc (més avall, `state.person ?: return`)
  val currentOnPersonGone by rememberUpdatedState(onPersonGone)
  val gone = !state.isLoading && state.person == null
  LaunchedEffect(gone) {
    if (gone) currentOnPersonGone()
  }
  val otherPeople by viewModel.otherPeople.collectAsStateWithLifecycle()
  val trackAction = rememberActionTracker()

  val secureWindow: SecureWindow = koinInject()
  val secure = state.person?.isProtected == true
  DisposableEffect(secure) {
    if (secure) secureWindow.acquire()
    onDispose { if (secure) secureWindow.release() }
  }

  val person = state.person ?: return
  if (placeholder && person.hiddenInPlaceholder()) {
    EmptyDetailPane()
    return
  }
  // Desat: s'obre una sola vegada encara que es giri la pantalla o es torni d'una altra
  var showNewEntry by rememberSaveable { mutableStateOf(openNewEntry) }
  // Quan s'obre des de l'entrada fantasma, ve amb el «Qui» triat i el focus al text
  var newEntryKind by rememberSaveable { mutableStateOf(EntryKind.SAID) }
  var newEntryFocus by rememberSaveable { mutableStateOf(false) }
  var actionEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
  var action by rememberSaveable { mutableStateOf(EntryAction.None) }
  // Sense acció oberta (el cas habitual) no cal recórrer tota la llista a cada recomposició
  val actionEntry = actionEntryId?.let { id -> state.entries.firstOrNull { it.id == id } }
  val clipboard = LocalClipboard.current
  val haptics = rememberConversesHaptics()
  val scope = androidx.compose.runtime.rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val deletedMessage = stringResource(R.string.entry_deleted)
  val undoLabel = stringResource(R.string.undo)
  val taskDoneMessage = stringResource(R.string.task_marked_done)
  val isPro = rememberIsPro()
  var dayCount by remember { mutableIntStateOf(0) }
  LaunchedEffect(actionEntry?.id) { actionEntry?.let { dayCount = viewModel.countDay(it) } }

  fun closeAction() {
    action = EntryAction.None
    actionEntryId = null
  }

  // Snackbar amb «Desfés» durant [UndoWindowMillis]; [onUndo] si l'usuari el toca
  fun showUndo(
    message: String,
    onUndo: () -> Unit,
  ) {
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      val timeout =
        launch {
          delay(UndoWindowMillis)
          snackbarHostState.currentSnackbarData?.dismiss()
        }
      val result =
        snackbarHostState.showSnackbar(
          message = message,
          actionLabel = undoLabel,
          duration = SnackbarDuration.Indefinite,
        )
      timeout.cancel()
      if (result == SnackbarResult.ActionPerformed) onUndo()
    }
  }

  PersonExpressiveTheme(person.color) {
    PersonDetailScreen(
      state = state,
      onBack = onBack,
      onKindToggled = viewModel::onKindToggled,
      onNewEntry = {
        newEntryKind = EntryKind.SAID
        newEntryFocus = false
        showNewEntry = true
        trackAction(Actions.EntrySheetOpened(EntryMode.NEW))
      },
      onNewEntryAs = { kind ->
        newEntryKind = kind
        newEntryFocus = true
        showNewEntry = true
        trackAction(Actions.EntrySheetOpened(EntryMode.NEW_AS))
      },
      onEditFocus = { onEdit(it) },
      onEntryMenu = { entry ->
        actionEntryId = entry.id
        action = EntryAction.Menu
        trackAction(Actions.EntryMenuOpened())
      },
      onEditPerson = { onEdit(null) },
      onExport = {
        viewModel.export()
      },
      onToggleArchived = {
        haptics.confirm()
        viewModel.setArchived(!person.archived) { if (!person.archived) onBack() }
      },
      isPro = isPro,
      onNewTask = {
        if (isPro) onNewTask() else onOpenPro(ProBenefit.FollowUps)
      },
      onOpenTask = onOpenTask,
      onTaskDone = { task ->
        haptics.confirm()
        viewModel.markTaskDone(task)
        showUndo(taskDoneMessage) { viewModel.reopenTask(task, fromUndo = true) }
      },
      onTaskReopen = { viewModel.reopenTask(it) },
      snackbarHostState = snackbarHostState,
      inPane = inPane,
    )

    if (showNewEntry) {
      NewEntrySheet(
        person = person,
        defaultChannel = state.entries.firstOrNull()?.let(EntryChannel::of),
        initialKind = newEntryKind,
        focusText = newEntryFocus,
        onDismiss = { showNewEntry = false },
        onOpenPro = { onOpenPro(ProBenefit.Channels) },
        onSave = { kind, channel, text, at ->
          viewModel.addEntry(kind, channel, text, at, if (newEntryFocus) EntryMode.NEW_AS else EntryMode.NEW)
          showNewEntry = false
        },
      )
    }

    if (actionEntry != null) {
      when (action) {
        EntryAction.Menu ->
          EntryActionsSheet(
            entry = actionEntry,
            firstName = firstName(person.name),
            channel = entryChannelName(actionEntry, state.customChannelNames),
            dayCount = dayCount,
            onDismiss = ::closeAction,
            onEdit = {
              action = EntryAction.Edit
              trackAction(Actions.EntrySheetOpened(EntryMode.EDIT))
            },
            onCopy = {
              haptics.confirm()
              trackAction(Actions.EntryCopied())
              scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(person.name, actionEntry.text))) }
              closeAction()
            },
            onMove = { action = EntryAction.Move },
            onDelete = {
              val deleted = actionEntry
              haptics.confirm()
              viewModel.deleteEntry(deleted)
              closeAction()
              showUndo(deletedMessage) { viewModel.restoreEntry(deleted) }
            },
            onDeleteDay = { action = EntryAction.ConfirmDeleteDay },
          )
        EntryAction.Edit ->
          NewEntrySheet(
            person = person,
            defaultChannel = null,
            initial = actionEntry,
            onDismiss = ::closeAction,
            onOpenPro = { onOpenPro(ProBenefit.Channels) },
            onSave = { kind, channel, text, at ->
              viewModel.updateEntry(actionEntry, kind, channel, text, at)
              closeAction()
            },
          )
        EntryAction.Move ->
          MoveEntryDialog(
            people = otherPeople,
            onDismiss = ::closeAction,
            onSelect = {
              haptics.confirm()
              viewModel.moveEntry(actionEntry, it.id)
              closeAction()
            },
          )
        EntryAction.ConfirmDeleteDay ->
          ConfirmDeleteDialog(
            title = stringResource(R.string.delete_day_title),
            text =
              pluralStringResource(
                R.plurals.entry_delete_day_summary,
                dayCount,
                dayCount,
                channelName(actionEntry.channelType),
              ),
            onDismiss = ::closeAction,
            onConfirm = {
              viewModel.deleteDay(actionEntry)
              closeAction()
            },
          )
        EntryAction.None -> Unit
      }
    }
  }
}

@Composable
fun PersonDetailScreen(
  state: PersonDetailUiState,
  onBack: () -> Unit,
  onKindToggled: (EntryKind) -> Unit,
  onNewEntry: () -> Unit,
  onNewEntryAs: (EntryKind) -> Unit,
  onEditFocus: (EditFocus) -> Unit,
  onEntryMenu: (EntryEntity) -> Unit,
  onEditPerson: () -> Unit,
  onExport: () -> Unit,
  onToggleArchived: () -> Unit,
  snackbarHostState: SnackbarHostState,
  isPro: Boolean = false,
  onNewTask: () -> Unit = {},
  onOpenTask: (TaskEntity) -> Unit = {},
  onTaskDone: (TaskEntity) -> Unit = {},
  onTaskReopen: (TaskEntity) -> Unit = {},
  today: LocalDate = LocalDate.now(),
  inPane: Boolean = false,
) {
  val person = state.person
  var factsExpanded by rememberSaveable { mutableStateOf(false) }
  var menuExpanded by remember { mutableStateOf(false) }
  val palette = rememberPersonPalette(person?.color)
  val listState = rememberLazyListState()
  // «Nova entrada» surt com a FAB quan la fila d'accions ja no es veu
  val showFab by remember {
    derivedStateOf { listState.firstVisibleItemIndex > ActionsItemIndex }
  }
  val reduceMotion = rememberReduceMotion()
  BoxWithConstraints {
    // Panell de detall ample (tauleta horitzontal): dues columnes. Es decideix per l'amplada del panell, no de la
    // finestra: a 840 dp el panell encara és massa estret per a dues columnes
    val twoColumns = inPane && maxWidth >= TwoColumnsMinWidth
    Scaffold(
      containerColor = palette.detailBackground,
      contentWindowInsets = WindowInsets.navigationBars,
      topBar = {
        TopAppBar(
          title = {},
          navigationIcon = {
            // Amb el llistat al costat no hi ha on tornar: es canvia de persona des del llistat
            if (!inPane) {
              IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
              }
            }
          },
          actions = {
            if (person != null) {
              // La galeta de la fila d'accions ja edita la persona: el llapis només surt quan la fila no es veu
              if (showFab && !twoColumns) {
                IconButton(onClick = onEditPerson) {
                  Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit_person))
                }
              }
              Box {
                IconButton(onClick = { menuExpanded = true }) {
                  Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                  // Amb Pro, «Nova tasca» és al costat del títol Pendents. Sense Pro la secció no surt si no hi ha
                  // tasques: aquí queda l'entrada al paywall, amb el punt PRO
                  if (!isPro) {
                    ConversesMenuItem(
                      text = stringResource(R.string.task_new),
                      icon = Icons.Rounded.Flag,
                      onClick = {
                        menuExpanded = false
                        onNewTask()
                      },
                      trailing = {
                        ProBadge(
                          text = stringResource(R.string.pro_badge),
                          contentDescription = stringResource(R.string.pro_description),
                        )
                      },
                    )
                  }
                  ConversesMenuItem(
                    text = stringResource(R.string.menu_export),
                    icon = Icons.Rounded.IosShare,
                    onClick = {
                      menuExpanded = false
                      onExport()
                    },
                  )
                  ConversesMenuItem(
                    text = stringResource(if (person.archived) R.string.menu_unarchive else R.string.menu_archive),
                    icon = if (person.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    onClick = {
                      menuExpanded = false
                      onToggleArchived()
                    },
                  )
                }
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = Color.Transparent,
              scrolledContainerColor = Color.Transparent,
            ),
        )
      },
      snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(horizontal = 4.dp)) },
      floatingActionButton = {
        AnimatedVisibility(
          visible = showFab && !twoColumns,
          enter = if (reduceMotion) EnterTransition.None else fadeIn() + scaleIn(),
          exit = if (reduceMotion) ExitTransition.None else fadeOut() + scaleOut(),
        ) {
          ShapeFab(Icons.Rounded.Add, stringResource(R.string.new_entry), onNewEntry)
        }
      },
    ) { padding ->
      if (person == null) return@Scaffold
      val items = remember(state.entries) { state.entries.toTimelineItems() }
      val firstName = remember(person.name) { firstName(person.name) }
      val noEntries = EntryKind.entries.sumOf { state.countOf(it) } == 0

      val leadItems: LazyListScope.() -> Unit = {
        item(key = "header") {
          PersonHeader(
            person = person,
            channels = state.channels,
            palette = palette,
            avatarSize = if (twoColumns) 120.dp else 200.dp,
            nameMaxSize = if (twoColumns) 34.sp else 44.sp,
          )
        }
        item(key = "actions") {
          ActionsRow(onNewEntry = onNewEntry, onEditPerson = onEditPerson)
        }
        if (!noEntries) {
          item(key = "tiles") {
            val tiles =
              EntryKind.entries.map { kind ->
                val label = whoFilterLabel(kind, firstName)
                val count = state.countOf(kind)
                CountTile(
                  label = label,
                  count = count,
                  checked = kind in state.selectedKinds,
                  description = pluralStringResource(R.plurals.who_count_description, count, label, count),
                )
              }
            CountTiles(
              tiles = tiles,
              onToggle = { onKindToggled(EntryKind.entries[it]) },
              accent = palette.accent,
              modifier = Modifier.padding(bottom = 16.dp),
            )
          }
        }
        item(key = "facts") {
          PinnedFacts(
            facts = state.facts,
            expanded = factsExpanded,
            onToggle = { factsExpanded = !factsExpanded },
            onAddFirst = { onEditFocus(EditFocus.NEW_FACT) },
          )
        }
        // Amb Pro, sempre; sense, només si ja té tasques (es continuen veient i marcant)
        val hasTasks = state.openTasks.isNotEmpty() || state.doneTasks.isNotEmpty()
        if (isPro || hasTasks) {
          item(key = "tasks") {
            TasksSection(
              open = state.openTasks,
              done = state.doneTasks,
              canCreate = isPro,
              today = today,
              onNewTask = onNewTask,
              onOpen = onOpenTask,
              onDone = onTaskDone,
              onReopen = onTaskReopen,
              compact = twoColumns,
            )
          }
        }
      }
      val timelineItems: LazyListScope.() -> Unit = {
        item(key = "timeline-header") {
          SectionHeader(
            title = stringResource(R.string.timeline),
            topPadding = if (twoColumns) 0.dp else 24.dp,
            trailing =
              if (noEntries) {
                null
              } else {
                pluralStringResource(R.plurals.entry_count, state.entries.size, state.entries.size)
              },
          )
        }
        if (noEntries) {
          item(key = "ghost") {
            GhostEntry(person = person, firstName = firstName, onNewEntryAs = onNewEntryAs)
          }
        } else if (items.isEmpty()) {
          item(key = "empty") {
            val kindsLabel =
              EntryKind.entries
                .filter { it in state.selectedKinds }
                .map { whoFilterLabel(it, firstName) }
                .joinToString(" · ")
            EmptyState(
              icon = Icons.Rounded.ChatBubbleOutline,
              title =
                if (kindsLabel.isEmpty()) {
                  stringResource(R.string.timeline_empty)
                } else {
                  stringResource(R.string.timeline_filtered_empty, kindsLabel)
                },
            )
          }
        }
        items(
          items.size,
          key = { index ->
            when (val item = items[index]) {
              is TimelineItem.Day -> "day-${item.date}"
              is TimelineItem.Entry -> "entry-${item.entry.id}"
            }
          },
          contentType = { index ->
            when (items[index]) {
              is TimelineItem.Day -> "day"
              is TimelineItem.Entry -> "entry"
            }
          },
        ) { index ->
          when (val item = items[index]) {
            is TimelineItem.Day ->
              GroupHeader(
                title = dayLabel(item.date),
                count = item.count,
                countDescription = pluralStringResource(R.plurals.entry_count, item.count, item.count),
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
              )
            is TimelineItem.Entry -> {
              val entry = item.entry
              val channel = entryChannelName(entry, state.customChannelNames)
              val who = whoLabel(entry.kind, firstName)
              val time = formatTime(entry.occurredAt)
              TimelineBubble(
                style =
                  when (entry.kind) {
                    EntryKind.HEARD -> BubbleStyle.Person
                    EntryKind.SAID -> BubbleStyle.Me
                    EntryKind.HAPPENED -> BubbleStyle.Note
                  },
                overline = listOf(who, time, channel).joinToString(" · ") { it.uppercase() },
                text = entry.text,
                onClick = { onEntryMenu(entry) },
                description =
                  stringResource(
                    R.string.entry_description,
                    who,
                    dayLabel(entryDate(entry.occurredAt)),
                    time,
                    channel,
                    entry.text,
                  ),
                palette = palette,
                modifier = Modifier.padding(vertical = 4.dp),
              )
            }
          }
        }
      }

      if (twoColumns) {
        val bottom = PaddingValues(bottom = 24.dp + padding.calculateBottomPadding())
        Row(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(start = ScreenMargin, end = ScreenMargin, top = padding.calculateTopPadding()),
          horizontalArrangement = Arrangement.spacedBy(TwoColumnsGap),
        ) {
          LazyColumn(modifier = Modifier.width(SideColumnWidth).fillMaxHeight(), contentPadding = bottom) {
            leadItems()
          }
          LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = bottom) {
            timelineItems()
          }
        }
      } else {
        LazyColumn(
          state = listState,
          // Comença sota la barra (no hi passa per sota) i així la fila d'accions surt de la llista en fer scroll
          modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
          contentPadding =
            PaddingValues(
              start = ScreenMargin,
              end = ScreenMargin,
              bottom = 96.dp + padding.calculateBottomPadding(),
            ),
        ) {
          leadItems()
          timelineItems()
        }
      }
    }
  }
}

private val TwoColumnsMinWidth = 600.dp
private val SideColumnWidth = 360.dp
private val TwoColumnsGap = 24.dp

// Índex de la fila d'accions a la llista d'una columna: capçalera (0) i accions (1)
private const val ActionsItemIndex = 1

/** Capçalera: avatar gran amb la forma de la persona, sobretítol, nom i pastilles de canal. */
@Composable
private fun PersonHeader(
  person: PersonEntity,
  channels: List<ChannelType>,
  palette: PersonPalette,
  avatarSize: Dp,
  nameMaxSize: TextUnit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Avatar(
      initials = initialsOf(person.name),
      shape = person.shape,
      color = person.color,
      size = avatarSize,
      initialsStyle = ExpressiveType.display(if (avatarSize >= 200.dp) 64.sp else 38.sp),
    )
    val since = stringResource(R.string.person_since, formatMonthYear(person.createdAt))
    Text(
      text = (person.alias?.let { "@$it · $since" } ?: since).uppercase(),
      style = ExpressiveType.overline,
      color = palette.accent,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(top = 8.dp),
    )
    WideTitle(
      text = person.name,
      modifier = Modifier.fillMaxWidth(),
      color = palette.accent,
      maxSize = nameMaxSize,
      textAlign = TextAlign.Center,
    )
    if (channels.isNotEmpty()) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
      ) {
        channels.forEach { type -> ChannelPill(label = channelName(type), icon = type.icon()) }
      }
    }
  }
}

/** «Nova entrada» i la galeta per editar la persona (el llapis de la barra només surt quan aquesta fila no es veu). */
@Composable
private fun ActionsRow(
  onNewEntry: () -> Unit,
  onEditPerson: () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  Row(
    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Button(
      onClick = onNewEntry,
      modifier = Modifier.weight(1f).height(64.dp),
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = scheme.onPrimaryFixedVariant,
          contentColor = scheme.primaryFixed,
        ),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(8.dp))
      Text(stringResource(R.string.new_entry), style = MaterialTheme.typography.titleMedium)
    }
    ShapeButton(
      onClick = onEditPerson,
      shape = ExpressiveShapes.Cookie9Sided,
      size = 64.dp,
      containerColor = scheme.primaryFixed,
      contentColor = scheme.onPrimaryFixed,
      contentDescription = stringResource(R.string.edit_person),
      icon = Icons.Rounded.Edit,
    )
  }
}

@Composable
private fun PinnedFacts(
  facts: List<PinnedFactEntity>,
  expanded: Boolean,
  onToggle: () -> Unit,
  onAddFirst: () -> Unit,
) {
  Column(modifier = Modifier.padding(bottom = 8.dp)) {
    if (facts.isEmpty()) {
      DashedHintRow(
        title = stringResource(R.string.empty_facts_title),
        hint = stringResource(R.string.empty_facts_hint),
        onClick = onAddFirst,
      )
    } else {
      FactsLine(
        facts = facts.map { FactLine(it.label, it.value) },
        expanded = expanded,
        onToggle = onToggle,
        toggleDescription = stringResource(if (expanded) R.string.facts_hide else R.string.facts_show),
      )
    }
  }
}

@Composable
private fun SectionHeader(
  title: String,
  topPadding: Dp,
  trailing: String? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = topPadding, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = title, style = SectionTitleStyle, modifier = Modifier.weight(1f))
    if (trailing != null) {
      Text(
        text = trailing,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
