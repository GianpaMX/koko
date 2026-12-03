package io.github.gianpamx.koko.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.GetGroup
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.mapper.toMoneyAmount
import io.github.gianpamx.koko.sharing.GroupLinks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource

class GroupsViewModel(
  private val getGroupSummaries: GetGroupSummaries,
  private val getGroup: GetGroup,
  private val groupLinks: GroupLinks,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val groups: List<GroupItem> = emptyList(),
    /** The "Join a group" dialog, while it's open. */
    val join: Join? = null,
    /** A group just joined through [join], to open; cleared with [onJoinedGroupOpened]. */
    val joinedGroupId: String? = null,
  )

  /** The "Join a group" dialog: what was pasted into it, and why it can't be joined, if so. */
  data class Join(
    val link: String = "",
    val error: JoinError? = null,
    /** Looking the group up, which may need the server. */
    val isChecking: Boolean = false,
  ) {
    val canJoin: Boolean get() = link.isNotBlank() && !isChecking
  }

  enum class JoinError {
    /** It isn't a group link or id. */
    InvalidLink,

    /** No such group, or it couldn't be fetched (offline, and never seen on this device). */
    NotFound,
  }

  /** A group as the list shows it: everything already mapped to what the UI draws. */
  data class GroupItem(
    val id: String,
    val name: String,
    val description: String,
    val icon: DrawableResource,
    val currency: String,
    val totalSpent: MoneyAmount,
    val participants: List<Avatar>,
    /** It or something in it has changes the server hasn't confirmed yet. */
    val isPending: Boolean = false,
  )

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      getGroupSummaries().collect { summaries ->
        stateFlow.update { state ->
          state.copy(groups = summaries.map { it.toGroupItem(currencyRepository) })
        }
      }
    }
  }

  fun onJoinClick() = stateFlow.update { it.copy(join = Join()) }

  fun onJoinLinkChange(link: String) = stateFlow.update { state -> state.copy(join = state.join?.copy(link = link, error = null)) }

  fun onJoinDismiss() = stateFlow.update { it.copy(join = null) }

  /**
   * Looks up the group in the pasted link and opens it, where it asks who you are. It shows up on
   * the list once that's answered.
   */
  fun onJoinConfirm() {
    val join = stateFlow.value.join?.takeIf { it.canJoin } ?: return
    val groupId = groupLinks.groupIdIn(join.link)
    if (groupId == null) {
      stateFlow.update { it.copy(join = join.copy(error = JoinError.InvalidLink)) }
      return
    }
    stateFlow.update { it.copy(join = join.copy(isChecking = true, error = null)) }
    viewModelScope.launch(dispatchers.io) {
      val group = runCatching { getGroup(groupId) }.getOrNull()
      withContext(dispatchers.main) {
        stateFlow.update { state ->
          when {
            state.join == null -> state // Dismissed meanwhile.
            group == null -> state.copy(join = state.join.copy(isChecking = false, error = JoinError.NotFound))
            else -> state.copy(join = null, joinedGroupId = group.id)
          }
        }
      }
    }
  }

  fun onJoinedGroupOpened() = stateFlow.update { it.copy(joinedGroupId = null) }
}

internal fun GroupSummary.toGroupItem(currencies: CurrencyRepository) = GroupsViewModel.GroupItem(
  id = group.id,
  name = group.name,
  description = group.description,
  icon = group.icon.drawable,
  currency = group.currency,
  totalSpent = totalSpent.toMoneyAmount(currencies.symbolOf(totalSpent.currency)),
  participants = group.participants.map { it.toAvatar() },
  isPending = syncStatus == SyncStatus.Pending,
)
