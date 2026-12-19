package io.github.gianpamx.koko.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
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

/** Language tag of the region whose way of writing numbers amounts follow; null for the device's. */
val LocalNumberLocale = staticCompositionLocalOf<String?> { null }

/** Text for showing the amount, e.g. `$11,740.00`, `-€0.05` or `CHF 12.00`. */
@Composable
fun MoneyAmount.format(): String =
  formatMoney(minorUnits, symbol?.let { stringResource(it) } ?: currencyCode, LocalNumberLocale.current)

/**
 * [minorUnits] as the region in [localeTag] (null for the device's) writes money ("$1,400.50",
 * "1.400,50 $"), with [symbol] instead of the system's own, which would be "MX$" for pesos outside
 * Mexico. Always shows two decimals.
 */
internal expect fun formatMoney(minorUnits: Long, symbol: String, localeTag: String?): String

/** The decimal mark of the region in [localeTag] (null for the device's): `,`, or `.` for anything else. */
internal expect fun decimalMark(localeTag: String?): Char

/** Puts a space between a symbol that ends in a letter ("CHF", "kr") and the digits right after it. */
internal fun separateSymbol(formatted: String): String = buildString {
  formatted.forEachIndexed { index, char ->
    if (char.isDigit() && index > 0 && formatted[index - 1].isLetter()) append('\u00A0')
    append(char)
  }
}
