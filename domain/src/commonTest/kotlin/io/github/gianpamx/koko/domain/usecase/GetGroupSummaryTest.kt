package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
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

    val summary = GetGroupSummary(groups, expenses, FakeSettlementRepository())("b").first()

    assertEquals(GroupSummary(group("b"), Money(1_234, "MXN")), summary)
  }

  @Test
  fun isPendingWhileOneOfItsSettlementsIs() = runTest {
    val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
    val groups = FakeGroupRepository(listOf(group("a"), group("b")))
    val settlements = FakeSettlementRepository(
      listOf(Settlement("s", "b", ana.id, luis.id, Money(50, "MXN"), SyncStatus.Pending)),
    )
    val getGroupSummary = GetGroupSummary(groups, FakeExpenseRepository(), settlements)

    assertEquals(SyncStatus.Synced, getGroupSummary("a").first()?.syncStatus)
    assertEquals(SyncStatus.Pending, getGroupSummary("b").first()?.syncStatus)
  }

  @Test
  fun emitsAGroupThisDeviceDoesNotListYet() = runTest {
    // Opened from a link: no "me" yet, so it isn't on the list, but its detail must still load.
    val joined = group("b").copy(meParticipantId = null)
    val groups = FakeGroupRepository(listOf(group("a"), joined))

    assertEquals(joined, GetGroupSummary(groups, FakeExpenseRepository(), FakeSettlementRepository())("b").first()?.group)
  }

  @Test
  fun emitsNullWhenThereIsNoSuchGroup() = runTest {
    val groups = FakeGroupRepository(listOf(group("a")))

    assertNull(GetGroupSummary(groups, FakeExpenseRepository(), FakeSettlementRepository())("missing").first())
  }

  @Test
  fun emitsAgainOnlyWhenThatGroupOrItsExpensesChange() = runTest {
    val a = group("a")
    val renamed = group("a", "Renamed")
    val groups = FakeGroupRepository(listOf(a))
    val expenses = FakeExpenseRepository()
    val emitted = mutableListOf<GroupSummary?>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      GetGroupSummary(groups, expenses, FakeSettlementRepository())("a").toList(emitted)
    }

    groups.groups.value += group("b") // Another group: nothing new for a.
    expenses.expenses.value = listOf(testExpense("b1", "b", 500)) // Another group's expense: same.
    groups.groups.value = groups.groups.value.map { if (it.id == renamed.id) renamed else it }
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
