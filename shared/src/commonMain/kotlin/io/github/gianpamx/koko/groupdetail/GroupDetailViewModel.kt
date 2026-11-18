package io.github.gianpamx.koko.groupdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.mapper.toMoneyAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

class GroupDetailViewModel(
  private val groupId: String,
  private val getGroupSummary: GetGroupSummary,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the group loads. */
    val header: Header? = null,
    val selectedTab: Tab = Tab.Expenses,
    /** The group doesn't exist (or was deleted); the screen then navigates back. */
    val isNotFound: Boolean = false,
  )

  /** Everything above the tabs, already mapped to what the UI draws. */
  data class Header(
    val name: String,
    val description: String,
    val icon: DrawableResource,
    val currencyCode: String,
    /** Null for a currency the app doesn't know; only the code is shown then. */
    val currencyName: StringResource?,
    val participants: List<Avatar>,
    val totalSpent: MoneyAmount,
  )

  enum class Tab { Expenses, Balances }

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      getGroupSummary(groupId).collect { summary ->
        stateFlow.update { state ->
          if (summary == null) {
            state.copy(isNotFound = true)
          } else {
            state.copy(header = summary.toHeader(currencyRepository), isNotFound = false)
          }
        }
      }
    }
  }

  fun onTabSelect(tab: Tab) = stateFlow.update { it.copy(selectedTab = tab) }
}

internal fun GroupSummary.toHeader(currencies: CurrencyRepository) = GroupDetailViewModel.Header(
  name = group.name,
  description = group.description,
  icon = group.icon.drawable,
  currencyCode = group.currency,
  currencyName = currencies.currencies.firstOrNull { it.code == group.currency }?.name,
  participants = group.participants.map { it.toAvatar() },
  totalSpent = totalSpent.toMoneyAmount(currencies.symbolOf(totalSpent.currency)),
)
