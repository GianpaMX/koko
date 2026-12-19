package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository

/**
 * Deletes a group from this device only: it forgets who "me" is in it, which takes it off this
 * device's list, and gives up access to it, so it takes a new link to come back. The group, its
 * expenses and its settlements stay stored for everyone else in it.
 */
class DeleteGroup(
  private val groupRepository: GroupRepository,
  private val meParticipantRepository: MeParticipantRepository,
) {
  suspend operator fun invoke(groupId: String) {
    meParticipantRepository.deleteMeParticipantId(groupId)
    groupRepository.leaveGroup(groupId, ActivityEvent.left())
  }
}
