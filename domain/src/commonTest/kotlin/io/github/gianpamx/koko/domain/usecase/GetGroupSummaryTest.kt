package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetGroupSummaryTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private fun group(id: String, name: String = id) =
    Group(id, name, "", GroupIcon.Home, "MXN", listOf(ana), ana.id)

  @Test
  fun emitsTheGroupWithThatIdAndTheSumOfItsExpenses() = runTest {
    val groups = FakeGroupRepository(listOf(group("a"), group("b")))
    val expenses = FakeExpenseRepository(
      listOf(testExpense("b1", "b", 1_000), testExpense("b2", "b", 234), testExpense("a1", "a", 99)),
    )

    val summary = GetGroupSummary(groups, expenses)("b").first()

    assertEquals(GroupSummary(group("b"), Money(1_234, "MXN")), summary)
  }

  @Test
  fun emitsNullWhenThereIsNoSuchGroup() = runTest {
    val groups = FakeGroupRepository(listOf(group("a")))

    assertNull(GetGroupSummary(groups, FakeExpenseRepository())("missing").first())
  }

  @Test
  fun emitsAgainOnlyWhenThatGroupOrItsExpensesChange() = runTest {
    val a = group("a")
    val renamed = group("a", "Renamed")
    val groups = FakeGroupRepository(listOf(a))
    val expenses = FakeExpenseRepository()
    val emitted = mutableListOf<GroupSummary?>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      GetGroupSummary(groups, expenses)("a").toList(emitted)
    }

    groups.createGroup(group("b")) // Another group: nothing new for a.
    expenses.expenses.value = listOf(testExpense("b1", "b", 500)) // Another group's expense: same.
    groups.updateGroup(renamed)
    expenses.expenses.value += testExpense("a1", "a", 300)
    groups.deleteGroup("a")

    assertEquals(
      listOf(
        GroupSummary(a, Money.zero("MXN")),
        GroupSummary(renamed, Money.zero("MXN")),
        GroupSummary(renamed, Money(300, "MXN")),
        null,
      ),
      emitted,
    )
  }
}
