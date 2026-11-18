package io.github.gianpamx.koko.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.format
import io.github.gianpamx.koko.mapper.toAvatar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource

class GroupsViewModel(
  private val getGroupSummaries: GetGroupSummaries,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val groups: List<GroupItem> = emptyList(),
  )

  /** A group as the list shows it: everything already mapped to what the UI draws. */
  data class GroupItem(
    val id: String,
    val name: String,
    val description: String,
    val icon: DrawableResource,
    val currency: String,
    val totalSpent: String,
    val participants: List<Avatar>,
  )

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      getGroupSummaries().collect { summaries ->
        stateFlow.update { it.copy(groups = summaries.map(GroupSummary::toGroupItem)) }
      }
    }
  }
}

internal fun GroupSummary.toGroupItem() = GroupsViewModel.GroupItem(
  id = group.id,
  name = group.name,
  description = group.description,
  icon = group.icon.drawable,
  currency = group.currency,
  totalSpent = totalSpent.format(),
  participants = group.participants.map { it.toAvatar() },
)
