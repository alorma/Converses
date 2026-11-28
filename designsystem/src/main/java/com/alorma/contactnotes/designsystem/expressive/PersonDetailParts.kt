@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Una rajola de recompte («Jo», «{nom}», «Apunts»): [description] és el que llegeix TalkBack. */
data class CountTile(
  val label: String,
  val count: Int,
  val checked: Boolean,
  val description: String,
)

/**
 * Fila de rajoles de recompte que fan de filtre: `ToggleButton` d'M3 connectats. Marcada: fons de l'app i número en
 * [accent]; desmarcada: transparent amb vora d'1 dp i text secundari.
 */
@Composable
fun CountTiles(
  tiles: List<CountTile>,
  onToggle: (index: Int) -> Unit,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val colors = Expressive.colors
  Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
    tiles.forEachIndexed { index, tile ->
      val shapes =
        when (index) {
          0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
          tiles.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
          else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        }
      ToggleButton(
        checked = tile.checked,
        onCheckedChange = { onToggle(index) },
        modifier = Modifier.weight(1f).heightIn(min = 88.dp).semantics { contentDescription = tile.description },
        shapes = shapes,
        colors =
          ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = colors.inkSecondary,
            checkedContainerColor = colors.background,
            checkedContentColor = colors.ink,
          ),
        border = if (tile.checked) null else BorderStroke(1.dp, colors.outlineVariant),
      ) {
        Column(
          modifier = Modifier.clearAndSetSemantics { },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = tile.count.toString(),
            style = ExpressiveType.display(30.sp),
            color = if (tile.checked) accent else colors.inkSecondary,
          )
          Text(
            text = tile.label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

/** Pastilla de canal (no clicable): icona de 18 dp i nom sobre el fons de l'app. */
@Composable
fun ChannelPill(
  label: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.heightIn(min = 36.dp),
    shape = CircleShape,
    color = Expressive.colors.background,
    contentColor = Expressive.colors.ink,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp).heightIn(min = 36.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
  }
}

/** Una dada de la persona (etiqueta i valor). */
data class FactLine(
  val label: String,
  val value: String,
)

/**
 * Les dades en una línia amb els valors separats per « · » (el primer en negreta). Tocar-la la desplega en una fila
 * per dada. Només és clicable si hi ha més d'una dada o el text no hi cap sencer ([toggleDescription] és l'acció).
 */
@Composable
fun FactsLine(
  facts: List<FactLine>,
  expanded: Boolean,
  onToggle: () -> Unit,
  toggleDescription: String,
  modifier: Modifier = Modifier,
) {
  val colors = Expressive.colors
  var overflows by remember { mutableStateOf(false) }
  val clickable = facts.size > 1 || overflows || expanded
  val click =
    if (clickable) {
      Modifier.clickable(
        onClickLabel = toggleDescription,
        role = Role.Button,
        onClick = onToggle,
      )
    } else {
      Modifier
    }
  if (expanded) {
    Column(modifier = modifier.fillMaxWidth().then(click), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      facts.forEach { fact ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(fact.label, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
          Text(fact.value, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
        }
      }
    }
  } else {
    val text =
      buildAnnotatedString {
        facts.forEachIndexed { index, fact ->
          if (index > 0) append(" · ")
          if (index ==
            0
          ) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(fact.value) }
          } else {
            append(fact.value)
          }
        }
      }
    Text(
      text = text,
      modifier = modifier.fillMaxWidth().then(click),
      style = MaterialTheme.typography.bodyMedium,
      color = colors.ink,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      onTextLayout = { overflows = it.hasVisualOverflow },
    )
  }
}

/** Qui parla en una bombolla de la cronologia: la persona, jo o un apunt. */
enum class BubbleStyle { Person, Me, Note }

private val PersonBubbleShape =
  RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomEnd = 32.dp, bottomStart = 10.dp)
private val MeBubbleShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomEnd = 10.dp, bottomStart = 32.dp)
private val NoteBubbleShape = RoundedCornerShape(24.dp)

/**
 * Bombolla de la cronologia (`Card` d'M3 clicable). Persona: [PersonPalette.surface] a l'esquerra; jo: tinta a la
 * dreta; apunt: sense fons i amb vora de 2 dp a tota l'amplada. [description] és el que llegeix TalkBack.
 */
@Composable
fun TimelineBubble(
  style: BubbleStyle,
  overline: String,
  text: String,
  onClick: () -> Unit,
  description: String,
  palette: PersonPalette,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val shape =
    when (style) {
      BubbleStyle.Person -> PersonBubbleShape
      BubbleStyle.Me -> MeBubbleShape
      BubbleStyle.Note -> NoteBubbleShape
    }
  val container =
    if (style ==
      BubbleStyle.Person
    ) {
      palette.surface
    } else if (style == BubbleStyle.Me) {
      scheme.primary
    } else {
      Color.Transparent
    }
  val content = if (style == BubbleStyle.Me) scheme.onPrimary else Expressive.colors.ink
  val overlineColor = if (style == BubbleStyle.Me) scheme.onPrimary else palette.accent
  val sides =
    when (style) {
      BubbleStyle.Person -> Modifier.padding(end = 36.dp)
      BubbleStyle.Me -> Modifier.padding(start = 36.dp)
      BubbleStyle.Note -> Modifier
    }
  Card(
    onClick = onClick,
    modifier =
      modifier.fillMaxWidth().then(sides).clearAndSetSemantics {
        contentDescription = description
        role = Role.Button
        onClick {
          onClick()
          true
        }
      },
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    border = if (style == BubbleStyle.Note) BorderStroke(2.dp, palette.avatar) else null,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(overline, style = ExpressiveType.overline, color = overlineColor)
      Text(text, style = ExpressiveType.body.copy(fontSize = 17.sp), color = content)
    }
  }
}
