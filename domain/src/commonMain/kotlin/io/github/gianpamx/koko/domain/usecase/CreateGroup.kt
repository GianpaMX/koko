package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository

/** What the user filled in for a group that doesn't exist yet. Nothing has an id. */
data class NewGroup(
  val name: String,
  val description: String,
  val icon: GroupIcon,
  /** ISO 4217 code, e.g. "MXN". */
  val currency: String,
  val participants: List<NewParticipant>,
  /** Index into [participants] of the person using the app. */
  val meIndex: Int,
)

data class NewParticipant(val name: String, val color: AvatarColor)

/**
 * Validates and stores a new group, giving it and its participants ids. Name and participant names
 * are trimmed; the name is required, there must be at least one participant and [NewGroup.meIndex]
 * must point at one of them.
 */
class CreateGroup(
  private val groupRepository: GroupRepository,
  private val meParticipantRepository: MeParticipantRepository,
  /** Ids for the group. */
  private val groupIdGenerator: IdGenerator,
  /** Ids for its participants, which are stored in a collection of their own. */
  private val participantIdGenerator: IdGenerator,
) {
  suspend operator fun invoke(newGroup: NewGroup): Group {
    val name = newGroup.name.trim()
    require(name.isNotEmpty()) { "A group needs a name" }
    require(newGroup.participants.isNotEmpty()) { "A group needs at least one participant" }
    require(newGroup.meIndex in newGroup.participants.indices) { "Choose who you are" }
    val participants = newGroup.participants.map {
      val participantName = it.name.trim()
      require(participantName.isNotEmpty()) { "A participant needs a name" }
      Participant(participantIdGenerator.newId(), participantName, it.color)
    }
    val meId = participants[newGroup.meIndex].id
    val group = Group(
      id = groupIdGenerator.newId(),
      name = name,
      description = newGroup.description.trim(),
      icon = newGroup.icon,
      currency = newGroup.currency,
      participants = participants,
      meParticipantId = meId,
    )
    // "Me" first, so the group is never seen without it.
    meParticipantRepository.setMeParticipantId(group.id, meId)
    groupRepository.createGroup(group, ActivityEvent.groupCreated(group))
    return group
  }
}
