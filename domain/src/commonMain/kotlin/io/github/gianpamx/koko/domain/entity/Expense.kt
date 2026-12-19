package io.github.gianpamx.koko.domain.entity

import kotlinx.datetime.LocalDate

/** Icons an expense can use. The UI layer maps each one to an actual drawable. */
enum class ExpenseIcon {
  Receipt,
  Restaurant,
  Coffee,
  Drinks,
  Groceries,
  Lodging,
  Travel,
  Transit,
  Taxi,
  Car,
  Gas,
  Parking,
  Ticket,
  Movies,
  Music,
  Party,
  Sports,
}

/** Someone who paid [amount] towards an expense. */
data class Payer(val participantId: String, val amount: Money)

/** What [participantId]'s part of an expense costs them. */
data class Share(val participantId: String, val amount: Money)

/**
 * Something paid for in a group. Its [total] is what the [payers] put in, split equally between
 * the [beneficiaryIds]. Every amount is in the group's currency.
 */
data class Expense(
  val id: String,
  val groupId: String,
  val name: String,
  val icon: ExpenseIcon,
  val date: LocalDate,
  val payers: List<Payer>,
  /** Participants the expense is split between, in the group's order. */
  val beneficiaryIds: List<String>,
  val syncStatus: SyncStatus = SyncStatus.Synced,
) {
  init {
    require(payers.isNotEmpty()) { "An expense needs someone who paid" }
    require(beneficiaryIds.isNotEmpty()) { "An expense needs someone to split it between" }
  }

  val total: Money get() = payers.map { it.amount }.reduce(Money::plus)

  /** The [total] split equally between the [beneficiaryIds], in their order; they add up exactly to it. */
  val shares: List<Share>
    get() = beneficiaryIds.zip(total.splitEqually(beneficiaryIds.size)) { id, amount -> Share(id, amount) }

  /** Everyone who paid for or shares in it. */
  val participantIds: Set<String> get() = payers.map { it.participantId }.toSet() + beneficiaryIds
}

/** Participants who paid for or share in any of these expenses; they can't leave their group. */
fun Iterable<Expense>.participantIds(): Set<String> = flatMapTo(mutableSetOf()) { it.participantIds }
