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

  /**
   * Splits this into [parts] shares that add up exactly to it. Cents that don't divide evenly go
   * one each to the first shares: $10.00 in 3 is $3.34, $3.33, $3.33.
   */
  fun splitEqually(parts: Int): List<Money> {
    require(parts > 0) { "Can't split into $parts parts" }
    val base = minorUnits.floorDiv(parts.toLong())
    val leftover = minorUnits.mod(parts.toLong())
    return List(parts) { index -> copy(minorUnits = base + if (index < leftover) 1 else 0) }
  }

  private fun requireSameCurrency(other: Money) {
    require(currency == other.currency) { "Can't combine $currency with ${other.currency}" }
  }

  companion object {
    fun zero(currency: String) = Money(0, currency)
  }
}

/** Sums amounts that share [currency]; an empty collection is zero. */
fun Iterable<Money>.sum(currency: String): Money = fold(Money.zero(currency), Money::plus)
