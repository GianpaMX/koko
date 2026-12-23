import SwiftUI

/// The app-wide settings, as React's `AppSettingsContext`: read from the bridge once it's up, and
/// written through it.
@MainActor
@Observable
final class AppModel {
    var theme: ThemePreference = .system
    var numberLocales: [NumberLocale] = [.device]
    var numberLocaleKey = NumberLocale.device.key
    var defaultCurrency = "MXN"
    var crashReports = false

    var numberLocale: NumberLocale { numberLocales.first { $0.key == numberLocaleKey } ?? .device }
    var money: MoneyFormat { MoneyFormat(numberLocale) }

    func load() {
        theme = Bridge.getThemePreference()
        numberLocales = Bridge.getNumberLocales()
        numberLocaleKey = Bridge.getNumberLocale()
        defaultCurrency = Bridge.getDefaultCurrency()
        crashReports = Bridge.getCrashReportsEnabled()
    }

    func updateCrashReports(_ enabled: Bool) async {
        try? await Bridge.setCrashReportsEnabled(enabled)
        crashReports = enabled
        CrashReporter.setEnabled(enabled)
    }

    func updateTheme(_ preference: ThemePreference) async {
        try? await Bridge.setThemePreference(preference)
        theme = preference
    }

    func updateNumberLocale(_ key: String) async {
        try? await Bridge.setNumberLocale(key)
        numberLocaleKey = key
    }

    func updateDefaultCurrency(_ code: String) async {
        try? await Bridge.setDefaultCurrency(code)
        defaultCurrency = code
    }
}

private struct MoneyFormatKey: EnvironmentKey {
    static let defaultValue = MoneyFormat(.device)
}

extension EnvironmentValues {
    /// How this screen writes amounts.
    var money: MoneyFormat {
        get { self[MoneyFormatKey.self] }
        set { self[MoneyFormatKey.self] = newValue }
    }
}
