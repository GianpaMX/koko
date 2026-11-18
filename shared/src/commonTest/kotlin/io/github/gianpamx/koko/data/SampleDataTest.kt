package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.entity.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SampleDataTest {
  @Test
  fun sampleExpensesAddUpToTheTotalsInTheDesign() {
    // design/Main.dc.html
    val expected = mapOf(
      "oaxaca" to Money(1_174_000, "MXN"),
      "flat" to Money(3_821_550, "MXN"),
      "berlin" to Money(128_440, "EUR"),
      "padel" to Money(486_000, "MXN"),
    )

    assertEquals(expected, SampleGroupSummaries.associate { it.group.id to it.totalSpent })
  }

  @Test
  fun sampleExpensesOnlyNameParticipantsOfTheirGroup() {
    SampleExpenses.forEach { expense ->
      val group = SampleGroups.single { it.id == expense.groupId }
      assertTrue(group.participants.map { it.id }.containsAll(expense.participantIds), expense.id)
      assertTrue(expense.payers.all { it.amount.currency == group.currency }, expense.id)
    }
  }

  @Test
  fun everySampleParticipantHasExpensesSoTheyShowAsLocked() {
    SampleGroups.forEach { group ->
      val withExpenses = SampleExpenses.filter { it.groupId == group.id }.flatMap { it.participantIds }.toSet()
      assertEquals(group.participants.map { it.id }.toSet(), withExpenses, group.id)
    }
  }
}
