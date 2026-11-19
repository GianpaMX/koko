package io.github.gianpamx.koko.expenseform

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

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

/**
 * Shows an amount field's text with its whole part grouped by commas ("1400.50" → "1,400.50")
 * without changing the text itself, so typing and parsing never see the commas.
 */
internal object AmountVisualTransformation : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    val original = text.text
    val wholeLength = original.indexOf('.').let { if (it < 0) original.length else it }
    val grouped = buildString {
      original.forEachIndexed { index, char ->
        if (index.hasCommaBefore(wholeLength)) append(',')
        append(char)
      }
    }
    val mapping = object : OffsetMapping {
      // A cursor right before a grouped digit sits after its comma.
      override fun originalToTransformed(offset: Int) =
        offset + (1..offset.coerceAtMost(wholeLength - 1)).count { it.hasCommaBefore(wholeLength) }

      override fun transformedToOriginal(offset: Int) =
        (0..original.length).last { originalToTransformed(it) <= offset }
    }
    return TransformedText(AnnotatedString(grouped), mapping)
  }

  /** A comma goes before the digit at this index when a multiple of three digits follow it. */
  private fun Int.hasCommaBefore(wholeLength: Int) = this in 1 until wholeLength && (wholeLength - this) % 3 == 0
}
