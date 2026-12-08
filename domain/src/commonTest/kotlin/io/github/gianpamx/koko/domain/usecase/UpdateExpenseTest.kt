package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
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
import kotlin.test.assertNull

class UpdateExpenseTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "EUR", listOf(ana, luis, sofia), ana.id)
  private val other = Group("other", "Other", "", GroupIcon.Home, "EUR", listOf(ana, luis, sofia), ana.id)
  private val mezcal = Expense(
    id = "mezcal",
    groupId = trip.id,
    name = "Mezcal tasting",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer(ana.id, Money(140_000, "EUR"))),
    beneficiaryIds = listOf(ana.id, luis.id, sofia.id),
  )
  private val groups = FakeGroupRepository(listOf(trip, other))
  private val expenses = FakeExpenseRepository(listOf(mezcal))
  private val updateExpense = UpdateExpense(groups, expenses)

  private val draft = ExpenseDraft(
    groupId = trip.id,
    name = " Mezcal and snacks ",
    icon = ExpenseIcon.Restaurant,
    date = LocalDate(2024, 11, 9),
    payers = listOf(DraftPayer(sofia.id, 100_000), DraftPayer(luis.id, 0), DraftPayer(ana.id, 140_000)),
    beneficiaryIds = setOf(sofia.id, ana.id),
  )

  @Test
  fun storesTheChangesKeepingTheId() = runTest {
    val expected = Expense(
      id = "mezcal",
      groupId = trip.id,
      name = "Mezcal and snacks",
      icon = ExpenseIcon.Restaurant,
      date = LocalDate(2024, 11, 9),
      payers = listOf(Payer(sofia.id, Money(100_000, "EUR")), Payer(ana.id, Money(140_000, "EUR"))),
      beneficiaryIds = listOf(ana.id, sofia.id),
    )

    assertEquals(expected, updateExpense(trip.id, "mezcal", draft))
    assertEquals(listOf(expected), expenses.expenses.value)
  }

  @Test
  fun followsTheSameRulesAsANewExpense() {
    assertRejected("mezcal", draft.copy(name = " "))
    assertRejected("mezcal", draft.copy(payers = listOf(DraftPayer(ana.id, 0))))
    assertRejected("mezcal", draft.copy(beneficiaryIds = emptySet()))
    assertRejected("mezcal", draft.copy(payers = listOf(DraftPayer("stranger", 500))))
  }

  @Test
  fun refusesAnUnknownExpense() = assertRejected("nope", draft)

  @Test
  fun refusesMovingItToAnotherGroup() = assertRejected("mezcal", draft.copy(groupId = other.id))

  @Test
  fun deleteExpenseRemovesOnlyThatOne() = runTest {
    val gas = mezcal.copy(id = "gas", name = "Gas")
    expenses.expenses.value = listOf(mezcal, gas)

    DeleteExpense(expenses)(trip.id, "mezcal")

    assertEquals(listOf(gas), expenses.expenses.value)
  }

  @Test
  fun getExpenseForEditReturnsItWithItsGroup() = runTest {
    val getExpenseForEdit = GetExpenseForEdit(groups, expenses)

    assertEquals(EditableExpense(trip, mezcal), getExpenseForEdit(trip.id, "mezcal"))
    assertNull(getExpenseForEdit(trip.id, "nope"))
    assertNull(getExpenseForEdit(other.id, "mezcal")) // Looked up in its own group only.
    groups.deleteGroup(trip.id)
    assertNull(getExpenseForEdit(trip.id, "mezcal"))
  }

  private fun assertRejected(expenseId: String, draft: ExpenseDraft) = runTest {
    assertFailsWith<IllegalArgumentException> { updateExpense(trip.id, expenseId, draft) }
    assertEquals(listOf(mezcal), expenses.expenses.value)
  }
}
