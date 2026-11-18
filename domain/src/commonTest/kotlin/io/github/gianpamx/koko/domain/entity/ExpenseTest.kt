package io.github.gianpamx.koko.domain.entity

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExpenseTest {
  private fun expense(payers: List<Payer>, beneficiaryIds: List<String> = listOf("ana")) = Expense(
    id = "mezcal",
    groupId = "trip",
    name = "Mezcal tasting",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = payers,
    beneficiaryIds = beneficiaryIds,
  )

  @Test
  fun totalIsWhatEveryPayerPutIn() {
    val expense = expense(listOf(Payer("ana", Money(140_000, "MXN")), Payer("sofia", Money(100_000, "MXN"))))

    assertEquals(Money(240_000, "MXN"), expense.total)
  }

  @Test
  fun needsAPayer() {
    assertFailsWith<IllegalArgumentException> { expense(payers = emptyList()) }
  }

  @Test
  fun needsABeneficiary() {
    assertFailsWith<IllegalArgumentException> {
      expense(listOf(Payer("ana", Money(100, "MXN"))), beneficiaryIds = emptyList())
    }
  }
}
