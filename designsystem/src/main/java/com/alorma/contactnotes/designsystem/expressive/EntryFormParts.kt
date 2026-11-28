@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon

private val WhoOptionSize = 92.dp

/**
 * Una opció del selector «Qui» (14d): una forma (un `Surface` d'M3 de com a màxim 92 dp que s'encongeix si no hi cap),
 * l'etiqueta a sota i, si està triada, una barreta de 24x4 dp. Tota la columna és un sol `selectable` de ràdio.
 * Els colors no canvien en triar: la triada té l'etiqueta en pes 800 i tinta. En triar-la, la forma fa un pols cap a
 * [pulseTarget] i torna ([rememberMorphPulse]); en prémer, un morph cap al cercle.
 * [content] (icona o inicials) és decoració: l'accessibilitat llegeix [label].
 */
@Composable
fun WhoOption(
  selected: Boolean,
  onClick: () -> Unit,
  shape: RoundedPolygon,
  containerColor: Color,
  contentColor: Color,
  label: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  pulseTarget: RoundedPolygon = ExpressiveShapes.Circle,
  content: @Composable () -> Unit,
) {
  val colors = Expressive.colors
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val morphShape = rememberMorphPulse(shape, pulseTarget, trigger = if (selected) true else null, pressed = pressed)
  Column(
    modifier =
      modifier.selectable(
        selected = selected,
        enabled = enabled,
        interactionSource = interactionSource,
        indication = null,
        role = Role.RadioButton,
        onClick = onClick,
      ),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
      val size: Dp = minOf(WhoOptionSize, maxWidth)
      Surface(
        modifier =
          Modifier
            .size(size)
            .clearAndSetSemantics {},
        shape = morphShape,
        color = containerColor,
        contentColor = contentColor,
      ) {
        // El ripple va dins del Surface perquè quedi retallat per la forma
        Box(
          modifier = Modifier.fillMaxSize().indication(interactionSource, ripple()),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            content()
          }
        }
      }
    }
    Spacer(Modifier.height(8.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 15.sp),
      fontWeight = FontWeight(if (selected) 800 else 600),
      color = if (selected) colors.ink else colors.inkSecondary,
      textAlign = TextAlign.Center,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(4.dp))
    if (selected) {
      Spacer(Modifier.size(width = 24.dp, height = 4.dp).background(colors.ink, RoundedCornerShape(2.dp)))
    } else {
      Spacer(Modifier.height(4.dp))
    }
  }
}

/**
 * Xip del camp «On» (14d): `FilterChip` d'M3 de 44 dp i radi 16. Triat, en tinta amb `check` i pes 800; sense triar,
 * en neutre i pes 600; sense vora.
 */
@Composable
fun ExpressiveFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = Expressive.colors
  FilterChip(
    selected = selected,
    onClick = onClick,
    modifier = modifier.heightIn(min = 44.dp),
    label = {
      Text(label, fontSize = 15.sp, fontWeight = FontWeight(if (selected) 800 else 600))
    },
    leadingIcon =
      if (selected) {
        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
      } else {
        null
      },
    shape = RoundedCornerShape(16.dp),
    colors =
      FilterChipDefaults.filterChipColors(
        containerColor = colors.neutral,
        labelColor = colors.ink,
        selectedContainerColor = colors.ink,
        selectedLabelColor = colors.background,
        selectedLeadingIconColor = colors.background,
      ),
    border = null,
  )
}

/**
 * Píndola d'informació clicable de 72 dp (la «Quan» de 14d): neutra, amb [icon], el [title] a 17 sp pes 800 i el
 * [subtitle] a 13 sp. L'accessibilitat llegeix [contentDescription] com un sol element.
 */
@Composable
fun InfoPill(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val colors = Expressive.colors
  Surface(
    onClick = onClick,
    modifier = modifier.semantics(mergeDescendants = true) { this.contentDescription = contentDescription },
    shape = RoundedCornerShape(36.dp),
    color = colors.neutral,
    contentColor = colors.ink,
  ) {
    Row(
      modifier = Modifier.heightIn(min = 72.dp).padding(horizontal = 20.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight(800))
        Text(subtitle, fontSize = 13.sp, color = colors.inkSecondary)
      }
    }
  }
}

/**
 * «Desa» de 14d: galeta de 96 dp ([ShapeButton]) amb `check` de 32 dp i [label] a 14 sp pes 800. [contentDescription]
 * és el que llegeix TalkBack (varia segons la pantalla). Desactivada: colors desactivats d'M3 i sense morph.
 */
@Composable
fun SaveCookie(
  onClick: () -> Unit,
  label: String,
  contentDescription: String,
  enabled: Boolean,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  ShapeButton(
    onClick = onClick,
    shape = ExpressiveShapes.Cookie9Sided,
    size = 96.dp,
    containerColor = scheme.onPrimaryFixedVariant,
    contentColor = scheme.primaryFixed,
    contentDescription = contentDescription,
    modifier = modifier,
    enabled = enabled,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(32.dp))
      Text(
        label,
        modifier = Modifier.widthIn(max = 68.dp),
        fontWeight = FontWeight(800),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 14.sp),
      )
    }
  }
}
