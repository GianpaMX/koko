package io.github.gianpamx.koko.settings

import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
  private class FakeSettingsRepository(var currency: String = "MXN") : AppSettingsRepository {
    override fun getDefaultCurrency() = currency
    override suspend fun setDefaultCurrency(code: String) {
      currency = code
    }
  }

  private val dispatcher = StandardTestDispatcher()
  private val repository = FakeSettingsRepository()

  private fun viewModel() = SettingsViewModel(
    GetDefaultCurrency(repository),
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
  fun selectingCurrencyStoresIt() = runTest(dispatcher) {
    val viewModel = viewModel()

    viewModel.onDefaultCurrencySelect("USD")
    advanceUntilIdle()

    assertEquals("USD", viewModel.state.value.defaultCurrency.code)
    assertEquals("USD", repository.currency)
  }

  @Test
  fun unknownStoredCurrencyFallsBackToMxn() {
    repository.currency = "XXX"
    assertEquals("MXN", viewModel().state.value.defaultCurrency.code)
  }
}
