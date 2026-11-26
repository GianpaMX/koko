package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The groups for the group list, in the order the repository keeps them, each with the sum of its
 * expenses and whether everything in it has synced. Emits again when a group, an expense or a
 * settlement changes.
 */
class GetGroupSummaries(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val settlementRepository: SettlementRepository,
) {
  operator fun invoke(): Flow<List<GroupSummary>> =
    combine(
      groupRepository.observeGroups(),
      expenseRepository.observeExpenses(),
      settlementRepository.observeSettlements(),
    ) { groups, expenses, settlements ->
      val expensesByGroup = expenses.groupBy { it.groupId }
      val settlementsByGroup = settlements.groupBy { it.groupId }
      groups.map { GroupSummary.of(it, expensesByGroup[it.id].orEmpty(), settlementsByGroup[it.id].orEmpty()) }
    }
}
