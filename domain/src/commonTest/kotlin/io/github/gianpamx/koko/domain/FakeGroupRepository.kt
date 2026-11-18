package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Keeps groups in memory like the real repository does, and records every write so tests can
 * assert on it. [withExpenses] maps a group id to the participant ids that have expenses.
 */
class FakeGroupRepository(
  groups: List<Group> = emptyList(),
  var withExpenses: Map<String, Set<String>> = emptyMap(),
) : GroupRepository {
  val summaries = MutableStateFlow(groups.map { GroupSummary(it, Money.zero(it.currency)) })
  val created = mutableListOf<Group>()
  val updated = mutableListOf<Group>()
  val deleted = mutableListOf<String>()

  override fun observeGroupSummaries() = summaries

  override suspend fun getGroup(id: String) = summaries.value.firstOrNull { it.group.id == id }?.group

  override suspend fun createGroup(group: Group) {
    created += group
    summaries.update { it + GroupSummary(group, Money.zero(group.currency)) }
  }

  override suspend fun updateGroup(group: Group) {
    updated += group
    summaries.update { list -> list.map { if (it.group.id == group.id) it.copy(group = group) else it } }
  }

  override suspend fun deleteGroup(id: String) {
    deleted += id
    summaries.update { list -> list.filterNot { it.group.id == id } }
  }

  override suspend fun getParticipantIdsWithExpenses(groupId: String) =
    withExpenses[groupId].orEmpty()
}
