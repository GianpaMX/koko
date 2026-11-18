package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class GetGroupExpensesTest {
  private fun expense(id: String, day: Int) = Expense(
    id = id,
    groupId = "trip",
    name = id,
    icon = ExpenseIcon.Receipt,
    date = LocalDate(2024, 11, day),
    payers = listOf(Payer("ana", Money(100, "MXN"))),
    beneficiaryIds = listOf("ana"),
  )

  @Test
  fun sortsNewestLastKeepingTheOrderOfSameDayExpenses() = runTest {
    val oldest = expense("oldest", 7)
    val sameDayFirst = expense("sameDayFirst", 8)
    val sameDaySecond = expense("sameDaySecond", 8)
    val newest = expense("newest", 9)
    var requestedGroup: String? = null
    val repository = object : ExpenseRepository by FakeExpenseRepository() {
      override fun observeExpenses(groupId: String) =
        flowOf(listOf(oldest, sameDayFirst, newest, sameDaySecond)).also { requestedGroup = groupId }
    }

    val emitted = GetGroupExpenses(repository)("trip").toList()

    assertEquals("trip", requestedGroup)
    assertEquals(listOf(listOf(oldest, sameDayFirst, sameDaySecond, newest)), emitted)
  }
}
