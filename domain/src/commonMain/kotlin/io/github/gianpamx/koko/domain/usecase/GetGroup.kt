package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.repository.GroupRepository

/** The group with that id, or null if there's none. */
class GetGroup(private val groupRepository: GroupRepository) {
  suspend operator fun invoke(groupId: String): Group? = groupRepository.getGroup(groupId)
}
