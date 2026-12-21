package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.LastOpenedGroupRepository

/** Remembers which group is open (null: none is), so the next launch reopens it. */
class SetLastOpenedGroup(private val repository: LastOpenedGroupRepository) {
  suspend operator fun invoke(groupId: String?) = repository.set(groupId)
}
