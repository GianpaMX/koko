package io.github.gianpamx.koko.editexpense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.usecase.DeleteExpense
import io.github.gianpamx.koko.domain.usecase.GetExpenseForEdit
import io.github.gianpamx.koko.domain.usecase.UpdateExpense
import io.github.gianpamx.koko.domain.entity.filterAmountInput
import io.github.gianpamx.koko.expenseform.ExpenseForm
import io.github.gianpamx.koko.expenseform.ExpenseFormState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

class EditExpenseViewModel(
  private val groupId: String,
  private val expenseId: String,
  private val getExpenseForEdit: GetExpenseForEdit,
  private val updateExpense: UpdateExpense,
  private val deleteExpense: DeleteExpense,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the expense loads. */
    val form: ExpenseFormState? = null,
    /** The stored name, for the delete confirmation. */
    val expenseName: String = "",
    /** It has a name, a total above zero and someone to split it with. */
    val canSave: Boolean = false,
    val isDeleteDialogVisible: Boolean = false,
    /** Set once the screen is done; it then navigates away. */
    val result: Result? = null,
  )

  enum class Result { Saved, Deleted, NotFound }

  private data class Screen(
    val form: ExpenseForm? = null,
    val expenseName: String = "",
    val isDeleteDialogVisible: Boolean = false,
    val isBusy: Boolean = false,
    val result: Result? = null,
  )

  // Only touched on the main thread (events come from the UI; coroutines hop back to main), so a
  // plain var is enough and text field edits are reflected synchronously.
  private var screen = Screen()
  private val stateFlow = MutableStateFlow(screen.toState())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      val editable = getExpenseForEdit(groupId, expenseId)
      withContext(dispatchers.main) {
        update {
          if (editable == null) {
            it.copy(result = Result.NotFound)
          } else {
            it.copy(form = ExpenseForm.from(editable.group, editable.expense), expenseName = editable.expense.name)
          }
        }
      }
    }
  }

  fun onIconSelect(key: String) = updateForm { it.withIcon(key) }

  fun onNameChange(name: String) = updateForm { it.copy(name = name) }

  fun onDateSelect(date: LocalDate) = updateForm { it.copy(date = date) }

  fun onPayerChange(key: Int, participantId: String) = updateForm { it.withPayer(key, participantId) }

  /** Refused edits (a second point, a third decimal) leave the amount as it was. */
  fun onAmountChange(key: Int, text: String) {
    val kept = filterAmountInput(text) ?: return
    updateForm { it.withAmount(key, kept) }
  }

  fun onAddPayer() = updateForm { it.withPayerAdded() }

  fun onRemovePayer(key: Int) = updateForm { it.withoutPayer(key) }

  fun onBeneficiaryToggle(participantId: String) = updateForm { it.withToggled(participantId) }

  fun onToggleAll() = updateForm { it.withAllToggled() }

  fun onSave() {
    val current = screen
    val form = current.form
    if (!current.canSave || form == null) return
    update { it.copy(isBusy = true) }
    val draft = form.toDraft()
    viewModelScope.launch(dispatchers.io) {
      updateExpense(groupId, expenseId, draft)
      withContext(dispatchers.main) { update { it.copy(result = Result.Saved) } }
    }
  }

  fun onDeleteClick() = update {
    if (it.form == null || it.isBusy || it.result != null) it else it.copy(isDeleteDialogVisible = true)
  }

  fun onDeleteDismiss() = update { it.copy(isDeleteDialogVisible = false) }

  fun onDeleteConfirm() {
    if (!screen.isDeleteDialogVisible) return
    update { it.copy(isDeleteDialogVisible = false, isBusy = true) }
    viewModelScope.launch(dispatchers.io) {
      deleteExpense(groupId, expenseId)
      withContext(dispatchers.main) { update { it.copy(result = Result.Deleted) } }
    }
  }

  private inline fun updateForm(transform: (ExpenseForm) -> ExpenseForm) =
    update { it.copy(form = it.form?.let(transform)) }

  private inline fun update(transform: (Screen) -> Screen) {
    screen = transform(screen)
    stateFlow.value = screen.toState()
  }

  private val Screen.canSave: Boolean
    get() = form?.isComplete == true && !isBusy && result == null

  private fun Screen.toState() = State(
    form = form?.toState(currencyRepository),
    expenseName = expenseName,
    canSave = canSave,
    isDeleteDialogVisible = isDeleteDialogVisible,
    result = result,
  )
}
