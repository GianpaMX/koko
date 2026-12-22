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
            ToolbarItem(placement: .cancellationAction) {
                Button { router.sheet = nil } label: { Image(systemName: "xmark") }
                    .accessibilityLabel(L10n.t(.settings_back))
                    .tint(Color.primary)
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

/// A setting as iOS's Settings show one: its name, its current `value` on the right, and a
/// chevron to a list of its choices (`label`, with `detail` on the right), the chosen one
/// checkmarked. Picking one saves it and goes back.
private struct ChoiceRow<Option: Hashable>: View {
    var title: String
    var options: [Option]
    @Binding var selection: Option
    var value: (Option) -> String
    var label: (Option) -> String
    var detail: ((Option) -> String)? = nil

    var body: some View {
        NavigationLink {
            ChoiceList(title: title, options: options, selection: $selection, label: label, detail: detail)
        } label: {
            LabeledContent(title, value: value(selection))
        }
    }
}

private struct ChoiceList<Option: Hashable>: View {
    var title: String
    var options: [Option]
    @Binding var selection: Option
    var label: (Option) -> String
    var detail: ((Option) -> String)?
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        List(options, id: \.self) { option in
            Button {
                selection = option
                dismiss()
            } label: {
                HStack {
                    Text(label(option)).foregroundStyle(Color.primary)
                    Spacer()
                    if let detail { Text(detail(option)).foregroundStyle(.secondary) }
                    Image(systemName: "checkmark")
                        .fontWeight(.semibold)
                        .foregroundStyle(.tint)
                        .opacity(option == selection ? 1 : 0)
                        .accessibilityHidden(true)
                }
            }
            .accessibilityAddTraits(option == selection ? .isSelected : [])
        }
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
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
