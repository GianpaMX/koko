package io.github.gianpamx.koko.domain.entity

/** Whether the server has everything this device stored, or some of it is still waiting to be sent. */
enum class SyncStatus {
  Synced,

  /** Changed on this device and not yet confirmed by the server, e.g. while offline. */
  Pending,
}

/** [SyncStatus.Pending] if any of these is, [SyncStatus.Synced] otherwise (including for none). */
fun Iterable<SyncStatus>.combined(): SyncStatus =
  if (any { it == SyncStatus.Pending }) SyncStatus.Pending else SyncStatus.Synced
