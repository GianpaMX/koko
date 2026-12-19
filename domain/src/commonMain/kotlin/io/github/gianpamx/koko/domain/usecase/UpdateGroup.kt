package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.participantIds
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.first

/** What the user changed in an existing group. */
data class GroupEdit(
  val id: String,
  val name: String,
  val description: String,
  val icon: GroupIcon,
  /** ISO 4217 code, e.g. "MXN". */
  val currency: String,
  val participants: List<EditedParticipant>,
  /** Index into [participants] of the person using the app. */
  val meIndex: Int,
)

/** A participant in an edited group. [id] is null for someone added while editing. */
data class EditedParticipant(val id: String?, val name: String, val color: AvatarColor)

/**
 * Validates and stores the changes to a group. It follows the same rules as [CreateGroup], and
 * also refuses to drop a participant who already has expenses or settlements. New participants get ids.
 */
class UpdateGroup(
  private val groupRepository: GroupRepository,
  private val meParticipantRepository: MeParticipantRepository,
  private val expenseRepository: ExpenseRepository,
  private val settlementRepository: SettlementRepository,
  private val participantIdGenerator: IdGenerator,
) {
  suspend operator fun invoke(edit: GroupEdit): Group {
    val name = edit.name.trim()
    require(name.isNotEmpty()) { "A group needs a name" }
    require(edit.participants.isNotEmpty()) { "A group needs at least one participant" }
    require(edit.meIndex in edit.participants.indices) { "Choose who you are" }
    val keptIds = edit.participants.mapNotNull { it.id }.toSet()
    val locked = expenseRepository.observeExpenses(edit.id).first().participantIds() +
      settlementRepository.observeSettlements(edit.id).first().participantIds()
    require((locked - keptIds).isEmpty()) { "Participants with expenses or settlements can't be removed" }
    val participants = edit.participants.map {
      val participantName = it.name.trim()
      require(participantName.isNotEmpty()) { "A participant needs a name" }
      Participant(it.id ?: participantIdGenerator.newId(), participantName, it.color)
    }
    val meId = participants[edit.meIndex].id
    val group = Group(
      id = edit.id,
      name = name,
      description = edit.description.trim(),
      icon = edit.icon,
      currency = edit.currency,
      participants = participants,
      meParticipantId = meId,
    )
    val old = groupRepository.getGroup(group.id)
    val oldMeId = meParticipantRepository.getMeParticipantId(group.id)
    meParticipantRepository.setMeParticipantId(group.id, meId)
    groupRepository.updateGroup(group, old?.let { ActivityEvent.groupChanged(it, group) })
    // After the update, which may be what adds the participant.
    groupRepository.setMyParticipant(group.id, meId, ActivityEvent.identityChanged(old ?: group, oldMeId, meId))
    return group
  }
}
