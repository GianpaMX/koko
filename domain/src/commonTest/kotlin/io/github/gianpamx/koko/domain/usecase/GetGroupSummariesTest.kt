package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetGroupSummariesTest {
  @Test
  fun emitsWhatTheRepositoryEmitsInOrder() = runTest {
    val ana = Participant("ana", "Ana López", AvatarColor.Pink)
    fun summary(id: String) = GroupSummary(
      Group(id, id, "", GroupIcon.Home, "MXN", listOf(ana), ana.id),
      Money(100, "MXN"),
    )
    val first = listOf(summary("b"), summary("a"))
    val second = first + summary("c")
    val repository = object : GroupRepository by FakeGroupRepository() {
      override fun observeGroupSummaries() = flowOf(first, second)
    }

    assertEquals(listOf(first, second), GetGroupSummaries(repository)().toList())
  }
}
