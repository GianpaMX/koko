package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow

/** The groups for the group list, in the order the repository keeps them. */
class GetGroupSummaries(private val groupRepository: GroupRepository) {
  operator fun invoke(): Flow<List<GroupSummary>> = groupRepository.observeGroupSummaries()
}
