package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyFormatterTest {
  private fun format(minorUnits: Long, currency: String) = Money(minorUnits, currency).format()

  @Test
  fun groupsThousandsAndKeepsTwoDecimals() {
    assertEquals("$11,740.00", format(1_174_000, "MXN"))
    assertEquals("$38,215.50", format(3_821_550, "MXN"))
    assertEquals("$1,234,567.89", format(123_456_789, "USD"))
  }

  @Test
  fun usesTheCurrencySymbol() {
    assertEquals("€1,284.40", format(128_440, "EUR"))
  }

  @Test
  fun fallsBackToTheCodeForUnknownCurrencies() {
    assertEquals("CHF 12.00", format(1_200, "CHF"))
  }

  @Test
  fun padsAmountsUnderOneUnit() {
    assertEquals("$0.00", format(0, "MXN"))
    assertEquals("$0.05", format(5, "MXN"))
    assertEquals("$0.50", format(50, "MXN"))
    assertEquals("$999.99", format(99_999, "MXN"))
  }

  @Test
  fun marksNegativeAmountsWithAMinusSign() {
    assertEquals("−$1,000.00", format(-100_000, "MXN"))
    assertEquals("−$0.05", format(-5, "MXN"))
  }
}
