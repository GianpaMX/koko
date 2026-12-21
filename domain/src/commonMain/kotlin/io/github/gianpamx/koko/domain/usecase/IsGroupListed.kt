package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.MeParticipantRepository

/**
 * Whether this device lists group [groupId]: it does once it has said who it is there, and stops
 * when the group is deleted or left here. A group it doesn't list isn't one to reopen at launch.
 */
class IsGroupListed(private val meParticipants: MeParticipantRepository) {
  suspend operator fun invoke(groupId: String): Boolean = meParticipants.getMeParticipantId(groupId) != null
}
