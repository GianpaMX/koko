package io.github.gianpamx.koko.domain.entity

/** Money [fromId] handed to [toId] outside the app to settle up; it moves both their balances. */
data class Settlement(
  val id: String,
  val groupId: String,
  val fromId: String,
  val toId: String,
  val amount: Money,
  val syncStatus: SyncStatus = SyncStatus.Synced,
) {
  init {
    require(fromId != toId) { "Someone can't pay themselves" }
    require(amount.minorUnits > 0) { "A settlement needs an amount" }
  }
}

/** Participants who paid or were paid in any of these settlements; they can't leave their group. */
fun Iterable<Settlement>.participantIds(): Set<String> = flatMapTo(mutableSetOf()) { listOf(it.fromId, it.toId) }
