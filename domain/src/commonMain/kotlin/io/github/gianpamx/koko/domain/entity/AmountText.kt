package io.github.gianpamx.koko.domain.entity

/** More digits than this before the decimal mark could overflow a Long of minor units. */
private const val MaxWholeDigits = 12

/**
 * Minor units in [text] as someone typed or pasted it, or null if it can't be read for certain. An
 * amount is never guessed: reading "12,50" as 1250 would make it a hundred times too big.
 *
 * A last `,` or `.` with at most two digits after it is the decimal mark, whichever it is, since a
 * keypad may not offer the one the user's number format has. Other marks separate thousands. Only
 * "1,250" could be either, so there [decimalMark], the number format's own, decides: if it's the
 * comma, that's three decimals and not an amount. Spaces and apostrophes are ignored.
 */
fun parseMinorUnits(text: String, decimalMark: Char): Long? {
  val plain = text.filterNot { it.isWhitespace() || it == '\'' || it == '’' }
  if (plain.none { it in '0'..'9' } || plain.any { it !in '0'..'9' && !it.isMark() }) return null

  val last = plain.indexOfLast { it.isMark() }
  val hasDecimals = last >= 0 && plain.length - last - 1 <= 2
  val whole = if (hasDecimals) plain.substring(0, last) else plain
  val decimals = if (hasDecimals) plain.substring(last + 1) else ""

  val groups = whole.split(',', '.')
  if (groups.size > 1) {
    val separators = whole.filter { it.isMark() }.toSet()
    val separator = separators.singleOrNull() ?: return null
    if (hasDecimals && separator == plain[last]) return null
    if (!hasDecimals && groups.size == 2 && separator == decimalMark) return null
    if (groups.first().length !in 1..3 || groups.first().startsWith('0')) return null
    if (groups.drop(1).any { it.length != 3 }) return null
  }
  val digits = groups.joinToString("")
  if (digits.length > MaxWholeDigits) return null
  return digits.ifEmpty { "0" }.toLong() * 100 + decimals.padEnd(2, '0').toLong()
}

private fun Char.isMark() = this == ',' || this == '.'

/** The text an amount field starts with for a stored amount: 140050 → "1400.50", 0 → "0.00". */
fun formatAmountInput(minorUnits: Long, decimalMark: Char): String {
  require(minorUnits >= 0) { "An amount field can't show $minorUnits" }
  return "${minorUnits / 100}$decimalMark${(minorUnits % 100).toString().padStart(2, '0')}"
}
