package io.github.gianpamx.koko.newexpense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.usecase.CreateExpense
import io.github.gianpamx.koko.domain.usecase.GetGroup
import io.github.gianpamx.koko.expenseform.ExpenseForm
import io.github.gianpamx.koko.expenseform.ExpenseFormState
import io.github.gianpamx.koko.expenseform.filterAmountInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

class NewExpenseViewModel(
  private val groupId: String,
  private val getGroup: GetGroup,
  private val createExpense: CreateExpense,
  private val currencyRepository: CurrencyRepository,
  private val today: Today,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the group loads. */
    val form: ExpenseFormState? = null,
    /** It has a name, a total above zero and someone to split it with. */
    val canSave: Boolean = false,
    /** Set once the screen is done; it then navigates away. */
    val result: Result? = null,
  )

  enum class Result { Saved, NotFound }

  private data class Screen(
    val form: ExpenseForm? = null,
    val isSaving: Boolean = false,
    val result: Result? = null,
  )

  // Only touched on the main thread (events come from the UI; coroutines hop back to main), so a
  // plain var is enough and text field edits are reflected synchronously.
  private var screen = Screen()
  private val stateFlow = MutableStateFlow(screen.toState())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      val group = getGroup(groupId)
      val date = today()
      withContext(dispatchers.main) {
        update {
          if (group == null) it.copy(result = Result.NotFound)
          else it.copy(form = ExpenseForm.startingFor(group, date))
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
    update { it.copy(isSaving = true) }
    val newExpense = form.toNewExpense()
    viewModelScope.launch(dispatchers.io) {
      createExpense(newExpense)
      withContext(dispatchers.main) { update { it.copy(result = Result.Saved) } }
    }
  }

  private inline fun updateForm(transform: (ExpenseForm) -> ExpenseForm) =
    update { it.copy(form = it.form?.let(transform)) }

  private inline fun update(transform: (Screen) -> Screen) {
    screen = transform(screen)
    stateFlow.value = screen.toState()
  }

  private val Screen.canSave: Boolean
    get() = form?.isComplete == true && !isSaving && result == null

  private fun Screen.toState() = State(
    form = form?.toState(currencyRepository),
    canSave = canSave,
    result = result,
  )
}
