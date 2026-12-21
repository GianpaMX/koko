package io.github.gianpamx.koko.domain.repository

/** The group that was open when the app was last left on this device, to reopen it at launch. */
interface LastOpenedGroupRepository {
  /** The group's id, or null if the app was left on the group list. */
  fun get(): String?

  /** Stores [groupId] as the open group; null when none is. */
  suspend fun set(groupId: String?)
}
