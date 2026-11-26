package io.github.gianpamx.koko.domain.entity

import io.github.gianpamx.koko.domain.testExpense
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncStatusTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val group = Group("a", "A", "", GroupIcon.Home, "MXN", listOf(ana), ana.id)

  @Test
  fun aSummaryIsSyncedOnlyWhenEverythingInItIs() {
    val expense = testExpense("e", "a", 100)

    assertEquals(SyncStatus.Synced, GroupSummary.of(group, listOf(expense)).syncStatus)
    assertEquals(SyncStatus.Synced, GroupSummary.of(group, emptyList()).syncStatus)
    assertEquals(
      SyncStatus.Pending,
      GroupSummary.of(group.copy(syncStatus = SyncStatus.Pending), listOf(expense)).syncStatus,
    )
    assertEquals(
      SyncStatus.Pending,
      GroupSummary.of(group, listOf(expense, expense.copy(id = "f", syncStatus = SyncStatus.Pending))).syncStatus,
    )
  }
}
