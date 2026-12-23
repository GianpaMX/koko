package io.github.gianpamx.koko.newgroup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.usecase.CreateGroup
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.NewGroup
import io.github.gianpamx.koko.domain.usecase.NewParticipant
import io.github.gianpamx.koko.groupform.GroupForm
import io.github.gianpamx.koko.groupform.GroupFormState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NewGroupViewModel(
  start: NewGroupStart,
  private val createGroup: CreateGroup,
  getDefaultCurrency: GetDefaultCurrency,
  currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val form: GroupFormState,
    /** A name is filled in and someone is chosen as "me". */
    val canCreate: Boolean,
    /** Set once the group is stored; the screen then navigates away. */
    val createdGroupId: String? = null,
  )

  private data class Screen(
    val form: GroupForm,
    val isSaving: Boolean = false,
    val createdGroupId: String? = null,
  )

  private val currencies = currencyRepository.currencies
  private val defaultCurrency = getDefaultCurrency()
    .let { code -> currencies.firstOrNull { it.code == code } ?: currencyRepository.default }

  // Only touched on the main thread (events come from the UI; onCreate hops back to main), so a
  // plain var is enough and text field edits are reflected synchronously.
  private var screen = Screen(GroupForm(icon = start.icon, name = start.name, currency = defaultCurrency))
  private val stateFlow = MutableStateFlow(screen.toState())
  val state: StateFlow<State> = stateFlow

  fun onIconSelect(key: String) = updateForm { it.withIcon(key) }

  fun onNameChange(name: String) = updateForm { it.copy(name = name) }

  fun onDescriptionChange(description: String) = updateForm { it.copy(description = description) }

  fun onCurrencySelect(code: String) = updateForm { form ->
    form.copy(currency = currencies.first { it.code == code })
  }

  fun onDraftNameChange(name: String) = updateForm { it.copy(draftName = name) }

  fun onAddParticipant() = updateForm { it.withDraftAdded() }

  fun onRemoveParticipant(key: Int) = updateForm { it.withoutMember(key) }

  fun onCycleColor(key: Int) = updateForm { it.withColorCycled(key) }

  fun onMeSelect(key: Int) = updateForm { it.copy(meKey = key) }

  fun onCreate() {
    val current = screen
    if (!current.canCreate) return
    if (!current.form.isComplete) return updateForm { it.withFailedSubmit() }
    update { it.copy(isSaving = true) }
    val form = current.form
    val newGroup = NewGroup(
      name = form.name,
      description = form.description,
      icon = form.icon,
      currency = form.currency.code,
      participants = form.members.map { NewParticipant(it.name, it.color) },
      meIndex = form.meIndex,
    )
    viewModelScope.launch(dispatchers.io) {
      val group = createGroup(newGroup)
      withContext(dispatchers.main) { update { it.copy(createdGroupId = group.id) } }
    }
  }

  private inline fun updateForm(transform: (GroupForm) -> GroupForm) =
    update { it.copy(form = transform(it.form)) }

  private inline fun update(transform: (Screen) -> Screen) {
    screen = transform(screen)
    stateFlow.value = screen.toState()
  }

  private val Screen.canCreate: Boolean
    get() = !isSaving && createdGroupId == null

  private fun Screen.toState() = State(
    form = form.toState(currencies),
    canCreate = canCreate,
    createdGroupId = createdGroupId,
  )
}
