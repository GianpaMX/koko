package io.github.gianpamx.koko.domain.entity

/**
 * Money [fromId] handed to [toId] outside the app to settle up; it moves both their balances.
 * [minorUnits] are of the group's currency, whatever it is now ([Group.money]).
 */
data class Settlement(
  val id: String,
  val groupId: String,
  val fromId: String,
  val toId: String,
  val minorUnits: Long,
  val syncStatus: SyncStatus = SyncStatus.Synced,
) {
  init {
    require(fromId != toId) { "Someone can't pay themselves" }
    require(minorUnits > 0) { "A settlement needs an amount" }
  }
}

/** Participants who paid or were paid in any of these settlements; they can't leave their group. */
fun Iterable<Settlement>.participantIds(): Set<String> = flatMapTo(mutableSetOf()) { listOf(it.fromId, it.toId) }
