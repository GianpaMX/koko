package io.github.gianpamx.koko.domain.entity

/**
 * Someone with access to a group: one app install (an anonymous account), not a participant. Only
 * members can read or change a group; joining through its link makes you one.
 */
data class Member(
  /** The account's id. */
  val uid: String,
  /** Who they said they are in the group, or null if they haven't yet. */
  val participantId: String?,
  /** Whether it's the person using the app. */
  val isMe: Boolean,
)

/** What came of trying to join a group with its link. */
enum class JoinResult {
  /** You're a member now, or already were. */
  Joined,

  /** No such group, or the link was reset since it was shared. */
  InvalidInvite,

  /** The server couldn't be reached; joining needs it. */
  Offline,
}
