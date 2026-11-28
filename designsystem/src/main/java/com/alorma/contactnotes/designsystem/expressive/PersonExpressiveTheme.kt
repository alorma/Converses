package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.alorma.contactnotes.designsystem.theme.LocalPersonColorTheme
import com.alorma.contactnotes.shared.AvatarColor

/**
 * Família primary d'una persona: la del seu color, o [ink] si no en té o «Color de la persona» està apagat (amb
 * color dinàmic, la tinta dinàmica: així una persona sense color no surt crema).
 */
fun personPrimaryFixed(
  color: AvatarColor?,
  personColor: Boolean,
  ink: FixedColors,
): FixedColors = color.primaryFixed(personColor, ink)

/**
 * Tema de les pantalles d'una persona: l'`ExpressiveTheme` de l'app amb la família primary «fixed» del color de la
 * persona ([personPrimaryFixed]). La resta de l'esquema no canvia.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PersonExpressiveTheme(
  color: AvatarColor?,
  content: @Composable () -> Unit,
) {
  ExpressiveTheme {
    val personColor = LocalPersonColorTheme.current
    val ink = LocalInkFixed.current
    val base = MaterialTheme.colorScheme
    val scheme =
      remember(base, color, personColor, ink) { base.withPrimaryFixed(personPrimaryFixed(color, personColor, ink)) }
    MaterialExpressiveTheme(
      colorScheme = scheme,
      motionScheme = MaterialTheme.motionScheme,
      shapes = MaterialTheme.shapes,
      typography = MaterialTheme.typography,
      content = content,
    )
  }
}
