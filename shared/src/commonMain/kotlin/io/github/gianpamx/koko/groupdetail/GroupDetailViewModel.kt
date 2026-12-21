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
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.AddMeParticipant
import io.github.gianpamx.koko.domain.usecase.DeleteSettlement
import io.github.gianpamx.koko.domain.usecase.GetGroupBalances
import io.github.gianpamx.koko.domain.usecase.GetGroupExpenses
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.domain.usecase.GroupBalances
import io.github.gianpamx.koko.domain.usecase.RecordSettlement
import io.github.gianpamx.koko.domain.usecase.SetMeParticipant
import io.github.gianpamx.koko.domain.usecase.SettleUpItem
import io.github.gianpamx.koko.domain.entity.money
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.firstName
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.mapper.toMoneyAmount
import io.github.gianpamx.koko.sharing.GroupLinks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import kotlin.math.abs

class GroupDetailViewModel(
  private val groupId: String,
  private val getGroupSummary: GetGroupSummary,
  private val getGroupExpenses: GetGroupExpenses,
  private val getGroupBalances: GetGroupBalances,
  private val recordSettlement: RecordSettlement,
  private val deleteSettlement: DeleteSettlement,
  private val setMeParticipant: SetMeParticipant,
  private val addMeParticipant: AddMeParticipant,
  private val groupLinks: GroupLinks,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the group loads. */
    val header: Header? = null,
    /** Oldest first, so the newest is last. */
    val expenses: List<ExpenseItem> = emptyList(),
    /** The Balances tab's "Who paid what", one row per participant in the group's order. */
    val balances: List<BalanceItem> = emptyList(),
    /** The Balances tab's "How to settle up": recorded settlements and suggested payments. */
    val settleUp: List<TransferItem> = emptyList(),
    val selectedTab: Tab = Tab.Expenses,
    /** The group doesn't exist (or was deleted); the screen then navigates back. */
    val isNotFound: Boolean = false,
    /** Asks who the person using the app is, while this device doesn't know. Null: don't ask. */
    val whoAreYou: WhoAreYou? = null,
    /** The link that shares this group with someone else's device. */
    val inviteLink: String = "",
  ) {
    val settledCount: Int get() = settleUp.count { it.isSettled }
  }

  /** A participant's row in "Who paid what". */
  data class BalanceItem(
    val participantId: String,
    val avatar: Avatar,
    val name: String,
    val paid: MoneyAmount,
    /** Their share of the expenses. */
    val spent: MoneyAmount,
    /** Positive: gets money back. Negative: owes. Settlements included. */
    val net: MoneyAmount,
    /** How long the net's bar is next to the largest net in the group, from 0 to 1. */
    val barFraction: Float,
  )

  /** A payment in "How to settle up". */
  data class TransferItem(
    val from: Person,
    val to: Person,
    val amount: MoneyAmount,
    /** Recorded as paid; otherwise it's a suggestion. */
    val isSettled: Boolean,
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
    /** The group or something in it has changes the server hasn't confirmed yet. */
    val isPending: Boolean = false,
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
    /** Changed on this device and not yet confirmed by the server. */
    val isPending: Boolean = false,
  )

  /**
   * The "Who are you?" dialog: one option per participant, in the group's order, and "Not on the
   * list" ([isNew]) for someone joining a shared group, who then types their name.
   */
  data class WhoAreYou(
    val options: List<MeOption>,
    val selectedId: String? = null,
    val isNew: Boolean = false,
    val newName: String = "",
  ) {
    val canConfirm: Boolean get() = if (isNew) newName.isNotBlank() else selectedId != null
  }

  data class MeOption(val id: String, val avatar: Avatar, val firstName: String)

  /** A participant as an expense row shows them: avatar, and first name for the legend. */
  data class Person(val avatar: Avatar, val firstName: String)

  enum class Tab { Expenses, Balances }

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  /** The domain items behind [State.settleUp], index for index. Only touched on the main thread. */
  private var settleUp: List<SettleUpItem> = emptyList()

  /** Who "me" is was answered or put off while this screen is open, so don't ask again. Main thread only. */
  private var meAnswered = false

  init {
    viewModelScope.launch(dispatchers.io) {
      // Combined so the header, its expenses and its balances always show up together.
      combine(
        getGroupSummary(groupId),
        getGroupExpenses(groupId),
        getGroupBalances(groupId),
      ) { summary, expenses, balances -> Triple(summary, expenses, balances) }
        .collect { (summary, expenses, balances) ->
          withContext(dispatchers.main) {
            settleUp = balances?.settleUp.orEmpty()
            stateFlow.update { state ->
              if (summary == null || balances == null) {
                state.copy(isNotFound = true)
              } else {
                state.copy(
                  header = summary.toHeader(currencyRepository),
                  expenses = expenses.map { it.toItem(summary.group, currencyRepository) },
                  balances = balances.toBalanceItems(currencyRepository),
                  settleUp = balances.toTransferItems(currencyRepository),
                  isNotFound = false,
                  whoAreYou = whoAreYouFor(summary.group, state.whoAreYou),
                  inviteLink = groupLinks.linkTo(groupId, summary.group.inviteToken),
                )
              }
            }
          }
        }
    }
  }

  fun onTabSelect(tab: Tab) = stateFlow.update { it.copy(selectedTab = tab) }

  fun onMeSelect(participantId: String) =
    stateFlow.update { state -> state.copy(whoAreYou = state.whoAreYou?.copy(selectedId = participantId, isNew = false)) }

  /** "Not on the list": the person using the app joins as a new participant. */
  fun onMeNewSelect() =
    stateFlow.update { state -> state.copy(whoAreYou = state.whoAreYou?.copy(selectedId = null, isNew = true)) }

  fun onMeNameChange(name: String) =
    stateFlow.update { state -> state.copy(whoAreYou = state.whoAreYou?.copy(newName = name)) }

  /** Stores the chosen participant as "me" on this device, adding them to the group if they're new. */
  fun onMeConfirm() {
    val whoAreYou = stateFlow.value.whoAreYou?.takeIf { it.canConfirm } ?: return
    meAnswered = true
    stateFlow.update { it.copy(whoAreYou = null) }
    viewModelScope.launch(dispatchers.io) {
      if (whoAreYou.isNew) {
        addMeParticipant(groupId, whoAreYou.newName)
      } else {
        setMeParticipant(groupId, checkNotNull(whoAreYou.selectedId))
      }
    }
  }

  /** "Not now": asks again the next time the group is opened. */
  fun onMeDismiss() {
    meAnswered = true
    stateFlow.update { it.copy(whoAreYou = null) }
  }

  /** The prompt to show for [group], keeping what was already picked in [current]. */
  private fun whoAreYouFor(group: Group, current: WhoAreYou?): WhoAreYou? {
    if (meAnswered || group.participants.any { it.id == group.meParticipantId }) return null
    val options = group.participants.map { MeOption(it.id, it.toAvatar(), it.name.trim().substringBefore(' ')) }
    return WhoAreYou(
      options = options,
      selectedId = current?.selectedId?.takeIf { id -> options.any { it.id == id } },
      isNew = current?.isNew == true,
      newName = current?.newName.orEmpty(),
    )
  }

  /** Records the suggested payment at [index] of [State.settleUp] as made. */
  fun onMarkPaid(index: Int) {
    val item = settleUp.getOrNull(index)?.takeUnless { it.isSettled } ?: return
    viewModelScope.launch(dispatchers.io) { recordSettlement(groupId, item.fromId, item.toId, item.amount.minorUnits) }
  }

  /** Forgets the recorded payment at [index] of [State.settleUp]. */
  fun onUndoSettled(index: Int) {
    val settlementId = settleUp.getOrNull(index)?.settlementId ?: return
    viewModelScope.launch(dispatchers.io) { deleteSettlement(groupId, settlementId) }
  }
}

internal fun GroupSummary.toHeader(currencies: CurrencyRepository) = GroupDetailViewModel.Header(
  name = group.name,
  description = group.description,
  icon = group.icon.drawable,
  currencyCode = group.currency,
  currencyName = currencies.currencies.firstOrNull { it.code == group.currency }?.name,
  participants = group.participants.map { it.toAvatar() },
  totalSpent = totalSpent.toMoneyAmount(currencies.symbolOf(totalSpent.currency)),
  isPending = syncStatus == SyncStatus.Pending,
)

internal fun GroupBalances.toBalanceItems(currencies: CurrencyRepository): List<GroupDetailViewModel.BalanceItem> {
  val symbol = currencies.symbolOf(group.currency)
  val byId = group.participants.associateBy { it.id }
  val largest = balances.maxOfOrNull { abs(it.net.minorUnits) } ?: 0L
  return balances.map { balance ->
    val participant = byId.getValue(balance.participantId)
    GroupDetailViewModel.BalanceItem(
      participantId = balance.participantId,
      avatar = participant.toAvatar(),
      name = participant.name,
      paid = balance.paid.toMoneyAmount(symbol),
      spent = balance.spent.toMoneyAmount(symbol),
      net = balance.net.toMoneyAmount(symbol),
      barFraction = if (largest == 0L) 0f else abs(balance.net.minorUnits).toFloat() / largest,
    )
  }
}

internal fun GroupBalances.toTransferItems(currencies: CurrencyRepository): List<GroupDetailViewModel.TransferItem> {
  val symbol = currencies.symbolOf(group.currency)
  val byId = group.participants.associateBy { it.id }
  // Participants who settled up can't be removed from a group, so both ids should resolve.
  return settleUp.map { item ->
    GroupDetailViewModel.TransferItem(
      from = byId.getValue(item.fromId).toPerson(),
      to = byId.getValue(item.toId).toPerson(),
      amount = item.amount.toMoneyAmount(symbol),
      isSettled = item.isSettled,
    )
  }
}

private fun Participant.toPerson() = GroupDetailViewModel.Person(toAvatar(), firstName)

internal fun Expense.toItem(group: Group, currencies: CurrencyRepository): GroupDetailViewModel.ExpenseItem {
  val byId = group.participants.associateBy { it.id }
  // Participants with expenses can't be removed from a group, so every id should resolve.
  fun people(ids: List<String>) = ids.mapNotNull { byId[it] }.map { it.toPerson() }
  val total = group.money(total)
  return GroupDetailViewModel.ExpenseItem(
    id = id,
    name = name,
    icon = icon.drawable,
    date = date,
    amount = total.toMoneyAmount(currencies.symbolOf(total.currency)),
    payers = people(payers.map { it.participantId }),
    beneficiaries = people(beneficiaryIds),
    isForEveryone = group.participants.all { it.id in beneficiaryIds },
    isPending = syncStatus == SyncStatus.Pending,
  )
}
