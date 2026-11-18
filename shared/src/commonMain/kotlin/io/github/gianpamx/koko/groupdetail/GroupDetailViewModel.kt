package io.github.gianpamx.koko.groupdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.usecase.GetGroupExpenses
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.mapper.toMoneyAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

class GroupDetailViewModel(
  private val groupId: String,
  private val getGroupSummary: GetGroupSummary,
  private val getGroupExpenses: GetGroupExpenses,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the group loads. */
    val header: Header? = null,
    /** Oldest first, so the newest is last. */
    val expenses: List<ExpenseItem> = emptyList(),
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

  /** A row of the Expenses tab. The date is formatted by the composable. */
  data class ExpenseItem(
    val id: String,
    val name: String,
    val icon: DrawableResource,
    val date: LocalDate,
    val amount: MoneyAmount,
    val payers: List<Person>,
    val beneficiaries: List<Person>,
    /** Split between every participant, so the legend says "for everyone". */
    val isForEveryone: Boolean,
  )

  /** A participant as an expense row shows them: avatar, and first name for the legend. */
  data class Person(val avatar: Avatar, val firstName: String)

  enum class Tab { Expenses, Balances }

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      // Combined so the header and its expenses always show up together.
      combine(getGroupSummary(groupId), getGroupExpenses(groupId)) { summary, expenses ->
        summary to expenses
      }.collect { (summary, expenses) ->
        stateFlow.update { state ->
          if (summary == null) {
            state.copy(isNotFound = true)
          } else {
            state.copy(
              header = summary.toHeader(currencyRepository),
              expenses = expenses.map { it.toItem(summary.group, currencyRepository) },
              isNotFound = false,
            )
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

internal fun Expense.toItem(group: Group, currencies: CurrencyRepository): GroupDetailViewModel.ExpenseItem {
  val byId = group.participants.associateBy { it.id }
  // Participants with expenses can't be removed from a group, so every id should resolve.
  fun people(ids: List<String>) = ids.mapNotNull { byId[it] }.map {
    GroupDetailViewModel.Person(it.toAvatar(), it.name.trim().substringBefore(' '))
  }
  val total = total
  return GroupDetailViewModel.ExpenseItem(
    id = id,
    name = name,
    icon = icon.drawable,
    date = date,
    amount = total.toMoneyAmount(currencies.symbolOf(total.currency)),
    payers = people(payers.map { it.participantId }),
    beneficiaries = people(beneficiaryIds),
    isForEveryone = group.participants.all { it.id in beneficiaryIds },
  )
}
