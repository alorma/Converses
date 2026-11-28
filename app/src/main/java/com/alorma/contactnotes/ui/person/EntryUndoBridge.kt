package com.alorma.contactnotes.ui.person

import com.alorma.contactnotes.data.db.EntryEntity
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Porta l'entrada esborrada des de la pantalla de l'entrada fins al detall de la mateixa persona, que mostra el
 * «Desfés». Hi ha un canal per persona: el detall d'una altra no se'n queda l'esdeveniment. Espera (canal amb buffer)
 * fins que el detall torna a escoltar, i es lliura un sol cop.
 */
class EntryUndoBridge {
  private val channels = ConcurrentHashMap<Long, Channel<EntryEntity>>()

  private fun channel(personId: Long) = channels.getOrPut(personId) { Channel(Channel.BUFFERED) }

  fun deleted(personId: Long): Flow<EntryEntity> = channel(personId).receiveAsFlow()

  fun post(entry: EntryEntity) {
    channel(entry.personId).trySend(entry)
  }
}
