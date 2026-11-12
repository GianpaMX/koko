package io.github.gianpamx.koko.domain.entity

/**
 * An amount in a single currency, stored as integer minor units (cents) so arithmetic is exact.
 *
 * @param currency ISO 4217 code, e.g. "MXN".
 */
data class Money(val minorUnits: Long, val currency: String) {
  operator fun plus(other: Money): Money {
    requireSameCurrency(other)
    return copy(minorUnits = minorUnits + other.minorUnits)
  }

  operator fun minus(other: Money): Money {
    requireSameCurrency(other)
    return copy(minorUnits = minorUnits - other.minorUnits)
  }

  operator fun unaryMinus(): Money = copy(minorUnits = -minorUnits)

  private fun requireSameCurrency(other: Money) {
    require(currency == other.currency) { "Can't combine $currency with ${other.currency}" }
  }

  companion object {
    fun zero(currency: String) = Money(0, currency)
  }
}

/** Sums amounts that share [currency]; an empty collection is zero. */
fun Iterable<Money>.sum(currency: String): Money = fold(Money.zero(currency), Money::plus)
