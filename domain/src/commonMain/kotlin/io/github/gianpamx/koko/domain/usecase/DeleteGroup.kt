package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository

/** Deletes a group with everything spent and settled in it, and who "me" was in it. */
class DeleteGroup(
  private val groupRepository: GroupRepository,
  private val meParticipantRepository: MeParticipantRepository,
  private val expenseRepository: ExpenseRepository,
  private val settlementRepository: SettlementRepository,
) {
  suspend operator fun invoke(groupId: String) {
    // Group first: screens watching it see it gone before its total drops to zero.
    groupRepository.deleteGroup(groupId)
    expenseRepository.deleteExpenses(groupId)
    settlementRepository.deleteSettlements(groupId)
    meParticipantRepository.deleteMeParticipantId(groupId)
  }
}
