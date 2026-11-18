package io.github.gianpamx.koko.designsystem.component

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * An amount of money as a ViewModel hands it to the UI: unformatted, so the text is built at render
 * time with the localized [symbol]. Map a domain `Money` to one with `toMoneyAmount()`.
 *
 * @param symbol null for a currency without a known symbol; [currencyCode] is shown instead.
 */
data class MoneyAmount(
  val minorUnits: Long,
  val currencyCode: String,
  val symbol: StringResource?,
)

/** Text for showing the amount, e.g. `$11,740.00`, `−€0.05` or `CHF 12.00`. */
@Composable
fun MoneyAmount.format(): String =
  formatMoney(minorUnits, symbol?.let { stringResource(it) } ?: currencyCode)

/**
 * Groups thousands, keeps two decimals and marks negatives with a minus sign. A symbol that ends in
 * a letter ("CHF", "kr") is separated from the digits by a space; "$" or "€" isn't.
 */
internal fun formatMoney(minorUnits: Long, symbol: String): String {
  val negative = minorUnits < 0
  // Work on the string so Long.MIN_VALUE doesn't overflow when negated.
  val digits = minorUnits.toString().removePrefix("-").padStart(3, '0')
  val major = digits.dropLast(2).reversed().chunked(3).joinToString(",").reversed()
  val minor = digits.takeLast(2)
  val separator = if (symbol.lastOrNull()?.isLetter() == true) " " else ""
  return "${if (negative) "−" else ""}$symbol$separator$major.$minor"
}
