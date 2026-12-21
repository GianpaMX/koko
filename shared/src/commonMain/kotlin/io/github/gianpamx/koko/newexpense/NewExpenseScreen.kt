package io.github.gianpamx.koko.newexpense

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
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
import io.github.gianpamx.koko.designsystem.component.FormTopBar
import io.github.gianpamx.koko.designsystem.component.FormTopBarMaxWidth
import io.github.gianpamx.koko.expenseform.ExpenseFormCallbacks
import io.github.gianpamx.koko.expenseform.ExpenseFormContent
import io.github.gianpamx.koko.expenseform.PreviewExpenseFormState
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.new_expense_save
import koko.shared.generated.resources.new_expense_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NewExpenseScreen(
  groupId: String,
  onClose: () -> Unit = {},
  onSaved: () -> Unit = {},
) {
  val viewModel = koinViewModel<NewExpenseViewModel>(key = groupId) { parametersOf(groupId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnClose by rememberUpdatedState(onClose)
  val currentOnSaved by rememberUpdatedState(onSaved)
  LaunchedEffect(state.result) {
    when (state.result) {
      NewExpenseViewModel.Result.Saved -> currentOnSaved()
      NewExpenseViewModel.Result.NotFound -> currentOnClose()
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
  NewExpenseScreen(state, callbacks, onClose = onClose, onSave = viewModel::onSave)
}

@Composable
fun NewExpenseScreen(
  state: NewExpenseViewModel.State,
  callbacks: ExpenseFormCallbacks = ExpenseFormCallbacks(),
  onClose: () -> Unit = {},
  onSave: () -> Unit = {},
  focusNameOnOpen: Boolean = true,
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      FormTopBar(
        title = stringResource(Res.string.new_expense_title),
        actionLabel = stringResource(Res.string.new_expense_save),
        actionEnabled = state.canSave,
        maxContentWidth = FormTopBarMaxWidth,
        onClose = onClose,
        onAction = onSave,
      )
    },
  ) { innerPadding ->
    // The in-memory load is instant; with nothing to show yet the body just stays empty.
    val form = state.form ?: return@Scaffold
    ExpenseFormContent(
      state = form,
      callbacks = callbacks,
      modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
      focusNameOnOpen = focusNameOnOpen,
    )
  }
}

internal val PreviewState = NewExpenseViewModel.State(form = PreviewExpenseFormState, canSave = true)

@Preview
@Composable
private fun NewExpenseScreenLightPreview() {
  KokoTheme(darkTheme = false) { NewExpenseScreen(PreviewState, focusNameOnOpen = false) }
}

@Preview
@Composable
private fun NewExpenseScreenDarkPreview() {
  KokoTheme(darkTheme = true) { NewExpenseScreen(PreviewState, focusNameOnOpen = false) }
}

// Tablet: the form centered at 600dp. Expanded windows show it in a 480dp dialog (KokoNavDisplay).

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun NewExpenseScreenTabletLightPreview() {
  KokoTheme(darkTheme = false) { NewExpenseScreen(PreviewState, focusNameOnOpen = false) }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
private fun NewExpenseScreenTabletDarkPreview() {
  KokoTheme(darkTheme = true) { NewExpenseScreen(PreviewState, focusNameOnOpen = false) }
}
