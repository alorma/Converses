package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.ui.graphics.Color
import com.alorma.contactnotes.shared.AvatarColor
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonPrimaryFixedTest {
  private val ink = FixedColors(Color.Red, Color.Green, Color.Blue, Color.Yellow)

  @Test
  fun aPersonWithColorUsesTheirFamily() {
    assertEquals(AvatarColor.Mint.primaryFixed(), personPrimaryFixed(AvatarColor.Mint, true, InkFixed))
  }

  @Test
  fun aPersonWithoutColorUsesTheInk() {
    assertEquals(ink, personPrimaryFixed(null, true, ink))
  }

  @Test
  fun withPersonColorOffTheInkIsUsed() {
    assertEquals(ink, personPrimaryFixed(AvatarColor.Mint, false, ink))
  }
}
