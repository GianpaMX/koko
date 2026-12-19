package io.github.gianpamx.koko.designsystem.component

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

internal actual fun formatMoney(minorUnits: Long, symbol: String): String =
  formatMoney(minorUnits, symbol, Locale.getDefault(Locale.Category.FORMAT))

internal fun formatMoney(minorUnits: Long, symbol: String, locale: Locale): String {
  val format = NumberFormat.getCurrencyInstance(locale)
  format.minimumFractionDigits = 2
  format.maximumFractionDigits = 2
  if (format is DecimalFormat) {
    format.decimalFormatSymbols = format.decimalFormatSymbols.apply { currencySymbol = symbol }
  }
  return separateSymbol(format.format(BigDecimal.valueOf(minorUnits, 2)))
}
