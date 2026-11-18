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
  fun splitsEvenly() {
    assertEquals(List(4) { Money(250, "MXN") }, Money(1_000, "MXN").splitEqually(4))
  }

  @Test
  fun givesLeftoverCentsToTheFirstShares() {
    assertEquals(
      listOf(Money(334, "MXN"), Money(333, "MXN"), Money(333, "MXN")),
      Money(1_000, "MXN").splitEqually(3),
    )
    assertEquals(
      listOf(Money(-333, "MXN"), Money(-333, "MXN"), Money(-334, "MXN")),
      Money(-1_000, "MXN").splitEqually(3),
    )
  }

  @Test
  fun splitsIntoOneOrSplitsNothing() {
    assertEquals(listOf(Money(999, "MXN")), Money(999, "MXN").splitEqually(1))
    assertEquals(List(3) { Money(0, "MXN") }, Money(0, "MXN").splitEqually(3))
  }

  @Test
  fun refusesToSplitIntoNoParts() {
    assertFailsWith<IllegalArgumentException> { Money(100, "MXN").splitEqually(0) }
  }

  @Test
  fun sumsACollection() {
    assertEquals(Money(60, "EUR"), listOf(Money(10, "EUR"), Money(50, "EUR")).sum("EUR"))
    assertEquals(Money(0, "EUR"), emptyList<Money>().sum("EUR"))
  }
}
