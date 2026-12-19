package io.github.gianpamx.koko.designsystem.component

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

internal actual fun formatMoney(minorUnits: Long, symbol: String, localeTag: String?): String {
  val locale = localeTag?.let(Locale::forLanguageTag) ?: Locale.getDefault(Locale.Category.FORMAT)
  val format = NumberFormat.getCurrencyInstance(locale)
  format.minimumFractionDigits = 2
  format.maximumFractionDigits = 2
  if (format is DecimalFormat) {
    format.decimalFormatSymbols = format.decimalFormatSymbols.apply { currencySymbol = symbol }
  }
  return separateSymbol(format.format(BigDecimal.valueOf(minorUnits, 2)))
}
