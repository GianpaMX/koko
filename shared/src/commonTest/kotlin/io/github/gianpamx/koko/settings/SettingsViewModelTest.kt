package io.github.gianpamx.koko.settings

import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import io.github.gianpamx.koko.domain.entity.ThemePreference

import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.GetThemePreference
import io.github.gianpamx.koko.domain.usecase.SetThemePreference
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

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
    GetDefaultCurrency(repository),
    SetThemePreference(repository),
    SetDefaultCurrency(repository),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  )

  @Test
  fun startsFromStoredCurrency() {
    repository.currency = "EUR"
    assertEquals("EUR", viewModel().state.value.defaultCurrency.code)
  }

  @Test
  fun selectingCurrencyAndThemeStoresThem() = runTest(dispatcher) {
    val viewModel = viewModel()

    viewModel.onDefaultCurrencySelect("USD")
    viewModel.onThemeSelect(ThemePreference.Dark)
    advanceUntilIdle()

    assertEquals("USD", viewModel.state.value.defaultCurrency.code)
    assertEquals(ThemePreference.Dark, viewModel.state.value.theme)
    assertEquals("USD", repository.currency)
    assertEquals(ThemePreference.Dark, repository.theme)
  }

  @Test
  fun unknownStoredCurrencyFallsBackToMxn() {
    repository.currency = "XXX"
    assertEquals("MXN", viewModel().state.value.defaultCurrency.code)
  }
}
