package com.alorma.contactnotes.ui.person

import com.alorma.contactnotes.data.db.EntryEntity
import com.alorma.contactnotes.shared.ChannelType
import com.alorma.contactnotes.shared.EntryKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Test

class EntryUndoBridgeTest {
  private fun entry(id: Long) =
    EntryEntity(
      id = id,
      personId = 1,
      kind = EntryKind.SAID,
      channelType = ChannelType.CHAT,
      text = "x",
      occurredAt = 0,
    )

  @Test
  fun `an entry posted before collecting arrives when collecting`() =
    runTest {
      val bridge = EntryUndoBridge()
      bridge.post(entry(5))

      assertEquals(5L, bridge.deleted(1).first().id)
    }

  @Test
  fun `another person does not consume the entry`() =
    runTest {
      val bridge = EntryUndoBridge()
      bridge.post(entry(5))

      assertEquals(null, withTimeoutOrNull(1_000) { bridge.deleted(2).first() })
      assertEquals(5L, bridge.deleted(1).first().id)
    }

  @Test
  fun `each entry is delivered only once`() =
    runTest {
      val bridge = EntryUndoBridge()
      bridge.post(entry(5))
      bridge.post(entry(6))

      assertEquals(5L, bridge.deleted(1).first().id)
      assertEquals(6L, bridge.deleted(1).first().id)
    }
}
