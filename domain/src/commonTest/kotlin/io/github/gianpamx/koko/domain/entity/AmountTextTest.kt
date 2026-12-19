package io.github.gianpamx.koko.domain.entity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AmountTextTest {
  private fun assertReads(expected: Long?, vararg texts: String) = texts.forEach { text ->
    assertEquals(expected, parseMinorUnits(text, '.'), "\"$text\" with a decimal point")
    assertEquals(expected, parseMinorUnits(text, ','), "\"$text\" with a decimal comma")
  }

  @Test
  fun eitherMarkCanBeTheDecimalOne() {
    assertReads(1_250, "12,50", "12.50", "12,5", "12.5")
    assertReads(50, ",5", ".5", "0,5", "0.50")
    assertReads(1_200, "12", "12,", "12.")
    assertReads(125_050, "1250,5", "1250.50")
    assertReads(7, "0.07", "0,07")
    assertReads(0, "0", "0,00")
  }

  @Test
  fun theNumberFormatDecidesWhatASingleGroupOfThreeMeans() {
    assertEquals(125_000, parseMinorUnits("1,250", '.'))
    assertNull(parseMinorUnits("1,250", ','))
    assertEquals(125_000, parseMinorUnits("1.250", ','))
    assertNull(parseMinorUnits("1.250", '.'))
  }

  @Test
  fun readsThousandsWhenNothingElseFits() {
    assertReads(125_050, "1,250.50", "1.250,50", "1 250,50", "1\u00A0250,50", "1'250.50", "1’250.50")
    assertReads(125_000_000, "1,250,000", "1.250.000")
    assertReads(123_456_789, "1,234,567.89", "1.234.567,89")
  }

  @Test
  fun refusesWhatItCannotReadForCertain() {
    assertReads(null, "", " ", ".", ",", "abc", "12a", "$12", "-5")
    assertReads(null, "1,25,3", "1.2.3", "1,250,50", "1,2.345,67", "12,,5")
    assertReads(null, "0,125", "0.125", "1250,505", "1250.505", ",250", "12,50.250")
    assertReads(null, "1234567890123", "1,234,567,890,123")
  }

  @Test
  fun readsEveryStepOfTyping() {
    fun steps(text: String, mark: Char) = (1..text.length).map { parseMinorUnits(text.take(it), mark) }

    assertEquals(listOf<Long?>(100, 1_200, 1_200, 1_250, 1_250), steps("12,50", '.'))
    assertEquals(listOf<Long?>(100, 100, 120, 125, 125_000), steps("1,250", '.'))
    assertEquals(listOf<Long?>(100, 100, 120, 125, null), steps("1,250", ','))
  }

  @Test
  fun formatsAStoredAmountForTheField() {
    assertEquals("1400.50", formatAmountInput(140_050, '.'))
    assertEquals("1400,50", formatAmountInput(140_050, ','))
    assertEquals("0.07", formatAmountInput(7, '.'))
    assertEquals("0,00", formatAmountInput(0, ','))
    listOf(0L, 7L, 125_000L, 99_999_999_999_999L).forEach { minorUnits ->
      listOf('.', ',').forEach { mark ->
        assertEquals(minorUnits, parseMinorUnits(formatAmountInput(minorUnits, mark), mark))
      }
    }
  }
}
