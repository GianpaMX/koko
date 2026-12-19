package io.github.gianpamx.koko.designsystem.component

import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterCurrencyStyle

internal actual fun formatMoney(minorUnits: Long, symbol: String): String {
  val format = NSNumberFormatter()
  format.numberStyle = NSNumberFormatterCurrencyStyle
  format.currencySymbol = symbol
  format.minimumFractionDigits = 2u
  format.maximumFractionDigits = 2u
  val isNegative = minorUnits < 0
  // Negated as unsigned, so Long.MIN_VALUE doesn't overflow.
  val magnitude = if (isNegative) 0uL - minorUnits.toULong() else minorUnits.toULong()
  val amount = NSDecimalNumber(mantissa = magnitude, exponent = (-2).toShort(), isNegative = isNegative)
  return separateSymbol(format.stringFromNumber(amount).orEmpty())
}
