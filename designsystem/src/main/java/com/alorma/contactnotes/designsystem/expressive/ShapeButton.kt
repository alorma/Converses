@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

/**
 * Botó amb la forma d'un polígon arrodonit, basat en el `FilledIconButton` de Material 3 (ripple i colors).
 * En prémer-lo, o mentre [selected] és cert, la forma fa un morph cap a un cercle amb el `fastSpatialSpec`
 * del tema ([MorphShape]; Material només anima formes de cantonades arrodonides). Amb les animacions del
 * sistema desactivades ([rememberReduceMotion]) salta directament a la forma final.
 * La icona es dibuixa amb la mida dels tokens d'`IconButtonDefaults` segons [size]: petita (24 dp) per sota de 56 dp,
 * gran (32 dp) fins a 80 dp i extra gran (40 dp) per sobre. Hi ha un sol focus de teclat (el de l'àrea exterior).
 * Si [selected] no és nul, el botó és un commutador i ho exposa a l'accessibilitat.
 * L'àrea tàctil és com a mínim de 48 dp encara que [size] sigui més petit.
 */
@Composable
fun ShapeButton(
  onClick: () -> Unit,
  shape: RoundedPolygon,
  size: Dp,
  containerColor: Color,
  contentColor: Color,
  contentDescription: String?,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  selected: Boolean? = null,
  /** Mida de la icona; si és `null`, la dels tokens segons [size]. */
  iconSize: Dp? = null,
) {
  val resolvedIconSize =
    iconSize
      ?: when {
        size < 56.dp -> IconButtonDefaults.smallIconSize
        size <= 80.dp -> IconButtonDefaults.largeIconSize
        else -> IconButtonDefaults.extraLargeIconSize
      }
  ShapeButton(
    onClick = onClick,
    shape = shape,
    size = size,
    containerColor = containerColor,
    contentColor = contentColor,
    contentDescription = contentDescription,
    modifier = modifier,
    enabled = enabled,
    selected = selected,
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(resolvedIconSize))
  }
}

/** Com [ShapeButton] amb icona, però amb una ranura de [content] lliure (p. ex. icona i text de «Desa»). */
@Composable
fun ShapeButton(
  onClick: () -> Unit,
  shape: RoundedPolygon,
  size: Dp,
  containerColor: Color,
  contentColor: Color,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  selected: Boolean? = null,
  content: @Composable () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val morphShape = rememberMorphToCircle(shape, active = pressed || selected == true)

  // L'àrea tàctil exterior (>= 48 dp) té el clic i la semàntica; el botó de Material és només la part visible.
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .semantics {
          if (contentDescription != null) this.contentDescription = contentDescription
          if (selected != null) this.selected = selected
        }.clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = null,
          role = Role.Button,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    FilledIconButton(
      onClick = onClick,
      enabled = enabled,
      modifier = Modifier.size(size).focusProperties { canFocus = false }.clearAndSetSemantics {},
      shape = morphShape,
      colors =
        IconButtonDefaults.filledIconButtonColors(
          containerColor = containerColor,
          contentColor = contentColor,
        ),
      interactionSource = interactionSource,
      content = { content() },
    )
  }
}

/**
 * Forma que fa un pols de [shape] cap a [target] (anada i tornada, amb el `fastSpatialSpec` del tema) cada cop que
 * canvia [trigger] a un valor no nul (no a la primera composició), i un morph cap al cercle mentre [pressed].
 * Amb les animacions del sistema desactivades ([rememberReduceMotion]) no es mou.
 */
@Composable
internal fun rememberMorphPulse(
  shape: RoundedPolygon,
  target: RoundedPolygon,
  trigger: Any?,
  pressed: Boolean,
): Shape {
  val reduceMotion = rememberReduceMotion()
  val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
  val pulse = remember { Animatable(0f) }
  var first by remember { mutableStateOf(true) }
  LaunchedEffect(trigger) {
    if (!first && trigger != null && !reduceMotion) {
      pulse.animateTo(1f, spec)
      pulse.animateTo(0f, spec)
    } else {
      // Un pols interromput (se n'ha triat una altra) no deixa la forma a mig camí
      pulse.animateTo(0f, spec)
    }
    first = false
  }
  val pressProgress by animateFloatAsState(
    targetValue = if (pressed && !reduceMotion) 1f else 0f,
    animationSpec = spec,
    label = "shapePress",
  )
  // Una sola forma: el pols cap a [target] i, si [target] és el cercle, també el morph de prémer (el màxim dels dos)
  val morph = remember(shape, target) { Morph(shape.normalized(), target.normalized()) }
  val pressWeight = if (target === ExpressiveShapes.Circle) pressProgress else 0f
  return MorphShape(morph, maxOf(pressWeight, pulse.value).coerceIn(0f, 1f))
}

/**
 * Forma que fa un morph de [shape] a un cercle quan [active] és cert, amb el `fastSpatialSpec` del tema.
 * Amb les animacions del sistema desactivades ([rememberReduceMotion]) salta directament a la forma final.
 * La comparteixen `ShapeButton` i `ShapeFab`.
 */
@Composable
internal fun rememberMorphToCircle(
  shape: RoundedPolygon,
  active: Boolean,
): MorphShape {
  val reduceMotion = rememberReduceMotion()
  val progress by animateFloatAsState(
    targetValue = if (active) 1f else 0f,
    animationSpec = if (reduceMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "shapeMorph",
  )
  val morph = remember(shape) { Morph(shape.normalized(), ExpressiveShapes.Circle.normalized()) }
  return remember(morph, progress) { MorphShape(morph, progress.coerceIn(0f, 1f)) }
}
