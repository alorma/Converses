@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode

private const val EntranceScale = 0.96f

/** `animateItem()` amb els specs del `MotionScheme` del tema: aparèixer i desaparèixer sense rebot, moure's amb molla. */
@Composable
fun LazyItemScope.expressiveItem(): Modifier {
  val motion = MaterialTheme.motionScheme
  return Modifier.animateItem(
    fadeInSpec = motion.defaultEffectsSpec(),
    placementSpec = motion.defaultSpatialSpec(),
    fadeOutSpec = motion.defaultEffectsSpec(),
  )
}

/**
 * Entrada amb molla: l'element creix de 0,96 a 1 el primer cop que surt. No es repeteix en fer scroll ni en tornar
 * d'una altra pantalla (es desa amb l'estat de l'element). Sense moviment amb les animacions del sistema
 * desactivades ([rememberReduceMotion]) ni a les previews.
 */
@Composable
fun Modifier.springEntrance(): Modifier {
  val still = rememberReduceMotion() || LocalInspectionMode.current
  var entered by rememberSaveable { mutableStateOf(false) }
  val scale = remember { Animatable(if (entered || still) 1f else EntranceScale) }
  val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
  LaunchedEffect(Unit) {
    entered = true
    scale.animateTo(1f, spec)
  }
  return graphicsLayer {
    scaleX = scale.value
    scaleY = scale.value
  }
}
