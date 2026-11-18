package io.github.gianpamx.koko.expenseform

/** More digits than this before the point could overflow a Long of minor units. */
private const val MaxWholeDigits = 12

/**
 * What an amount field keeps when the user types [text]: digits and at most one decimal point with
 * up to two decimals. Commas (thousands separators, e.g. from a paste) and any other characters are
 * dropped. Returns null when the edit should be refused (a second point, a third decimal, too many
 * digits), so the field keeps its previous text.
 */
internal fun filterAmountInput(text: String): String? {
  val kept = text.filter { it.isDigit() || it == '.' }
  if (kept.count { it == '.' } > 1) return null
  if (kept.substringAfter('.', missingDelimiterValue = "").length > 2) return null
  if (kept.substringBefore('.').length > MaxWholeDigits) return null
  return kept
}

/**
 * Minor units in [text] as typed into an amount field: "1,400.50" → 140050, "12." → 1200,
 * ".5" → 50. Null for something that isn't an amount, including "" and ".".
 */
internal fun parseMinorUnits(text: String): Long? {
  val plain = text.replace(",", "")
  if (!AmountPattern.matches(plain)) return null
  val whole = plain.substringBefore('.').ifEmpty { "0" }
  val decimals = plain.substringAfter('.', missingDelimiterValue = "").padEnd(2, '0')
  return whole.toLong() * 100 + decimals.toLong()
}

// At least one digit somewhere, at most two decimals.
private val AmountPattern = Regex("""(\d{1,$MaxWholeDigits}(\.\d{0,2})?)|(\.\d{1,2})""")
