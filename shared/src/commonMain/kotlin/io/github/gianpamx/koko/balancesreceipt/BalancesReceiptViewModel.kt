package io.github.gianpamx.koko.balancesreceipt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.GetGroupBalances
import io.github.gianpamx.koko.domain.usecase.GroupBalances
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel.BalanceItem
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel.TransferItem
import io.github.gianpamx.koko.groupdetail.toBalanceItems
import io.github.gianpamx.koko.groupdetail.toTransferItems
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toMoneyAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource

class BalancesReceiptViewModel(
  private val groupId: String,
  private val getGroupBalances: GetGroupBalances,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the group loads. */
    val details: Details? = null,
    /** The group is gone; the screen then navigates back. */
    val isNotFound: Boolean = false,
  )

  /** [balances] and [settleUp] are the rows of Group detail's Balances tab. */
  data class Details(
    val icon: DrawableResource,
    val name: String,
    /** Null if the group has none. */
    val description: String?,
    val participantCount: Int,
    val balances: List<BalanceItem>,
    val settleUp: List<TransferItem>,
    val total: MoneyAmount,
    val isPending: Boolean,
  ) {
    val settledCount: Int get() = settleUp.count { it.isSettled }
  }

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    viewModelScope.launch(dispatchers.io) {
      getGroupBalances(groupId).collect { balances ->
        withContext(dispatchers.main) {
          stateFlow.update { State(balances?.toDetails(currencyRepository), isNotFound = balances == null) }
        }
      }
    }
  }
}

internal fun GroupBalances.toDetails(currencies: CurrencyRepository) = BalancesReceiptViewModel.Details(
  icon = group.icon.drawable,
  name = group.name,
  description = group.description.ifBlank { null },
  participantCount = group.participants.size,
  balances = toBalanceItems(currencies),
  settleUp = toTransferItems(currencies),
  total = total.toMoneyAmount(currencies.symbolOf(group.currency)),
  isPending = syncStatus == SyncStatus.Pending,
)
