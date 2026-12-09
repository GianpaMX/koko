package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A member of a group, with the participant they said they are (null if they haven't, or it's gone). */
data class GroupMember(val member: Member, val participant: Participant?)

/**
 * Who has access to group [groupId], again whenever that or its participants change: you first, then
 * in the order of the group's participants, then those who haven't said who they are.
 */
class GetGroupMembers(private val groupRepository: GroupRepository) {
  operator fun invoke(groupId: String): Flow<List<GroupMember>> =
    combine(groupRepository.observeGroup(groupId), groupRepository.observeMembers(groupId)) { group, members ->
      val participants = group?.participants.orEmpty()
      members
        .map { member -> GroupMember(member, participants.firstOrNull { it.id == member.participantId }) }
        .sortedWith(
          compareBy(
            { !it.member.isMe },
            { member -> participants.indexOfFirst { it.id == member.participant?.id }.takeIf { it >= 0 } ?: Int.MAX_VALUE },
            { it.member.uid },
          ),
        )
    }
}
