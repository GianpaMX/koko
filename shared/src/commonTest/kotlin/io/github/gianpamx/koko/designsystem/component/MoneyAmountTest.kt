package io.github.gianpamx.koko.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyAmountTest {
  @Test
  fun groupsThousandsAndKeepsTwoDecimals() {
    assertEquals("$11,740.00", formatMoney(1_174_000, "$"))
    assertEquals("$38,215.50", formatMoney(3_821_550, "$"))
    assertEquals("$1,234,567.89", formatMoney(123_456_789, "$"))
  }

  @Test
  fun putsTheSymbolFirst() {
    assertEquals("€1,284.40", formatMoney(128_440, "€"))
    assertEquals("R$12.00", formatMoney(1_200, "R$"))
  }

  @Test
  fun separatesSymbolsThatEndInALetter() {
    assertEquals("CHF 12.00", formatMoney(1_200, "CHF"))
    assertEquals("zł 0.50", formatMoney(50, "zł"))
  }

  @Test
  fun padsAmountsUnderOneUnit() {
    assertEquals("$0.00", formatMoney(0, "$"))
    assertEquals("$0.05", formatMoney(5, "$"))
    assertEquals("$0.50", formatMoney(50, "$"))
    assertEquals("$999.99", formatMoney(99_999, "$"))
  }

  @Test
  fun marksNegativeAmountsWithAMinusSign() {
    assertEquals("−$1,000.00", formatMoney(-100_000, "$"))
    assertEquals("−$0.05", formatMoney(-5, "$"))
  }

  @Test
  fun handlesTheSmallestLong() {
    assertEquals("−$92,233,720,368,547,758.08", formatMoney(Long.MIN_VALUE, "$"))
  }
}
