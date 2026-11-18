package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.GroupRepository

/** Deletes a group and everything spent in it. */
class DeleteGroup(private val groupRepository: GroupRepository) {
  suspend operator fun invoke(groupId: String) = groupRepository.deleteGroup(groupId)
}
