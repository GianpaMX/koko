package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.form_close
import koko.shared.generated.resources.ic_close
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The top bar of a full-screen form dialog (New group, Edit group, New/Edit expense): ✕, a title and
 * the filled button that saves. [actions] go before that button (Edit expense puts Delete there).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormTopBar(
  title: String,
  actionLabel: String,
  actionEnabled: Boolean,
  onClose: () -> Unit,
  onAction: () -> Unit,
  actions: @Composable RowScope.() -> Unit = {},
) {
  TopAppBar(
    title = { Text(title) },
    navigationIcon = {
      IconButton(onClick = onClose) {
        Icon(
          painter = painterResource(Res.drawable.ic_close),
          contentDescription = stringResource(Res.string.form_close),
        )
      }
    },
    actions = {
      actions()
      Button(
        onClick = onAction,
        enabled = actionEnabled,
        modifier = Modifier.padding(end = 12.dp),
      ) {
        Text(actionLabel)
      }
    },
    colors = TopAppBarDefaults.topAppBarColors(
      containerColor = MaterialTheme.colorScheme.surface,
    ),
  )
}

@Preview
@Composable
private fun FormTopBarLightPreview() {
  KokoTheme(darkTheme = false) { FormTopBar("New expense", "Save", actionEnabled = true, onClose = {}, onAction = {}) }
}

@Preview
@Composable
private fun FormTopBarDarkPreview() {
  KokoTheme(darkTheme = true) { FormTopBar("New expense", "Save", actionEnabled = false, onClose = {}, onAction = {}) }
}
