import SwiftUI

/// The app's settings: theme, number format and the default currency of new groups, and the
/// privacy policy. The language follows the device's, as in Compose.
struct SettingsScreen: View {
    @Environment(Router.self) private var router
    @Environment(AppModel.self) private var app

    var body: some View {
        FormColumn {
            section(L10n.t(.settings_theme)) {
                KokoMenuField(label: L10n.t(.settings_theme), selection: binding(\.theme, app.updateTheme), options: ThemePreference.allCases) {
                    switch $0 {
                    case .system: L10n.t(.settings_theme_system)
                    case .light: L10n.t(.settings_theme_light)
                    case .dark: L10n.t(.settings_theme_dark)
                    }
                }
            }
            section(L10n.t(.settings_number_format)) {
                KokoMenuField(label: L10n.t(.settings_number_format), selection: binding(\.numberLocaleKey, app.updateNumberLocale),
                              options: app.numberLocales.map(\.key)) { key in
                    let option = app.numberLocales.first { $0.key == key } ?? .device
                    return "\(option.name ?? L10n.t(.settings_number_format_system)) · \(sample(option))"
                }
                Text(sample(app.numberLocale)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant).padding(.horizontal, 16)
            }
            section(L10n.t(.settings_default_currency), body: L10n.t(.settings_default_currency_body)) {
                KokoMenuField(label: L10n.t(.settings_default_currency), selection: binding(\.defaultCurrency, app.updateDefaultCurrency),
                              options: Currency.all.map(\.code)) { code in
                    let currency = Currency.byCode(code)
                    return L10n.t(.group_form_currency_option, currency?.symbol ?? code, code, currency?.name ?? code)
                }
            }
            // A page of the website (website/privacy/), in the language shown.
            if let url = URL(string: L10n.t(.privacy_policy_url)) {
                Link(L10n.t(.settings_privacy_policy), destination: url).buttonStyle(.kokoText)
            }
        }
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button { router.sheet = nil } label: { Image(systemName: "xmark") }
                    .accessibilityLabel(L10n.t(.settings_back))
                    .tint(K.onSurface)
            }
        }
        .navigationTitle(L10n.t(.settings_title))
        .kokoNavigationBar()
    }

    /// Enough digits to show both separators.
    private func sample(_ locale: NumberLocale) -> String {
        MoneyFormat(locale).format(123_450, app.defaultCurrency)
    }

    private func binding<T>(_ keyPath: KeyPath<AppModel, T>, _ update: @escaping (T) async -> Void) -> Binding<T> {
        Binding(get: { app[keyPath: keyPath] }, set: { value in Task { await update(value) } })
    }

    private func section<Content: View>(_ title: String, body: String? = nil, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            VStack(alignment: .leading, spacing: 0) {
                Text(title).font(.kokoTitleSmall).foregroundStyle(K.primary)
                if let body { Text(body).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant) }
            }
            .padding(.horizontal, 4)
            content()
        }
    }
}

/// Joins the group a link opened the app with, then opens it.
struct JoinGroupScreen: View {
    var invite: Invite
    @Environment(Router.self) private var router
    @State private var error: JoinResult?
    @State private var attempt = 0

    var body: some View {
        VStack(spacing: 16) {
            switch error {
            case nil:
                ProgressView()
                Text(L10n.t(.join_joining)).font(.kokoBody)
            case .invalidInvite:
                Text(L10n.t(.join_expired)).font(.kokoBody).multilineTextAlignment(.center)
            default:
                Text(L10n.t(.join_offline)).font(.kokoBody).multilineTextAlignment(.center)
                Button(L10n.t(.join_retry)) { attempt += 1 }.buttonStyle(.kokoFilled)
            }
        }
        .padding(32)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(K.surface)
        .navigationTitle(L10n.t(.join_title))
        .kokoNavigationBar()
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button { router.sheet = nil } label: { Image(systemName: "xmark") }
                    .accessibilityLabel(L10n.t(.join_close))
                    .tint(K.onSurface)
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
