package io.github.gianpamx.koko.data

import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_brl
import koko.shared.generated.resources.currency_cad
import koko.shared.generated.resources.currency_chf
import koko.shared.generated.resources.currency_cny
import koko.shared.generated.resources.currency_eur
import koko.shared.generated.resources.currency_gbp
import koko.shared.generated.resources.currency_inr
import koko.shared.generated.resources.currency_jpy
import koko.shared.generated.resources.currency_kwd
import koko.shared.generated.resources.currency_mad
import koko.shared.generated.resources.currency_mxn
import koko.shared.generated.resources.currency_ngn
import koko.shared.generated.resources.currency_pln
import koko.shared.generated.resources.currency_sar
import koko.shared.generated.resources.currency_sek
import koko.shared.generated.resources.currency_symbol_brl
import koko.shared.generated.resources.currency_symbol_cad
import koko.shared.generated.resources.currency_symbol_chf
import koko.shared.generated.resources.currency_symbol_cny
import koko.shared.generated.resources.currency_symbol_eur
import koko.shared.generated.resources.currency_symbol_gbp
import koko.shared.generated.resources.currency_symbol_inr
import koko.shared.generated.resources.currency_symbol_jpy
import koko.shared.generated.resources.currency_symbol_kwd
import koko.shared.generated.resources.currency_symbol_mad
import koko.shared.generated.resources.currency_symbol_mxn
import koko.shared.generated.resources.currency_symbol_ngn
import koko.shared.generated.resources.currency_symbol_pln
import koko.shared.generated.resources.currency_symbol_sar
import koko.shared.generated.resources.currency_symbol_sek
import koko.shared.generated.resources.currency_symbol_usd
import koko.shared.generated.resources.currency_symbol_xaf
import koko.shared.generated.resources.currency_symbol_xcd
import koko.shared.generated.resources.currency_symbol_xof
import koko.shared.generated.resources.currency_symbol_zar
import koko.shared.generated.resources.currency_usd
import koko.shared.generated.resources.currency_xaf
import koko.shared.generated.resources.currency_xcd
import koko.shared.generated.resources.currency_xof
import koko.shared.generated.resources.currency_zar
import org.jetbrains.compose.resources.StringResource

/**
 * A currency a group can use: its ISO 4217 [code], its localized [name] and the [symbol] used where
 * the currency is spent, e.g. "$" for MXN.
 */
data class Currency(val code: String, val name: StringResource, val symbol: StringResource)

/**
 * The currencies a group can choose from, hardcoded. It lives in `:shared` rather than `:domain`
 * because each currency carries a [StringResource].
 */
class CurrencyRepository {
  /** Every supported currency, sorted by code. */
  val currencies: List<Currency> = listOf(
    Currency("BRL", Res.string.currency_brl, Res.string.currency_symbol_brl),
    Currency("CAD", Res.string.currency_cad, Res.string.currency_symbol_cad),
    Currency("CHF", Res.string.currency_chf, Res.string.currency_symbol_chf),
    Currency("CNY", Res.string.currency_cny, Res.string.currency_symbol_cny),
    Currency("EUR", Res.string.currency_eur, Res.string.currency_symbol_eur),
    Currency("GBP", Res.string.currency_gbp, Res.string.currency_symbol_gbp),
    Currency("INR", Res.string.currency_inr, Res.string.currency_symbol_inr),
    Currency("JPY", Res.string.currency_jpy, Res.string.currency_symbol_jpy),
    Currency("KWD", Res.string.currency_kwd, Res.string.currency_symbol_kwd),
    Currency("MAD", Res.string.currency_mad, Res.string.currency_symbol_mad),
    Currency("MXN", Res.string.currency_mxn, Res.string.currency_symbol_mxn),
    Currency("NGN", Res.string.currency_ngn, Res.string.currency_symbol_ngn),
    Currency("PLN", Res.string.currency_pln, Res.string.currency_symbol_pln),
    Currency("SAR", Res.string.currency_sar, Res.string.currency_symbol_sar),
    Currency("SEK", Res.string.currency_sek, Res.string.currency_symbol_sek),
    Currency("USD", Res.string.currency_usd, Res.string.currency_symbol_usd),
    Currency("XAF", Res.string.currency_xaf, Res.string.currency_symbol_xaf),
    Currency("XCD", Res.string.currency_xcd, Res.string.currency_symbol_xcd),
    Currency("XOF", Res.string.currency_xof, Res.string.currency_symbol_xof),
    Currency("ZAR", Res.string.currency_zar, Res.string.currency_symbol_zar),
  ).sortedBy { it.code }

  /** What a new group starts with. */
  val default: Currency = currencies.first { it.code == "MXN" }

  private val byCode = currencies.associateBy { it.code }

  /** The symbol for [code], or null if it isn't a supported currency. */
  fun symbolOf(code: String): StringResource? = byCode[code]?.symbol
}
