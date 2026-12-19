package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository

/**
 * Adds the person using the app to group [groupId] as a new participant and stores them as "me" on
 * this device: for someone who joins a shared group and isn't on its list yet. The name is trimmed
 * and required; the color is the first one nobody in the group has (cycling once all are taken).
 */
class AddMeParticipant(
  private val groupRepository: GroupRepository,
  private val meParticipantRepository: MeParticipantRepository,
  private val participantIdGenerator: IdGenerator,
) {
  suspend operator fun invoke(groupId: String, name: String): Participant {
    val participantName = name.trim()
    require(participantName.isNotEmpty()) { "A participant needs a name" }
    val group = requireNotNull(groupRepository.getGroup(groupId)) { "No such group" }
    val taken = group.participants.map { it.color }.toSet()
    val color = AvatarColor.entries.firstOrNull { it !in taken }
      ?: AvatarColor.entries[group.participants.size % AvatarColor.entries.size]
    val participant = Participant(participantIdGenerator.newId(), participantName, color)
    val oldMeId = meParticipantRepository.getMeParticipantId(groupId)
    // "Me" first, as CreateGroup does, so the group never shows up here without it.
    meParticipantRepository.setMeParticipantId(groupId, participant.id)
    groupRepository.addParticipant(groupId, participant, ActivityEvent.participantAdded(group, participant))
    groupRepository.setMyParticipant(groupId, participant.id, ActivityEvent.identityChanged(group, oldMeId, participant.id))
    return participant
  }
}
