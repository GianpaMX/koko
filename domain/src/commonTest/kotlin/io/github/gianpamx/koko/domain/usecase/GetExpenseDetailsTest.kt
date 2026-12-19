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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetExpenseDetailsTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana, luis), ana.id)
  private val dinner = Expense(
    id = "dinner",
    groupId = trip.id,
    name = "Dinner",
    icon = ExpenseIcon.Restaurant,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer(ana.id, Money(10_000, "MXN"))),
    beneficiaryIds = listOf(ana.id, luis.id),
  )
  private val groups = FakeGroupRepository(listOf(trip))
  private val expenses = FakeExpenseRepository(listOf(dinner))
  private val getExpenseDetails = GetExpenseDetails(groups, expenses)

  @Test
  fun emitsTheExpenseWithItsGroup() = runTest {
    assertEquals(ExpenseDetails(trip, dinner), getExpenseDetails(trip.id, dinner.id).first())
  }

  @Test
  fun updatesWhenTheExpenseOrGroupChanges() = runTest {
    val updated = dinner.copy(name = "Lunch")
    expenses.expenses.value = listOf(updated)

    assertEquals(ExpenseDetails(trip, updated), getExpenseDetails(trip.id, dinner.id).first())

    val renamed = trip.copy(name = "Weekend trip")
    groups.groups.value = listOf(renamed)
    assertEquals(ExpenseDetails(renamed, updated), getExpenseDetails(trip.id, dinner.id).first())
  }

  @Test
  fun emitsNullWhenTheExpenseOrGroupIsMissing() = runTest {
    assertNull(getExpenseDetails(trip.id, "nope").first())

    expenses.expenses.value = emptyList()
    assertNull(getExpenseDetails(trip.id, dinner.id).first())

    expenses.expenses.value = listOf(dinner)
    groups.groups.value = emptyList()
    assertNull(getExpenseDetails(trip.id, dinner.id).first())
  }
}
