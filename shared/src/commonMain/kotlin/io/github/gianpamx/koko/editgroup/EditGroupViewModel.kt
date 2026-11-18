package io.github.gianpamx.koko.editgroup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.usecase.DeleteGroup
import io.github.gianpamx.koko.domain.usecase.EditableGroup
import io.github.gianpamx.koko.domain.usecase.EditedParticipant
import io.github.gianpamx.koko.domain.usecase.GetGroupForEdit
import io.github.gianpamx.koko.domain.usecase.GroupEdit
import io.github.gianpamx.koko.domain.usecase.UpdateGroup
import io.github.gianpamx.koko.groupform.FormMember
import io.github.gianpamx.koko.groupform.GroupForm
import io.github.gianpamx.koko.groupform.GroupFormState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditGroupViewModel(
  private val groupId: String,
  private val getGroupForEdit: GetGroupForEdit,
  private val updateGroup: UpdateGroup,
  private val deleteGroup: DeleteGroup,
  currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the group loads. */
    val form: GroupFormState? = null,
    /** The stored name, for the delete confirmation. */
    val groupName: String = "",
    /** The group is loaded, has a name and someone is chosen as "me". */
    val canSave: Boolean = false,
    val isDeleteDialogVisible: Boolean = false,
    /** Set once the screen is done; it then navigates away. */
    val result: Result? = null,
  )

  enum class Result { Saved, Deleted, NotFound }

  private data class Screen(
    val form: GroupForm? = null,
    val groupName: String = "",
    val isDeleteDialogVisible: Boolean = false,
    val isBusy: Boolean = false,
    val result: Result? = null,
  )

  private val currencies = currencyRepository.currencies
  private val defaultCurrency = currencyRepository.default

  // Only touched on the main thread (events come from the UI; coroutines hop back to main), so a
  // plain var is enough and text field edits are reflected synchronously.
  private var screen = Screen()
  private val stateFlow = MutableStateFlow(screen.toState())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      val editable = getGroupForEdit(groupId)
      withContext(dispatchers.main) {
        update {
          if (editable == null) {
            it.copy(result = Result.NotFound)
          } else {
            it.copy(form = editable.toForm(), groupName = editable.group.name)
          }
        }
      }
    }
  }

  fun onIconSelect(key: String) = updateForm { it.withIcon(key) }

  fun onNameChange(name: String) = updateForm { it.copy(name = name) }

  fun onDescriptionChange(description: String) = updateForm { it.copy(description = description) }

  fun onCurrencySelect(code: String) = updateForm { form ->
    form.copy(currency = currencies.first { it.code == code })
  }

  fun onDraftNameChange(name: String) = updateForm { it.copy(draftName = name) }

  fun onAddParticipant() = updateForm { it.withDraftAdded() }

  /** Participants with expenses are locked and stay. */
  fun onRemoveParticipant(key: Int) = updateForm { it.withoutMember(key) }

  fun onCycleColor(key: Int) = updateForm { it.withColorCycled(key) }

  fun onMeSelect(key: Int) = updateForm { it.copy(meKey = key) }

  fun onSave() {
    val current = screen
    val form = current.form
    if (!current.canSave || form == null) return
    update { it.copy(isBusy = true) }
    val edit = GroupEdit(
      id = groupId,
      name = form.name,
      description = form.description,
      icon = form.icon,
      currency = form.currency.code,
      participants = form.members.map { EditedParticipant(it.id, it.name, it.color) },
      meIndex = form.meIndex,
    )
    viewModelScope.launch(dispatchers.io) {
      updateGroup(edit)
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
      deleteGroup(groupId)
      withContext(dispatchers.main) { update { it.copy(result = Result.Deleted) } }
    }
  }

  private fun EditableGroup.toForm(): GroupForm {
    val members = group.participants.mapIndexed { index, participant ->
      FormMember(
        key = index + 1,
        id = participant.id,
        name = participant.name,
        color = participant.color,
        locked = participant.id in lockedParticipantIds,
      )
    }
    return GroupForm(
      icon = group.icon,
      name = group.name,
      description = group.description,
      currency = currencies.firstOrNull { it.code == group.currency } ?: defaultCurrency,
      members = members,
      meKey = members.firstOrNull { it.id == group.meParticipantId }?.key,
    )
  }

  private inline fun updateForm(transform: (GroupForm) -> GroupForm) =
    update { it.copy(form = it.form?.let(transform)) }

  private inline fun update(transform: (Screen) -> Screen) {
    screen = transform(screen)
    stateFlow.value = screen.toState()
  }

  private val Screen.canSave: Boolean
    get() = form?.isComplete == true && !isBusy && result == null

  private fun Screen.toState() = State(
    form = form?.toState(currencies),
    groupName = groupName,
    canSave = canSave,
    isDeleteDialogVisible = isDeleteDialogVisible,
    result = result,
  )
}
