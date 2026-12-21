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

/** Someone who paid [minorUnits] (of the group's currency) towards an expense. */
data class Payer(val participantId: String, val minorUnits: Long)

/** What [participantId]'s part of an expense costs them, in minor units of the group's currency. */
data class Share(val participantId: String, val minorUnits: Long)

/**
 * Something paid for in a group. Its [total] is what the [payers] put in, split equally between
 * the [beneficiaryIds]. Amounts are minor units with no currency of their own: they're in the
 * group's, whatever it is now ([Group.money]), so changing it relabels them without converting.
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

  /** In minor units of the group's currency. */
  val total: Long get() = payers.sumOf { it.minorUnits }

  /** The [total] split equally between the [beneficiaryIds], in their order; they add up exactly to it. */
  val shares: List<Share>
    get() = beneficiaryIds.zip(splitEqually(total, beneficiaryIds.size)) { id, amount -> Share(id, amount) }

  /** Everyone who paid for or shares in it. */
  val participantIds: Set<String> get() = payers.map { it.participantId }.toSet() + beneficiaryIds
}

/** Participants who paid for or share in any of these expenses; they can't leave their group. */
fun Iterable<Expense>.participantIds(): Set<String> = flatMapTo(mutableSetOf()) { it.participantIds }
