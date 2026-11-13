package com.alorma.contactnotes.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Fila d'ajustos sobre `surface-card`; la forma ve de la posició dins el grup (24 als extrems, 6 entre files).
 * `modifier` va fora del retall de la forma; el que ha de rebre clics, dins d'ella, va a `contentModifier`.
 */
@Composable
fun SettingRow(
  title: String,
  shape: Shape,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  icon: ImageVector? = null,
  onClick: (() -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
  contentModifier: Modifier = Modifier,
  /** Al costat del títol, com l'etiqueta PRO. */
  titleBadge: (@Composable () -> Unit)? = null,
  /** El color de la icona i del subtítol, com `err` a «dispositiu tret»; sense especificar, els de sempre. */
  accentColor: Color = Color.Unspecified,
  /** Pinta també el títol amb [accentColor], com «Esborra el compte». */
  accentTitle: Boolean = false,
  /** `false` mentre una acció llarga corre; només té efecte amb [onClick]. */
  enabled: Boolean = true,
) {
  val content = @Composable {
    ListItem(
      modifier = contentModifier,
      headlineContent = {
        if (titleBadge == null) {
          Text(title, fontWeight = FontWeight.SemiBold)
        } else {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
            titleBadge()
          }
        }
      },
      supportingContent = subtitle?.let { { Text(it) } },
      leadingContent = icon?.let { { Icon(it, contentDescription = null) } },
      trailingContent = trailing,
      colors =
        if (accentColor == Color.Unspecified) {
          ListItemDefaults.colors(containerColor = Color.Transparent)
        } else {
          ListItemDefaults.colors(
            containerColor = Color.Transparent,
            leadingIconColor = accentColor,
            supportingColor = accentColor,
            headlineColor = if (accentTitle) accentColor else Color.Unspecified,
          )
        },
    )
  }
  if (onClick != null) {
    Surface(
      onClick = onClick,
      enabled = enabled,
      shape = shape,
      color = GroupedListDefaults.containerColor,
      modifier = modifier.fillMaxWidth(),
    ) {
      content()
    }
  } else {
    Surface(shape = shape, color = GroupedListDefaults.containerColor, modifier = modifier.fillMaxWidth()) { content() }
  }
}

@Composable
fun SettingSwitchRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  shape: Shape,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  icon: ImageVector? = null,
  /** `false` quan el canvi no és immediat (cal desbloquejar abans) i qui crida vibra en aplicar-lo. */
  haptic: Boolean = true,
) {
  val haptics = rememberConversesHaptics()
  SettingRow(
    title = title,
    shape = shape,
    subtitle = subtitle,
    icon = icon,
    modifier = modifier,
    contentModifier =
      Modifier.toggleable(
        value = checked,
        role = Role.Switch,
        onValueChange = {
          if (haptic) haptics.toggle(it)
          onCheckedChange(it)
        },
      ),
    trailing = { ConversesSwitch(checked = checked, onCheckedChange = null) },
  )
}
