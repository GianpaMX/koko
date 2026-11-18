package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetGroupSummaryTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private fun group(id: String, name: String = id) =
    Group(id, name, "", GroupIcon.Home, "MXN", listOf(ana), ana.id)

  @Test
  fun emitsTheGroupWithThatId() = runTest {
    val repository = FakeGroupRepository(listOf(group("a"), group("b")))

    val summary = GetGroupSummary(repository)("b").first()

    assertEquals(GroupSummary(group("b"), Money.zero("MXN")), summary)
  }

  @Test
  fun emitsNullWhenThereIsNoSuchGroup() = runTest {
    val repository = FakeGroupRepository(listOf(group("a")))

    assertNull(GetGroupSummary(repository)("missing").first())
  }

  @Test
  fun emitsAgainOnlyWhenThatGroupChanges() = runTest {
    val a = GroupSummary(group("a"), Money.zero("MXN"))
    val renamed = GroupSummary(group("a", "Renamed"), Money.zero("MXN"))
    val b = GroupSummary(group("b"), Money.zero("MXN"))
    val repository = object : GroupRepository by FakeGroupRepository() {
      // Adding b leaves a untouched, so it isn't emitted twice; deleting a emits null.
      override fun observeGroupSummaries() = flowOf(listOf(a), listOf(a, b), listOf(renamed, b), listOf(b))
    }

    assertEquals(listOf(a, renamed, null), GetGroupSummary(repository)("a").toList())
  }
}
