package io.github.gianpamx.koko.joingroup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_close
import koko.shared.generated.resources.join_close
import koko.shared.generated.resources.join_expired
import koko.shared.generated.resources.join_joining
import koko.shared.generated.resources.join_offline
import koko.shared.generated.resources.join_retry
import koko.shared.generated.resources.join_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Opened from a group's link: joins the group, then [onJoined] opens it. */
@Composable
fun JoinGroupScreen(
  groupId: String,
  inviteToken: String,
  onClose: () -> Unit,
  onJoined: () -> Unit,
) {
  val viewModel = koinViewModel<JoinGroupViewModel>(key = "$groupId/$inviteToken") { parametersOf(groupId, inviteToken) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnJoined by rememberUpdatedState(onJoined)
  LaunchedEffect(state.isJoined) {
    if (state.isJoined) currentOnJoined()
  }
  JoinGroupScreen(state, onClose = onClose, onRetry = viewModel::onRetry)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinGroupScreen(
  state: JoinGroupViewModel.State,
  onClose: () -> Unit = {},
  onRetry: () -> Unit = {},
) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(stringResource(Res.string.join_title)) },
        navigationIcon = {
          IconButton(onClick = onClose) {
            Icon(painterResource(Res.drawable.ic_close), contentDescription = stringResource(Res.string.join_close))
          }
        },
      )
    },
  ) { padding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      when (state.error) {
        null -> {
          CircularProgressIndicator()
          Text(stringResource(Res.string.join_joining), style = MaterialTheme.typography.bodyLarge)
        }
        JoinGroupViewModel.Error.Expired ->
          Text(stringResource(Res.string.join_expired), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        JoinGroupViewModel.Error.Offline -> {
          Text(stringResource(Res.string.join_offline), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
          Button(onClick = onRetry) { Text(stringResource(Res.string.join_retry)) }
        }
      }
    }
  }
}

@Preview
@Composable
private fun JoinGroupScreenLightPreview() {
  KokoTheme(darkTheme = false) { JoinGroupScreen(JoinGroupViewModel.State()) }
}

@Preview
@Composable
private fun JoinGroupScreenDarkPreview() {
  KokoTheme(darkTheme = true) { JoinGroupScreen(JoinGroupViewModel.State()) }
}

private val OfflineState = JoinGroupViewModel.State(isJoining = false, error = JoinGroupViewModel.Error.Offline)

@Preview
@Composable
private fun JoinGroupScreenOfflineLightPreview() {
  KokoTheme(darkTheme = false) { JoinGroupScreen(OfflineState) }
}

@Preview
@Composable
private fun JoinGroupScreenOfflineDarkPreview() {
  KokoTheme(darkTheme = true) { JoinGroupScreen(OfflineState) }
}
