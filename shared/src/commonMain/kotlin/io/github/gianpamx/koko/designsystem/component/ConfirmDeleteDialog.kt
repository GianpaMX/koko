package io.github.gianpamx.koko.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_delete
import org.jetbrains.compose.resources.painterResource

/** Asks before deleting something for good. The confirm button is in the error color. */
@Composable
fun ConfirmDeleteDialog(
  title: String,
  body: String,
  confirmLabel: String,
  dismissLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(painterResource(Res.drawable.ic_delete), contentDescription = null) },
    title = { Text(title) },
    text = { Text(body) },
    confirmButton = {
      TextButton(
        onClick = onConfirm,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(dismissLabel)
      }
    },
  )
}

@Composable
private fun ConfirmDeleteDialogPreviewContent() {
  ConfirmDeleteDialog(
    title = "Delete Mezcal tasting?",
    body = "It will be removed from the group's balances. This can't be undone.",
    confirmLabel = "Delete",
    dismissLabel = "Cancel",
    onConfirm = {},
    onDismiss = {},
  )
}

@Preview
@Composable
private fun ConfirmDeleteDialogLightPreview() {
  KokoTheme(darkTheme = false) { ConfirmDeleteDialogPreviewContent() }
}

@Preview
@Composable
private fun ConfirmDeleteDialogDarkPreview() {
  KokoTheme(darkTheme = true) { ConfirmDeleteDialogPreviewContent() }
}
