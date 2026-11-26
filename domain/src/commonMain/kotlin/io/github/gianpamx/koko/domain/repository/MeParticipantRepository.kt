package io.github.gianpamx.koko.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Which participant is the person using the app, per group. It differs per device, so it's kept on
 * this device only; [GroupRepository] implementations put it on the groups they serve.
 */
interface MeParticipantRepository {
  /** groupId → participantId for every group that has one, emitted again on every change. */
  fun observeMeParticipantIds(): Flow<Map<String, String>>

  /** Who "me" is in group [groupId], or null if this device hasn't stored it. */
  suspend fun getMeParticipantId(groupId: String): String?

  /** Stores that [participantId] is "me" in group [groupId]. */
  suspend fun setMeParticipantId(groupId: String, participantId: String)

  /** Forgets who "me" is in group [groupId]. */
  suspend fun deleteMeParticipantId(groupId: String)
}
