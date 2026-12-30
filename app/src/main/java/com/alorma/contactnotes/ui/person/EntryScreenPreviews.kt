package com.alorma.contactnotes.ui.person

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alorma.contactnotes.data.db.EntryEntity
import com.alorma.contactnotes.data.db.PersonEntity
import com.alorma.contactnotes.data.db.color
import com.alorma.contactnotes.designsystem.expressive.PersonExpressiveTheme
import com.alorma.contactnotes.designsystem.preview.ConversesPreviewTheme
import com.alorma.contactnotes.ui.preview.PreviewData
import java.time.Instant

private const val TwoHoursMillis = 2 * 60 * 60 * 1000L

@Composable
private fun EntryScreenPreview(
  entry: EntryEntity,
  person: PersonEntity = PreviewData.marta,
  customChannelName: String? = null,
  dayCount: Int = 3,
  inPane: Boolean = false,
) {
  ConversesPreviewTheme {
    PersonExpressiveTheme(person.color) {
      EntryScreen(
        person = person,
        entry = entry,
        customChannelName = customChannelName,
        dayCount = dayCount,
        // Fix: la captura no pot dependre de l'hora a la qual s'executa
        now = Instant.ofEpochMilli(entry.occurredAt + TwoHoursMillis),
        onBack = {},
        onEdit = {},
        onCopy = {},
        onMove = {},
        onDeleteDay = {},
        onDelete = {},
        inPane = inPane,
      )
    }
  }
}

private val heardEntry = PreviewData.martaEntries[1]
private val saidEntry = PreviewData.martaEntries[0]
private val noteEntry = PreviewData.martaEntries[2]

/** Una cosa que va dir ella, amb canal propi i més entrades aquell dia. */
@PreviewLightDark
@Composable
internal fun EntryScreenHeardPreview() = EntryScreenPreview(heardEntry, customChannelName = "Signal")

/** Una cosa que vaig dir jo, sense canal propi i amb una sola entrada aquell dia: «Esborra el dia» desactivat. */
@PreviewLightDark
@Composable
internal fun EntryScreenSaidPreview() = EntryScreenPreview(saidEntry, dayCount = 1)

@PreviewLightDark
@Composable
internal fun EntryScreenNotePreview() = EntryScreenPreview(noteEntry)

/** Panell de la tauleta: les accions en una sola fila. */
@Preview(widthDp = 560, heightDp = 700)
@Composable
internal fun EntryScreenPanePreview() = EntryScreenPreview(heardEntry, customChannelName = "Signal", inPane = true)

/** Nom i text llargs: pensat per veure'l amb la lletra al doble. */
@PreviewLightDark
@Composable
internal fun EntryScreenLongPreview() =
  EntryScreenPreview(
    entry =
      heardEntry.copy(
        text =
          "She told me she moved flats, that the new one is on the fourth floor with no lift, that the neighbours " +
            "are lovely, that the landlord still has not fixed the boiler, and that she would love to have us over " +
            "once the boxes are gone. I said I would bring the plants.",
      ),
    person = PreviewData.marta.copy(name = "Maria Montserrat Puig i Ferrer"),
    customChannelName = "Family group",
  )
