package io.github.gianpamx.koko.balancedetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.BalanceDetails
import io.github.gianpamx.koko.domain.usecase.BalanceExpense
import io.github.gianpamx.koko.domain.usecase.GetBalanceDetails
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.mapper.toMoneyAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

class BalanceDetailsViewModel(
  private val groupId: String,
  private val participantId: String,
  private val getBalanceDetails: GetBalanceDetails,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the balance loads. */
    val details: Details? = null,
    /** The group or the person is gone; the screen then navigates back. */
    val isNotFound: Boolean = false,
  )

  /** [totalPaid] − [totalShare] + [settled] = [net]. */
  data class Details(
    val avatar: Avatar,
    val name: String,
    val groupName: String,
    val paid: List<ExpenseLine>,
    val shares: List<ExpenseLine>,
    val payments: List<PaymentLine>,
    val totalPaid: MoneyAmount,
    val totalShare: MoneyAmount,
    /** What the payments add to the balance; negative if they received more than they sent. */
    val settled: MoneyAmount,
    /** Positive: gets money back. Negative: owes. */
    val net: MoneyAmount,
    val isPending: Boolean,
  )

  /** The [amount] of an expense that counts here. The date is formatted by the composable. */
  data class ExpenseLine(
    val expenseId: String,
    val name: String,
    val date: LocalDate,
    /** How many people it's split between. */
    val splitCount: Int,
    val amount: MoneyAmount,
  )

  /** A recorded payment; [amount] is negative if they received it. */
  data class PaymentLine(val otherName: String, val isSent: Boolean, val amount: MoneyAmount)

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      getBalanceDetails(groupId, participantId).collect { details ->
        withContext(dispatchers.main) {
          stateFlow.update { State(details?.toDetails(currencyRepository), isNotFound = details == null) }
        }
      }
    }
  }
}

internal fun BalanceDetails.toDetails(currencies: CurrencyRepository): BalanceDetailsViewModel.Details {
  val symbol = currencies.symbolOf(group.currency)
  val byId = group.participants.associateBy { it.id }
  fun lines(expenses: List<BalanceExpense>) = expenses.map {
    BalanceDetailsViewModel.ExpenseLine(
      expenseId = it.expense.id,
      name = it.expense.name,
      date = it.expense.date,
      splitCount = it.expense.beneficiaryIds.size,
      amount = it.amount.toMoneyAmount(symbol),
    )
  }
  return BalanceDetailsViewModel.Details(
    avatar = participant.toAvatar(),
    name = participant.name,
    groupName = group.name,
    paid = lines(paid),
    shares = lines(shares),
    // A payment can arrive before a participant who just joined, so one may be missing for a moment.
    payments = payments.mapNotNull { payment ->
      byId[payment.otherId]?.let { other ->
        BalanceDetailsViewModel.PaymentLine(other.name, payment.amount.minorUnits > 0, payment.amount.toMoneyAmount(symbol))
      }
    },
    totalPaid = balance.paid.toMoneyAmount(symbol),
    totalShare = balance.spent.toMoneyAmount(symbol),
    settled = settled.toMoneyAmount(symbol),
    net = balance.net.toMoneyAmount(symbol),
    isPending = syncStatus == SyncStatus.Pending,
  )
}
