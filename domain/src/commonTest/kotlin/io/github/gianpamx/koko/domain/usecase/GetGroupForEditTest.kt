package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeMeParticipantRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Settlement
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
  private val settlements = FakeSettlementRepository(
    listOf(Settlement("paid", "other", diego.id, sofia.id, Money(500, "MXN"))),
  )
  private val getGroupForEdit = GetGroupForEdit(groups, expenses, settlements)

  @Test
  fun locksEveryoneWhoPaidOrSharesInAnExpenseOfTheGroup() = runTest {
    assertEquals(EditableGroup(group, setOf(ana.id, luis.id)), getGroupForEdit("trip"))
  }

  @Test
  fun alsoLocksEveryoneWhoSettledUpInTheGroup() = runTest {
    settlements.settlements.value += Settlement("s", "trip", sofia.id, diego.id, Money(500, "MXN"))

    assertEquals(EditableGroup(group, setOf(ana.id, luis.id, sofia.id, diego.id)), getGroupForEdit("trip"))
  }

  @Test
  fun returnsNullForAnUnknownGroup() = runTest {
    assertNull(getGroupForEdit("nope"))
  }

  @Test
  fun deleteGroupForgetsItsMeAndLeavesIt() = runTest {
    val me = FakeMeParticipantRepository(mapOf("trip" to ana.id, "other" to sofia.id))
    settlements.settlements.value += Settlement("s", "trip", sofia.id, diego.id, Money(500, "MXN"))

    DeleteGroup(groups, me)("trip")

    assertEquals(mapOf("other" to sofia.id), me.ids.value)
    assertEquals(listOf("trip"), groups.left)
    // Everyone else in the group keeps it.
    assertEquals(emptyList(), groups.deleted)
    assertEquals(EditableGroup(group, setOf(ana.id, luis.id, sofia.id, diego.id)), getGroupForEdit("trip"))
    assertEquals(listOf("dinner", "elsewhere"), expenses.observeExpenses().first().map { it.id })
    assertEquals(listOf("paid", "s"), settlements.settlements.value.map { it.id })
  }
}
