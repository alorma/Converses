package com.alorma.contactnotes.designsystem.expressive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Rajola d'informació de la pantalla de l'entrada («QUAN», «ON»): [overline] petit en l'accent, [value] gran en una
 * fila de 48 dp (s'encongeix de 44 a 16 sp i, si cal, passa a dues línies: mai es talla) i, si n'hi ha, [supporting] a sota.
 */
@Composable
fun EntryInfoTile(
  overline: String,
  value: String,
  supporting: String?,
  palette: PersonPalette,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(32.dp),
    color = palette.surface,
    contentColor = Expressive.colors.ink,
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(overline, style = ExpressiveType.overline, color = palette.accent)
      // Primer s.encongeix en una línia (fins a 16 sp); només si ni així hi cap, passa a dues. Mai es talla amb «…»
      var wrap by remember(value) { mutableStateOf(false) }
      Row(modifier = Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = value,
          style = ExpressiveType.display(44.sp),
          maxLines = if (wrap) 2 else 1,
          overflow = TextOverflow.Clip,
          onTextLayout = { if (!wrap && it.hasVisualOverflow) wrap = true },
          autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 44.sp),
        )
      }
      if (supporting != null) {
        Text(supporting, style = MaterialTheme.typography.bodyMedium, color = Expressive.colors.inkSecondary)
      }
    }
  }
}

/** Una acció rodona de la graella: [description] és el que llegeix TalkBack (també desactivada). */
data class EntryGridAction(
  val icon: ImageVector,
  val description: String,
  val enabled: Boolean = true,
  val onClick: () -> Unit,
)

/**
 * Graella d'accions de l'entrada: l'acció principal («Edita», `Button` d'M3) a l'esquerra, al doble d'ample, i dues
 * columnes amb dues accions rodones cadascuna (`FilledIconButton`). Creix en alçada amb la lletra gran.
 */
@Composable
fun EntryActionGrid(
  primaryIcon: ImageVector,
  primaryLabel: String,
  onPrimary: () -> Unit,
  actions: List<EntryGridAction>,
  palette: PersonPalette,
  modifier: Modifier = Modifier,
  /** Panell de la tauleta: una sola fila de 64 dp (Edita en píndola i els quatre rodons de 56 dp). */
  compact: Boolean = false,
) {
  require(actions.size == 4) { "The grid has exactly four round actions" }
  val gap = 10.dp
  if (compact) {
    Row(
      modifier = modifier.fillMaxWidth().heightIn(min = 64.dp).height(IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(gap),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = onPrimary,
        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Icon(primaryIcon, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(8.dp))
        // Una sola línia: si no hi cap, s'encongeix en lloc de partir la paraula
        Text(
          text = primaryLabel,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          softWrap = false,
          autoSize =
            TextAutoSize.StepBased(
              minFontSize = 10.sp,
              maxFontSize = MaterialTheme.typography.titleMedium.fontSize,
            ),
        )
      }
      actions.forEach { action ->
        FilledIconButton(
          onClick = action.onClick,
          enabled = action.enabled,
          modifier = Modifier.size(56.dp),
          shape = CircleShape,
          colors =
            IconButtonDefaults.filledIconButtonColors(
              containerColor = palette.surface,
              contentColor = palette.accent,
            ),
        ) {
          Icon(action.icon, contentDescription = action.description)
        }
      }
    }
    return
  }
  Row(
    modifier = modifier.fillMaxWidth().heightIn(min = 236.dp).height(IntrinsicSize.Min),
    horizontalArrangement = Arrangement.spacedBy(gap),
  ) {
    Button(
      onClick = onPrimary,
      modifier = Modifier.weight(2f).fillMaxSize(),
      shape = RoundedCornerShape(44.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(primaryIcon, contentDescription = null, modifier = Modifier.size(32.dp))
        Text(primaryLabel, style = MaterialTheme.typography.titleMedium)
      }
    }
    actions.chunked(2).forEach { column ->
      Column(
        modifier = Modifier.weight(1f).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(gap),
      ) {
        column.forEach { action ->
          FilledIconButton(
            onClick = action.onClick,
            enabled = action.enabled,
            modifier = Modifier.weight(1f).fillMaxSize(),
            shape = CircleShape,
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = palette.surface,
                contentColor = palette.accent,
              ),
          ) {
            Icon(action.icon, contentDescription = action.description)
          }
        }
      }
    }
  }
}
