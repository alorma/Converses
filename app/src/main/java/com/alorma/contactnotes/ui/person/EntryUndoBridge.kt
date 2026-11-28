package com.alorma.contactnotes.ui.person

import com.alorma.contactnotes.data.db.EntryEntity
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Porta l'entrada esborrada des de la pantalla de l'entrada fins al detall, que mostra el «Desfés». L'esdeveniment
 * espera (canal amb buffer) fins que el detall torna a escoltar, i es lliura un sol cop.
 */
class EntryUndoBridge {
  private val channel = Channel<EntryEntity>(Channel.BUFFERED)

  val deleted: Flow<EntryEntity> = channel.receiveAsFlow()

  fun post(entry: EntryEntity) {
    channel.trySend(entry)
  }
}
