package io.github.gianpamx.koko.newgroup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.Currency
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.initialsOf
import io.github.gianpamx.koko.domain.usecase.CreateGroup
import io.github.gianpamx.koko.domain.usecase.NewGroup
import io.github.gianpamx.koko.domain.usecase.NewParticipant
import io.github.gianpamx.koko.groupform.GroupIconOption
import io.github.gianpamx.koko.groupform.ParticipantItem
import io.github.gianpamx.koko.mapper.containerColor
import io.github.gianpamx.koko.mapper.contentColor
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource

class NewGroupViewModel(
  private val createGroup: CreateGroup,
  currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val icons: List<GroupIconOption>,
    val selectedIcon: DrawableResource,
    val name: String,
    val description: String,
    val currencies: List<Currency>,
    val selectedCurrency: Currency,
    val participants: List<ParticipantItem>,
    val draftName: String,
    /** Preview of the participant being typed: its initials and the color it will get. */
    val draftAvatar: Avatar,
    /** A name is filled in and someone is chosen as "me". */
    val canCreate: Boolean,
    /** Set once the group is stored; the screen then navigates away. */
    val createdGroupId: String? = null,
  )

  /** The raw form. [State] is derived from it, so it holds only what the UI draws. */
  private data class Form(
    val icon: GroupIcon = GroupIcon.Landscape,
    val name: String = "",
    val description: String = "",
    val currency: Currency,
    val members: List<Member> = emptyList(),
    val nextKey: Int = 1,
    val draftName: String = "",
    val meKey: Int? = null,
    val isSaving: Boolean = false,
    val createdGroupId: String? = null,
  )

  private data class Member(val key: Int, val name: String, val color: AvatarColor)

  private val currencies = currencyRepository.currencies

  // Only touched on the main thread (events come from the UI; onCreate hops back to main), so a
  // plain var is enough and text field edits are reflected synchronously.
  private var form = Form(currency = currencyRepository.default)
  private val stateFlow = MutableStateFlow(form.toState())
  val state: StateFlow<State> = stateFlow

  fun onIconSelect(key: String) = update { it.copy(icon = GroupIcon.valueOf(key)) }

  fun onNameChange(name: String) = update { it.copy(name = name) }

  fun onDescriptionChange(description: String) = update { it.copy(description = description) }

  fun onCurrencySelect(code: String) = update { form ->
    form.copy(currency = currencies.first { it.code == code })
  }

  fun onDraftNameChange(name: String) = update { it.copy(draftName = name) }

  /** Adds the typed name as a participant with the next color. A blank name is ignored. */
  fun onAddParticipant() = update { form ->
    val name = form.draftName.trim()
    if (name.isEmpty()) return@update form
    form.copy(
      members = form.members + Member(form.nextKey, name, nextColor(form.members.size)),
      nextKey = form.nextKey + 1,
      draftName = "",
    )
  }

  /** Removing whoever was chosen as "me" means nobody is "me" until another one is picked. */
  fun onRemoveParticipant(key: Int) = update { form ->
    form.copy(
      members = form.members.filterNot { it.key == key },
      meKey = form.meKey.takeUnless { it == key },
    )
  }

  /** Moves the participant's avatar to the next color, wrapping around after the last. */
  fun onCycleColor(key: Int) = update { form ->
    form.copy(
      members = form.members.map {
        if (it.key == key) it.copy(color = nextColor(it.color.ordinal + 1)) else it
      },
    )
  }

  fun onMeSelect(key: Int) = update { it.copy(meKey = key) }

  fun onCreate() {
    val current = form
    if (!current.canCreate) return
    update { it.copy(isSaving = true) }
    val newGroup = NewGroup(
      name = current.name,
      description = current.description,
      icon = current.icon,
      currency = current.currency.code,
      participants = current.members.map { NewParticipant(it.name, it.color) },
      meIndex = current.members.indexOfFirst { it.key == current.meKey },
    )
    viewModelScope.launch(dispatchers.io) {
      val group = createGroup(newGroup)
      withContext(dispatchers.main) { update { it.copy(createdGroupId = group.id) } }
    }
  }

  private inline fun update(transform: (Form) -> Form) {
    form = transform(form)
    stateFlow.value = form.toState()
  }

  private val Form.canCreate: Boolean
    get() = name.isNotBlank() && meKey != null && !isSaving && createdGroupId == null

  private fun Form.toState() = State(
    icons = GroupIcon.entries.map {
      GroupIconOption(it.name, it.drawable, it.label, selected = it == icon)
    },
    selectedIcon = icon.drawable,
    name = name,
    description = description,
    currencies = currencies,
    selectedCurrency = currency,
    participants = members.map {
      ParticipantItem(
        key = it.key,
        name = it.name,
        firstName = it.name.substringBefore(' '),
        avatar = avatar(it.name, it.color),
        isMe = it.key == meKey,
      )
    },
    draftName = draftName,
    draftAvatar = avatar(draftName, nextColor(members.size)),
    canCreate = canCreate,
    createdGroupId = createdGroupId,
  )
}

private fun nextColor(index: Int) = AvatarColor.entries[index % AvatarColor.entries.size]

private fun avatar(name: String, color: AvatarColor) =
  Avatar(initialsOf(name), color.containerColor, color.contentColor)
