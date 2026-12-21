package io.github.gianpamx.koko

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Payer
import kotlinx.datetime.LocalDate

/** An expense of [groupId] that [payerId] paid alone; split with [beneficiaryIds]. */
fun testExpense(
  id: String,
  groupId: String,
  minorUnits: Long,
  payerId: String = "ana",
  beneficiaryIds: List<String> = listOf(payerId),
) = Expense(
  id = id,
  groupId = groupId,
  name = id,
  icon = ExpenseIcon.Receipt,
  date = LocalDate(2024, 11, 9),
  payers = listOf(Payer(payerId, minorUnits)),
  beneficiaryIds = beneficiaryIds,
)
