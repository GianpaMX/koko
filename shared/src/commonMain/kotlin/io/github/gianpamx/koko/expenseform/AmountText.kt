package io.github.gianpamx.koko.expenseform

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert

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

/** The text an amount field starts with for a stored amount: 140050 → "1400.50", 0 → "0.00". */
internal fun formatAmountInput(minorUnits: Long): String {
  require(minorUnits >= 0) { "An amount field can't show $minorUnits" }
  return "${minorUnits / 100}.${(minorUnits % 100).toString().padStart(2, '0')}"
}

/** Lets an edit into an amount field only as [filterAmountInput] keeps it. */
internal object AmountInputTransformation : InputTransformation {
  override fun TextFieldBuffer.transformInput() {
    val typed = asCharSequence().toString()
    when (val kept = filterAmountInput(typed)) {
      null -> revertAllChanges()
      typed -> Unit
      else -> replace(0, length, kept)
    }
  }
}

/**
 * Shows an amount field's text with its whole part grouped by commas ("1400.50" → "1,400.50")
 * without changing the text itself, so typing and parsing never see the commas. The field maps the
 * cursor across the inserted commas.
 */
internal object AmountOutputTransformation : OutputTransformation {
  override fun TextFieldBuffer.transformOutput() {
    // Right to left, so each insert leaves the indices still to come where they were.
    amountCommaIndices(asCharSequence()).asReversed().forEach { insert(it, ",") }
  }
}

/** How [AmountOutputTransformation] shows [text]: "1234567.89" → "1,234,567.89". */
internal fun groupAmount(text: String): String {
  val commas = amountCommaIndices(text).toSet()
  return buildString { text.forEachIndexed { index, char -> if (index in commas) append(','); append(char) } }
}

/** Indices in [text] whose digit gets a comma before it: those with a multiple of three whole digits after. */
private fun amountCommaIndices(text: CharSequence): List<Int> {
  val wholeLength = text.indexOf('.').let { if (it < 0) text.length else it }
  return (1 until wholeLength).filter { (wholeLength - it) % 3 == 0 }
}
