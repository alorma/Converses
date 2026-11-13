package com.alorma.contactnotes.ui.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.contactnotes.R
import com.alorma.contactnotes.designsystem.components.ConversesTopBar
import com.alorma.contactnotes.designsystem.components.GroupedListDefaults
import com.alorma.contactnotes.designsystem.components.readableWidth
import com.alorma.contactnotes.designsystem.components.rememberTopBarScrollBehavior
import org.koin.compose.viewmodel.koinViewModel

/**
 * «No tinc les paraules» (13n). [onClose] tanca el formulari, tant si l'usuari se'n va com si «Comença de nou» ja ha
 * passat a les paraules noves.
 */
@Composable
fun NoWordsScreen(
  onClose: () -> Unit,
  viewModel: NoWordsViewModel = koinViewModel(),
) {
  val canStartOver by viewModel.canStartOver.collectAsStateWithLifecycle()
  val working by viewModel.working.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  val resources = LocalResources.current
  val currentOnClose by rememberUpdatedState(onClose)
  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        NoWordsEvent.Close -> currentOnClose()
        NoWordsEvent.Offline -> snackbar.showSnackbar(resources.getString(R.string.sync_error_offline))
        NoWordsEvent.Failed -> snackbar.showSnackbar(resources.getString(R.string.sync_error_failed))
      }
    }
  }
  var confirming by rememberSaveable { mutableStateOf(false) }
  NoWordsContent(
    canStartOver = canStartOver,
    working = working,
    snackbar = snackbar,
    onClose = onClose,
    onStartOver = { confirming = true },
  )
  if (confirming) {
    StartOverDialog(
      onDismiss = {
        confirming = false
        viewModel.onStartOverDismissed()
      },
      onConfirm = {
        confirming = false
        viewModel.onStartOver()
      },
    )
  }
}

/** Les tres targetes numerades. La 2 només surt si aquest dispositiu té dades ([canStartOver]). */
@Composable
fun NoWordsContent(
  canStartOver: Boolean,
  working: Boolean,
  onClose: () -> Unit,
  onStartOver: () -> Unit,
  modifier: Modifier = Modifier,
  snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
  val scrollBehavior = rememberTopBarScrollBehavior()
  Scaffold(
    modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      ConversesTopBar(
        title = stringResource(R.string.sync_nw_title),
        scrollBehavior = scrollBehavior,
        navigationIcon = {
          FilledTonalIconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
          }
        },
      )
    },
    snackbarHost = { SnackbarHost(snackbar) },
  ) { padding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(padding)
          .verticalScroll(rememberScrollState())
          .readableWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      var number = 1
      NoWordsCard(number++, R.string.sync_nw_1t, R.string.sync_nw_1s)
      if (canStartOver) {
        NoWordsCard(number++, R.string.sync_nw_2t, R.string.sync_nw_2s) {
          OutlinedButton(onClick = onStartOver, enabled = !working) {
            if (working) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Text(stringResource(R.string.sync_restart), fontWeight = FontWeight.Bold)
            }
          }
        }
      }
      NoWordsCard(number, R.string.sync_nw_3t, R.string.sync_nw_3s)
    }
  }
}

@Composable
private fun NoWordsCard(
  number: Int,
  title: Int,
  body: Int,
  action: (@Composable () -> Unit)? = null,
) {
  Surface(shape = RoundedCornerShape(24.dp), color = GroupedListDefaults.containerColor) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(32.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(number.toString(), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(top = 4.dp),
        )
        Text(
          text = stringResource(body),
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (action != null) Box(Modifier.padding(top = 6.dp)) { action() }
      }
    }
  }
}

/** Confirmació de «Comença de nou» (13q): el botó principal en `err`. */
@Composable
fun StartOverDialog(
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.sync_c4_t)) },
    text = { Text(stringResource(R.string.sync_c4_b)) },
    confirmButton = {
      TextButton(onClick = onConfirm, colors = ErrorTextButtonColors()) {
        Text(stringResource(R.string.sync_restart), fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.sync_cancel)) } },
  )
}

/** Confirmació d'«Esborra el compte» (13q): el botó principal en `err`. */
@Composable
fun DeleteAccountDialog(
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.sync_c3_t)) },
    text = { Text(stringResource(R.string.sync_c3_b)) },
    confirmButton = {
      TextButton(onClick = onConfirm, colors = ErrorTextButtonColors()) {
        Text(stringResource(R.string.sync_c3_go), fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.sync_cancel)) } },
  )
}

@Composable
private fun ErrorTextButtonColors() = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
