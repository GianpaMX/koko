package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * One group with its total, emitted again whenever it changes. Emits null if there's no group with
 * that id, including once it has been deleted.
 */
class GetGroupSummary(private val groupRepository: GroupRepository) {
  operator fun invoke(groupId: String): Flow<GroupSummary?> =
    groupRepository.observeGroupSummaries()
      .map { summaries -> summaries.firstOrNull { it.group.id == groupId } }
      .distinctUntilChanged()
}
