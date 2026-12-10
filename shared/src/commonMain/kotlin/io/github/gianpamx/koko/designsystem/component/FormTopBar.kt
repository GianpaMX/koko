package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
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
 * With [maxContentWidth] they stay over a form centered at that width.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormTopBar(
  title: String,
  actionLabel: String,
  actionEnabled: Boolean,
  onClose: () -> Unit,
  onAction: () -> Unit,
  maxContentWidth: Dp = Dp.Unspecified,
  actions: @Composable RowScope.() -> Unit = {},
) {
  // The bar's background spans the window; its ✕, title and button stay over a centered form.
  Box(
    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
    contentAlignment = Alignment.TopCenter,
  ) {
    TopAppBar(
      modifier = Modifier.widthIn(max = maxContentWidth),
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
}

/** How wide a form (New/Edit group, New/Edit expense) gets on a large window (design/README.md). */
val FormMaxWidth = 600.dp

/**
 * Its [FormTopBar]'s `maxContentWidth`: the form's plus the room the ✕ and the button sit out from
 * it, so they line up with the form's edges as in the mockups.
 */
val FormTopBarMaxWidth = FormMaxWidth + 64.dp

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
