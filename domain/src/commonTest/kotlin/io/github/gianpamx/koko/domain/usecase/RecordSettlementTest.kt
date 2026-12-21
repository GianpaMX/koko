package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.IdGenerator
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
    val settlement = recordSettlement(oaxaca.id, "ana", "diego", 161_500)

    assertEquals(Settlement("s1", oaxaca.id, "ana", "diego", 161_500), settlement)
    assertEquals(listOf(settlement), settlements.settlements.value)
  }

  @Test
  fun deleteSettlementForgetsIt() = runTest {
    recordSettlement(oaxaca.id, "ana", "diego", 161_500)

    DeleteSettlement(groups, settlements)(oaxaca.id, "s1")

    assertTrue(settlements.settlements.value.isEmpty())
  }

  @Test
  fun rejectsWhatIsNotAPaymentBetweenTwoParticipants() = runTest {
    val amount = 100L
    assertFailsWith<IllegalArgumentException> { recordSettlement("nope", "ana", "diego", amount) }
    assertFailsWith<IllegalArgumentException> { recordSettlement(oaxaca.id, "ana", "stranger", amount) }
    assertFailsWith<IllegalArgumentException> { recordSettlement(oaxaca.id, "ana", "ana", amount) }
    assertFailsWith<IllegalArgumentException> { recordSettlement(oaxaca.id, "ana", "diego", 0) }
    assertTrue(settlements.settlements.value.isEmpty())
  }
}
