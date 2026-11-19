package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

/**
 * Mock data until persistence exists. Serves the Oaxaca road trip expenses from
 * design/Group.dc.html, and made-up ones for the other sample groups that add up to the totals in
 * design/Main.dc.html.
 */
class InMemoryExpenseRepository : ExpenseRepository {
  private val expenses = MutableStateFlow(SampleExpenses)

  override fun observeExpenses(): Flow<List<Expense>> = expenses

  override fun observeExpenses(groupId: String): Flow<List<Expense>> =
    expenses.map { all -> all.filter { it.groupId == groupId } }

  override suspend fun getExpense(id: String): Expense? = expenses.value.firstOrNull { it.id == id }

  override suspend fun createExpense(expense: Expense) {
    expenses.update { it + expense }
  }

  override suspend fun updateExpense(expense: Expense) {
    expenses.update { all -> all.map { if (it.id == expense.id) expense else it } }
  }

  override suspend fun deleteExpense(id: String) {
    expenses.update { all -> all.filterNot { it.id == id } }
  }

  override suspend fun deleteExpenses(groupId: String) {
    expenses.update { all -> all.filterNot { it.groupId == groupId } }
  }
}

private fun mxn(pesos: Long, centavos: Long = 0) = Money(pesos * 100 + centavos, "MXN")

private fun eur(euros: Long, cents: Long = 0) = Money(euros * 100 + cents, "EUR")

private val Everyone = listOf("ana", "luis", "sofia", "diego")

private fun expense(
  id: String,
  groupId: String,
  name: String,
  icon: ExpenseIcon,
  date: LocalDate,
  payers: List<Payer>,
  beneficiaryIds: List<String>,
) = Expense(id, groupId, name, icon, date, payers, beneficiaryIds)

/** The Oaxaca ones add up to the $11,740.00 in design/Group.dc.html. */
internal val SampleExpenses = listOf(
  Expense(
    id = "monte-alban",
    groupId = "oaxaca",
    name = "Monte Albán tickets",
    icon = ExpenseIcon.Ticket,
    date = LocalDate(2024, 11, 9),
    payers = listOf(Payer("sofia", mxn(380))),
    beneficiaryIds = Everyone,
  ),
  Expense(
    id = "mezcal",
    groupId = "oaxaca",
    name = "Mezcal tasting",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer("ana", mxn(1_400)), Payer("sofia", mxn(1_000))),
    beneficiaryIds = Everyone,
  ),
  Expense(
    id = "gas",
    groupId = "oaxaca",
    name = "Gas",
    icon = ExpenseIcon.Gas,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer("luis", mxn(1_200))),
    beneficiaryIds = Everyone,
  ),
  Expense(
    id = "tlayudas",
    groupId = "oaxaca",
    name = "Tlayudas dinner",
    icon = ExpenseIcon.Restaurant,
    date = LocalDate(2024, 11, 7),
    payers = listOf(Payer("luis", mxn(960))),
    beneficiaryIds = listOf("ana", "luis", "sofia"),
  ),
  Expense(
    id = "airbnb",
    groupId = "oaxaca",
    name = "Airbnb in Centro",
    icon = ExpenseIcon.Lodging,
    date = LocalDate(2024, 11, 7),
    payers = listOf(Payer("diego", mxn(6_800))),
    beneficiaryIds = Everyone,
  ),
  // Flat 4B: $38,215.50
  expense(
    "flat-rent", "flat", "November rent", ExpenseIcon.Lodging, LocalDate(2024, 11, 1),
    listOf(Payer("marta", mxn(30_000))), listOf("luis", "sofia", "marta"),
  ),
  expense(
    "flat-groceries", "flat", "Groceries", ExpenseIcon.Groceries, LocalDate(2024, 11, 4),
    listOf(Payer("luis", mxn(5_215, 50))), listOf("luis", "sofia", "marta"),
  ),
  expense(
    "flat-utilities", "flat", "Electricity and internet", ExpenseIcon.Receipt, LocalDate(2024, 11, 5),
    listOf(Payer("sofia", mxn(3_000))), listOf("luis", "sofia", "marta"),
  ),
  // Berlin conference: €1,284.40
  expense(
    "berlin-flights", "berlin", "Flights", ExpenseIcon.Travel, LocalDate(2024, 10, 14),
    listOf(Payer("ana", eur(820))), listOf("ana", "diego"),
  ),
  expense(
    "berlin-hotel", "berlin", "Hotel in Mitte", ExpenseIcon.Lodging, LocalDate(2024, 10, 14),
    listOf(Payer("diego", eur(380))), listOf("ana", "diego"),
  ),
  expense(
    "berlin-dinner", "berlin", "Team dinner", ExpenseIcon.Restaurant, LocalDate(2024, 10, 15),
    listOf(Payer("diego", eur(84, 40))), listOf("ana", "diego"),
  ),
  // Friday padel: $4,860.00
  expense(
    "padel-court", "padel", "Court rental", ExpenseIcon.Ticket, LocalDate(2024, 11, 8),
    listOf(Payer("teo", mxn(2_400))), listOf("luis", "diego", "ana", "sofia", "teo", "iris"),
  ),
  expense(
    "padel-tacos", "padel", "Post-game tacos", ExpenseIcon.Restaurant, LocalDate(2024, 11, 8),
    listOf(Payer("iris", mxn(2_460))), listOf("luis", "diego", "ana", "sofia", "teo", "iris"),
  ),
)
