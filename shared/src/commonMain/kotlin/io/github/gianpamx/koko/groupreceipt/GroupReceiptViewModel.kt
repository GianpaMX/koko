package io.github.gianpamx.koko.groupreceipt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.GetGroupReceipt
import io.github.gianpamx.koko.domain.usecase.GroupReceipt
import io.github.gianpamx.koko.domain.entity.money
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toMoneyAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource

class GroupReceiptViewModel(
  private val groupId: String,
  private val getGroupReceipt: GetGroupReceipt,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the group loads. */
    val details: Details? = null,
    /** The group is gone; the screen then navigates back. */
    val isNotFound: Boolean = false,
  )

  data class Details(
    val icon: DrawableResource,
    val name: String,
    /** Null if the group has none. */
    val description: String?,
    val participantCount: Int,
    val expenses: List<ExpenseLine>,
    val total: MoneyAmount,
    val isPending: Boolean,
  )

  /** The date and the initials are put together by the composable. */
  data class ExpenseLine(
    val expenseId: String,
    val name: String,
    val date: LocalDate,
    /** Initials. */
    val payers: List<String>,
    /** Initials. */
    val beneficiaries: List<String>,
    /** Split between every participant, so it just says "all". */
    val isForEveryone: Boolean,
    val amount: MoneyAmount,
  )

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      getGroupReceipt(groupId).collect { receipt ->
        withContext(dispatchers.main) {
          stateFlow.update { State(receipt?.toDetails(currencyRepository), isNotFound = receipt == null) }
        }
      }
    }
  }
}

internal fun GroupReceipt.toDetails(currencies: CurrencyRepository): GroupReceiptViewModel.Details {
  val symbol = currencies.symbolOf(group.currency)
  // An expense can arrive before a participant who just joined, so one may be missing for a moment.
  val initials = group.participants.associate { it.id to it.initials }
  return GroupReceiptViewModel.Details(
    icon = group.icon.drawable,
    name = group.name,
    description = group.description.ifBlank { null },
    participantCount = group.participants.size,
    expenses = expenses.map { expense ->
      GroupReceiptViewModel.ExpenseLine(
        expenseId = expense.id,
        name = expense.name,
        date = expense.date,
        payers = expense.payers.mapNotNull { initials[it.participantId] },
        beneficiaries = expense.beneficiaryIds.mapNotNull { initials[it] },
        isForEveryone = expense.beneficiaryIds.containsAll(initials.keys),
        amount = group.money(expense.total).toMoneyAmount(symbol),
      )
    },
    total = total.toMoneyAmount(symbol),
    isPending = syncStatus == SyncStatus.Pending,
  )
}
