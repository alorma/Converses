package com.alorma.contactnotes.ui.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alorma.contactnotes.data.sync.StartOverOutcome
import com.alorma.contactnotes.data.sync.SyncRepository
import com.alorma.contactnotes.data.tracking.EventTracker
import com.alorma.contactnotes.ui.tracking.Actions
import com.alorma.contactnotes.ui.tracking.StartOverResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** El que la pantalla ha de fer una sola vegada. */
enum class NoWordsEvent { Close, Offline, Failed }

/**
 * «No tinc les paraules» (13n). «Comença de nou» només es mostra si aquest dispositiu té dades. Quan comença, el
 * repositori passa a `Activating(replacing = true)` i les paraules noves les obre Sincronització: aquesta pantalla es
 * tanca. Mai porta noms ni dades de persones.
 */
class NoWordsViewModel(
  private val repository: SyncRepository,
  private val tracker: EventTracker,
) : ViewModel() {
  val canStartOver: StateFlow<Boolean> =
    repository.canStartOver.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

  private val mutableWorking = MutableStateFlow(false)

  /** Generant les paraules noves: els botons no es poden tornar a prémer. */
  val working: StateFlow<Boolean> = mutableWorking.asStateFlow()

  private val eventChannel = Channel<NoWordsEvent>(Channel.BUFFERED)
  val events: Flow<NoWordsEvent> = eventChannel.receiveAsFlow()

  /** «Comença de nou» ja confirmat. */
  fun onStartOver() {
    if (mutableWorking.value) return
    mutableWorking.value = true
    viewModelScope.launch {
      try {
        val outcome = repository.startOver()
        val (result, event) =
          when (outcome) {
            StartOverOutcome.Started -> StartOverResult.STARTED to NoWordsEvent.Close
            StartOverOutcome.Offline -> StartOverResult.OFFLINE to NoWordsEvent.Offline
            StartOverOutcome.Failed -> StartOverResult.FAILED to NoWordsEvent.Failed
          }
        tracker.trackAction(Actions.SyncStartOver(result))
        eventChannel.send(event)
      } finally {
        mutableWorking.value = false
      }
    }
  }

  /** La confirmació s'ha tancat sense continuar. */
  fun onStartOverDismissed() = tracker.trackAction(Actions.SyncStartOver(StartOverResult.CANCELLED))
}
