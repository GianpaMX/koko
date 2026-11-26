package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Keeps groups in memory like the real repository does, and records every write so tests can assert on it. */
class FakeGroupRepository(groups: List<Group> = emptyList()) : GroupRepository {
  val groups = MutableStateFlow(groups)
  val created = mutableListOf<Group>()
  val updated = mutableListOf<Group>()
  val deleted = mutableListOf<String>()

  override fun observeGroups() = groups

  override suspend fun getGroup(id: String) = groups.value.firstOrNull { it.id == id }

  override suspend fun createGroup(group: Group) {
    created += group
    groups.update { it + group }
  }

  override suspend fun updateGroup(group: Group) {
    updated += group
    groups.update { list -> list.map { if (it.id == group.id) group else it } }
  }

  /** Makes the group disappear, as if it were deleted from storage. */
  fun deleteGroup(id: String) {
    deleted += id
    groups.update { list -> list.filterNot { it.id == id } }
  }
}
