package io.github.gianpamx.koko.editexpense

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.ConfirmDeleteDialog
import io.github.gianpamx.koko.designsystem.component.FormTopBar
import io.github.gianpamx.koko.designsystem.component.FormTopBarMaxWidth
import io.github.gianpamx.koko.expenseform.ExpenseFormCallbacks
import io.github.gianpamx.koko.expenseform.ExpenseFormContent
import io.github.gianpamx.koko.expenseform.PreviewExpenseFormState
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.edit_expense_delete
import koko.shared.generated.resources.edit_expense_delete_body
import koko.shared.generated.resources.edit_expense_delete_cancel
import koko.shared.generated.resources.edit_expense_delete_confirm
import koko.shared.generated.resources.edit_expense_delete_title
import koko.shared.generated.resources.edit_expense_save
import koko.shared.generated.resources.edit_expense_title
import koko.shared.generated.resources.ic_delete
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun EditExpenseScreen(
  groupId: String,
  expenseId: String,
  onClose: () -> Unit = {},
  onSaved: () -> Unit = {},
  onDeleted: () -> Unit = {},
) {
  val viewModel = koinViewModel<EditExpenseViewModel>(key = expenseId) { parametersOf(groupId, expenseId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnClose by rememberUpdatedState(onClose)
  val currentOnSaved by rememberUpdatedState(onSaved)
  val currentOnDeleted by rememberUpdatedState(onDeleted)
  LaunchedEffect(state.result) {
    when (state.result) {
      EditExpenseViewModel.Result.Saved -> currentOnSaved()
      EditExpenseViewModel.Result.Deleted -> currentOnDeleted()
      EditExpenseViewModel.Result.NotFound -> currentOnClose()
      null -> Unit
    }
  }
  val callbacks = remember(viewModel) {
    ExpenseFormCallbacks(
      onIconSelect = viewModel::onIconSelect,
      onNameChange = viewModel::onNameChange,
      onDateSelect = viewModel::onDateSelect,
      onPayerChange = viewModel::onPayerChange,
      onAmountChange = viewModel::onAmountChange,
      onAddPayer = viewModel::onAddPayer,
      onRemovePayer = viewModel::onRemovePayer,
      onBeneficiaryToggle = viewModel::onBeneficiaryToggle,
      onToggleAll = viewModel::onToggleAll,
    )
  }
  EditExpenseScreen(
    state = state,
    callbacks = callbacks,
    onClose = onClose,
    onSave = viewModel::onSave,
    onDeleteClick = viewModel::onDeleteClick,
    onDeleteDismiss = viewModel::onDeleteDismiss,
    onDeleteConfirm = viewModel::onDeleteConfirm,
  )
}

@Composable
fun EditExpenseScreen(
  state: EditExpenseViewModel.State,
  callbacks: ExpenseFormCallbacks = ExpenseFormCallbacks(),
  onClose: () -> Unit = {},
  onSave: () -> Unit = {},
  onDeleteClick: () -> Unit = {},
  onDeleteDismiss: () -> Unit = {},
  onDeleteConfirm: () -> Unit = {},
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      FormTopBar(
        title = stringResource(Res.string.edit_expense_title),
        actionLabel = stringResource(Res.string.edit_expense_save),
        actionEnabled = state.canSave,
        maxContentWidth = FormTopBarMaxWidth,
        onClose = onClose,
        onAction = onSave,
      ) {
        IconButton(onClick = onDeleteClick, enabled = state.form != null) {
          Icon(
            painter = painterResource(Res.drawable.ic_delete),
            contentDescription = stringResource(Res.string.edit_expense_delete),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
  ) { innerPadding ->
    // The in-memory load is instant; with nothing to show yet the body just stays empty.
    val form = state.form ?: return@Scaffold
    ExpenseFormContent(
      state = form,
      callbacks = callbacks,
      modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
      // Already filled in: no keyboard popping up just to look at it.
      focusNameOnOpen = false,
    )
  }
  if (state.isDeleteDialogVisible) {
    ConfirmDeleteDialog(
      title = stringResource(Res.string.edit_expense_delete_title, state.expenseName),
      body = stringResource(Res.string.edit_expense_delete_body),
      confirmLabel = stringResource(Res.string.edit_expense_delete_confirm),
      dismissLabel = stringResource(Res.string.edit_expense_delete_cancel),
      onConfirm = onDeleteConfirm,
      onDismiss = onDeleteDismiss,
    )
  }
}

private fun previewState(isDeleteDialogVisible: Boolean = false) = EditExpenseViewModel.State(
  form = PreviewExpenseFormState,
  expenseName = "Mezcal tasting",
  canSave = true,
  isDeleteDialogVisible = isDeleteDialogVisible,
)

@Preview
@Composable
private fun EditExpenseScreenLightPreview() {
  KokoTheme(darkTheme = false) { EditExpenseScreen(previewState()) }
}

@Preview
@Composable
private fun EditExpenseScreenDarkPreview() {
  KokoTheme(darkTheme = true) { EditExpenseScreen(previewState()) }
}

@Preview
@Composable
private fun EditExpenseDeleteDialogLightPreview() {
  KokoTheme(darkTheme = false) { EditExpenseScreen(previewState(isDeleteDialogVisible = true)) }
}

@Preview
@Composable
private fun EditExpenseDeleteDialogDarkPreview() {
  KokoTheme(darkTheme = true) { EditExpenseScreen(previewState(isDeleteDialogVisible = true)) }
}

// Tablet: the form centered at 600dp. Expanded windows show it in a 480dp dialog (KokoNavDisplay).

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun EditExpenseScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { EditExpenseScreen(previewState()) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun EditExpenseScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { EditExpenseScreen(previewState()) }
}
