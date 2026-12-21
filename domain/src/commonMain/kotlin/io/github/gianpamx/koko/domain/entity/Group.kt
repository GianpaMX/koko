package io.github.gianpamx.koko.domain.entity

/** Icons a group can use. The UI layer maps each one to an actual drawable. */
enum class GroupIcon {
  Landscape,
  Home,
  Flight,
  Restaurant,
  SportsTennis,
  Celebration,
  DirectionsCar,
  ShoppingCart,
}

data class Group(
  val id: String,
  val name: String,
  val description: String,
  val icon: GroupIcon,
  /**
   * ISO 4217 code, e.g. "MXN". Every amount in the group is in it: expenses and settlements only
   * hold minor units, so a new currency relabels them all (nothing is converted).
   */
  val currency: String,
  val participants: List<Participant>,
  /**
   * Which of [participants] is the person using the app. Null until this device has said who it
   * is, e.g. for a group shared from another device.
   */
  val meParticipantId: String?,
  /** Whether the group itself and its participants have reached the server; not its expenses. */
  val syncStatus: SyncStatus = SyncStatus.Synced,
  /** Whether the person using the app created it, which lets them reset its link and remove people. */
  val isOwner: Boolean = false,
  /**
   * The secret its share link carries. Resetting it stops every
   * link shared before from letting anyone else in. Empty until the group has been stored.
   */
  val inviteToken: String = "",
)

/** [minorUnits] of an expense or settlement of this group, in its currency. */
fun Group.money(minorUnits: Long) = Money(minorUnits, currency)

/** A group together with what has been spent in it so far. */
data class GroupSummary(
  val group: Group,
  val totalSpent: Money,
  /** Pending while the group, its participants or any of its expenses or settlements are. */
  val syncStatus: SyncStatus = SyncStatus.Synced,
) {
  companion object {
    /** [group] with the sum of [expenses]; [expenses] and [settlements] must all be its own. */
    fun of(group: Group, expenses: List<Expense>, settlements: List<Settlement> = emptyList()) =
      GroupSummary(
        group = group,
        totalSpent = group.money(expenses.sumOf { it.total }),
        syncStatus = (listOf(group.syncStatus) + expenses.map { it.syncStatus } + settlements.map { it.syncStatus }).combined(),
      )
  }
}
