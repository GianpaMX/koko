package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Keeps who "me" is per group in memory, as device storage would. */
class FakeMeParticipantRepository(ids: Map<String, String> = emptyMap()) : MeParticipantRepository {
  val ids = MutableStateFlow(ids)

  override fun observeMeParticipantIds() = ids

  override suspend fun getMeParticipantId(groupId: String) = ids.value[groupId]

  override suspend fun setMeParticipantId(groupId: String, participantId: String) {
    ids.update { it + (groupId to participantId) }
  }

  override suspend fun deleteMeParticipantId(groupId: String) {
    ids.update { it - groupId }
  }
}
