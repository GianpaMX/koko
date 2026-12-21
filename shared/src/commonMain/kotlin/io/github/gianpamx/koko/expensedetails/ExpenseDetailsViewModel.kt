package io.github.gianpamx.koko.expensedetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.ToLocal
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.HistoryEntry
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.ExpenseDetails
import io.github.gianpamx.koko.domain.usecase.GetExpenseDetails
import io.github.gianpamx.koko.domain.usecase.GetExpenseHistory
import io.github.gianpamx.koko.domain.entity.money
import io.github.gianpamx.koko.mapper.HistoryMapper
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.mapper.toMoneyAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource

class ExpenseDetailsViewModel(
  private val groupId: String,
  private val expenseId: String,
  private val getExpenseDetails: GetExpenseDetails,
  private val getExpenseHistory: GetExpenseHistory,
  private val currencyRepository: CurrencyRepository,
  private val today: Today,
  private val toLocal: ToLocal,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the expense loads. */
    val details: Details? = null,
    /** Who added and changed it, newest first. Empty for what happened before histories. */
    val history: List<HistoryEntry> = emptyList(),
    /** The expense or its group no longer exists; the screen then navigates back. */
    val isNotFound: Boolean = false,
  )

  data class Details(
    val name: String,
    val icon: DrawableResource,
    val date: LocalDate,
    val total: MoneyAmount,
    val payers: List<LineItem>,
    val beneficiaries: List<LineItem>,
    val beneficiaryCount: Int,
    val isPending: Boolean,
  )

  data class LineItem(val avatar: Avatar, val name: String, val amount: MoneyAmount)

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      getExpenseHistory(groupId, expenseId).collect { items ->
        val mapper = HistoryMapper(currencyRepository, toLocal, today())
        val history = items.map { mapper.toHistoryEntry(it, ofExpense = true) }
        withContext(dispatchers.main) { stateFlow.update { it.copy(history = history) } }
      }
    }
    viewModelScope.launch(dispatchers.io) {
      getExpenseDetails(groupId, expenseId).collect { details ->
        withContext(dispatchers.main) {
          stateFlow.update {
            if (details == null) {
              it.copy(details = null, isNotFound = true)
            } else {
              it.copy(details = details.toDetails(currencyRepository), isNotFound = false)
            }
          }
        }
      }
    }
  }
}

internal fun ExpenseDetails.toDetails(currencies: CurrencyRepository): ExpenseDetailsViewModel.Details {
  val symbol = currencies.symbolOf(group.currency)
  val byId = group.participants.associateBy { it.id }
  // An expense can arrive before a participant who just joined, so one may be missing for a moment.
  fun lineItem(participantId: String, minorUnits: Long) = byId[participantId]?.let { participant ->
    ExpenseDetailsViewModel.LineItem(participant.toAvatar(), participant.name, group.money(minorUnits).toMoneyAmount(symbol))
  }
  return ExpenseDetailsViewModel.Details(
    name = expense.name,
    icon = expense.icon.drawable,
    date = expense.date,
    total = group.money(expense.total).toMoneyAmount(symbol),
    payers = expense.payers.mapNotNull { lineItem(it.participantId, it.minorUnits) },
    beneficiaries = expense.shares.mapNotNull { lineItem(it.participantId, it.minorUnits) },
    beneficiaryCount = expense.beneficiaryIds.size,
    isPending = expense.syncStatus == SyncStatus.Pending,
  )
}
