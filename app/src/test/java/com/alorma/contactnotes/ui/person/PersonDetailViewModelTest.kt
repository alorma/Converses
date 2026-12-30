package com.alorma.contactnotes.ui.person

import android.content.ContextWrapper
import com.alorma.contactnotes.shared.ChannelType
import com.alorma.contactnotes.shared.EntryKind
import com.alorma.contactnotes.testing.FakeDb
import com.alorma.contactnotes.testing.MainDispatcherRule
import com.alorma.contactnotes.testing.RecordingTracker
import com.alorma.contactnotes.ui.entry.EntryChannel
import com.alorma.contactnotes.ui.entry.WhenChoice
import com.alorma.contactnotes.ui.tracking.EntryMode
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PersonDetailViewModelTest {
  @get:Rule val main = MainDispatcherRule()
  private val db = FakeDb()
  private val person = db.addPerson("Marta Soler")
  private val tracker = RecordingTracker()

  private fun at(
    day: Int,
    hour: Int,
  ): Long =
    LocalDate
      .of(2025, 3, day)
      .atTime(hour, 0)
      .atZone(ZoneId.systemDefault())
      .toInstant()
      .toEpochMilli()

  private fun kotlinx.coroutines.test.TestScope.viewModel(): PersonDetailViewModel {
    val vm =
      PersonDetailViewModel(
        person.id,
        db.repository,
        PersonExporter(ContextWrapper(null), db.repository),
        tracker.eventTracker,
      )
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    return vm
  }

  @Test
  fun entryActionsAreTrackedWithoutText() =
    runTest {
      val vm = viewModel()
      vm.addEntry(EntryKind.HEARD, EntryChannel(ChannelType.CHAT, 9L), "secret text", null, EntryMode.NEW_AS)
      val entry =
        vm.uiState.value.entries
          .single()
      vm.updateEntry(entry, EntryKind.SAID, EntryChannel(ChannelType.PHONE), "other secret", null)
      vm.deleteEntry(entry)
      vm.restoreEntry(entry)
      vm.onKindToggled(EntryKind.SAID)

      assertEquals(
        listOf(
          "entry_saved" to
            mapOf("mode" to "new_as", "kind" to "heard", "channel" to "chat", "custom_channel" to "true"),
          "entry_saved" to
            mapOf("mode" to "edit", "kind" to "said", "channel" to "phone", "custom_channel" to "false"),
          "entry_deleted" to emptyMap(),
          "entry_restored" to emptyMap(),
          "kind_filter_toggled" to mapOf("kind" to "said"),
        ),
        tracker.recordedActions(),
      )
    }

  @Test
  fun taskReopenSaysWhereItCameFrom() =
    runTest {
      val vm = viewModel()
      val task = db.addTask(person.id)
      vm.markTaskDone(task)
      vm.reopenTask(task, fromUndo = true)
      vm.reopenTask(task)
      vm.setArchived(true) {}

      assertEquals(
        listOf(
          "task_done" to emptyMap(),
          "task_reopened" to mapOf("source" to "undo"),
          "task_reopened" to mapOf("source" to "list"),
          "person_archived" to mapOf("archived" to "true"),
        ),
        tracker.recordedActions(),
      )
    }

  @Test
  fun timelineIsNewestFirstAndCountsAreByKind() =
    runTest {
      db.addEntry(person.id, EntryKind.SAID, text = "first", occurredAt = at(1, 10))
      db.addEntry(person.id, EntryKind.HEARD, text = "second", occurredAt = at(2, 10))
      db.addEntry(person.id, EntryKind.HEARD, text = "third", occurredAt = at(3, 10))
      val vm = viewModel()

      val state = vm.uiState.value
      assertEquals(listOf("third", "second", "first"), state.entries.map { it.text })
      assertEquals(1, state.saidCount)
      assertEquals(2, state.heardCount)
      assertEquals(0, state.happenedCount)
      assertEquals(2, state.countOf(EntryKind.HEARD))
    }

  @Test
  fun channelsAreDerivedFromTheEntriesInTheFixedOrderWithoutRepeats() =
    runTest {
      db.addEntry(person.id, channel = ChannelType.SOCIAL, occurredAt = at(1, 10))
      db.addEntry(person.id, channel = ChannelType.CHAT, occurredAt = at(2, 10))
      db.addEntry(person.id, channel = ChannelType.IN_PERSON, occurredAt = at(3, 10))
      db.addEntry(person.id, channel = ChannelType.CHAT, occurredAt = at(4, 10))
      val vm = viewModel()

      assertEquals(listOf(ChannelType.IN_PERSON, ChannelType.CHAT, ChannelType.SOCIAL), vm.uiState.value.channels)
    }

  @Test
  fun channelsStayEmptyWithoutEntries() =
    runTest {
      val vm = viewModel()

      assertTrue(
        vm.uiState.value.channels
          .isEmpty(),
      )
    }

  @Test
  fun channelsFollowTheEntriesWhenOneIsAdded() =
    runTest {
      val vm = viewModel()
      assertTrue(
        vm.uiState.value.channels
          .isEmpty(),
      )

      vm.addEntry(EntryKind.SAID, EntryChannel(ChannelType.PHONE), "call", occurredAt = null)

      assertEquals(listOf(ChannelType.PHONE), vm.uiState.value.channels)
    }

  @Test
  fun togglingAKindFiltersTheTimelineButNotTheCounts() =
    runTest {
      db.addEntry(person.id, EntryKind.SAID, text = "said")
      db.addEntry(person.id, EntryKind.HEARD, text = "heard")
      val vm = viewModel()

      vm.onKindToggled(EntryKind.SAID)
      assertEquals(
        listOf("heard"),
        vm.uiState.value.entries
          .map { it.text },
      )
      assertEquals(1, vm.uiState.value.saidCount)

      vm.onKindToggled(EntryKind.SAID)
      assertEquals(2, vm.uiState.value.entries.size)
    }

  @Test
  fun deselectingEveryKindLeavesTheTimelineEmpty() =
    runTest {
      db.addEntry(person.id, EntryKind.SAID)
      val vm = viewModel()

      EntryKind.entries.forEach { vm.onKindToggled(it) }

      assertTrue(
        vm.uiState.value.entries
          .isEmpty(),
      )
      assertTrue(
        vm.uiState.value.selectedKinds
          .isEmpty(),
      )
    }

  @Test
  fun addEntryUsesTheGivenTimeOrNow() =
    runTest {
      val vm = viewModel()
      val before = System.currentTimeMillis()

      vm.addEntry(EntryKind.HAPPENED, EntryChannel(ChannelType.IN_PERSON), "met", occurredAt = null)
      vm.addEntry(EntryKind.SAID, EntryChannel(ChannelType.PHONE), "called", occurredAt = 5_000)

      val entries =
        vm.uiState.value.entries
          .associateBy { it.text }
      assertTrue(entries.getValue("met").occurredAt >= before)
      assertEquals(5_000, entries.getValue("called").occurredAt)
    }

  @Test
  fun updateEntryWithoutADateMeansNow() =
    runTest {
      val entry = db.addEntry(person.id, occurredAt = 7_000)
      val vm = viewModel()
      val before = System.currentTimeMillis()

      vm.updateEntry(entry, EntryKind.HEARD, EntryChannel(ChannelType.SOCIAL), "edited", occurredAt = null)

      val updated =
        vm.uiState.value.entries
          .single()
      assertTrue(updated.occurredAt >= before)
    }

  @Test
  fun updateEntryKeepsTheStoredDateOfAnUntouchedForm() =
    runTest {
      val entry = db.addEntry(person.id, occurredAt = 7_000)
      val vm = viewModel()

      vm.updateEntry(
        entry,
        EntryKind.HEARD,
        EntryChannel(ChannelType.SOCIAL),
        "edited",
        occurredAt = WhenChoice.Stored(entry.occurredAt).at,
      )

      val updated =
        vm.uiState.value.entries
          .single()
      assertEquals("edited", updated.text)
      assertEquals(EntryKind.HEARD, updated.kind)
      assertEquals(7_000, updated.occurredAt)
    }

  @Test
  fun deleteAndRestoreEntryRoundTrips() =
    runTest {
      val entry = db.addEntry(person.id, text = "keep me")
      val vm = viewModel()

      vm.deleteEntry(entry)
      assertTrue(
        vm.uiState.value.entries
          .isEmpty(),
      )

      vm.restoreEntry(entry)
      assertEquals(
        listOf("keep me"),
        vm.uiState.value.entries
          .map { it.text },
      )
    }

  @Test
  fun deleteDayOnlyRemovesThatDayAndChannel() =
    runTest {
      val target = db.addEntry(person.id, channel = ChannelType.CHAT, text = "a", occurredAt = at(5, 9))
      db.addEntry(person.id, channel = ChannelType.CHAT, text = "b", occurredAt = at(5, 21))
      db.addEntry(person.id, channel = ChannelType.SOCIAL, text = "other channel", occurredAt = at(5, 12))
      db.addEntry(person.id, channel = ChannelType.CHAT, text = "other day", occurredAt = at(6, 9))
      val vm = viewModel()

      assertEquals(2, vm.countDay(target))
      vm.deleteDay(target)

      assertEquals(
        setOf("other channel", "other day"),
        vm.uiState.value.entries
          .map { it.text }
          .toSet(),
      )
    }

  @Test
  fun moveEntryChangesItsOwner() =
    runTest {
      val other = db.addPerson("Jordi")
      val entry = db.addEntry(person.id)
      val vm = viewModel()

      vm.moveEntry(entry, other.id)

      assertTrue(
        vm.uiState.value.entries
          .isEmpty(),
      )
      assertEquals(1, db.repository.getEntries(other.id).size)
    }

  @Test
  fun archivingReportsBackWhenDone() =
    runTest {
      val vm = viewModel()
      var done = false

      vm.setArchived(true) { done = true }

      assertTrue(done)
      assertTrue(db.person(person.id)!!.archived)
    }

  @Test
  fun addAndUpdateEntryStoreTheCustomChannel() =
    runTest {
      val whatsapp = db.addCustomChannel("WhatsApp", ChannelType.CHAT)
      val vm = viewModel()

      vm.addEntry(EntryKind.SAID, EntryChannel(ChannelType.CHAT, whatsapp.id), "hola", occurredAt = 1_000)
      val added =
        vm.uiState.value.entries
          .single()
      assertEquals(ChannelType.CHAT, added.channelType)
      assertEquals(whatsapp.id, added.customChannelId)

      vm.updateEntry(added, EntryKind.SAID, EntryChannel(ChannelType.PHONE), "hola", occurredAt = null)
      val updated =
        vm.uiState.value.entries
          .single()
      assertEquals(ChannelType.PHONE, updated.channelType)
      assertEquals(null, updated.customChannelId)
    }

  @Test
  fun theStateNamesTheCustomChannelsForTheTimeline() =
    runTest {
      val whatsapp = db.addCustomChannel("WhatsApp", ChannelType.CHAT)
      val entry = db.addEntry(person.id, channel = ChannelType.CHAT, customChannelId = whatsapp.id)
      val vm = viewModel()

      val names = vm.uiState.value.customChannelNames
      assertEquals(mapOf(whatsapp.id to "WhatsApp"), names)
      assertEquals("WhatsApp", entryChannelName(ContextWrapper(null), entry, names))
    }

  @Test
  fun theStateSplitsOpenAndDoneTasksOfThisPersonOnly() =
    runTest {
      val other = db.addPerson("Jordi")
      val undated = db.addTask(person.id, text = "sense data")
      val soon = db.addTask(person.id, text = "demà", dueDate = 10)
      val done = db.addTask(person.id, text = "feta", doneAt = 2_000)
      db.addTask(other.id, text = "d'un altre")
      val vm = viewModel()

      val state = vm.uiState.value
      assertEquals(listOf(soon.id, undated.id), state.openTasks.map { it.id })
      assertEquals(listOf(done.id), state.doneTasks.map { it.id })
    }

  @Test
  fun markingATaskDoneAndUndoingItMovesItBetweenTheLists() =
    runTest {
      val task = db.addTask(person.id)
      val vm = viewModel()

      vm.markTaskDone(task)
      assertTrue(
        vm.uiState.value.openTasks
          .isEmpty(),
      )
      assertEquals(
        task.id,
        vm.uiState.value.doneTasks
          .single()
          .id,
      )

      vm.reopenTask(task)
      assertEquals(
        task.id,
        vm.uiState.value.openTasks
          .single()
          .id,
      )
      assertTrue(
        vm.uiState.value.doneTasks
          .isEmpty(),
      )
    }
}
