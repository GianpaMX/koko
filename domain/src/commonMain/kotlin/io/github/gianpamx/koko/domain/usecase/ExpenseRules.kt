package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Payer
import kotlinx.datetime.LocalDate

/** What the user filled in for an expense, new or edited. */
data class ExpenseDraft(
  val groupId: String,
  val name: String,
  val icon: ExpenseIcon,
  val date: LocalDate,
  val payers: List<DraftPayer>,
  /** Who it's split between, equally. */
  val beneficiaryIds: Set<String>,
)

/** [minorUnits] in the group's currency; 0 means this row didn't pay and is ignored. */
data class DraftPayer(val participantId: String, val minorUnits: Long)

/**
 * Turns [draft] into an expense of this group with [id], or throws [IllegalArgumentException]. The
 * name is trimmed and required. Payers who paid 0 are dropped; at least one must remain, none
 * negative, each at most once. At least one beneficiary is required, and every payer and
 * beneficiary must be a participant of the group. Amounts are in the group's currency, and
 * beneficiaries are kept in the group's order. Shared by [CreateExpense] and [UpdateExpense].
 */
internal fun Group.buildExpense(id: String, draft: ExpenseDraft): Expense {
  require(draft.groupId == this.id) { "The expense belongs to another group" }
  val name = draft.name.trim()
  require(name.isNotEmpty()) { "An expense needs a name" }
  require(draft.payers.none { it.minorUnits < 0 }) { "An amount can't be negative" }
  val payers = draft.payers.filter { it.minorUnits > 0 }
  require(payers.isNotEmpty()) { "Someone has to have paid something" }
  require(payers.distinctBy { it.participantId }.size == payers.size) { "A payer appears twice" }
  require(draft.beneficiaryIds.isNotEmpty()) { "Pick at least one person to split with" }
  val participantIds = participants.map { it.id }
  require(participantIds.containsAll(payers.map { it.participantId } + draft.beneficiaryIds)) {
    "Only participants of the group can pay or share"
  }
  return Expense(
    id = id,
    groupId = this.id,
    name = name,
    icon = draft.icon,
    date = draft.date,
    payers = payers.map { Payer(it.participantId, Money(it.minorUnits, currency)) },
    beneficiaryIds = participantIds.filter { it in draft.beneficiaryIds },
  )
}
