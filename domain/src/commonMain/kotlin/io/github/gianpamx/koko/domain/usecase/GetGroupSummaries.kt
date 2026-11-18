package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The groups for the group list, in the order the repository keeps them, each with the sum of its
 * expenses. Emits again when a group or an expense changes.
 */
class GetGroupSummaries(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
) {
  operator fun invoke(): Flow<List<GroupSummary>> =
    combine(groupRepository.observeGroups(), expenseRepository.observeExpenses()) { groups, expenses ->
      val byGroup = expenses.groupBy { it.groupId }
      groups.map { GroupSummary.of(it, byGroup[it.id].orEmpty()) }
    }
}
