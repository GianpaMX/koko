package io.github.gianpamx.koko.signin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.sign_in_connecting
import koko.shared.generated.resources.sign_in_failed
import koko.shared.generated.resources.sign_in_retry
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Shows [content] once this install has its account; until then, a wait or a retry. */
@Composable
fun SignInGate(content: @Composable () -> Unit) {
  val viewModel = koinViewModel<SignInViewModel>()
  val state by viewModel.state.collectAsStateWithLifecycle()
  if (state.isSignedIn) content() else SignInGate(state, onRetry = viewModel::onRetry)
}

@Composable
fun SignInGate(state: SignInViewModel.State, onRetry: () -> Unit = {}) {
  Surface(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.fillMaxSize().padding(32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (state.isFailed) {
        Text(stringResource(Res.string.sign_in_failed), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Button(onClick = onRetry) { Text(stringResource(Res.string.sign_in_retry)) }
      } else {
        CircularProgressIndicator()
        Text(stringResource(Res.string.sign_in_connecting), style = MaterialTheme.typography.bodyLarge)
      }
    }
  }
}

@Preview
@Composable
private fun SignInGateLightPreview() {
  KokoTheme(darkTheme = false) { SignInGate(SignInViewModel.State(isFailed = true)) }
}

@Preview
@Composable
private fun SignInGateDarkPreview() {
  KokoTheme(darkTheme = true) { SignInGate(SignInViewModel.State(isFailed = true)) }
}
