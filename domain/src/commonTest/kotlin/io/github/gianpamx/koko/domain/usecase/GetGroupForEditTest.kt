package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetGroupForEditTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val diego = Participant("diego", "Diego Paredes", AvatarColor.Orange)
  private val group =
    Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana, luis, sofia, diego), ana.id)
  private val groups = FakeGroupRepository(listOf(group))
  private val expenses = FakeExpenseRepository(
    listOf(
      // Ana paid for Luis; Sofía only appears in another group, Diego in none.
      testExpense("dinner", "trip", 1_000, payerId = ana.id, beneficiaryIds = listOf(luis.id)),
      testExpense("elsewhere", "other", 1_000, payerId = sofia.id),
    ),
  )

  @Test
  fun locksEveryoneWhoPaidOrSharesInAnExpenseOfTheGroup() = runTest {
    assertEquals(EditableGroup(group, setOf(ana.id, luis.id)), GetGroupForEdit(groups, expenses)("trip"))
  }

  @Test
  fun returnsNullForAnUnknownGroup() = runTest {
    assertNull(GetGroupForEdit(groups, expenses)("nope"))
  }

  @Test
  fun deleteGroupRemovesItAndOnlyItsExpenses() = runTest {
    DeleteGroup(groups, expenses)("trip")

    assertEquals(listOf("trip"), groups.deleted)
    assertNull(GetGroupForEdit(groups, expenses)("trip"))
    assertEquals(listOf("elsewhere"), expenses.observeExpenses().first().map { it.id })
  }
}
