package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.participantIds
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.first

/** A group as the Edit group form needs it. */
data class EditableGroup(
  val group: Group,
  /** Participants who already have expenses or settlements, so they can't be removed. */
  val lockedParticipantIds: Set<String>,
)

/** Loads a group for editing, or null if it doesn't exist. */
class GetGroupForEdit(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val settlementRepository: SettlementRepository,
) {
  suspend operator fun invoke(groupId: String): EditableGroup? {
    val group = groupRepository.getGroup(groupId) ?: return null
    val locked = expenseRepository.observeExpenses(groupId).first().participantIds() +
      settlementRepository.observeSettlements(groupId).first().participantIds()
    return EditableGroup(group, locked)
  }
}
