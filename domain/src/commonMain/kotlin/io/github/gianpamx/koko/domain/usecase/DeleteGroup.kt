package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository

/** Deletes a group and everything spent in it. */
class DeleteGroup(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
) {
  suspend operator fun invoke(groupId: String) {
    // Group first: screens watching it see it gone before its total drops to zero.
    groupRepository.deleteGroup(groupId)
    expenseRepository.deleteExpenses(groupId)
  }
}
