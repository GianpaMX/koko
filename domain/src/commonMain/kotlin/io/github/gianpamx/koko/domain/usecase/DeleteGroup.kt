package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.MeParticipantRepository

/**
 * Deletes a group from this device only: it forgets who "me" is in it, which takes it off this
 * device's list. The group, its expenses and its settlements stay stored for everyone else in it.
 */
class DeleteGroup(private val meParticipantRepository: MeParticipantRepository) {
  suspend operator fun invoke(groupId: String) {
    meParticipantRepository.deleteMeParticipantId(groupId)
  }
}
