package io.github.gianpamx.koko.settings

import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.GetNumberLocale
import io.github.gianpamx.koko.domain.usecase.GetThemePreference
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.SetNumberLocale
import io.github.gianpamx.koko.domain.usecase.SetThemePreference
import io.github.gianpamx.koko.sharing.GroupLinks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
  private class FakeSettingsRepository(
    var currency: String = "MXN",
    var theme: ThemePreference = ThemePreference.System,
  ) : AppSettingsRepository {
    private val themeFlow = MutableStateFlow(theme)
    override fun getDefaultCurrency() = currency
    override suspend fun setDefaultCurrency(code: String) {
      currency = code
    }

    private val numberLocale = MutableStateFlow(NumberLocale.System)
    override fun observeNumberLocale(): Flow<NumberLocale> = numberLocale
    override fun getNumberLocale() = numberLocale.value
    override suspend fun setNumberLocale(locale: NumberLocale) {
      numberLocale.value = locale
    }

    override fun observeThemePreference(): Flow<ThemePreference> = themeFlow
    override fun getThemePreference() = themeFlow.value
    override suspend fun setThemePreference(preference: ThemePreference) {
      theme = preference
      themeFlow.value = preference
    }
  }

  private val dispatcher = StandardTestDispatcher()
  private val repository = FakeSettingsRepository()

  private fun viewModel() = SettingsViewModel(
    GetThemePreference(repository),
    GetNumberLocale(repository),
    GetDefaultCurrency(repository),
    SetThemePreference(repository),
    SetNumberLocale(repository),
    SetDefaultCurrency(repository),
    CurrencyRepository(),
    GroupLinks("koko.web.app"),
    TestAppDispatchers(dispatcher),
  )

  @Test
  fun linksToTheWebApp() {
    assertEquals("https://koko.web.app/", viewModel().state.value.webAppUrl)
  }

  @Test
  fun startsFromStoredCurrency() {
    repository.currency = "EUR"
    assertEquals("EUR", viewModel().state.value.defaultCurrency.code)
  }

  @Test
  fun selectingCurrencyAndThemeStoresThem() = runTest(dispatcher) {
    val viewModel = viewModel()

    viewModel.onDefaultCurrencySelect("USD")
    viewModel.onThemeSelect(ThemeOption.Dark)
    advanceUntilIdle()

    assertEquals("USD", viewModel.state.value.defaultCurrency.code)
    assertEquals(ThemeOption.Dark, viewModel.state.value.theme)
    assertEquals("USD", repository.currency)
    assertEquals(ThemePreference.Dark, repository.theme)
  }

  @Test
  fun selectingANumberFormatStoresIt() = runTest(dispatcher) {
    val viewModel = viewModel()
    assertEquals(NumberLocaleOption("System", null, null), viewModel.state.value.numberLocale)
    assertEquals(NumberLocale.entries.size, viewModel.state.value.numberLocales.size)

    viewModel.onNumberLocaleSelect("German")
    advanceUntilIdle()

    assertEquals("de-DE", viewModel.state.value.numberLocale.tag)
    assertEquals(NumberLocale.German, repository.getNumberLocale())
    assertEquals("de-DE", viewModel().state.value.numberLocale.tag)
  }

  @Test
  fun unknownStoredCurrencyFallsBackToMxn() {
    repository.currency = "XXX"
    assertEquals("MXN", viewModel().state.value.defaultCurrency.code)
  }
}
