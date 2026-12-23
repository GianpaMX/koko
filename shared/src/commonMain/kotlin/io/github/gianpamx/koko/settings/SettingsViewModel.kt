package io.github.gianpamx.koko.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.crashreports.CrashReporter
import io.github.gianpamx.koko.data.Currency
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.usecase.GetCrashReportsEnabled
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.GetNumberLocale
import io.github.gianpamx.koko.domain.usecase.GetThemePreference
import io.github.gianpamx.koko.domain.usecase.SetCrashReportsEnabled
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.SetNumberLocale
import io.github.gianpamx.koko.domain.usecase.SetThemePreference
import io.github.gianpamx.koko.mapper.toOption
import io.github.gianpamx.koko.mapper.toPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
  getThemePreference: GetThemePreference,
  getNumberLocale: GetNumberLocale,
  getDefaultCurrency: GetDefaultCurrency,
  getCrashReportsEnabled: GetCrashReportsEnabled,
  private val setThemePreference: SetThemePreference,
  private val setNumberLocale: SetNumberLocale,
  private val setDefaultCurrency: SetDefaultCurrency,
  private val setCrashReportsEnabled: SetCrashReportsEnabled,
  private val crashReporter: CrashReporter,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val theme: ThemeOption,
    val numberLocale: NumberLocaleOption,
    val numberLocales: List<NumberLocaleOption>,
    val defaultCurrency: Currency,
    val currencies: List<Currency>,
    /** Whether crash reports are sent, or null where the platform sends none (no switch then). */
    val crashReports: Boolean? = null,
  )

  private val currencies = currencyRepository.currencies
  private val stateFlow = MutableStateFlow(
    State(
      theme = getThemePreference().toOption(),
      numberLocale = getNumberLocale().toOption(),
      numberLocales = NumberLocale.entries.map { it.toOption() },
      defaultCurrency = currency(getDefaultCurrency()),
      currencies = currencies,
      crashReports = getCrashReportsEnabled().takeIf { crashReporter.available },
    ),
  )
  val state: StateFlow<State> = stateFlow

  private fun currency(code: String): Currency =
    currencies.firstOrNull { it.code == code } ?: currencyRepository.default

  fun onThemeSelect(theme: ThemeOption) {
    if (stateFlow.value.theme == theme) return
    stateFlow.update { it.copy(theme = theme) }
    viewModelScope.launch(dispatchers.io) { setThemePreference(theme.toPreference()) }
  }

  fun onNumberLocaleSelect(key: String) {
    if (stateFlow.value.numberLocale.key == key) return
    val locale = NumberLocale.valueOf(key)
    stateFlow.update { it.copy(numberLocale = locale.toOption()) }
    viewModelScope.launch(dispatchers.io) { setNumberLocale(locale) }
  }

  fun onDefaultCurrencySelect(code: String) {
    val selected = currency(code)
    if (stateFlow.value.defaultCurrency.code == selected.code) return
    stateFlow.update { it.copy(defaultCurrency = selected) }
    viewModelScope.launch(dispatchers.io) { setDefaultCurrency(selected.code) }
  }

  fun onCrashReportsChange(enabled: Boolean) {
    if (stateFlow.value.crashReports == null || stateFlow.value.crashReports == enabled) return
    stateFlow.update { it.copy(crashReports = enabled) }
    crashReporter.setEnabled(enabled)
    viewModelScope.launch(dispatchers.io) { setCrashReportsEnabled(enabled) }
  }
}
