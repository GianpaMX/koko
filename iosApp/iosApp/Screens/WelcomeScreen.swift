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
        ZStack(alignment: .topTrailing) {
            content
            IconButton(symbol: "gearshape", label: L10n.t(.settings_title), action: onSettings).padding(8)
        }
        .background(K.surface)
    }

    @ViewBuilder
    private var content: some View {
        switch layout {
        case .landscape:
            ScrollView {
                HStack(alignment: .center, spacing: 40) {
                    VStack(spacing: 20) {
                        KokoLockup(layout: .landscape)
                        intro(headline: 24, body: 14)
                    }
                    .frame(maxWidth: .infinity)
                    VStack(alignment: .leading, spacing: 10) {
                        startingPoint(size: 16)
                        templates(shape: .side, columns: 2)
                        Divider().overlay(K.outlineVariant)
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
                    intro(headline: 36, body: 18)
                    VStack(spacing: 16) {
                        startingPoint(size: 18)
                        templates(shape: .centered, columns: 4)
                    }
                    .padding(.top, 48)
                    HStack(spacing: 16) {
                        KIcon("link").foregroundStyle(K.onSurfaceVariant)
                        joinText(title: 16, body: 14)
                        joinButton(small: false)
                    }
                    .padding(.horizontal, 20)
                    .padding(.vertical, 16)
                    .overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(K.outlineVariant))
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
                        intro(headline: 40, body: 18)
                    }
                    .padding(.horizontal, 32)
                    .padding(.vertical, 48)
                    .frame(maxWidth: .infinity)
                }
                .defaultScrollAnchor(.center)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(K.surfaceContainer)
                ScrollView {
                    VStack(alignment: .leading, spacing: 24) {
                        VStack(alignment: .leading, spacing: 0) {
                            Text(L10n.t(.welcome_get_started)).font(.system(size: 28)).foregroundStyle(K.onSurface)
                            Text(L10n.t(.welcome_get_started_body)).font(.kokoBody).foregroundStyle(K.onSurfaceVariant)
                        }
                        templates(shape: .side, columns: 2)
                        Button(action: onBlankGroup) { Label { Text(L10n.t(.welcome_blank_group)) } icon: { KIcon("plus", size: 18) } }
                            .buttonStyle(.kokoOutlined)
                        VStack(spacing: 20) {
                            Divider().overlay(K.outlineVariant)
                            HStack(spacing: 16) {
                                KIcon("link").foregroundStyle(K.onSurfaceVariant)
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
                        intro(headline: 28, body: 16)
                        VStack(spacing: 12) {
                            startingPoint(size: 16)
                            templates(shape: .stacked, columns: 2)
                        }
                        .padding(.top, 28)
                        Spacer(minLength: 24)
                        Divider().overlay(K.outlineVariant)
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

    private func intro(headline: CGFloat, body: CGFloat) -> some View {
        VStack(spacing: 12) {
            Text(L10n.t(.welcome_title)).font(.system(size: headline)).foregroundStyle(K.onSurface)
            Text(L10n.t(.welcome_body)).font(.system(size: body)).foregroundStyle(K.onSurfaceVariant)
        }
        .multilineTextAlignment(.center)
    }

    private func startingPoint(size: CGFloat) -> some View {
        HStack {
            Text(L10n.t(.welcome_starting_point)).font(.system(size: size, weight: .medium))
            Spacer()
            Button(L10n.t(.welcome_blank_group), action: onBlankGroup).buttonStyle(.kokoText)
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
        VStack(alignment: .leading, spacing: 0) {
            Text(L10n.t(.welcome_join_title)).font(.system(size: title, weight: .medium)).foregroundStyle(K.onSurface)
            Text(L10n.t(.welcome_join_body)).font(.system(size: body)).foregroundStyle(K.onSurfaceVariant)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func joinButton(small: Bool) -> some View {
        Button(action: onJoin) {
            if small {
                Label { Text(L10n.t(.groups_join_confirm)) } icon: { KIcon("link", size: 18) }
            } else {
                Text(L10n.t(.groups_join_confirm))
            }
        }
        .buttonStyle(.koko(.outlined, small: small))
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
                    Text(template.title).font(.system(size: 16, weight: .medium)).foregroundStyle(K.onSurface)
                    Text(template.hint).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
                }
                .multilineTextAlignment(shape == .centered ? .center : .leading)
                if shape == .side { Spacer(minLength: 0) }
            }
            .padding(shape == .side ? EdgeInsets(top: 12, leading: 14, bottom: 12, trailing: 14) : shape == .centered ? EdgeInsets(top: 16, leading: 12, bottom: 16, trailing: 12) : EdgeInsets(top: 14, leading: 14, bottom: 14, trailing: 14))
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: shape == .centered ? .center : .leading)
            .frame(minHeight: shape == .side ? 60 : 0)
            .background(K.surfaceContainerLow, in: RoundedRectangle(cornerRadius: shape == .centered ? 20 : 16))
            .overlay(RoundedRectangle(cornerRadius: shape == .centered ? 20 : 16).strokeBorder(K.outlineVariant))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

#Preview("Welcome") {
    WelcomeScreen(layout: .phone, onTemplate: { _ in }, onBlankGroup: {}, onJoin: {}, onSettings: {})
}

#Preview("Welcome, dark") {
    WelcomeScreen(layout: .phone, onTemplate: { _ in }, onBlankGroup: {}, onJoin: {}, onSettings: {})
        .preferredColorScheme(.dark)
}
