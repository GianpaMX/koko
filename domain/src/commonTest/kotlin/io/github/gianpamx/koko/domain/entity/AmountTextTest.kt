package io.github.gianpamx.koko.domain.entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AmountTextTest {
  @Test
  fun keepsDigitsAndOnePointWithUpToTwoDecimals() {
    assertEquals("1400.50", filterAmountInput("1400.50"))
    assertEquals("12.", filterAmountInput("12."))
    assertEquals(".5", filterAmountInput(".5"))
    assertEquals("", filterAmountInput(""))
  }

  @Test
  fun dropsCommasAndOtherCharacters() {
    assertEquals("1400.50", filterAmountInput("1,400.50"))
    assertEquals("12", filterAmountInput("$ 12 MXN"))
    assertEquals("5", filterAmountInput("-5"))
  }

  @Test
  fun refusesASecondPointAThirdDecimalOrTooManyDigits() {
    assertNull(filterAmountInput("1.2.3"))
    assertNull(filterAmountInput("1.234"))
    assertNull(filterAmountInput("1234567890123"))
  }

  @Test
  fun parsesToMinorUnits() {
    assertEquals(140_050, parseMinorUnits("1,400.50"))
    assertEquals(140_050, parseMinorUnits("1400.5"))
    assertEquals(1_200, parseMinorUnits("12."))
    assertEquals(50, parseMinorUnits(".5"))
    assertEquals(7, parseMinorUnits("0.07"))
    assertEquals(0, parseMinorUnits("0"))
  }

  @Test
  fun formatsAStoredAmountForTheField() {
    assertEquals("1400.50", formatAmountInput(140_050))
    assertEquals("1000.00", formatAmountInput(100_000))
    assertEquals("0.07", formatAmountInput(7))
    assertEquals("0.00", formatAmountInput(0))
    assertEquals(140_050, parseMinorUnits(formatAmountInput(140_050)))
  }

  @Test
  fun showsTheWholePartGroupedByCommas() {
    assertEquals("1,234,567.89", groupAmount("1234567.89"))
    assertEquals("1,400.", groupAmount("1400."))
    assertEquals("123", groupAmount("123"))
    assertEquals("12", groupAmount("12"))
    assertEquals(".5", groupAmount(".5"))
    assertEquals("", groupAmount(""))
  }

  @Test
  fun somethingThatIsNotAnAmountParsesToNull() {
    assertNull(parseMinorUnits(""))
    assertNull(parseMinorUnits("."))
    assertNull(parseMinorUnits("1.234"))
    assertNull(parseMinorUnits("abc"))
  }
}
