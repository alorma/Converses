@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alorma.contactnotes.designsystem.components.Avatar
import com.alorma.contactnotes.designsystem.components.ExpressiveFloatingToolbar
import com.alorma.contactnotes.designsystem.components.ExpressiveToolbarDestination
import com.alorma.contactnotes.designsystem.preview.ConversesPreviewSurface
import com.alorma.contactnotes.designsystem.theme.LocalDynamicSeed
import com.alorma.contactnotes.shared.AvatarColor
import com.alorma.contactnotes.shared.AvatarShape

// Previews de les peces expressives amb dades fixes. Els tests de captures de `screenshotTest` les reutilitzen.

@Preview
@Composable
internal fun ExpressiveTypePreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      val ink = Expressive.colors.ink
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Converses", style = ExpressiveType.display(34.sp), color = ink)
        Text("fa 2 h", style = ExpressiveType.display(44.sp), color = ink)
        Text(
          "Em va dir que no vindria, però al final va arribar el primer.",
          style = ExpressiveType.quote(27.sp),
          color = ink,
        )
        Text("JORDI PUIG · XAT", style = ExpressiveType.overline, color = ink)
        Text("Cos de text normal.", style = ExpressiveType.body, color = ink)
      }
    }
  }
}

@Preview
@Composable
internal fun WideTitleLongNamePreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      WideTitle(
        text = "Maria Montserrat Puig i Ferrer",
        modifier = Modifier.width(360.dp),
        color = Expressive.colors.ink,
        maxSize = 44.sp,
      )
    }
  }
}

@Preview
@Composable
internal fun ShapeButtonPreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ShapeButton(
          onClick = {},
          shape = ExpressiveShapes.Cookie9Sided,
          size = 80.dp,
          containerColor = Color(0xFF8A3E22),
          contentColor = Color.White,
          contentDescription = "Edit",
          icon = Icons.Outlined.Edit,
        )
        ShapeButton(
          onClick = {},
          shape = ExpressiveShapes.Cookie9Sided,
          size = 52.dp,
          containerColor = Expressive.colors.accent,
          contentColor = Expressive.colors.onAccent,
          contentDescription = "Add person",
          icon = Icons.Outlined.PersonAdd,
        )
        ShapeButton(
          onClick = {},
          shape = ExpressiveShapes.Clover4Leaf,
          size = 92.dp,
          containerColor = Expressive.colors.accent,
          contentColor = Expressive.colors.onAccent,
          contentDescription = "Selected",
          icon = Icons.Outlined.Edit,
          selected = true,
        )
        ShapeButton(
          onClick = {},
          shape = ExpressiveShapes.Cookie9Sided,
          size = 48.dp,
          containerColor = Expressive.colors.neutral,
          contentColor = Expressive.colors.ink,
          contentDescription = "Neutral",
          icon = Icons.Outlined.Edit,
        )
        ShapeButton(
          onClick = {},
          shape = ExpressiveShapes.Clover4Leaf,
          size = 40.dp,
          containerColor = Expressive.colors.accent,
          contentColor = Expressive.colors.onAccent,
          contentDescription = "Small",
          icon = Icons.Outlined.Edit,
        )
      }
    }
  }
}

@Preview
@Composable
internal fun ExpressiveFilterChipsPreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExpressiveFilterChip(selected = true, onClick = {}, label = "All", icon = Icons.Outlined.Groups)
        ExpressiveFilterChip(selected = false, onClick = {}, label = "Chat", icon = Icons.Outlined.ChatBubbleOutline)
      }
    }
  }
}

@Preview
@Composable
internal fun GroupHeaderPreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GroupHeader(title = "Today", count = 3, countDescription = "3 people")
        GroupHeader(title = "Last week", count = 12, countDescription = "12 people")
        GroupHeader(title = "December", count = 187, countDescription = "187 people")
      }
    }
  }
}

@Preview
@Composable
internal fun ExpressiveFloatingToolbarPreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      ExpressiveFloatingToolbar(
        onFabClick = {},
        fabIcon = Icons.Outlined.Edit,
        fabContentDescription = "Quick note",
        modifier = Modifier.width(360.dp),
      ) {
        ExpressiveToolbarDestination(icon = Icons.Outlined.Groups, label = "People", selected = true, onClick = {})
        ExpressiveToolbarDestination(
          icon = Icons.Outlined.Inventory2,
          label = "Archived",
          selected = false,
          onClick = {},
        )
        ExpressiveToolbarDestination(icon = Icons.Outlined.Settings, label = "Settings", selected = false, onClick = {})
      }
    }
  }
}

/** La paleta dinàmica amb una llavor fixa (blau), com si el fons de pantalla fos blau; en clar i fosc segons el `uiMode`. */
@Preview
@Composable
internal fun DynamicExpressivePreview() {
  ConversesPreviewSurface {
    CompositionLocalProvider(LocalDynamicSeed provides Color(0xFF1A73E8)) {
      ExpressiveTheme {
        Surface(color = Expressive.colors.background) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Converses", style = ExpressiveType.display(34.sp), color = Expressive.colors.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ExpressiveFilterChip(selected = true, onClick = {}, label = "All", icon = Icons.Outlined.Groups)
              ExpressiveFilterChip(
                selected = false,
                onClick = {},
                label = "Chat",
                icon = Icons.Outlined.ChatBubbleOutline,
              )
            }
            GroupHeader(title = "Today", count = 3, countDescription = "3 people")
            ExpressiveFloatingToolbar(
              onFabClick = {},
              fabIcon = Icons.Outlined.Edit,
              fabContentDescription = "Quick note",
              modifier = Modifier.width(360.dp),
            ) {
              ExpressiveToolbarDestination(
                icon = Icons.Outlined.Groups,
                label = "People",
                selected = true,
                onClick = {},
              )
              ExpressiveToolbarDestination(
                icon = Icons.Outlined.Settings,
                label = "Settings",
                selected = false,
                onClick = {},
              )
            }
          }
        }
      }
    }
  }
}

/** Una persona sense color (o amb «Color de la persona» apagat) amb la paleta dinàmica blava: tot surt dels neutres. */
@Preview
@Composable
internal fun DynamicNeutralPersonPreview() {
  ConversesPreviewSurface {
    CompositionLocalProvider(LocalDynamicSeed provides Color(0xFF1A73E8)) {
      ExpressiveTheme {
        val palette = rememberPersonPalette(null)
        Surface(color = palette.detailBackground) {
          Row(
            modifier = Modifier.padding(16.dp).width(320.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = palette.surface, modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(shape = CircleShape, color = palette.avatar, modifier = Modifier.size(48.dp)) {}
                Column {
                  Text("MARTA SOLER", style = ExpressiveType.overline, color = palette.accent)
                  Text("I told her I can't make it", style = ExpressiveType.body, color = Expressive.colors.ink)
                }
              }
            }
            Surface(shape = CircleShape, color = palette.featured) {
              Text("1", color = palette.onFeatured, modifier = Modifier.padding(12.dp))
            }
          }
        }
      }
    }
  }
}

private const val FeaturedQuote = "I told her I can't make it on Friday, but we could try next week."

@Composable
private fun FeaturedCardSample(
  color: AvatarColor?,
  quote: String = FeaturedQuote,
) {
  ConversesPreviewSurface {
    ExpressiveTheme {
      Surface(color = Expressive.colors.background) {
        // La targeta usa sempre el color de l'avatar (també sense color a la persona: el del seu nom)
        val palette = rememberAvatarPalette(color ?: AvatarColor.forName("Marta Soler"))
        FeaturedCard(
          overline = "MARTA SOLER · CHAT · 20 MIN. AGO",
          quote = "“$quote”",
          palette = palette,
          onClick = {},
          onAdd = {},
          addDescription = "Add an entry for Marta",
          modifier = Modifier.padding(16.dp).width(360.dp),
        )
      }
    }
  }
}

/** La targeta destacada amb una persona de color (menta); en clar i fosc segons el `uiMode`. */
@Preview
@Composable
internal fun FeaturedCardPreview() {
  FeaturedCardSample(AvatarColor.Mint)
}

/** Persona sense color: la targeta surt en tinta amb el text del fons. */
@Preview
@Composable
internal fun FeaturedCardNeutralPreview() {
  FeaturedCardSample(null)
}

/** Una cita molt llarga: es talla amb «…» i no arriba a la galeta (es veu bé amb la lletra al doble). */
@Preview
@Composable
internal fun FeaturedCardLongQuotePreview() {
  FeaturedCardSample(
    AvatarColor.Mint,
    quote =
      "I told her I can't make it on Friday, but we could try next week, or the one after that, " +
        "or whenever the schedule finally calms down a bit, because honestly this month has been " +
        "completely out of control and I don't want to promise anything I can't keep, you know?",
  )
}

@Composable
private fun PersonExpressiveThemeSample(color: AvatarColor?) {
  ConversesPreviewSurface {
    PersonExpressiveTheme(color) {
      val palette = rememberPersonPalette(color)
      Surface(color = palette.detailBackground) {
        Column(
          modifier = Modifier.padding(16.dp).width(320.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Avatar(
            initials = "MS",
            shape = AvatarShape.Cookie9Sided,
            color = color ?: AvatarColor.Sand,
            size = 200.dp,
            initialsStyle = ExpressiveType.display(64.sp),
          )
          WideTitle(text = "Marta Soler", color = palette.accent)
          Box(
            modifier =
              Modifier
                .height(64.dp)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.onPrimaryFixedVariant, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Text("New entry", color = MaterialTheme.colorScheme.primaryFixed)
          }
        }
      }
    }
  }
}

/** El tema d'una persona (menta) amb l'avatar gran; en clar i fosc segons el `uiMode`. */
@Preview
@Composable
internal fun PersonExpressiveThemePreview() {
  PersonExpressiveThemeSample(AvatarColor.Mint)
}

/** El tema d'una persona sense color: la família primary és la tinta. */
@Preview
@Composable
internal fun PersonExpressiveThemeNeutralPreview() {
  PersonExpressiveThemeSample(null)
}

@Composable
private fun DetailPartsSurface(content: @Composable () -> Unit) {
  ConversesPreviewSurface {
    PersonExpressiveTheme(AvatarColor.Mint) {
      val palette = rememberPersonPalette(AvatarColor.Mint)
      Surface(color = palette.detailBackground) {
        Column(modifier = Modifier.padding(16.dp).width(360.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          content()
        }
      }
    }
  }
}

/** Les tres rajoles de recompte: marcades, una desmarcada i números de tres xifres. */
@Preview
@Composable
internal fun CountTilesPreview() {
  DetailPartsSurface {
    val accent = rememberPersonPalette(AvatarColor.Mint).accent
    CountTiles(
      tiles =
        listOf(
          CountTile("Me", 9, true, "Me, 9 entries"),
          CountTile("Marta", 14, true, "Marta, 14 entries"),
          CountTile("Notes", 3, true, "Notes, 3 entries"),
        ),
      onToggle = {},
      accent = accent,
    )
    CountTiles(
      tiles =
        listOf(
          CountTile("Me", 9, true, "Me, 9 entries"),
          CountTile("Marta", 14, false, "Marta, 14 entries"),
          CountTile("Notes", 3, true, "Notes, 3 entries"),
        ),
      onToggle = {},
      accent = accent,
    )
    CountTiles(
      tiles =
        listOf(
          CountTile("Me", 128, true, "Me, 128 entries"),
          CountTile("Marta", 342, true, "Marta, 342 entries"),
          CountTile("Notes", 105, false, "Notes, 105 entries"),
        ),
      onToggle = {},
      accent = accent,
    )
  }
}

@Preview
@Composable
internal fun ChannelPillPreview() {
  DetailPartsSurface {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      ChannelPill("WhatsApp", Icons.Outlined.ChatBubbleOutline)
      ChannelPill("In person", Icons.Outlined.Groups)
    }
  }
}

/** La línia de dades: plegada, desplegada i amb una sola dada curta. */
@Preview
@Composable
internal fun FactsLinePreview() {
  DetailPartsSurface {
    val facts =
      listOf(
        FactLine("Birthday", "12 March"),
        FactLine("Works at", "Acme Industrial Supplies"),
        FactLine("City", "Barcelona"),
        FactLine("Likes", "Climbing and long walks on the beach"),
      )
    FactsLine(facts, expanded = false, onToggle = {}, toggleDescription = "Show all")
    FactsLine(facts, expanded = true, onToggle = {}, toggleDescription = "Show less")
    FactsLine(facts.take(1), expanded = false, onToggle = {}, toggleDescription = "Show all")
  }
}

private const val LongBubbleText =
  "We talked for almost an hour about the move, the new job, the dog and everything in between, and in the end " +
    "she said she would let me know by the end of the month, which I took as a polite maybe."

@Composable
private fun TimelineBubblesSample(color: AvatarColor?) {
  ConversesPreviewSurface {
    PersonExpressiveTheme(color) {
      val palette = rememberPersonPalette(color)
      Surface(color = palette.detailBackground) {
        Column(modifier = Modifier.padding(16.dp).width(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          TimelineBubble(BubbleStyle.Person, "MARTA · 18:42 · CHAT", "I can't make it on Friday.", {}, "Marta", palette)
          TimelineBubble(BubbleStyle.Me, "ME · 18:44 · CHAT", "No worries, next week then?", {}, "Me", palette)
          TimelineBubble(BubbleStyle.Note, "NOTE · 19:10 · IN PERSON", LongBubbleText, {}, "Note", palette)
        }
      }
    }
  }
}

/** Les tres bombolles de la cronologia (persona, jo i apunt), amb una de cinc línies; Menta. */
@Preview
@Composable
internal fun TimelineBubblesPreview() {
  TimelineBubblesSample(AvatarColor.Mint)
}

/** Les bombolles amb una persona sense color. */
@Preview
@Composable
internal fun TimelineBubblesNeutralPreview() {
  TimelineBubblesSample(null)
}

/** Les rajoles QUAN i ON: amb i sense línia de sota, i amb un valor llarg («fa 3 setmanes»). */
@Preview
@Composable
internal fun EntryInfoTilesPreview() {
  EntryInfoTilesSample(AvatarColor.Mint)
}

@Preview
@Composable
internal fun EntryInfoTilesNeutralPreview() {
  EntryInfoTilesSample(null)
}

@Composable
private fun EntryInfoTilesSample(color: AvatarColor?) {
  ConversesPreviewSurface {
    PersonExpressiveTheme(color) {
      val palette = rememberPersonPalette(color)
      Surface(color = palette.detailBackground) {
        Column(modifier = Modifier.padding(16.dp).width(360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EntryInfoTile("WHEN", "2 h ago", "Today, at 19:12", palette, Modifier.weight(3f))
            EntryInfoTile("WHERE", "Chat", "WhatsApp", palette, Modifier.weight(2f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EntryInfoTile("WHEN", "3 weeks ago", null, palette, Modifier.weight(3f))
            EntryInfoTile("WHERE", "In person", null, palette, Modifier.weight(2f))
          }
        }
      }
    }
  }
}

/** La graella d'accions, amb una acció desactivada. */
@Preview
@Composable
internal fun EntryActionGridPreview() {
  EntryActionGridSample(AvatarColor.Mint)
}

@Preview
@Composable
internal fun EntryActionGridNeutralPreview() {
  EntryActionGridSample(null)
}

/** La graella compacta del panell de la tauleta: una sola fila. */
@Preview
@Composable
internal fun EntryActionGridCompactPreview() {
  EntryActionGridSample(AvatarColor.Mint, compact = true)
}

@Composable
private fun EntryActionGridSample(
  color: AvatarColor?,
  compact: Boolean = false,
) {
  ConversesPreviewSurface {
    PersonExpressiveTheme(color) {
      val palette = rememberPersonPalette(color)
      Surface(color = palette.detailBackground) {
        EntryActionGrid(
          primaryIcon = Icons.Outlined.Edit,
          primaryLabel = "Edit",
          onPrimary = {},
          actions =
            listOf(
              EntryGridAction(Icons.Outlined.ContentCopy, "Copy", onClick = {}),
              EntryGridAction(Icons.Outlined.SwapHoriz, "Move", onClick = {}),
              EntryGridAction(Icons.Outlined.DeleteSweep, "Delete the day", enabled = false, onClick = {}),
              EntryGridAction(Icons.Outlined.Delete, "Delete", onClick = {}),
            ),
          palette = palette,
          compact = compact,
          modifier = Modifier.padding(16.dp).width(360.dp),
        )
      }
    }
  }
}

/** El selector Qui de 14d: Jo triada, la persona amb inicials i Apunt, en 360 dp. */
@Preview
@Composable
internal fun WhoOptionsPreview() {
  ConversesPreviewSurface {
    PersonExpressiveTheme(AvatarColor.Mint) {
      val palette = rememberPersonPalette(AvatarColor.Mint)
      val colors = Expressive.colors
      Surface(color = palette.detailBackground) {
        Row(
          modifier = Modifier.padding(16.dp).width(360.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          WhoOption(
            selected = true,
            onClick = {},
            shape = ExpressiveShapes.Circle,
            containerColor = colors.ink,
            contentColor = colors.background,
            label = "Me",
            modifier = Modifier.weight(1f),
            pulseTarget = ExpressiveShapes.Cookie9Sided,
          ) { Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(36.dp)) }
          WhoOption(
            selected = false,
            onClick = {},
            shape = ExpressiveShapes.Clover4Leaf,
            containerColor = palette.avatar,
            contentColor = palette.accent,
            label = "Maximilià",
            modifier = Modifier.weight(1f),
          ) { Text("MP", style = ExpressiveType.display(26.sp)) }
          WhoOption(
            selected = false,
            onClick = {},
            shape = ExpressiveShapes.Cookie9Sided,
            containerColor = colors.neutral,
            contentColor = colors.ink,
            label = "Note",
            modifier = Modifier.weight(1f),
          ) { Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(36.dp)) }
        }
      }
    }
  }
}

@Preview
@Composable
internal fun ExpressiveFilterChipPreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExpressiveFilterChip(label = "Chat", selected = true, onClick = {})
        ExpressiveFilterChip(label = "In person", selected = false, onClick = {})
      }
    }
  }
}

@Preview
@Composable
internal fun InfoPillPreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      Column(modifier = Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoPill(Icons.Outlined.Schedule, "Now", "Thu 27 Nov, 16:20", onClick = {}, contentDescription = "When")
        InfoPill(
          Icons.Outlined.Schedule,
          "Thursday 27 November 2026",
          "16:20",
          onClick = {},
          contentDescription = "When",
        )
      }
    }
  }
}

@Preview
@Composable
internal fun SaveCookiePreview() {
  ConversesPreviewSurface {
    ExpressiveTheme {
      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        SaveCookie(onClick = {}, label = "Save", contentDescription = "Save", enabled = true)
        SaveCookie(onClick = {}, label = "Save", contentDescription = "Save", enabled = false)
      }
    }
  }
}
