package io.github.gianpamx.koko.domain.entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MoneyTest {
  @Test
  fun addsAndSubtractsInMinorUnits() {
    assertEquals(Money(30, "MXN"), Money(10, "MXN") + Money(20, "MXN"))
    assertEquals(Money(-10, "MXN"), Money(10, "MXN") - Money(20, "MXN"))
    assertEquals(Money(-10, "MXN"), -Money(10, "MXN"))
  }

  @Test
  fun refusesToMixCurrencies() {
    assertFailsWith<IllegalArgumentException> { Money(10, "MXN") + Money(10, "EUR") }
    assertFailsWith<IllegalArgumentException> { Money(10, "MXN") - Money(10, "EUR") }
  }

  @Test
  fun sumsACollection() {
    assertEquals(Money(60, "EUR"), listOf(Money(10, "EUR"), Money(50, "EUR")).sum("EUR"))
    assertEquals(Money(0, "EUR"), emptyList<Money>().sum("EUR"))
  }
}
