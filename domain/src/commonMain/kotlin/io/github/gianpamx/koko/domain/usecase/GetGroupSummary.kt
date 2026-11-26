package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * One group with the sum of its expenses and whether everything in it has synced, emitted again
 * whenever the group, its expenses or its settlements change. Emits null if
 * there's no group with that id, including once it has been deleted.
 */
class GetGroupSummary(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val settlementRepository: SettlementRepository,
) {
  operator fun invoke(groupId: String): Flow<GroupSummary?> {
    val group = groupRepository.observeGroups().map { groups -> groups.firstOrNull { it.id == groupId } }
    return combine(
      group,
      expenseRepository.observeExpenses(groupId),
      settlementRepository.observeSettlements(groupId),
    ) { found, expenses, settlements ->
      found?.let { GroupSummary.of(it, expenses, settlements) }
    }.distinctUntilChanged()
  }
}
