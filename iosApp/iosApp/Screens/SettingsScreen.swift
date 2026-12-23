import SwiftUI

/// The app's settings as iOS lays them out: a grouped list with a row per setting, its value on
/// the right, pushing a checkmarked list of its choices. The language follows the device's.
struct SettingsScreen: View {
    @Environment(Router.self) private var router
    @Environment(AppModel.self) private var app

    var body: some View {
        Form {
            Section(L10n.t(.settings_section_appearance)) {
                ChoiceRow(
                    title: L10n.t(.settings_theme),
                    options: ThemePreference.allCases,
                    selection: binding(\.theme, app.updateTheme),
                    value: themeName,
                    label: themeName
                )
                ChoiceRow(
                    title: L10n.t(.settings_number_format),
                    options: app.numberLocales.map(\.key),
                    selection: binding(\.numberLocaleKey, app.updateNumberLocale),
                    value: { numberFormatName(locale($0)) },
                    label: { numberFormatName(locale($0)) },
                    detail: { sample(locale($0)) }
                )
            }

            Section {
                ChoiceRow(
                    title: L10n.t(.settings_default_currency),
                    options: Currency.all.map(\.code),
                    selection: binding(\.defaultCurrency, app.updateDefaultCurrency),
                    value: { $0 },
                    label: { code in
                        let currency = Currency.byCode(code)
                        return L10n.t(.group_form_currency_option, currency?.symbol ?? code, code, currency?.name ?? code)
                    }
                )
            } header: {
                Text(L10n.t(.settings_section_new_groups))
            } footer: {
                Text(L10n.t(.settings_default_currency_body))
            }

            Section {
                Toggle(L10n.t(.settings_crash_reports), isOn: binding(\.crashReports, app.updateCrashReports))
            } header: {
                Text(L10n.t(.settings_section_privacy))
            } footer: {
                Text(L10n.t(.settings_crash_reports_body))
            }

            Section(L10n.t(.settings_section_about)) {
                // A page of the website (website/privacy/), in the language shown.
                if let url = URL(string: L10n.t(.privacy_policy_url)) {
                    Link(destination: url) {
                        HStack {
                            Text(L10n.t(.settings_privacy_policy)).foregroundStyle(Color.primary)
                            Spacer()
                            Image(systemName: "arrow.up.right").foregroundStyle(.secondary)
                        }
                    }
                }
            }
        }
        .tint(K.primary)
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button { router.sheet = nil } label: { Text(L10n.t(.form_done)).bold() }
            }
        }
        .navigationTitle(L10n.t(.settings_title))
        .navigationBarTitleDisplayMode(.inline)
    }

    private func themeName(_ theme: ThemePreference) -> String {
        switch theme {
        case .system: L10n.t(.settings_theme_system)
        case .light: L10n.t(.settings_theme_light)
        case .dark: L10n.t(.settings_theme_dark)
        }
    }

    private func locale(_ key: String) -> NumberLocale {
        app.numberLocales.first { $0.key == key } ?? .device
    }

    private func numberFormatName(_ locale: NumberLocale) -> String {
        locale.name ?? L10n.t(.settings_number_format_system)
    }

    /// Enough digits to show both separators.
    private func sample(_ locale: NumberLocale) -> String {
        MoneyFormat(locale).format(123_450, app.defaultCurrency)
    }

    private func binding<T>(_ keyPath: KeyPath<AppModel, T>, _ update: @escaping (T) async -> Void) -> Binding<T> {
        Binding(get: { app[keyPath: keyPath] }, set: { value in Task { await update(value) } })
    }
}

/// Joins the group a link opened the app with, then opens it.
struct JoinGroupScreen: View {
    var invite: Invite
    @Environment(Router.self) private var router
    @State private var error: JoinResult?
    @State private var attempt = 0

    var body: some View {
        SwiftUI.Group {
            switch error {
            case nil:
                VStack(spacing: 12) {
                    ProgressView()
                    Text(L10n.t(.join_joining)).foregroundStyle(.secondary)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            case .invalidInvite:
                ContentUnavailableView(L10n.t(.join_title), systemImage: "link.badge.plus", description: Text(L10n.t(.join_expired)))
            default:
                ContentUnavailableView {
                    Label(L10n.t(.join_title), systemImage: "wifi.exclamationmark")
                } description: {
                    Text(L10n.t(.join_offline))
                } actions: {
                    Button(L10n.t(.join_retry)) { attempt += 1 }.buttonStyle(.borderedProminent)
                }
            }
        }
        .navigationTitle(L10n.t(.join_title))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button(L10n.t(.form_cancel)) { router.sheet = nil }
            }
        }
        .task(id: attempt) {
            error = nil
            let result = (try? await Bridge.joinGroup(invite.groupId, inviteToken: invite.token)) ?? .offline
            if result == .joined {
                router.sheet = nil
                router.openGroup(invite.groupId)
            } else {
                error = result
            }
        }
    }
}

#Preview("Settings") {
    NavigationStack { SettingsScreen() }
        .environment(Router())
        .environment(AppModel())
}

#Preview("Settings, dark") {
    NavigationStack { SettingsScreen() }
        .environment(Router())
        .environment(AppModel())
        .preferredColorScheme(.dark)
}
