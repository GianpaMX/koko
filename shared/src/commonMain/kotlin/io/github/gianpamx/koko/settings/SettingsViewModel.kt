package io.github.gianpamx.koko.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.data.Currency
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
  getDefaultCurrency: GetDefaultCurrency,
  private val setDefaultCurrency: SetDefaultCurrency,
  private val currencyRepository: CurrencyRepository,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val defaultCurrency: Currency,
    val currencies: List<Currency>,
  )

  private val currencies = currencyRepository.currencies
  private val stateFlow = MutableStateFlow(
    State(
      defaultCurrency = currency(getDefaultCurrency()),
      currencies = currencies,
    ),
  )
  val state: StateFlow<State> = stateFlow

  private fun currency(code: String): Currency =
    currencies.firstOrNull { it.code == code } ?: currencyRepository.default

  fun onDefaultCurrencySelect(code: String) {
    val selected = currency(code)
    if (stateFlow.value.defaultCurrency.code == selected.code) return
    stateFlow.update { it.copy(defaultCurrency = selected) }
    viewModelScope.launch(dispatchers.io) { setDefaultCurrency(selected.code) }
  }
}
