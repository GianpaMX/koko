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
import io.github.gianpamx.koko.domain.usecase.BalanceExpense
import io.github.gianpamx.koko.domain.usecase.BalancePayment
import io.github.gianpamx.koko.domain.usecase.ExpenseDetails
import io.github.gianpamx.koko.domain.usecase.ExpenseDraft
import io.github.gianpamx.koko.domain.usecase.DraftPayer
import io.github.gianpamx.koko.domain.usecase.EditedParticipant
import io.github.gianpamx.koko.domain.usecase.GroupBalances
import io.github.gianpamx.koko.domain.usecase.GroupEdit
import io.github.gianpamx.koko.domain.usecase.GroupMember
import io.github.gianpamx.koko.domain.usecase.NewGroup
import io.github.gianpamx.koko.domain.usecase.NewParticipant
import io.github.gianpamx.koko.domain.usecase.SettleUpItem
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class MoneyDto(val minorUnits: Long, val currency: String)

@Serializable
data class ParticipantDto(
  val id: String,
  val name: String,
  val color: String,
  val initials: String,
)

@Serializable
data class GroupDto(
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
data class GroupSummaryDto(
  val group: GroupDto,
  val totalSpent: MoneyDto,
  val syncStatus: String,
)

@Serializable
data class PayerDto(val participantId: String, val amount: MoneyDto)

@Serializable
data class ExpenseDto(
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
data class BalanceDto(
  val participantId: String,
  val paid: MoneyDto,
  val spent: MoneyDto,
  val net: MoneyDto,
)

@Serializable
data class SettleUpItemDto(
  val fromId: String,
  val toId: String,
  val amount: MoneyDto,
  val settlementId: String?,
  val isSettled: Boolean,
)

@Serializable
data class GroupBalancesDto(
  val group: GroupDto,
  val balances: List<BalanceDto>,
  val settleUp: List<SettleUpItemDto>,
)

@Serializable
data class BalanceExpenseDto(val expense: ExpenseDto, val amount: MoneyDto)

@Serializable
data class BalancePaymentDto(val settlementId: String, val otherId: String, val amount: MoneyDto)

@Serializable
data class BalanceDetailsDto(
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
data class MemberDto(val uid: String, val participantId: String?, val isMe: Boolean)

@Serializable
data class GroupMemberDto(val member: MemberDto, val participant: ParticipantDto?)

@Serializable
data class EditableGroupDto(val group: GroupDto, val lockedParticipantIds: List<String>)

@Serializable
data class EditableExpenseDto(val group: GroupDto, val expense: ExpenseDto)

@Serializable
data class ExpenseDetailsDto(val group: GroupDto, val expense: ExpenseDto)

@Serializable
data class InviteDto(val groupId: String, val token: String)

// ---- Inputs (decoded from JSON sent by the React app) ----

@Serializable
data class NewParticipantInput(val name: String, val color: String)

@Serializable
data class NewGroupInput(
  val name: String,
  val description: String,
  val icon: String,
  val currency: String,
  val participants: List<NewParticipantInput>,
  val meIndex: Int,
)

@Serializable
data class EditedParticipantInput(val id: String? = null, val name: String, val color: String)

@Serializable
data class GroupEditInput(
  val id: String,
  val name: String,
  val description: String,
  val icon: String,
  val currency: String,
  val participants: List<EditedParticipantInput>,
  val meIndex: Int,
)

@Serializable
data class DraftPayerInput(val participantId: String, val minorUnits: Long)

@Serializable
data class ExpenseDraftInput(
  val groupId: String,
  val name: String,
  val icon: String,
  val date: String,
  val payers: List<DraftPayerInput>,
  val beneficiaryIds: List<String>,
)

// ---- Domain -> DTO ----

fun Money.toDto() = MoneyDto(minorUnits, currency)

fun SyncStatus.toDto() = name

fun Participant.toDto() = ParticipantDto(id, name, color.name, initials)

fun Group.toDto() = GroupDto(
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

fun GroupSummary.toDto() = GroupSummaryDto(group.toDto(), totalSpent.toDto(), syncStatus.toDto())

fun Payer.toDto() = PayerDto(participantId, amount.toDto())

fun Expense.toDto() = ExpenseDto(
  id = id,
  groupId = groupId,
  name = name,
  icon = icon.name,
  date = date.toString(),
  payers = payers.map { it.toDto() },
  beneficiaryIds = beneficiaryIds,
  total = total.toDto(),
  syncStatus = syncStatus.toDto(),
)

fun Balance.toDto() = BalanceDto(participantId, paid.toDto(), spent.toDto(), net.toDto())

fun SettleUpItem.toDto() = SettleUpItemDto(fromId, toId, amount.toDto(), settlementId, isSettled)

fun GroupBalances.toDto() = GroupBalancesDto(
  group = group.toDto(),
  balances = balances.map { it.toDto() },
  settleUp = settleUp.map { it.toDto() },
)

fun BalanceExpense.toDto() = BalanceExpenseDto(expense.toDto(), amount.toDto())

fun BalancePayment.toDto() = BalancePaymentDto(settlementId, otherId, amount.toDto())

fun BalanceDetails.toDto() = BalanceDetailsDto(
  group = group.toDto(),
  participant = participant.toDto(),
  balance = balance.toDto(),
  paid = paid.map { it.toDto() },
  shares = shares.map { it.toDto() },
  payments = payments.map { it.toDto() },
  settled = settled.toDto(),
  syncStatus = syncStatus.toDto(),
)

fun Member.toDto() = MemberDto(uid, participantId, isMe)

fun GroupMember.toDto() = GroupMemberDto(member.toDto(), participant?.toDto())

fun EditableGroup.toDto() = EditableGroupDto(group.toDto(), lockedParticipantIds.toList())

fun EditableExpense.toDto() = EditableExpenseDto(group.toDto(), expense.toDto())

fun ExpenseDetails.toDto() = ExpenseDetailsDto(group.toDto(), expense.toDto())

fun Settlement.toDto() = SettlementDto(id, groupId, fromId, toId, amount.toDto(), syncStatus.toDto())

@Serializable
data class SettlementDto(
  val id: String,
  val groupId: String,
  val fromId: String,
  val toId: String,
  val amount: MoneyDto,
  val syncStatus: String,
)

// ---- Inputs -> Domain ----

fun NewGroupInput.toDomain() = NewGroup(
  name = name,
  description = description,
  icon = GroupIcon.valueOf(icon),
  currency = currency,
  participants = participants.map { NewParticipant(it.name, AvatarColor.valueOf(it.color)) },
  meIndex = meIndex,
)

fun GroupEditInput.toDomain() = GroupEdit(
  id = id,
  name = name,
  description = description,
  icon = GroupIcon.valueOf(icon),
  currency = currency,
  participants = participants.map { EditedParticipant(it.id, it.name, AvatarColor.valueOf(it.color)) },
  meIndex = meIndex,
)

fun ExpenseDraftInput.toDomain() = ExpenseDraft(
  groupId = groupId,
  name = name,
  icon = ExpenseIcon.valueOf(icon),
  date = LocalDate.parse(date),
  payers = payers.map { DraftPayer(it.participantId, it.minorUnits) },
  beneficiaryIds = beneficiaryIds.toSet(),
)

fun JoinResult.toDto() = name

/** A choice for how numbers are written; no [tag] or [name] means the browser's region. */
@Serializable
data class NumberLocaleDto(val key: String, val tag: String?, val name: String?)
