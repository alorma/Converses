package com.alorma.contactnotes.data.sync

import android.app.Activity
import com.alorma.contactnotes.data.sync.crypto.DataKey
import com.alorma.contactnotes.data.sync.crypto.KeyWrap
import com.alorma.contactnotes.data.sync.crypto.RecordCipher
import com.alorma.contactnotes.data.sync.crypto.RecoverySecret
import com.alorma.contactnotes.data.sync.record.SyncRecord
import com.alorma.contactnotes.data.tracking.ErrorSites
import com.alorma.contactnotes.testing.FakeAccountRemote
import com.alorma.contactnotes.testing.FakeAuthGateway
import com.alorma.contactnotes.testing.FakeCursorStore
import com.alorma.contactnotes.testing.FakeDb
import com.alorma.contactnotes.testing.FakeDeviceStore
import com.alorma.contactnotes.testing.FakeSyncKeyStore
import com.alorma.contactnotes.testing.FakeSyncLocalStore
import com.alorma.contactnotes.testing.FakeSyncRemote
import com.alorma.contactnotes.testing.TestAccount
import kotlinx.coroutines.CoroutineScope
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class AccRunner(
  private val events: MutableList<String>,
) : SyncRunner {
  val calls = mutableListOf<String>()
  var onPush: suspend () -> Unit = {}

  override suspend fun push(
    uid: String,
    cipher: RecordCipher,
  ): SyncOutcome {
    calls += "push"
    events += "push"
    onPush()
    return SyncOutcome.Done
  }

  override suspend fun pull(
    uid: String,
    cipher: RecordCipher,
    onProgress: (done: Int, total: Int?) -> Unit,
  ): SyncOutcome {
    calls += "pull"
    events += "pull"
    return SyncOutcome.Done
  }
}

private class AccSource(
  private val events: MutableList<String>,
) : LocalSyncSource {
  var markAllDirtyCalls = 0
  var dropTombstonesCalls = 0
  var people = false
  var entries = 0

  override suspend fun entryCount(): Int = entries

  override suspend fun markAllDirty() {
    markAllDirtyCalls++
    events += "markAll"
  }

  override suspend fun dropTombstones() {
    dropTombstonesCalls++
    events += "dropTombstones"
  }

  override suspend fun hasPeople(): Boolean = people

  override fun observePendingCount(): Flow<Int> = MutableStateFlow(0)

  override suspend fun readPending(): PendingChanges = error("not used")

  override suspend fun markClean(
    syncId: String,
    type: RecordType,
    modifiedAt: Long,
  ) = error("not used")

  override suspend fun markDirty(
    syncId: String,
    type: RecordType,
  ) = error("not used")

  override suspend fun markDeletionUploaded(
    syncId: String,
    deletedAt: Long,
  ) = error("not used")

  override suspend fun localState(syncId: String): LocalState = error("not used")

  override suspend fun applyRemote(
    syncId: String,
    record: SyncRecord,
  ): ApplyResult = error("not used")

  override suspend fun applyRemoteDeletion(
    syncId: String,
    type: RecordType,
  ) = error("not used")

  override suspend fun addTombstone(
    syncId: String,
    deletedAt: Long,
  ) = error("not used")

  override suspend fun ownChannels(): List<ChannelInfo> = error("not used")

  override suspend fun adoptChannelSyncId(
    localSyncId: String,
    remoteSyncId: String,
    now: Long,
  ) = error("not used")
}

/** Un servidor on es poden fer fallar, per separat, els dos passos de l'esborrat que només toquen el núvol. */
private class StepRemote(
  private val delegate: SyncRemote,
  private val events: MutableList<String>,
) : SyncRemote by delegate {
  var failClear: RemoteResult<Unit>? = null
  var failRecords: RemoteResult<Unit>? = null

  override suspend fun clearDevices(uid: String): RemoteResult<Unit> {
    events += "clearDevices"
    return failClear ?: delegate.clearDevices(uid)
  }

  override suspend fun deleteAllRecords(uid: String): RemoteResult<Unit> {
    events += "deleteAllRecords"
    return failRecords ?: delegate.deleteAllRecords(uid)
  }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SyncRepositoryAccountTest {
  private val accounts = FakeAccountRemote()
  private val fake = FakeSyncRemote()
  private var now = 1_000_000L
  private val activity = Activity()
  private val junkKey = ByteArray(60) { 7 }

  private inner class Dev(
    scope: CoroutineScope,
    val deviceId: String,
    val auth: FakeAuthGateway = FakeAuthGateway(),
    val keyStore: FakeSyncKeyStore = FakeSyncKeyStore(),
    val local: FakeSyncLocalStore = FakeSyncLocalStore(),
    val store: FakeDeviceStore = FakeDeviceStore(deviceId),
    cursor: Long = 0L,
  ) {
    val events = mutableListOf<String>()
    val remote = StepRemote(fake, events)
    val cursors = FakeCursorStore(cursor, deviceId)
    val runner = AccRunner(events)
    val source = AccSource(events)
    val errors = mutableListOf<String>()
    val repo =
      SyncRepository(
        auth,
        accounts,
        keyStore,
        local,
        scope,
        clock = { now },
        sync =
          SyncData(
            runner,
            source,
            remote,
            cursors,
            store,
            deviceName = { "Pixel" },
            isPro = { false },
            onError = { _, where -> errors += where },
          ),
      )

    suspend fun activate() {
      repo.signIn(activity)
      repo.confirmActivation()
    }

    fun words(): List<String> {
      repo.unlockWords()
      return repo.securityWords()!!
    }

    suspend fun enter(words: List<String>): WordsOutcome {
      repo.signIn(activity)
      return repo.submitWords(words)
    }

    /** El mateix dispositiu després de matar el procés: mateixa sessió, mateixa clau, estat de memòria nou. */
    fun restarted(scope: CoroutineScope) =
      Dev(scope, deviceId, auth, keyStore, local, store, cursors.cursor).also { it.source.people = source.people }
  }

  private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher(), testBody = block)

  private fun TestScope.watching(dev: Dev) = backgroundScope.launch { dev.repo.watchDevices() }

  private suspend fun oldRecord() {
    fake.push(TestAccount.uid, listOf(RemoteRecord("r1", byteArrayOf(1), false, "device-9", 0)))
  }

  // --- Esborrar el compte ---

  @Test
  fun deletingTheAccountEmptiesTheCloudInOrderAndSignsOutKeepingEverythingPending() =
    test {
      val a = Dev(backgroundScope, "device-1", cursor = 42)
      a.activate()
      oldRecord()
      a.events.clear()
      val dirtyBefore = a.source.markAllDirtyCalls

      assertEquals(DeleteOutcome.Done, a.repo.deleteAccount(activity))

      assertEquals(1, a.auth.reauths)
      assertEquals(TestAccount.uid, a.auth.lastReauthUid)
      val cloudSteps = setOf("clearDevices", "deleteAllRecords")
      assertEquals(listOf("clearDevices", "deleteAllRecords"), a.events.filter { it in cloudSteps })
      assertEquals(0, fake.recordCount)
      assertTrue(fake.deviceIds.isEmpty())
      assertEquals(1, accounts.deletes)
      assertTrue(accounts.accounts.isEmpty())
      assertTrue(a.auth.userDeleted)
      assertEquals(SyncState.SignedOut, a.repo.state.value)
      assertFalse(a.local.session)
      assertNull(a.keyStore.stored)
      assertEquals(dirtyBefore + 1, a.source.markAllDirtyCalls)
      assertEquals(0L, a.cursors.cursor)
      assertTrue(a.errors.isEmpty())
    }

  @Test
  fun closingTheGoogleSheetDeletesNothing() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      a.auth.reauthResult = ReauthResult.Cancelled

      assertEquals(DeleteOutcome.Cancelled, a.repo.deleteAccount(activity))

      assertNothingDeleted(a)
    }

  @Test
  fun anotherGoogleAccountDeletesNothing() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      a.auth.reauthResult = ReauthResult.OtherAccount

      assertEquals(DeleteOutcome.OtherAccount, a.repo.deleteAccount(activity))

      assertNothingDeleted(a)
    }

  @Test
  fun noConnectionAtTheFirstStepDeletesNothingAndCanBeRepeated() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      a.auth.reauthResult = ReauthResult.Offline
      assertEquals(DeleteOutcome.Offline, a.repo.deleteAccount(activity))
      assertNothingDeleted(a)

      a.auth.reauthResult = ReauthResult.Done
      fake.failure = RemoteResult.Offline
      assertEquals(DeleteOutcome.Offline, a.repo.deleteAccount(activity))
      assertTrue(a.repo.state.value is SyncState.Ready)
      assertEquals(0, accounts.deletes)

      fake.failure = null
      assertEquals(DeleteOutcome.Done, a.repo.deleteAccount(activity))
      assertEquals(SyncState.SignedOut, a.repo.state.value)
    }

  @Test
  fun aFailureMidwayLeavesTheDeviceAsItWasAndItCanBeRepeatedFromRemoved() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      oldRecord()
      watching(a)
      a.remote.failRecords = RemoteResult.Failed

      assertEquals(DeleteOutcome.Failed, a.repo.deleteAccount(activity))

      // Els dispositius ja s'han buidat, però el listener no ho ha pres per una expulsió
      assertTrue(a.repo.state.value is SyncState.Ready)
      assertTrue(fake.deviceIds.isEmpty())
      assertEquals(listOf(ErrorSites.SYNC_DELETE), a.errors)
      assertEquals(0, accounts.deletes)
      assertEquals(1, fake.recordCount)
      assertFalse(a.auth.userDeleted)
      assertEquals(0, a.auth.signOuts)

      // La sessió següent ho veu com a Removed i des d'allà es torna a esborrar
      fake.removeFromOutside("device-9")
      assertTrue(a.repo.state.value is SyncState.Removed)
      a.remote.failRecords = null
      assertEquals(DeleteOutcome.Done, a.repo.deleteAccount(activity))
      assertEquals(0, fake.recordCount)
      assertEquals(SyncState.SignedOut, a.repo.state.value)
      assertTrue(accounts.accounts.isEmpty())
    }

  @Test
  fun clearingDevicesOurselvesIsNotSeenAsBeingRemovedWhileDeleting() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      watching(a)
      // Falla l'últim pas de núvol: el listener ha vist els dispositius buits mentre esborràvem
      a.remote.failRecords = RemoteResult.Offline
      assertEquals(DeleteOutcome.Offline, a.repo.deleteAccount(activity))
      assertTrue(a.repo.state.value is SyncState.Ready)
      assertTrue(a.errors.isEmpty())
    }

  @Test
  fun deletingFromRemovedWorks() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      watching(a)
      fake.removeFromOutside("device-1")
      assertTrue(a.repo.state.value is SyncState.Removed)

      assertEquals(DeleteOutcome.Done, a.repo.deleteAccount(activity))

      assertEquals(SyncState.SignedOut, a.repo.state.value)
      assertEquals(1, accounts.deletes)
    }

  @Test
  fun deletingIsNotAvailableOutsideReadyAndRemoved() =
    test {
      val a = Dev(backgroundScope, "device-1")
      assertEquals(DeleteOutcome.Failed, a.repo.deleteAccount(activity))
      assertEquals(0, a.auth.reauths)
    }

  @Test
  fun ifTheLastStepFailsTheCloudIsAlreadyEmptyAndTheDeviceSignsOutAnyway() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      a.auth.deleteResult = RemoteResult.Failed

      assertEquals(DeleteOutcome.Done, a.repo.deleteAccount(activity))

      assertEquals(1, a.auth.deleteAttempts)
      assertEquals(SyncState.SignedOut, a.repo.state.value)
      assertTrue(accounts.accounts.isEmpty())
      assertEquals(listOf(ErrorSites.SYNC_DELETE), a.errors)
    }

  private fun assertNothingDeleted(a: Dev) {
    assertEquals(0, fake.clearedDevices)
    assertEquals(0, fake.recordDeletions)
    assertEquals(0, accounts.deletes)
    assertFalse(a.auth.userDeleted)
    assertTrue(a.repo.state.value is SyncState.Ready)
    assertTrue(a.local.session)
    assertNotNull(a.keyStore.stored)
  }

  // --- Compte desaparegut ---

  @Test
  fun anotherDeviceSeesTheDeletedAccountWithTheAppOpenAndSignsOutSilently() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      val b = Dev(backgroundScope, "device-2", cursor = 7)
      b.enter(a.words())
      watching(b)
      val dirtyBefore = b.source.markAllDirtyCalls

      fake.deleteAccountFromOutside()

      assertEquals(SyncState.SignedOut, b.repo.state.value)
      assertFalse(b.local.session)
      assertNull(b.keyStore.stored)
      assertFalse(b.store.registered)
      assertEquals(dirtyBefore + 1, b.source.markAllDirtyCalls)
      assertEquals(0L, b.cursors.cursor)
      assertTrue(b.errors.isEmpty())
    }

  @Test
  fun aDeletedAccountIsSeenOnStartup() =
    test {
      val a = Dev(backgroundScope, "device-1", cursor = 5)
      a.activate()
      fake.deleteAccountFromOutside()
      val restarted = a.restarted(backgroundScope)

      restarted.repo.start()

      assertEquals(SyncState.SignedOut, restarted.repo.state.value)
      assertFalse(restarted.local.session)
      assertEquals(1, restarted.source.markAllDirtyCalls)
      assertEquals(0L, restarted.cursors.cursor)
    }

  @Test
  fun aCallThatSaysTheAuthUserIsGoneSignsOutSilently() =
    test {
      val a = Dev(backgroundScope, "device-1", cursor = 5)
      a.activate()
      val restarted = a.restarted(backgroundScope)
      fake.failure = RemoteResult.Gone

      restarted.repo.start()

      assertEquals(SyncState.SignedOut, restarted.repo.state.value)
      assertEquals(1, restarted.source.markAllDirtyCalls)
      assertEquals(0L, restarted.cursors.cursor)
    }

  @Test
  fun aVanishedDocumentOnlySignsOutWhenTheServerConfirmsIt() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      watching(a)
      // La memòria cau diu «no hi és», però el servidor no pot respondre: no es tanca res
      fake.failure = RemoteResult.Offline
      fake.deleteAccountFromOutside()
      assertTrue(a.repo.state.value is SyncState.Ready)
    }

  // --- Clau canviada ---

  @Test
  fun aKeyChangedByAnotherDeviceMakesThisOneNeedTheWordsAndPushesNothing() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      val b = Dev(backgroundScope, "device-2", cursor = 7)
      b.enter(a.words())
      watching(b)
      val pushes = b.runner.calls.count { it == "push" }

      fake.changeKeyFromOutside(junkKey, keeping = "device-9")

      assertEquals(SyncState.NeedsKey(TestAccount), b.repo.state.value)
      assertNull(b.keyStore.stored)
      assertFalse(b.store.registered)
      assertEquals(0L, b.cursors.cursor)
      assertEquals(1, b.source.markAllDirtyCalls)
      assertEquals(pushes, b.runner.calls.count { it == "push" })
      assertTrue(b.local.session)
    }

  @Test
  fun theSameKeyInTheDocumentChangesNothing() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      val keys = a.keyStore.stored!!
      watching(a)

      fake.setAccountKey(KeyWrap.wrap(keys.dataKey, keys.secret, TestAccount.uid))

      assertTrue(a.repo.state.value is SyncState.Ready)
      assertEquals(1, a.source.markAllDirtyCalls) // només el de l'activació
    }

  @Test
  fun rejoiningWithTheOldKeyGoesToNeedsKeyWithoutPushing() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      watching(a)
      fake.removeFromOutside("device-1")
      assertTrue(a.repo.state.value is SyncState.Removed)
      fake.changeKeyFromOutside(junkKey, keeping = "device-9")
      val pushes = a.runner.calls.count { it == "push" }

      assertEquals(RejoinOutcome.Failed, a.repo.rejoin())

      assertEquals(SyncState.NeedsKey(TestAccount), a.repo.state.value)
      assertFalse("device-1" in fake.deviceIds)
      assertEquals(pushes, a.runner.calls.count { it == "push" })
      assertNull(a.keyStore.stored)
    }

  @Test
  fun startingWithTheOldKeyGoesToNeedsKey() =
    test {
      val a = Dev(backgroundScope, "device-1", cursor = 3)
      a.activate()
      fake.changeKeyFromOutside(junkKey, keeping = "device-9")
      val restarted = a.restarted(backgroundScope)

      restarted.repo.start()

      assertEquals(SyncState.NeedsKey(TestAccount), restarted.repo.state.value)
      assertEquals(0L, restarted.cursors.cursor)
      assertEquals(1, restarted.source.markAllDirtyCalls)
      assertEquals(0, restarted.runner.calls.count { it == "push" })
    }

  // --- Activar ---

  @Test
  fun activatingMarksEverythingPendingAndDropsTombstonesBeforeUploading() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      assertEquals(listOf("markAll", "dropTombstones", "push"), a.events.filter { it != "pull" })
    }

  @Test
  fun activatingAfterSigningOutUploadsEverythingAgain() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      assertEquals(DeleteOutcome.Done, a.repo.deleteAccount(activity))
      a.events.clear()

      a.activate()

      assertEquals(SyncState.Ready(TestAccount), a.repo.state.value)
      assertTrue(a.events.indexOf("markAll") in 0 until a.events.indexOf("push"))
      assertTrue(a.events.indexOf("dropTombstones") in 0 until a.events.indexOf("push"))
    }

  // --- Fusió ---

  @Test
  fun mergingMarksEverythingPendingBeforePushing() =
    test {
      val a = Dev(backgroundScope, "device-1")
      a.activate()
      val b = Dev(backgroundScope, "device-2")
      b.source.entries = 2
      b.enter(a.words())
      assertTrue(b.repo.initialSync.value is InitialSync.MergePrompt)
      assertEquals(0, b.source.markAllDirtyCalls)

      b.repo.continueMerge()

      assertEquals(1, b.source.markAllDirtyCalls)
      assertTrue(b.events.indexOf("markAll") < b.events.indexOf("push"))
      assertEquals(InitialSync.Done, b.repo.initialSync.value)
    }

  @Test
  fun aRowEqualToTheCloudOneIsNeitherDuplicatedNorChangedByTheMerge() =
    runTest {
      val server = FakeSyncRemote()
      val cipher = RecordCipher(DataKey(ByteArray(32) { it.toByte() }), TestAccount.uid)
      val dbA = FakeDb()
      val dbB = FakeDb()
      val engineA = SyncEngine(dbA.syncSource, server, FakeCursorStore(deviceId = "device-a"), clock = { 100_000L })
      val engineB = SyncEngine(dbB.syncSource, server, FakeCursorStore(deviceId = "device-b"), clock = { 100_000L })
      dbA.addPerson("Ana")
      engineA.pushPending(TestAccount.uid, cipher)
      engineB.pullAll(TestAccount.uid, cipher)
      val before = dbB.people.value.single()

      dbB.syncSource.markAllDirty()
      assertEquals(SyncOutcome.Done, engineB.pushPending(TestAccount.uid, cipher))
      engineA.pullAll(TestAccount.uid, cipher)

      val after = dbB.people.value.single()
      assertEquals(before.syncId, after.syncId)
      assertEquals(before.name, after.name)
      assertEquals(before.updatedAt, after.updatedAt)
      assertEquals(1, server.recordCount)
      assertEquals(1, dbA.people.value.size)
    }

  // --- «Comença de nou» ---

  /** B ha tancat la sessió, té persones i el compte té dades: està a `NeedsKey` sense les paraules. */
  private suspend fun TestScope.needsKeyDevice(): Pair<Dev, List<String>> {
    val a = Dev(backgroundScope, "device-1")
    a.activate()
    val oldWords = a.words()
    val b = Dev(backgroundScope, "device-2", cursor = 9)
    b.enter(oldWords)
    b.source.people = true
    b.repo.signOut()
    b.repo.signIn(activity)
    return b to oldWords
  }

  @Test
  fun startingOverReplacesTheKeyThenDeletesOldRecordsAndUploadsEverything() =
    test {
      val (b, oldWords) = needsKeyDevice()
      oldRecord()
      assertTrue(b.repo.canStartOver.first())
      assertEquals(StartOverOutcome.Started, b.repo.startOver())
      assertEquals(SyncState.Activating(TestAccount, replacing = true), b.repo.state.value)
      val newWords = b.words()
      assertNotEquals(oldWords, newWords)
      // Fins a «Continua», al núvol no ha canviat res
      assertEquals(0, accounts.replaces)
      assertEquals(0, fake.recordDeletions)
      var restartPendingDuringPush: Boolean? = null
      var deletionsDuringPush = -1
      var cursorDuringPush = -1L
      b.runner.onPush = {
        restartPendingDuringPush = b.local.restartPending
        deletionsDuringPush = fake.recordDeletions
        cursorDuringPush = b.cursors.cursor
      }
      b.events.clear()

      assertEquals(ActivationOutcome.Done, b.repo.confirmActivation())

      assertEquals(1, accounts.replaces)
      val device = checkNotNull(accounts.replacedDevice)
      assertEquals("device-2", device.id)
      val stored = checkNotNull(b.keyStore.stored)
      assertEquals(newWords, stored.secret.words)
      val saved = checkNotNull(accounts.accounts[TestAccount.uid])
      assertNotNull(KeyWrap.unwrap(saved.wrappedKey, stored.secret, TestAccount.uid, saved.format))
      // El nom, xifrat amb la clau nova
      val name = RecordCipher(stored.dataKey, TestAccount.uid).decrypt("device-name:device-2", device.sealedName)
      assertEquals("Pixel", name?.decodeToString())
      assertEquals(true, restartPendingDuringPush)
      assertEquals(1, deletionsDuringPush)
      assertEquals(0L, cursorDuringPush)
      assertFalse(b.local.restartPending)
      assertEquals(0, fake.recordCount)
      assertTrue(b.store.registered)
      assertTrue(b.events.indexOf("markAll") in 0 until b.events.indexOf("push"))
      assertTrue(b.events.indexOf("dropTombstones") in 0 until b.events.indexOf("push"))
      assertEquals(SyncState.Ready(TestAccount), b.repo.state.value)
      assertEquals(InitialSync.Done, b.repo.initialSync.value)
    }

  @Test
  fun startingOverIsOnlyOfferedWithPeopleAndInNeedsKey() =
    test {
      val (b, _) = needsKeyDevice()
      b.source.people = false
      assertFalse(b.repo.canStartOver.first())
      assertEquals(StartOverOutcome.Failed, b.repo.startOver())
      assertTrue(b.repo.state.value is SyncState.NeedsKey)
    }

  @Test
  fun closingTheNewWordsBeforeContinueGoesBackToNeedsKeyWithoutSigningOut() =
    test {
      val (b, _) = needsKeyDevice()
      val signOuts = b.auth.signOuts
      b.repo.startOver()

      assertTrue(b.repo.cancelActivation())

      assertEquals(SyncState.NeedsKey(TestAccount), b.repo.state.value)
      assertEquals(signOuts, b.auth.signOuts)
      assertTrue(b.local.session)
      assertEquals(0, accounts.replaces)
      assertEquals(0, fake.recordDeletions)
      assertNull(b.keyStore.stored)
      assertNull(b.repo.securityWords())
    }

  @Test
  fun anOfflineCleanupAfterTheTransactionKeepsTheMarkAndRetriesFromTheScreen() =
    test {
      val (b, _) = needsKeyDevice()
      oldRecord()
      b.repo.startOver()
      fake.failure = RemoteResult.Offline

      assertEquals(ActivationOutcome.Done, b.repo.confirmActivation())

      assertEquals(InitialSync.Offline, b.repo.initialSync.value)
      assertTrue(b.local.restartPending)
      assertEquals(1, fake.recordCount)

      fake.failure = null
      b.repo.retryInitialSync()

      assertEquals(InitialSync.Done, b.repo.initialSync.value)
      assertFalse(b.local.restartPending)
      assertEquals(0, fake.recordCount)
    }

  @Test
  fun aTransactionThatFailsKeepsThingsAsTheyWere() =
    test {
      val (b, _) = needsKeyDevice()
      b.repo.startOver()
      accounts.failure = FakeAccountRemote.Failure.Offline

      assertEquals(ActivationOutcome.Offline, b.repo.confirmActivation())

      assertTrue(b.repo.state.value is SyncState.Activating)
      assertFalse(b.local.restartPending)
      assertNull(b.keyStore.stored)
      assertEquals(0, fake.recordDeletions)
    }

  @Test
  fun aProcessThatDiedAfterTheTransactionFinishesTheJobOnStartup() =
    test {
      oldRecord()
      // El procés mor just després de la transacció: la clau nova és desada i la marca aixecada, res més
      val fresh = StoredKeys(TestAccount.uid, RecoverySecret.generate(), DataKey.generate())
      val deadLocal = FakeSyncLocalStore(session = true).apply { restartPending = true }
      val deadKeys = FakeSyncKeyStore(fresh)
      val auth = FakeAuthGateway(session = TestAccount)
      val store = FakeDeviceStore("device-2", registered = true)
      val reborn = Dev(backgroundScope, "device-2", auth, deadKeys, deadLocal, store, cursor = 99)
      fake.joinDevice(TestAccount.uid, RemoteDevice("device-2", byteArrayOf(1), false), removing = null)
      val deletionsBefore = fake.recordDeletions

      reborn.repo.start()

      assertEquals(SyncState.Ready(TestAccount), reborn.repo.state.value)
      assertEquals(deletionsBefore + 1, fake.recordDeletions)
      assertEquals(0, fake.recordCount)
      assertEquals(0L, reborn.cursors.cursor)
      assertTrue(reborn.events.indexOf("markAll") in 0 until reborn.events.indexOf("push"))
      assertFalse(deadLocal.restartPending)
      assertEquals(InitialSync.Done, reborn.repo.initialSync.value)
    }
}
