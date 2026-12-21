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
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetGroupSummariesTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private fun group(id: String, currency: String = "MXN") =
    Group(id, id, "", GroupIcon.Home, currency, listOf(ana), ana.id)

  @Test
  fun keepsTheRepositoryOrderAndSumsEachGroupsExpenses() = runTest {
    val groups = FakeGroupRepository(listOf(group("b"), group("a", "EUR"), group("empty")))
    val expenses = FakeExpenseRepository(
      listOf(
        testExpense("b1", "b", 1_000),
        testExpense("a1", "a", 250),
        testExpense("b2", "b", 500),
      ),
    )

    val summaries = GetGroupSummaries(groups, expenses, FakeSettlementRepository())().first()

    assertEquals(
      listOf(
        GroupSummary(group("b"), Money(1_500, "MXN")),
        GroupSummary(group("a", "EUR"), Money(250, "EUR")),
        GroupSummary(group("empty"), Money.zero("MXN")),
      ),
      summaries,
    )
  }

  @Test
  fun aGroupIsPendingWhileOneOfItsExpensesOrSettlementsIs() = runTest {
    val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
    val groups = FakeGroupRepository(listOf(group("a"), group("b"), group("c")))
    val expenses = FakeExpenseRepository(
      listOf(testExpense("a1", "a", 100).copy(syncStatus = SyncStatus.Pending), testExpense("b1", "b", 100)),
    )
    val settlements = FakeSettlementRepository(
      listOf(Settlement("s", "c", ana.id, luis.id, 50, SyncStatus.Pending)),
    )

    val summaries = GetGroupSummaries(groups, expenses, settlements)().first()

    assertEquals(
      mapOf("a" to SyncStatus.Pending, "b" to SyncStatus.Synced, "c" to SyncStatus.Pending),
      summaries.associate { it.group.id to it.syncStatus },
    )
  }

  @Test
  fun emitsAgainWhenAnExpenseChanges() = runTest {
    val groups = FakeGroupRepository(listOf(group("a")))
    val expenses = FakeExpenseRepository()
    val getGroupSummaries = GetGroupSummaries(groups, expenses, FakeSettlementRepository())
    assertEquals(Money.zero("MXN"), getGroupSummaries().first().single().totalSpent)

    expenses.expenses.value = listOf(testExpense("a1", "a", 700))

    assertEquals(Money(700, "MXN"), getGroupSummaries().first().single().totalSpent)
  }

  @Test
  fun aNewCurrencyRelabelsWhatWasSpent() = runTest {
    val groups = FakeGroupRepository(listOf(group("a")))
    val expenses = FakeExpenseRepository(listOf(testExpense("a1", "a", 700)))
    val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
    val settlements = FakeSettlementRepository(listOf(Settlement("s", "a", ana.id, luis.id, 50)))
    val getGroupSummaries = GetGroupSummaries(groups, expenses, settlements)

    groups.groups.value = listOf(group("a", "USD"))

    assertEquals(GroupSummary(group("a", "USD"), Money(700, "USD")), getGroupSummaries().first().single())
  }
}
