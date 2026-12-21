package io.github.gianpamx.koko.bridge

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Balance
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.EditableExpense
import io.github.gianpamx.koko.domain.usecase.EditableGroup
import io.github.gianpamx.koko.domain.usecase.BalanceDetails
import io.github.gianpamx.koko.domain.usecase.GroupReceipt
import io.github.gianpamx.koko.domain.usecase.BalanceExpense
import io.github.gianpamx.koko.domain.usecase.BalancePayment
import io.github.gianpamx.koko.domain.usecase.ExpenseDetails
import io.github.gianpamx.koko.domain.usecase.ExpenseDraft
import io.github.gianpamx.koko.domain.usecase.DraftPayer
import io.github.gianpamx.koko.domain.usecase.EditedParticipant
import io.github.gianpamx.koko.domain.usecase.GroupBalances
import io.github.gianpamx.koko.domain.usecase.GroupEdit
import io.github.gianpamx.koko.domain.usecase.GroupHistory
import io.github.gianpamx.koko.domain.usecase.GroupMember
import io.github.gianpamx.koko.domain.usecase.HistoryItem
import io.github.gianpamx.koko.domain.usecase.NewGroup
import io.github.gianpamx.koko.domain.usecase.NewParticipant
import io.github.gianpamx.koko.domain.usecase.SettleUpItem
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
internal data class MoneyDto(val minorUnits: Long, val currency: String)

@Serializable
internal data class ParticipantDto(
  val id: String,
  val name: String,
  val color: String,
  val initials: String,
)

@Serializable
internal data class GroupDto(
  val id: String,
  val name: String,
  val description: String,
  val icon: String,
  val currency: String,
  val participants: List<ParticipantDto>,
  val meParticipantId: String?,
  val syncStatus: String,
  val isOwner: Boolean,
  val inviteToken: String,
)

@Serializable
internal data class GroupSummaryDto(
  val group: GroupDto,
  val totalSpent: MoneyDto,
  val syncStatus: String,
)

@Serializable
internal data class PayerDto(val participantId: String, val amount: MoneyDto)

@Serializable
internal data class ExpenseDto(
  val id: String,
  val groupId: String,
  val name: String,
  val icon: String,
  val date: String,
  val payers: List<PayerDto>,
  val beneficiaryIds: List<String>,
  val total: MoneyDto,
  val syncStatus: String,
)

@Serializable
internal data class BalanceDto(
  val participantId: String,
  val paid: MoneyDto,
  val spent: MoneyDto,
  val net: MoneyDto,
)

@Serializable
internal data class SettleUpItemDto(
  val fromId: String,
  val toId: String,
  val amount: MoneyDto,
  val settlementId: String?,
  val isSettled: Boolean,
)

@Serializable
internal data class GroupBalancesDto(
  val group: GroupDto,
  val balances: List<BalanceDto>,
  val settleUp: List<SettleUpItemDto>,
  val total: MoneyDto,
  val syncStatus: String,
)

@Serializable
internal data class BalanceExpenseDto(val expense: ExpenseDto, val amount: MoneyDto)

@Serializable
internal data class BalancePaymentDto(val settlementId: String, val otherId: String, val amount: MoneyDto)

@Serializable
internal data class BalanceDetailsDto(
  val group: GroupDto,
  val participant: ParticipantDto,
  val balance: BalanceDto,
  val paid: List<BalanceExpenseDto>,
  val shares: List<BalanceExpenseDto>,
  val payments: List<BalancePaymentDto>,
  val settled: MoneyDto,
  val syncStatus: String,
)

@Serializable
internal data class GroupReceiptDto(
  val group: GroupDto,
  val expenses: List<ExpenseDto>,
  val total: MoneyDto,
  val syncStatus: String,
)

@Serializable
internal data class MemberDto(val uid: String, val participantId: String?, val isMe: Boolean)

@Serializable
internal data class GroupMemberDto(val member: MemberDto, val participant: ParticipantDto?)

@Serializable
internal data class EditableGroupDto(val group: GroupDto, val lockedParticipantIds: List<String>)

@Serializable
internal data class EditableExpenseDto(val group: GroupDto, val expense: ExpenseDto)

@Serializable
internal data class ExpenseDetailsDto(val group: GroupDto, val expense: ExpenseDto)

/** What changed; see `ActivityChange`. */
@Serializable
internal data class HistoryChangeDto(
  val kind: String,
  val person: String?,
  val from: String?,
  val to: String?,
  val fromAmount: MoneyDto?,
  val toAmount: MoneyDto?,
)

/** An entry of a group's history; see `ActivityEntry` and `ActivityEvent`. */
@Serializable
internal data class HistoryItemDto(
  val id: String,
  /** Who did it, or null if it isn't known. */
  val actor: ParticipantDto?,
  val type: String,
  val expenseId: String?,
  val hasExpense: Boolean,
  val name: String?,
  val amount: MoneyDto?,
  val from: String?,
  val to: String?,
  val changes: List<HistoryChangeDto>,
  /** Epoch milliseconds, as JavaScript's `Date` takes them. */
  val at: Long,
  /** Likewise; null until the server has it. */
  val recordedAt: Long?,
)

@Serializable
internal data class GroupHistoryDto(
  val items: List<HistoryItemDto>,
  val hasMore: Boolean,
  val isUpToDate: Boolean,
  val isLate: Boolean,
  val isOlderThanHistory: Boolean,
)

@Serializable
internal data class InviteDto(val groupId: String, val token: String)

// ---- Inputs (decoded from JSON sent by the React app) ----

@Serializable
internal data class NewParticipantInput(val name: String, val color: String)

@Serializable
internal data class NewGroupInput(
  val name: String,
  val description: String,
  val icon: String,
  val currency: String,
  val participants: List<NewParticipantInput>,
  val meIndex: Int,
)

@Serializable
internal data class EditedParticipantInput(val id: String? = null, val name: String, val color: String)

@Serializable
internal data class GroupEditInput(
  val id: String,
  val name: String,
  val description: String,
  val icon: String,
  val currency: String,
  val participants: List<EditedParticipantInput>,
  val meIndex: Int,
)

@Serializable
internal data class DraftPayerInput(val participantId: String, val minorUnits: Long)

@Serializable
internal data class ExpenseDraftInput(
  val groupId: String,
  val name: String,
  val icon: String,
  val date: String,
  val payers: List<DraftPayerInput>,
  val beneficiaryIds: List<String>,
)

// ---- Domain -> DTO ----

internal fun Money.toDto() = MoneyDto(minorUnits, currency)

internal fun SyncStatus.toDto() = name

internal fun Participant.toDto() = ParticipantDto(id, name, color.name, initials)

internal fun Group.toDto() = GroupDto(
  id = id,
  name = name,
  description = description,
  icon = icon.name,
  currency = currency,
  participants = participants.map { it.toDto() },
  meParticipantId = meParticipantId,
  syncStatus = syncStatus.toDto(),
  isOwner = isOwner,
  inviteToken = inviteToken,
)

internal fun GroupSummary.toDto() = GroupSummaryDto(group.toDto(), totalSpent.toDto(), syncStatus.toDto())

internal fun Payer.toDto(currency: String) = PayerDto(participantId, MoneyDto(minorUnits, currency))

/** [currency] is its group's: an expense's amounts have none of their own. */
internal fun Expense.toDto(currency: String) = ExpenseDto(
  id = id,
  groupId = groupId,
  name = name,
  icon = icon.name,
  date = date.toString(),
  payers = payers.map { it.toDto(currency) },
  beneficiaryIds = beneficiaryIds,
  total = MoneyDto(total, currency),
  syncStatus = syncStatus.toDto(),
)

internal fun Balance.toDto() = BalanceDto(participantId, paid.toDto(), spent.toDto(), net.toDto())

internal fun SettleUpItem.toDto() = SettleUpItemDto(fromId, toId, amount.toDto(), settlementId, isSettled)

internal fun GroupBalances.toDto() = GroupBalancesDto(
  group = group.toDto(),
  balances = balances.map { it.toDto() },
  settleUp = settleUp.map { it.toDto() },
  total = total.toDto(),
  syncStatus = syncStatus.toDto(),
)

internal fun BalanceExpense.toDto() = BalanceExpenseDto(expense.toDto(amount.currency), amount.toDto())

internal fun BalancePayment.toDto() = BalancePaymentDto(settlementId, otherId, amount.toDto())

internal fun BalanceDetails.toDto() = BalanceDetailsDto(
  group = group.toDto(),
  participant = participant.toDto(),
  balance = balance.toDto(),
  paid = paid.map { it.toDto() },
  shares = shares.map { it.toDto() },
  payments = payments.map { it.toDto() },
  settled = settled.toDto(),
  syncStatus = syncStatus.toDto(),
)

internal fun GroupReceipt.toDto() = GroupReceiptDto(
  group = group.toDto(),
  expenses = expenses.map { it.toDto(group.currency) },
  total = total.toDto(),
  syncStatus = syncStatus.toDto(),
)

internal fun Member.toDto() = MemberDto(uid, participantId, isMe)

internal fun GroupMember.toDto() = GroupMemberDto(member.toDto(), participant?.toDto())

internal fun EditableGroup.toDto() = EditableGroupDto(group.toDto(), lockedParticipantIds.toList())

internal fun EditableExpense.toDto() = EditableExpenseDto(group.toDto(), expense.toDto(group.currency))

internal fun ExpenseDetails.toDto() = ExpenseDetailsDto(group.toDto(), expense.toDto(group.currency))

internal fun GroupHistory.toDto() = GroupHistoryDto(items.map { it.toDto() }, hasMore, isUpToDate, isLate, isOlderThanHistory)

internal fun HistoryItem.toDto() = HistoryItemDto(
  id = entry.id,
  actor = actor?.toDto(),
  type = entry.event.type.name,
  expenseId = entry.event.expenseId,
  hasExpense = hasExpense,
  name = entry.event.name,
  amount = entry.event.amount?.toDto(),
  from = entry.event.from,
  to = entry.event.to,
  changes = entry.event.changes.map {
    HistoryChangeDto(it.kind.name, it.person, it.from, it.to, it.fromAmount?.toDto(), it.toAmount?.toDto())
  },
  at = entry.at.toEpochMilliseconds(),
  recordedAt = entry.recordedAt?.toEpochMilliseconds(),
)

/** [currency] is its group's: a settlement's amount has none of its own. */
internal fun Settlement.toDto(currency: String) =
  SettlementDto(id, groupId, fromId, toId, MoneyDto(minorUnits, currency), syncStatus.toDto())

@Serializable
internal data class SettlementDto(
  val id: String,
  val groupId: String,
  val fromId: String,
  val toId: String,
  val amount: MoneyDto,
  val syncStatus: String,
)

// ---- Inputs -> Domain ----

internal fun NewGroupInput.toDomain() = NewGroup(
  name = name,
  description = description,
  icon = GroupIcon.valueOf(icon),
  currency = currency,
  participants = participants.map { NewParticipant(it.name, AvatarColor.valueOf(it.color)) },
  meIndex = meIndex,
)

internal fun GroupEditInput.toDomain() = GroupEdit(
  id = id,
  name = name,
  description = description,
  icon = GroupIcon.valueOf(icon),
  currency = currency,
  participants = participants.map { EditedParticipant(it.id, it.name, AvatarColor.valueOf(it.color)) },
  meIndex = meIndex,
)

internal fun ExpenseDraftInput.toDomain() = ExpenseDraft(
  groupId = groupId,
  name = name,
  icon = ExpenseIcon.valueOf(icon),
  date = LocalDate.parse(date),
  payers = payers.map { DraftPayer(it.participantId, it.minorUnits) },
  beneficiaryIds = beneficiaryIds.toSet(),
)

internal fun JoinResult.toDto() = name

/** A choice for how numbers are written; no [tag] or [name] means the browser's region. */
@Serializable
internal data class NumberLocaleDto(val key: String, val tag: String?, val name: String?)
