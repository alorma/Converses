package com.alorma.contactnotes.ui.sync

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alorma.contactnotes.data.sync.ApplyResult
import com.alorma.contactnotes.data.sync.ChannelInfo
import com.alorma.contactnotes.data.sync.LocalState
import com.alorma.contactnotes.data.sync.LocalSyncSource
import com.alorma.contactnotes.data.sync.PendingChanges
import com.alorma.contactnotes.data.sync.ReauthResult
import com.alorma.contactnotes.data.sync.RecordType
import com.alorma.contactnotes.data.sync.SyncData
import com.alorma.contactnotes.data.sync.SyncOutcome
import com.alorma.contactnotes.data.sync.SyncRepository
import com.alorma.contactnotes.data.sync.SyncRunner
import com.alorma.contactnotes.data.sync.SyncState
import com.alorma.contactnotes.data.sync.crypto.RecordCipher
import com.alorma.contactnotes.data.sync.record.SyncRecord
import com.alorma.contactnotes.testing.FakeAccountRemote
import com.alorma.contactnotes.testing.FakeAuthGateway
import com.alorma.contactnotes.testing.FakeCursorStore
import com.alorma.contactnotes.testing.FakeDeviceStore
import com.alorma.contactnotes.testing.FakeSyncKeyStore
import com.alorma.contactnotes.testing.FakeSyncLocalStore
import com.alorma.contactnotes.testing.FakeSyncRemote
import com.alorma.contactnotes.testing.MainDispatcherRule
import com.alorma.contactnotes.testing.RecordingTracker
import com.alorma.contactnotes.testing.TestAccount
import kotlin.reflect.KClass
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class AccountRunner : SyncRunner {
  override suspend fun push(
    uid: String,
    cipher: RecordCipher,
  ) = SyncOutcome.Done

  override suspend fun pull(
    uid: String,
    cipher: RecordCipher,
    onProgress: (done: Int, total: Int?) -> Unit,
  ) = SyncOutcome.Done
}

private class AccountSource : LocalSyncSource {
  var people = false

  override suspend fun entryCount(): Int = 0

  override suspend fun markAllDirty() = Unit

  override suspend fun dropTombstones() = Unit

  override suspend fun hasPeople(): Boolean = people

  override fun observePendingCount(): Flow<Int> = MutableStateFlow(0)

  override suspend fun readPending(): PendingChanges = PendingChanges(emptyList(), emptyList())

  override suspend fun markClean(
    syncId: String,
    type: RecordType,
    modifiedAt: Long,
  ) = Unit

  override suspend fun markDirty(
    syncId: String,
    type: RecordType,
  ) = Unit

  override suspend fun markDeletionUploaded(
    syncId: String,
    deletedAt: Long,
  ) = Unit

  override suspend fun localState(syncId: String): LocalState = error("not used")

  override suspend fun applyRemote(
    syncId: String,
    record: SyncRecord,
  ): ApplyResult = error("not used")

  override suspend fun applyRemoteDeletion(
    syncId: String,
    type: RecordType,
  ) = Unit

  override suspend fun addTombstone(
    syncId: String,
    deletedAt: Long,
  ) = Unit

  override suspend fun ownChannels(): List<ChannelInfo> = emptyList()

  override suspend fun adoptChannelSyncId(
    localSyncId: String,
    remoteSyncId: String,
    now: Long,
  ) = Unit
}

/** «Esborra el compte», «Comença de nou» i el compte perdut, amb un compte i un Firestore de mentida. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncAccountViewModelTest {
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private val scope = TestScope(UnconfinedTestDispatcher())
  private val accounts = FakeAccountRemote()
  private val cloud = FakeSyncRemote()
  private val tracker = RecordingTracker()
  private val store = ViewModelStore()
  private val activity = Activity()

  private inner class Device(
    id: String,
  ) {
    val auth = FakeAuthGateway()
    val source = AccountSource()
    val repo =
      SyncRepository(
        auth,
        accounts,
        FakeSyncKeyStore(),
        FakeSyncLocalStore(),
        scope.backgroundScope,
        clock = { 1_000_000L },
        sync =
          SyncData(
            AccountRunner(),
            source,
            cloud,
            FakeCursorStore(deviceId = id),
            FakeDeviceStore(id, false),
            deviceName = { "Pixel" },
            isPro = { false },
            isProChanges = MutableStateFlow(false),
          ),
      )
  }

  @Suppress("UNUSED_PARAMETER")
  private inline fun <reified T : ViewModel> viewModel(
    type: KClass<T>,
    noinline create: () -> T,
  ): T = ViewModelProvider.create(store, viewModelFactory { initializer { create() } })[T::class]

  private fun syncViewModel(repo: SyncRepository) =
    viewModel(SyncViewModel::class) { SyncViewModel(repo, tracker.eventTracker, scope) }

  private fun noWordsViewModel(repo: SyncRepository) =
    viewModel(NoWordsViewModel::class) { NoWordsViewModel(repo, tracker.eventTracker) }

  private suspend fun activated(): Device {
    val a = Device("device-1")
    a.repo.signIn(activity)
    a.repo.confirmActivation()
    return a
  }

  /** Un segon dispositiu, amb persones, que ha perdut les paraules: `NeedsKey`. */
  private suspend fun needsKey(first: Device): Device {
    first.repo.unlockWords()
    val b = Device("device-2")
    b.source.people = true
    b.repo.signIn(activity)
    b.repo.submitWords(first.repo.securityWords()!!)
    b.repo.signOut()
    b.repo.signIn(activity)
    assertTrue(b.repo.state.value is SyncState.NeedsKey)
    return b
  }

  @Test
  fun deletingTheAccountIsTrackedAsDoneAndSignsOut() =
    scope.runTest {
      val a = activated()
      val vm = syncViewModel(a.repo)
      vm.onDeleteAccount(activity)
      assertEquals(SyncState.SignedOut, a.repo.state.value)
      assertEquals("sync_account_deleted" to mapOf("result" to "done"), tracker.recordedActions().last())
      assertFalse(vm.deleting.value)
    }

  @Test
  fun closingTheGoogleSheetIsTrackedAndSaysNothing() =
    scope.runTest {
      val a = activated()
      a.auth.reauthResult = ReauthResult.Cancelled
      val vm = syncViewModel(a.repo)
      val messages = mutableListOf<SyncMessage>()
      backgroundScope.launch { vm.messages.collect { messages += it } }
      vm.onDeleteAccount(activity)
      assertEquals("sync_account_deleted" to mapOf("result" to "cancelled"), tracker.recordedActions().last())
      assertTrue(messages.isEmpty())
      assertTrue(a.repo.state.value is SyncState.Ready)
    }

  private fun TestScope.deletingFailsWith(
    reauth: ReauthResult,
    tracked: String,
    message: SyncMessage,
  ) = runTest {
    val a = activated()
    a.auth.reauthResult = reauth
    val vm = syncViewModel(a.repo)
    val messages = mutableListOf<SyncMessage>()
    backgroundScope.launch { vm.messages.collect { messages += it } }
    vm.onDeleteAccount(activity)
    assertEquals(listOf(message), messages)
    assertEquals("sync_account_deleted" to mapOf("result" to tracked), tracker.recordedActions().last())
    assertFalse(vm.deleting.value)
    assertTrue(a.repo.state.value is SyncState.Ready)
  }

  @Test
  fun deletingWithAnotherGoogleAccountSaysSo() =
    scope.deletingFailsWith(ReauthResult.OtherAccount, "other_account", SyncMessage.DeleteOtherAccount)

  @Test
  fun deletingWithoutConnectionSaysSo() =
    scope.deletingFailsWith(ReauthResult.Offline, "offline", SyncMessage.DeleteOffline)

  @Test
  fun deletingThatFailsSaysItWasNotFullyDone() =
    scope.deletingFailsWith(ReauthResult.Failed, "failed", SyncMessage.DeleteFailed)

  @Test
  fun startingOverMovesToReplacingActivationAndClosesTheScreen() =
    scope.runTest {
      val b = needsKey(activated())
      val vm = noWordsViewModel(b.repo)
      backgroundScope.launch { vm.canStartOver.collect { } }
      assertTrue(vm.canStartOver.value)
      vm.onStartOver()
      assertEquals(NoWordsEvent.Close, vm.events.first())
      assertEquals(SyncState.Activating(TestAccount, replacing = true), b.repo.state.value)
      assertEquals("sync_start_over" to mapOf("result" to "started"), tracker.recordedActions().last())
    }

  @Test
  fun startingOverWithoutDataIsNotOfferedAndFails() =
    scope.runTest {
      val b = needsKey(activated())
      b.source.people = false
      val vm = noWordsViewModel(b.repo)
      backgroundScope.launch { vm.canStartOver.collect { } }
      vm.onStartOver()
      assertEquals(NoWordsEvent.Failed, vm.events.first())
      assertEquals("sync_start_over" to mapOf("result" to "failed"), tracker.recordedActions().last())
    }

  @Test
  fun dismissingTheConfirmationIsTrackedAsCancelled() =
    scope.runTest {
      val vm = noWordsViewModel(activated().repo)
      vm.onStartOverDismissed()
      assertEquals("sync_start_over" to mapOf("result" to "cancelled"), tracker.recordedActions().last())
    }

  @Test
  fun theActivationPromptIsAskedAgainForTheNewWordsOfStartOver() =
    scope.runTest {
      val b = needsKey(activated())
      val vm = syncViewModel(b.repo)
      b.repo.startOver()
      assertTrue(vm.takeActivationPrompt())
      assertFalse(vm.takeActivationPrompt())
      b.repo.cancelActivation()
      assertTrue(b.repo.state.value is SyncState.NeedsKey)
      b.repo.startOver()
      assertTrue(vm.takeActivationPrompt())
    }

  @Test
  fun aDeletedAccountSeenFromAnotherDeviceIsTracked() =
    scope.runTest {
      val a = activated()
      viewModel(SyncPromptsViewModel::class) { SyncPromptsViewModel(a.repo, tracker.eventTracker) }
      backgroundScope.launch { a.repo.watchDevices() }
      cloud.deleteAccountFromOutside()
      assertEquals("sync_account_gone" to mapOf("reason" to "deleted"), tracker.recordedActions().last())
    }

  @Test
  fun ourOwnDeleteIsNotTrackedAsAGoneAccount() =
    scope.runTest {
      val a = activated()
      viewModel(SyncPromptsViewModel::class) { SyncPromptsViewModel(a.repo, tracker.eventTracker) }
      backgroundScope.launch { a.repo.watchDevices() }
      syncViewModel(a.repo).onDeleteAccount(activity)
      assertTrue(tracker.recordedActions().none { it.first == "sync_account_gone" })
    }
}
