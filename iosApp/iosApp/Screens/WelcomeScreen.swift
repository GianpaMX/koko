import SwiftUI

/// Welcome's starting points, which open New group filled in for them.
enum GroupTemplate: String, CaseIterable, Hashable {
    case trip, home, night, event

    var icon: GroupIcon {
        switch self {
        case .trip: .flight
        case .home: .home
        case .night: .restaurant
        case .event: .celebration
        }
    }

    var title: String {
        switch self {
        case .trip: L10n.t(.template_trip)
        case .home: L10n.t(.template_home)
        case .night: L10n.t(.template_night_out)
        case .event: L10n.t(.template_event)
        }
    }

    var hint: String {
        switch self {
        case .trip: L10n.t(.template_trip_hint)
        case .home: L10n.t(.template_home_hint)
        case .night: L10n.t(.template_night_out_hint)
        case .event: L10n.t(.template_event_hint)
        }
    }

    var colors: (Color, Color) {
        switch self {
        case .trip: (K.primaryContainer, K.onPrimaryContainer)
        case .home, .event: (K.tertiaryContainer, K.onTertiaryContainer)
        case .night: (K.secondaryContainer, K.onSecondaryContainer)
        }
    }
}

/// What the group list shows while this device has no groups: the four layouts of `Welcome*`.
struct WelcomeScreen: View {
    var layout: WindowLayout
    var onTemplate: (GroupTemplate) -> Void
    var onBlankGroup: () -> Void
    var onJoin: () -> Void
    var onSettings: () -> Void

    var body: some View {
        content
            .background(Color(.systemBackground))
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(action: onSettings) { Image(systemName: "gearshape") }
                        .accessibilityLabel(L10n.t(.settings_title))
                }
            }
            .toolbarBackground(.hidden, for: .navigationBar)
    }

    @ViewBuilder
    private var content: some View {
        switch layout {
        case .landscape:
            ScrollView {
                HStack(alignment: .center, spacing: 40) {
                    VStack(spacing: 20) {
                        KokoLockup(layout: .landscape)
                        intro(headline: .title2, body: .subheadline)
                    }
                    .frame(maxWidth: .infinity)
                    VStack(alignment: .leading, spacing: 10) {
                        startingPoint(size: 16)
                        templates(shape: .side, columns: 2)
                        Divider()
                        HStack(spacing: 12) {
                            joinText(title: 14, body: 12)
                            joinButton(small: true)
                        }
                        .padding(.top, 8)
                    }
                    .frame(maxWidth: .infinity)
                }
                .frame(maxWidth: 1100)
                .padding(.horizontal, 40)
                .padding(.vertical, 24)
                .frame(maxWidth: .infinity)
            }
        case .tablet:
            ScrollView {
                VStack(spacing: 0) {
                    KokoLockup(layout: .tablet).padding(.bottom, 40)
                    intro(headline: .largeTitle, body: .title3)
                    VStack(spacing: 16) {
                        startingPoint(size: 18)
                        templates(shape: .centered, columns: 4)
                    }
                    .padding(.top, 48)
                    HStack(spacing: 16) {
                        Image(systemName: "link").font(.title3).foregroundStyle(.secondary)
                        joinText(title: 16, body: 14)
                        joinButton(small: false)
                    }
                    .padding(.horizontal, 20)
                    .padding(.vertical, 16)
                    .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .padding(.top, 40)
                }
                .frame(maxWidth: 560)
                .padding(.horizontal, 40)
                .padding(.vertical, 48)
                .frame(maxWidth: .infinity)
            }
        case .wide:
            HStack(spacing: 0) {
                ScrollView {
                    VStack(spacing: 40) {
                        KokoLockup(layout: .wide)
                        intro(headline: .largeTitle, body: .title3)
                    }
                    .padding(.horizontal, 32)
                    .padding(.vertical, 48)
                    .frame(maxWidth: .infinity)
                }
                .defaultScrollAnchor(.center)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color(.secondarySystemBackground))
                ScrollView {
                    VStack(alignment: .leading, spacing: 24) {
                        VStack(alignment: .leading, spacing: 0) {
                            Text(L10n.t(.welcome_get_started)).font(.title.bold())
                            Text(L10n.t(.welcome_get_started_body)).font(.body).foregroundStyle(.secondary)
                        }
                        templates(shape: .side, columns: 2)
                        Button(action: onBlankGroup) { Label(L10n.t(.welcome_blank_group), systemImage: "plus") }
                            .buttonStyle(.bordered)
                        VStack(spacing: 20) {
                            Divider()
                            HStack(spacing: 16) {
                                Image(systemName: "link").font(.title3).foregroundStyle(.secondary)
                                joinText(title: 16, body: 14)
                                joinButton(small: false)
                            }
                        }
                    }
                    .frame(maxWidth: 584)
                    .padding(.horizontal, 32)
                    .padding(.vertical, 48)
                    .frame(maxWidth: .infinity)
                }
                .defaultScrollAnchor(.center)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        case .phone:
            GeometryReader { proxy in
                ScrollView {
                    VStack(spacing: 0) {
                        KokoLockup(layout: .phone).padding(.top, 16).padding(.bottom, 24)
                        intro(headline: .title, body: .body)
                        VStack(spacing: 12) {
                            startingPoint(size: 16)
                            templates(shape: .stacked, columns: 2)
                        }
                        .padding(.top, 28)
                        Spacer(minLength: 24)
                        Divider()
                        HStack(spacing: 12) {
                            joinText(title: 14, body: 12)
                            joinButton(small: true)
                        }
                        .padding(.top, 12)
                    }
                    .frame(maxWidth: 480)
                    .padding(.horizontal, 24)
                    .padding(.top, 32)
                    .padding(.bottom, 24)
                    .frame(maxWidth: .infinity, minHeight: proxy.size.height)
                }
            }
        }
    }

    private func intro(headline: Font, body: Font) -> some View {
        VStack(spacing: 12) {
            Text(L10n.t(.welcome_title)).font(headline.bold())
            Text(L10n.t(.welcome_body)).font(body).foregroundStyle(.secondary)
        }
        .multilineTextAlignment(.center)
    }

    private func startingPoint(size: CGFloat) -> some View {
        HStack {
            Text(L10n.t(.welcome_starting_point)).font(.headline)
            Spacer()
            Button(L10n.t(.welcome_blank_group), action: onBlankGroup).buttonStyle(.borderless)
        }
    }

    private func templates(shape: TemplateCard.Shape, columns: Int) -> some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 12), count: columns), spacing: 12) {
            ForEach(GroupTemplate.allCases, id: \.self) { template in
                TemplateCard(template: template, shape: shape) { onTemplate(template) }
            }
        }
    }

    private func joinText(title: CGFloat, body: CGFloat) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(L10n.t(.welcome_join_title)).font(title > 14 ? .body.weight(.medium) : .subheadline.weight(.medium))
            Text(L10n.t(.welcome_join_body)).font(body > 12 ? .subheadline : .footnote).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func joinButton(small: Bool) -> some View {
        Button(action: onJoin) {
            if small {
                Label(L10n.t(.groups_join_confirm), systemImage: "link")
            } else {
                Text(L10n.t(.groups_join_confirm))
            }
        }
        .buttonStyle(.bordered)
        .controlSize(small ? .small : .regular)
    }
}

private struct TemplateCard: View {
    enum Shape { case stacked, side, centered }
    var template: GroupTemplate
    var shape: Shape
    var action: () -> Void

    var body: some View {
        let (bg, fg) = template.colors
        let big = shape != .stacked
        Button(action: action) {
            let layout = shape == .side ? AnyLayout(HStackLayout(spacing: 10)) : AnyLayout(VStackLayout(alignment: shape == .centered ? .center : .leading, spacing: 10))
            layout {
                IconTile(symbol: template.icon.symbol, container: bg, content: fg, size: big ? 48 : 40, iconSize: big ? 26 : 22, cornerRadius: shape == .centered ? 14 : 12)
                VStack(alignment: shape == .centered ? .center : .leading, spacing: 0) {
                    Text(template.title).font(.body.weight(.medium)).foregroundStyle(Color.primary)
                    Text(template.hint).font(.caption).foregroundStyle(.secondary)
                }
                .multilineTextAlignment(shape == .centered ? .center : .leading)
                if shape == .side { Spacer(minLength: 0) }
            }
            .padding(shape == .side ? EdgeInsets(top: 12, leading: 14, bottom: 12, trailing: 14) : shape == .centered ? EdgeInsets(top: 16, leading: 12, bottom: 16, trailing: 12) : EdgeInsets(top: 14, leading: 14, bottom: 14, trailing: 14))
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: shape == .centered ? .center : .leading)
            .frame(minHeight: shape == .side ? 60 : 0)
            .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}

#Preview("Welcome") {
    NavigationStack { WelcomeScreen(layout: .phone, onTemplate: { _ in }, onBlankGroup: {}, onJoin: {}, onSettings: {}) }
}

#Preview("Welcome, dark") {
    NavigationStack { WelcomeScreen(layout: .phone, onTemplate: { _ in }, onBlankGroup: {}, onJoin: {}, onSettings: {}) }
        .preferredColorScheme(.dark)
}
