package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.repository.GroupRepository

/**
 * Joins group [groupId] with the invite token from its link, so the group can be opened. It isn't
 * listed until "Who are you?" is answered ([SetMeParticipant] or [AddMeParticipant]).
 */
class JoinGroup(private val groupRepository: GroupRepository) {
  suspend operator fun invoke(groupId: String, inviteToken: String): JoinResult =
    groupRepository.joinGroup(groupId, inviteToken, ActivityEvent.joined())
}
