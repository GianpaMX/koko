package io.github.gianpamx.koko.domain.entity

/**
 * Whose way of writing numbers amounts follow: the device's region, or a chosen one.
 *
 * @param tag BCP 47 language tag; null for [System].
 * @param displayName in its own language, so it isn't translated; null for [System].
 */
enum class NumberLocale(val tag: String?, val displayName: String?) {
  System(null, null),
  German("de-DE", "Deutsch (Deutschland)"),
  SwissGerman("de-CH", "Deutsch (Schweiz)"),
  IndianEnglish("en-IN", "English (India)"),
  BritishEnglish("en-GB", "English (United Kingdom)"),
  AmericanEnglish("en-US", "English (United States)"),
  Spanish("es-ES", "Español (España)"),
  MexicanSpanish("es-MX", "Español (México)"),
  French("fr-FR", "Français (France)"),
  Polish("pl-PL", "Polski (Polska)"),
  BrazilianPortuguese("pt-BR", "Português (Brasil)"),
  Swedish("sv-SE", "Svenska (Sverige)"),
  Japanese("ja-JP", "日本語 (日本)"),
}
