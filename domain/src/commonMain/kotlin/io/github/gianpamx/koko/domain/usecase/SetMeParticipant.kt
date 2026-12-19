package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository

/**
 * Stores, on this device, that [participantId] is the person using the app in group [groupId], and
 * records it on their membership.
 */
class SetMeParticipant(
  private val groupRepository: GroupRepository,
  private val meParticipantRepository: MeParticipantRepository,
) {
  suspend operator fun invoke(groupId: String, participantId: String) {
    val group = requireNotNull(groupRepository.getGroup(groupId)) { "No such group" }
    require(group.participants.any { it.id == participantId }) { "Only a participant of the group can be you" }
    val oldMeId = meParticipantRepository.getMeParticipantId(groupId)
    meParticipantRepository.setMeParticipantId(groupId, participantId)
    // So whoever manages the group can tell who this member is.
    groupRepository.setMyParticipant(groupId, participantId, ActivityEvent.identityChanged(group, oldMeId, participantId))
  }
}
