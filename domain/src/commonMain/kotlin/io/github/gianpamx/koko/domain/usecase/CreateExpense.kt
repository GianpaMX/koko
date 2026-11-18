package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.datetime.LocalDate

/** What the user filled in for an expense that doesn't exist yet. */
data class NewExpense(
  val groupId: String,
  val name: String,
  val icon: ExpenseIcon,
  val date: LocalDate,
  val payers: List<NewPayer>,
  /** Who it's split between, equally. */
  val beneficiaryIds: Set<String>,
)

/** [minorUnits] in the group's currency; 0 means this row didn't pay and is ignored. */
data class NewPayer(val participantId: String, val minorUnits: Long)

/**
 * Validates and stores a new expense, giving it an id. The name is trimmed and required. Payers who
 * paid 0 are dropped; at least one must remain, none negative, each at most once. At least one
 * beneficiary is required, and every payer and beneficiary must be a participant of the group.
 * Amounts are in the group's currency, and beneficiaries are kept in the group's order.
 */
class CreateExpense(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val idGenerator: IdGenerator,
) {
  suspend operator fun invoke(newExpense: NewExpense): Expense {
    val group = requireNotNull(groupRepository.getGroup(newExpense.groupId)) { "No such group" }
    val name = newExpense.name.trim()
    require(name.isNotEmpty()) { "An expense needs a name" }
    require(newExpense.payers.none { it.minorUnits < 0 }) { "An amount can't be negative" }
    val payers = newExpense.payers.filter { it.minorUnits > 0 }
    require(payers.isNotEmpty()) { "Someone has to have paid something" }
    require(payers.distinctBy { it.participantId }.size == payers.size) { "A payer appears twice" }
    require(newExpense.beneficiaryIds.isNotEmpty()) { "Pick at least one person to split with" }
    val participantIds = group.participants.map { it.id }
    require(participantIds.containsAll(payers.map { it.participantId } + newExpense.beneficiaryIds)) {
      "Only participants of the group can pay or share"
    }
    val expense = Expense(
      id = idGenerator.newId(),
      groupId = group.id,
      name = name,
      icon = newExpense.icon,
      date = newExpense.date,
      payers = payers.map { Payer(it.participantId, Money(it.minorUnits, group.currency)) },
      beneficiaryIds = participantIds.filter { it in newExpense.beneficiaryIds },
    )
    expenseRepository.createExpense(expense)
    return expense
  }
}
