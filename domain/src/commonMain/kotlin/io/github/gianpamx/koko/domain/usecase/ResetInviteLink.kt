package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.repository.GroupRepository

/** Gives group [groupId] a new link, so the ones shared before stop letting people in. Owner only. */
class ResetInviteLink(private val groupRepository: GroupRepository) {
  suspend operator fun invoke(groupId: String) {
    val group = requireNotNull(groupRepository.getGroup(groupId)) { "No such group" }
    require(group.isOwner) { "Only the group's owner can reset its link" }
    groupRepository.resetInvite(groupId, ActivityEvent.linkReset())
  }
}
