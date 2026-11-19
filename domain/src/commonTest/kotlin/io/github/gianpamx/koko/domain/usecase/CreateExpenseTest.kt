package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CreateExpenseTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "EUR", listOf(ana, luis, sofia), ana.id)
  private val expenses = FakeExpenseRepository()
  private val createExpense = CreateExpense(FakeGroupRepository(listOf(trip)), expenses, IdGenerator { "e1" })
  private val date = LocalDate(2024, 11, 11)

  private val valid = ExpenseDraft(
    groupId = trip.id,
    name = "  Mezcal tasting ",
    icon = ExpenseIcon.Drinks,
    date = date,
    payers = listOf(DraftPayer(sofia.id, 100_000), DraftPayer(luis.id, 0), DraftPayer(ana.id, 140_000)),
    // Out of group order on purpose.
    beneficiaryIds = setOf(sofia.id, ana.id),
  )

  @Test
  fun storesItInTheGroupsCurrencyDroppingZeroPayersAndKeepingGroupOrder() = runTest {
    val expense = createExpense(valid)

    val expected = Expense(
      id = "e1",
      groupId = trip.id,
      name = "Mezcal tasting",
      icon = ExpenseIcon.Drinks,
      date = date,
      payers = listOf(Payer(sofia.id, Money(100_000, "EUR")), Payer(ana.id, Money(140_000, "EUR"))),
      beneficiaryIds = listOf(ana.id, sofia.id),
    )
    assertEquals(expected, expense)
    assertEquals(listOf(expected), expenses.expenses.value)
  }

  @Test
  fun needsAName() = assertRejected(valid.copy(name = "   "))

  @Test
  fun needsSomeoneWhoPaidSomething() =
    assertRejected(valid.copy(payers = listOf(DraftPayer(ana.id, 0))))

  @Test
  fun refusesNegativeAmounts() =
    assertRejected(valid.copy(payers = listOf(DraftPayer(ana.id, 500), DraftPayer(luis.id, -1))))

  @Test
  fun refusesTheSamePayerTwice() =
    assertRejected(valid.copy(payers = listOf(DraftPayer(ana.id, 500), DraftPayer(ana.id, 300))))

  @Test
  fun needsSomeoneToSplitWith() = assertRejected(valid.copy(beneficiaryIds = emptySet()))

  @Test
  fun refusesSomeoneOutsideTheGroup() {
    assertRejected(valid.copy(payers = listOf(DraftPayer("stranger", 500))))
    assertRejected(valid.copy(beneficiaryIds = setOf(ana.id, "stranger")))
  }

  @Test
  fun refusesAnUnknownGroup() = assertRejected(valid.copy(groupId = "nope"))

  private fun assertRejected(draft: ExpenseDraft) = runTest {
    assertFailsWith<IllegalArgumentException> { createExpense(draft) }
    assertTrue(expenses.expenses.value.isEmpty())
  }
}
