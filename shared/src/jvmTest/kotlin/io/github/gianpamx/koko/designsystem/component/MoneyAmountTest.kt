package io.github.gianpamx.koko.designsystem.component

import io.github.gianpamx.koko.domain.entity.NumberLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MoneyAmountTest {
  private val mexico = "es-MX"
  private val brazil = "pt-BR"

  /** With plain spaces instead of the no-break ones that keep an amount on one line. */
  private fun format(minorUnits: Long, symbol: String, locale: String? = "en-US") =
    formatMoney(minorUnits, symbol, locale).replace('\u00A0', ' ').replace('\u202F', ' ')

  @Test
  fun writesAmountsAsTheRegionDoes() {
    assertEquals("$1,234,567.89", format(123_456_789, "$"))
    assertEquals("$1,234,567.89", format(123_456_789, "$", mexico))
    assertEquals("1.234.567,89 $", format(123_456_789, "$", "de-DE"))
    assertEquals("$ 1.234.567,89", format(123_456_789, "$", brazil))
  }

  @Test
  fun usesKokosSymbol() {
    assertEquals("€1,284.40", format(128_440, "€", mexico))
    assertEquals("R$12.00", format(1_200, "R$"))
    assertEquals("12,00 kr", format(1_200, "kr", "de-DE"))
  }

  @Test
  fun separatesSymbolsThatEndInALetter() {
    assertEquals("CHF 12.00", format(1_200, "CHF"))
    assertEquals("zł 0.50", format(50, "zł"))
  }

  @Test
  fun alwaysShowsTwoDecimals() {
    assertEquals("$0.00", format(0, "$"))
    assertEquals("$0.05", format(5, "$"))
    // Yen have none there, but Koko stores every currency in hundredths.
    assertEquals("$10.50", format(1_050, "$", "ja-JP"))
  }

  @Test
  fun marksNegativeAmounts() {
    assertEquals("-$1,000.00", format(-100_000, "$"))
    assertEquals("-0,05 €", format(-5, "€", "de-DE"))
  }

  @Test
  fun keepsVeryLargeAmountsExact() {
    assertEquals("-$92,233,720,368,547,758.08", format(Long.MIN_VALUE, "$"))
  }

  @Test
  fun everyChoiceInSettingsIsARegionTheSystemKnows() {
    val known = Locale.getAvailableLocales().map { it.toLanguageTag() }.toSet()
    NumberLocale.entries.mapNotNull { it.tag }.forEach { assertTrue(it in known, it) }
  }

  @Test
  fun withoutARegionFollowsTheDevice() {
    val device = Locale.getDefault(Locale.Category.FORMAT)
    try {
      Locale.setDefault(Locale.Category.FORMAT, Locale.GERMANY)
      assertEquals("1.234,50 $", format(123_450, "$", null))
    } finally {
      Locale.setDefault(Locale.Category.FORMAT, device)
    }
  }

  @Test
  fun theDecimalMarkIsTheOneAmountsAreShownWith() {
    NumberLocale.entries.mapNotNull { it.tag }.forEach { tag ->
      assertTrue("1234${decimalMark(tag)}50" in format(123_450, "$", tag).filter { it.isDigit() || it == decimalMark(tag) }, tag)
    }
    assertEquals(',', decimalMark("de-DE"))
    assertEquals('.', decimalMark("de-CH"))
    assertEquals('.', decimalMark("es-MX"))
  }
}
