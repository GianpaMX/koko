package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.Money

private val CurrencySymbols = mapOf(
  "MXN" to "$",
  "USD" to "$",
  "EUR" to "€",
  "GBP" to "£",
)

/**
 * Text for showing an amount, e.g. `Money(1_174_000, "MXN").format()` is `$11,740.00`.
 * Currencies without a known symbol are prefixed with their code.
 */
fun Money.format(): String {
  val negative = minorUnits < 0
  // Work on the string so Long.MIN_VALUE doesn't overflow when negated.
  val digits = minorUnits.toString().removePrefix("-").padStart(3, '0')
  val major = digits.dropLast(2).reversed().chunked(3).joinToString(",").reversed()
  val minor = digits.takeLast(2)
  val symbol = CurrencySymbols[currency] ?: "$currency "
  return "${if (negative) "−" else ""}$symbol$major.$minor"
}
