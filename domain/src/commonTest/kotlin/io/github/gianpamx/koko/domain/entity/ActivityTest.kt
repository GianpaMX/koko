package io.github.gianpamx.koko.domain.entity

import io.github.gianpamx.koko.domain.oaxaca
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActivityTest {
  private val dinner = testExpense("dinner", oaxaca.id, 40_000, "ana", listOf("ana", "luis"))

  private fun mxn(minorUnits: Long) = Money(minorUnits, "MXN")

  private fun Expense.changes() = changesFrom(dinner, oaxaca)

  @Test
  fun comparesEveryFieldOfAnExpense() {
    val changed = dinner.copy(
      name = "Supper",
      icon = ExpenseIcon.Restaurant,
      date = LocalDate(2024, 11, 10),
      payers = listOf(Payer("ana", mxn(45_000))),
      beneficiaryIds = listOf("ana", "sofia"),
    )

    assertEquals(
      listOf(
        ActivityChange(ActivityChangeKind.Name, from = "dinner", to = "Supper"),
        ActivityChange(ActivityChangeKind.Icon),
        ActivityChange(ActivityChangeKind.Date, from = "2024-11-09", to = "2024-11-10"),
        // Ana still pays it all, so it doesn't repeat the total as what she paid.
        ActivityChange(ActivityChangeKind.Total, fromAmount = mxn(40_000), toAmount = mxn(45_000)),
        ActivityChange(ActivityChangeKind.SplitAdded, "Sofía Ruiz"),
        ActivityChange(ActivityChangeKind.SplitRemoved, "Luis Méndez"),
      ),
      changed.changes(),
    )
  }

  @Test
  fun saysWhoPaidHowMuchWhenThatMoves() {
    assertEquals(
      listOf(
        ActivityChange(ActivityChangeKind.Payer, "Ana López", fromAmount = mxn(40_000), toAmount = mxn(10_000)),
        ActivityChange(ActivityChangeKind.Payer, "Luis Méndez", fromAmount = mxn(0), toAmount = mxn(30_000)),
      ),
      dinner.copy(payers = listOf(Payer("ana", mxn(10_000)), Payer("luis", mxn(30_000)))).changes(),
    )
  }

  @Test
  fun comparesEveryFieldOfAGroup() {
    val (ana, luis, sofia) = oaxaca.participants
    val old = oaxaca.copy(participants = listOf(ana, luis))
    val new = oaxaca.copy(
      name = "Puebla",
      description = "Mole",
      icon = GroupIcon.Home,
      currency = "EUR",
      participants = listOf(sofia, ana.copy(name = "Anita")),
    )

    assertEquals(
      listOf(
        ActivityChange(ActivityChangeKind.Name, from = old.name, to = "Puebla"),
        ActivityChange(ActivityChangeKind.Description, from = "", to = "Mole"),
        ActivityChange(ActivityChangeKind.Icon),
        ActivityChange(ActivityChangeKind.Currency, from = "MXN", to = "EUR"),
        ActivityChange(ActivityChangeKind.ParticipantAdded, "Sofía Ruiz"),
        ActivityChange(ActivityChangeKind.ParticipantRenamed, from = "Ana López", to = "Anita"),
        ActivityChange(ActivityChangeKind.ParticipantRemoved, "Luis Méndez"),
      ),
      new.changesFrom(old),
    )
  }

  @Test
  fun nothingChangedIsNoEvent() {
    assertNull(ActivityEvent.expenseChanged(oaxaca, dinner, dinner.copy(syncStatus = SyncStatus.Pending)))
    assertNull(ActivityEvent.groupChanged(oaxaca, oaxaca.copy(participants = oaxaca.participants.reversed())))
    assertNull(ActivityEvent.identityChanged(oaxaca, "ana", "ana"))
  }
}
