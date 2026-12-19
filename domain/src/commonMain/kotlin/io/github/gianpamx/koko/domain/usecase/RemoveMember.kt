package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.first

/**
 * Takes away member [uid]'s access to group [groupId]. Only the owner may, and not their own: the
 * owner leaves by deleting the group from their device. Their participant stays, with whatever they
 * paid or owe.
 */
class RemoveMember(private val groupRepository: GroupRepository) {
  suspend operator fun invoke(groupId: String, uid: String) {
    val group = requireNotNull(groupRepository.getGroup(groupId)) { "No such group" }
    require(group.isOwner) { "Only the group's owner can remove people" }
    val member = groupRepository.observeMembers(groupId).first().firstOrNull { it.uid == uid }
    requireNotNull(member) { "Not a member of the group" }
    require(!member.isMe) { "The owner can't remove themselves" }
    groupRepository.removeMember(groupId, uid, ActivityEvent.memberRemoved(group, member.participantId))
  }
}
