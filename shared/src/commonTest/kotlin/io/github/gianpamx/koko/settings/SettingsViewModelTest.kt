package io.github.gianpamx.koko.settings

import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.crashreports.CrashReporter
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import io.github.gianpamx.koko.domain.usecase.GetCrashReportsEnabled
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.GetNumberLocale
import io.github.gianpamx.koko.domain.usecase.GetThemePreference
import io.github.gianpamx.koko.domain.usecase.SetCrashReportsEnabled
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.SetNumberLocale
import io.github.gianpamx.koko.domain.usecase.SetThemePreference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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

    var crashReports = false
    override fun getCrashReportsEnabled() = crashReports
    override suspend fun setCrashReportsEnabled(enabled: Boolean) {
      crashReports = enabled
    }
  }

  private class FakeCrashReporter(override val available: Boolean = true) : CrashReporter {
    var enabled: Boolean? = null
    override fun setEnabled(enabled: Boolean) {
      this.enabled = enabled
    }
  }

  private val dispatcher = StandardTestDispatcher()
  private val repository = FakeSettingsRepository()

  private val crashReporter = FakeCrashReporter()

  private fun viewModel(reporter: CrashReporter = crashReporter) = SettingsViewModel(
    GetThemePreference(repository),
    GetNumberLocale(repository),
    GetDefaultCurrency(repository),
    GetCrashReportsEnabled(repository),
    SetThemePreference(repository),
    SetNumberLocale(repository),
    SetDefaultCurrency(repository),
    SetCrashReportsEnabled(repository),
    reporter,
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

  @Test
  fun crashReportsStartOffAndTurningThemOnStoresAndAppliesIt() = runTest(dispatcher) {
    val viewModel = viewModel()
    assertEquals(false, viewModel.state.value.crashReports)

    viewModel.onCrashReportsChange(true)
    advanceUntilIdle()

    assertEquals(true, viewModel.state.value.crashReports)
    assertEquals(true, repository.crashReports)
    assertEquals(true, crashReporter.enabled)
  }

  @Test
  fun noCrashReportsSwitchWhereThePlatformSendsNone() {
    assertNull(viewModel(FakeCrashReporter(available = false)).state.value.crashReports)
  }
}
