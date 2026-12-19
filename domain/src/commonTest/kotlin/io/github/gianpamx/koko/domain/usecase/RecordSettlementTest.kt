package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.oaxaca
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RecordSettlementTest {
  private val settlements = FakeSettlementRepository()
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val recordSettlement = RecordSettlement(groups, settlements, IdGenerator { "s1" })

  @Test
  fun storesThePayment() = runTest {
    val settlement = recordSettlement(oaxaca.id, "ana", "diego", Money(161_500, "MXN"))

    assertEquals(Settlement("s1", oaxaca.id, "ana", "diego", Money(161_500, "MXN")), settlement)
    assertEquals(listOf(settlement), settlements.settlements.value)
  }

  @Test
  fun deleteSettlementForgetsIt() = runTest {
    recordSettlement(oaxaca.id, "ana", "diego", Money(161_500, "MXN"))

    DeleteSettlement(groups, settlements)(oaxaca.id, "s1")

    assertTrue(settlements.settlements.value.isEmpty())
  }

  @Test
  fun rejectsWhatIsNotAPaymentBetweenTwoParticipants() = runTest {
    val mxn = Money(100, "MXN")
    assertFailsWith<IllegalArgumentException> { recordSettlement("nope", "ana", "diego", mxn) }
    assertFailsWith<IllegalArgumentException> { recordSettlement(oaxaca.id, "ana", "stranger", mxn) }
    assertFailsWith<IllegalArgumentException> { recordSettlement(oaxaca.id, "ana", "ana", mxn) }
    assertFailsWith<IllegalArgumentException> { recordSettlement(oaxaca.id, "ana", "diego", Money(0, "MXN")) }
    assertFailsWith<IllegalArgumentException> { recordSettlement(oaxaca.id, "ana", "diego", Money(100, "EUR")) }
    assertTrue(settlements.settlements.value.isEmpty())
  }
}
