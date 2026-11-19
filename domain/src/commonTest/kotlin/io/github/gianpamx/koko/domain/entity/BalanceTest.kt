package io.github.gianpamx.koko.domain.entity

import io.github.gianpamx.koko.domain.oaxaca
import io.github.gianpamx.koko.domain.oaxacaExpenses
import io.github.gianpamx.koko.domain.testExpense
import kotlin.test.Test
import kotlin.test.assertEquals

class BalanceTest {
  private fun mxn(minorUnits: Long) = Money(minorUnits, "MXN")

  @Test
  fun paidSpentAndNetAreAsInTheDesign() {
    val balances = oaxaca.balances(oaxacaExpenses, emptyList())

    assertEquals(
      listOf(
        Balance("ana", paid = mxn(140_000), spent = mxn(301_500), net = mxn(-161_500)),
        Balance("luis", paid = mxn(216_000), spent = mxn(301_500), net = mxn(-85_500)),
        Balance("sofia", paid = mxn(138_000), spent = mxn(301_500), net = mxn(-163_500)),
        Balance("diego", paid = mxn(680_000), spent = mxn(269_500), net = mxn(410_500)),
      ),
      balances,
    )
  }

  @Test
  fun settlesUpWithTheTransfersOfTheDesign() {
    assertEquals(
      listOf(
        Transfer("ana", "diego", mxn(161_500)),
        Transfer("luis", "diego", mxn(85_500)),
        Transfer("sofia", "diego", mxn(163_500)),
      ),
      oaxaca.balances(oaxacaExpenses, emptyList()).settleUp(),
    )
  }

  @Test
  fun unevenCentsStillAddUpToZero() {
    // $10.00 split in 3: 3.34, 3.33, 3.33.
    val expenses = listOf(testExpense("x", "oaxaca", 1_000, payerId = "diego", beneficiaryIds = listOf("ana", "luis", "sofia")))

    val balances = oaxaca.balances(expenses, emptyList())

    assertEquals(listOf(-334L, -333L, -333L, 1_000L), balances.map { it.net.minorUnits })
    assertEquals(
      listOf(Transfer("ana", "diego", mxn(334)), Transfer("luis", "diego", mxn(333)), Transfer("sofia", "diego", mxn(333))),
      balances.settleUp(),
    )
  }

  @Test
  fun aDebtorPaysSeveralCreditorsWhenNeeded() {
    val expenses = listOf(
      testExpense("a", "oaxaca", 3_000, payerId = "luis", beneficiaryIds = listOf("ana")),
      testExpense("b", "oaxaca", 1_000, payerId = "sofia", beneficiaryIds = listOf("ana")),
    )

    assertEquals(
      listOf(Transfer("ana", "luis", mxn(3_000)), Transfer("ana", "sofia", mxn(1_000))),
      oaxaca.balances(expenses, emptyList()).settleUp(),
    )
  }

  @Test
  fun settlementsMoveTheNetButNotPaidOrSpent() {
    val settlements = listOf(Settlement("s", "oaxaca", "ana", "diego", mxn(161_500)))

    val balances = oaxaca.balances(oaxacaExpenses, settlements)

    assertEquals(Balance("ana", mxn(140_000), mxn(301_500), mxn(0)), balances[0])
    assertEquals(mxn(249_000), balances[3].net)
    assertEquals(
      listOf(Transfer("luis", "diego", mxn(85_500)), Transfer("sofia", "diego", mxn(163_500))),
      balances.settleUp(),
    )
  }

  @Test
  fun payingTooMuchFlipsWhoOwes() {
    val settlements = listOf(Settlement("s", "oaxaca", "ana", "diego", mxn(200_000)))

    val balances = oaxaca.balances(oaxacaExpenses, settlements)

    assertEquals(mxn(38_500), balances[0].net)
    assertEquals(
      listOf(Transfer("luis", "ana", mxn(38_500)), Transfer("luis", "diego", mxn(47_000)), Transfer("sofia", "diego", mxn(163_500))),
      balances.settleUp(),
    )
  }

  @Test
  fun nothingToSettleWithoutExpenses() {
    val balances = oaxaca.balances(emptyList(), emptyList())

    assertEquals(List(4) { mxn(0) }, balances.map { it.net })
    assertEquals(emptyList(), balances.settleUp())
  }
}
