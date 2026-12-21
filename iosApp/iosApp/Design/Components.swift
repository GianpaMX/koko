import SwiftUI

// Views shared by more than one screen: `reactApp/src/components.tsx` and Compose's
// `designsystem/component/`.

/// A Material Symbol from the asset catalog (`scripts/icons.py`), in the current foreground color.
struct KIcon: View {
    var name: String
    var size: CGFloat = 24

    init(_ name: String, size: CGFloat = 24) {
        self.name = name
        self.size = size
    }

    var body: some View {
        Image(name)
            .renderingMode(.template)
            .resizable()
            .scaledToFit()
            .frame(width: size, height: size)
            .accessibilityHidden(true)
    }
}

extension GroupIcon {
    var symbol: String {
        switch self {
        case .landscape: "landscape"
        case .home: "home"
        case .flight: "flight"
        case .restaurant: "restaurant"
        case .sportsTennis: "sports_tennis"
        case .celebration: "celebration"
        case .directionsCar: "directions_car"
        case .shoppingCart: "shopping_cart"
        }
    }

    var label: String {
        switch self {
        case .landscape: L10n.t(.group_icon_outdoors)
        case .home: L10n.t(.group_icon_home)
        case .flight: L10n.t(.group_icon_travel)
        case .restaurant: L10n.t(.group_icon_food)
        case .sportsTennis: L10n.t(.group_icon_sports)
        case .celebration: L10n.t(.group_icon_party)
        case .directionsCar: L10n.t(.group_icon_car)
        case .shoppingCart: L10n.t(.group_icon_shopping)
        }
    }
}

extension ExpenseIcon {
    var symbol: String {
        switch self {
        case .receipt: "receipt_long"
        case .restaurant: "restaurant"
        case .coffee: "local_cafe"
        case .drinks: "local_bar"
        case .groceries: "shopping_cart"
        case .lodging: "bed"
        case .travel: "flight"
        case .transit: "train"
        case .taxi: "local_taxi"
        case .car: "directions_car"
        case .gas: "local_gas_station"
        case .parking: "local_parking"
        case .ticket: "confirmation_number"
        case .movies: "movie"
        case .music: "music_note"
        case .party: "celebration"
        case .sports: "sports_tennis"
        }
    }

    var label: String {
        switch self {
        case .receipt: L10n.t(.expense_icon_general)
        case .restaurant: L10n.t(.expense_icon_food)
        case .coffee: L10n.t(.expense_icon_coffee)
        case .drinks: L10n.t(.expense_icon_drinks)
        case .groceries: L10n.t(.expense_icon_groceries)
        case .lodging: L10n.t(.expense_icon_lodging)
        case .travel: L10n.t(.expense_icon_travel)
        case .transit: L10n.t(.expense_icon_transit)
        case .taxi: L10n.t(.expense_icon_taxi)
        case .car: L10n.t(.expense_icon_car)
        case .gas: L10n.t(.expense_icon_gas)
        case .parking: L10n.t(.expense_icon_parking)
        case .ticket: L10n.t(.expense_icon_tickets)
        case .movies: L10n.t(.expense_icon_movies)
        case .music: L10n.t(.expense_icon_music)
        case .party: L10n.t(.expense_icon_party)
        case .sports: L10n.t(.expense_icon_sports)
        }
    }
}

/// The group tiles' colors, by their place in the list.
func tileColors(_ index: Int) -> (Color, Color) {
    switch index % 3 {
    case 0: (K.primaryContainer, K.onPrimaryContainer)
    case 1: (K.tertiaryContainer, K.onTertiaryContainer)
    default: (K.secondaryContainer, K.onSecondaryContainer)
    }
}

struct IconTile: View {
    var symbol: String
    var container: Color = K.primaryContainer
    var content: Color = K.onPrimaryContainer
    var size: CGFloat = 52
    var iconSize: CGFloat = 28
    var cornerRadius: CGFloat = 16

    var body: some View {
        KIcon(symbol, size: iconSize)
            .foregroundStyle(content)
            .frame(width: size, height: size)
            .background(container, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }
}

struct ParticipantAvatar: View {
    var initials: String
    var color: AvatarColorName
    var size: CGFloat = 28
    var border: Color = K.surface
    var borderWidth: CGFloat = 2

    init(_ participant: Participant, size: CGFloat = 28, border: Color = K.surface, borderWidth: CGFloat = 2) {
        self.init(initials: participant.initials, color: participant.color, size: size, border: border, borderWidth: borderWidth)
    }

    init(initials: String, color: AvatarColorName, size: CGFloat = 28, border: Color = K.surface, borderWidth: CGFloat = 2) {
        self.initials = initials
        self.color = color
        self.size = size
        self.border = border
        self.borderWidth = borderWidth
    }

    var body: some View {
        Text(initials)
            .font(.system(size: (size * 0.36).rounded(), weight: .semibold))
            .foregroundStyle(color.content)
            .lineLimit(1)
            .frame(width: size - borderWidth * 2, height: size - borderWidth * 2)
            .background(color.container, in: Circle())
            .padding(borderWidth)
            .background(borderWidth > 0 ? border : color.container, in: Circle())
            .accessibilityHidden(true)
    }
}

struct AvatarStack: View {
    var participants: [Participant]
    var max = 4
    var size: CGFloat = 28
    var border: Color = K.surface

    var body: some View {
        let overflow = participants.count - max
        HStack(spacing: -(size * 2 / 7).rounded()) {
            ForEach(participants.prefix(max)) { ParticipantAvatar($0, size: size, border: border) }
            if overflow > 0 {
                Text("+\(overflow)")
                    .font(.system(size: (size * 0.36).rounded(), weight: .semibold))
                    .foregroundStyle(K.onSurfaceVariant)
                    .frame(width: size - 4, height: size - 4)
                    .background(K.surfaceContainerHighest, in: Circle())
                    .padding(2)
                    .background(border, in: Circle())
            }
        }
        .accessibilityElement()
        .accessibilityLabel(L10n.tn(.participants_count, participants.count, participants.count))
    }
}

struct CurrencyBadge: View {
    var code: String

    var body: some View {
        Text(code)
            .font(.kokoCaptionMedium)
            .tracking(0.5)
            .foregroundStyle(K.onSurfaceVariant)
            .padding(.horizontal, 8)
            .frame(height: 24)
            .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(K.outlineVariant))
    }
}

struct SyncPendingIcon: View {
    var body: some View {
        KIcon("cloud_upload", size: 16)
            .foregroundStyle(K.onSurfaceVariant)
            .accessibilityHidden(false)
            .accessibilityLabel(L10n.t(.sync_pending))
            .help(L10n.t(.sync_pending))
    }
}

/// What a screen shows instead of its content: a spinner, or why it failed and a way to retry.
struct LoadingState: View {
    var failed: Bool
    var retry: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            if failed {
                Text(L10n.t(.error_generic)).font(.kokoBody).multilineTextAlignment(.center)
                Button(L10n.t(.sign_in_retry), action: retry).buttonStyle(.kokoFilled)
            } else {
                ProgressView()
            }
        }
        .padding(32)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

extension Live {
    /// The value, or `LoadingState` until there is one.
    @ViewBuilder
    func view<Content: View>(@ViewBuilder _ content: (T) -> Content) -> some View {
        if let value {
            content(value)
        } else {
            LoadingState(failed: failed, retry: retry)
        }
    }
}

// MARK: Logo

/// Koko's two circles: the left one in `left`, the right one lavender.
struct KokoSymbol: View {
    var width: CGFloat
    var height: CGFloat
    var left: Color = K.onBackground

    var body: some View {
        Canvas { context, size in
            let scale = min(size.width / 138, size.height / 84)
            let d = 84 * scale
            let x = (size.width - 138 * scale) / 2
            let y = (size.height - 84 * scale) / 2
            context.fill(Path(ellipseIn: CGRect(x: x, y: y, width: d, height: d)), with: .color(left))
            context.fill(Path(ellipseIn: CGRect(x: x + 54 * scale, y: y, width: d, height: d)), with: .color(K.kokoLavender))
        }
        .frame(width: width, height: height)
        .accessibilityHidden(true)
    }
}

struct KokoWordmark: View {
    var size: CGFloat = 26
    var color: Color = K.onBackground

    var body: some View {
        Text("koko")
            .font(.custom("Manrope-Bold", size: size))
            .tracking(-0.055 * size)
            .foregroundStyle(color)
            .accessibilityHidden(true)
    }
}

struct KokoLogo: View {
    var body: some View {
        HStack(spacing: 8) {
            KokoSymbol(width: 40, height: 24)
            KokoWordmark()
        }
        .accessibilityElement()
        .accessibilityLabel(L10n.t(.koko_logo))
    }
}

struct KokoLockup: View {
    var layout: WindowLayout = .phone

    var body: some View {
        let s: (sw: CGFloat, sh: CGFloat, word: CGFloat, wordGap: CGFloat, tag: CGFloat, tagGap: CGFloat) =
            switch layout {
            case .phone: (116, 70, 60, 14, 17, 8)
            case .landscape: (76, 46, 44, 8, 15, 4)
            case .tablet: (150, 91, 80, 18, 20, 10)
            case .wide: (160, 97, 88, 20, 22, 10)
            }
        VStack(spacing: 0) {
            KokoSymbol(width: s.sw, height: s.sh)
            KokoWordmark(size: s.word).padding(.top, s.wordGap)
            Text(L10n.t(.koko_tagline))
                .font(.custom("Inter-Medium", size: s.tag))
                .foregroundStyle(K.onBackground)
                .padding(.top, s.tagGap)
        }
        .accessibilityElement()
        .accessibilityLabel(L10n.t(.koko_lockup))
    }
}

// MARK: Buttons

/// Material 3's filled, tonal, outlined and text buttons, in Koko's colors.
struct KokoButtonStyle: ButtonStyle {
    enum Kind { case filled, tonal, outlined, text, danger }
    var kind: Kind
    var small = false
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        let (bg, fg): (Color, Color) =
            switch kind {
            case .filled: (K.primary, K.onPrimary)
            case .tonal: (K.primaryContainer, K.onPrimaryContainer)
            case .outlined, .text: (.clear, K.primary)
            case .danger: (.clear, K.error)
            }
        configuration.label
            .font(.kokoLabel)
            .labelStyle(KokoButtonLabelStyle())
            .lineLimit(1)
            .padding(.horizontal, kind == .text || kind == .danger ? 12 : (small ? 14 : 20))
            .frame(minHeight: small ? 32 : 40)
            .foregroundStyle(isEnabled ? fg : K.onSurface.opacity(0.38))
            .background(
                Capsule().fill(isEnabled ? bg : (bg == .clear ? .clear : K.onSurface.opacity(0.12)))
            )
            .overlay(kind == .outlined ? Capsule().strokeBorder(K.outline) : nil)
            .opacity(configuration.isPressed ? 0.7 : 1)
            .contentShape(Capsule())
    }
}

private struct KokoButtonLabelStyle: LabelStyle {
    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: 8) {
            configuration.icon
            configuration.title
        }
    }
}

extension ButtonStyle where Self == KokoButtonStyle {
    static var kokoFilled: KokoButtonStyle { KokoButtonStyle(kind: .filled) }
    static var kokoTonal: KokoButtonStyle { KokoButtonStyle(kind: .tonal) }
    static var kokoOutlined: KokoButtonStyle { KokoButtonStyle(kind: .outlined) }
    static var kokoText: KokoButtonStyle { KokoButtonStyle(kind: .text) }
    static var kokoDanger: KokoButtonStyle { KokoButtonStyle(kind: .danger) }
    static func koko(_ kind: KokoButtonStyle.Kind, small: Bool = false) -> KokoButtonStyle {
        KokoButtonStyle(kind: kind, small: small)
    }
}

/// A round icon button, 48 pt to touch, as Material's.
struct IconButton: View {
    var symbol: String
    var label: String
    var color: Color = K.onSurfaceVariant
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            KIcon(symbol).foregroundStyle(color).frame(width: 48, height: 48).contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

/// A Material extended floating action button.
struct Fab: View {
    var symbol: String
    var title: String
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                KIcon(symbol)
                Text(title).font(.kokoLabel)
            }
            .padding(.leading, 16)
            .padding(.trailing, 20)
            .frame(height: 56)
            .foregroundStyle(K.onPrimaryContainer)
            .background(K.primaryContainer, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .shadow(color: .black.opacity(0.15), radius: 6, y: 4)
        }
        .buttonStyle(.plain)
    }
}

/// A form's top bar: close, title, and its action (Save, Create) as a filled button.
struct FormToolbar: ToolbarContent {
    var title: String
    var actionLabel: String
    var actionEnabled: Bool
    var onClose: () -> Void
    var onAction: () -> Void

    var body: some ToolbarContent {
        ToolbarItem(placement: .cancellationAction) {
            Button(action: onClose) { KIcon("close") }.accessibilityLabel(L10n.t(.form_close)).tint(K.onSurface)
        }
        ToolbarItem(placement: .principal) {
            Text(title).font(.kokoTitleLarge).lineLimit(1)
        }
        ToolbarItem(placement: .confirmationAction) {
            Button(actionLabel, action: onAction).buttonStyle(.kokoFilled).disabled(!actionEnabled)
        }
    }
}

extension View {
    /// A screen's top bar in Koko's surface color.
    func kokoNavigationBar() -> some View {
        toolbarBackground(K.surface, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .navigationBarTitleDisplayMode(.inline)
    }

    /// Asks before deleting: title, body and the red confirm button, as `ConfirmDeleteDialog`.
    func confirmDelete(
        _ isPresented: Binding<Bool>,
        title: String,
        message: String,
        confirm: String,
        dismiss: String,
        action: @escaping () -> Void
    ) -> some View {
        alert(title, isPresented: isPresented) {
            Button(dismiss, role: .cancel) {}
            Button(confirm, role: .destructive, action: action)
        } message: {
            Text(message)
        }
    }
}

/// Lays its children out in rows, wrapping to the next one when a row is full (chips).
struct FlowLayout: Layout {
    var spacing: CGFloat = 8
    var lineSpacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let rows = rows(proposal.width ?? .infinity, subviews)
        let height = rows.map(\.height).reduce(0, +) + lineSpacing * CGFloat(max(rows.count - 1, 0))
        let width = rows.map(\.width).max() ?? 0
        return CGSize(width: proposal.width ?? width, height: height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var y = bounds.minY
        for row in rows(bounds.width, subviews) {
            var x = bounds.minX
            for index in row.indices {
                let size = subviews[index].sizeThatFits(.unspecified)
                subviews[index].place(at: CGPoint(x: x, y: y + (row.height - size.height) / 2), proposal: .unspecified)
                x += size.width + spacing
            }
            y += row.height + lineSpacing
        }
    }

    private struct Row {
        var indices: [Int] = []
        var width: CGFloat = 0
        var height: CGFloat = 0
    }

    private func rows(_ maxWidth: CGFloat, _ subviews: Subviews) -> [Row] {
        var rows: [Row] = [Row()]
        for index in subviews.indices {
            let size = subviews[index].sizeThatFits(.unspecified)
            let needed = rows[rows.count - 1].indices.isEmpty ? size.width : rows[rows.count - 1].width + spacing + size.width
            if needed > maxWidth, !rows[rows.count - 1].indices.isEmpty {
                rows.append(Row())
            }
            var row = rows[rows.count - 1]
            row.width = row.indices.isEmpty ? size.width : row.width + spacing + size.width
            row.height = max(row.height, size.height)
            row.indices.append(index)
            rows[rows.count - 1] = row
        }
        return rows
    }
}

/// A Material filter chip: outlined, or tonal with a check when selected.
struct KokoChip<Leading: View>: View {
    var label: String
    var selected: Bool
    var action: () -> Void
    @ViewBuilder var leading: () -> Leading

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if selected { KIcon("check", size: 18) } else { leading() }
                Text(label).font(.kokoTitleSmall)
            }
            .padding(.leading, 6)
            .padding(.trailing, 12)
            .frame(height: 32)
            .foregroundStyle(selected ? K.onSecondaryContainer : K.onSurface)
            .background(selected ? K.secondaryContainer : .clear, in: RoundedRectangle(cornerRadius: 8))
            .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(selected ? .clear : K.outline))
            .contentShape(RoundedRectangle(cornerRadius: 8))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

/// A short message at the bottom of the screen that goes away by itself, as Material's snackbar.
struct Snackbar: ViewModifier {
    @Binding var message: String?

    func body(content: Content) -> some View {
        content.overlay(alignment: .bottom) {
            if let message {
                Text(message)
                    .font(.kokoBodySmall)
                    .foregroundStyle(K.surface)
                    .padding(.horizontal, 16)
                    .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                    .background(K.onSurface, in: RoundedRectangle(cornerRadius: 4))
                    .padding(16)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .task(id: message) {
                        try? await Task.sleep(for: .seconds(2.5))
                        withAnimation { self.message = nil }
                    }
            }
        }
        .animation(.default, value: message)
    }
}

extension View {
    func snackbar(_ message: Binding<String?>) -> some View { modifier(Snackbar(message: message)) }
}

/// "Ana", "Ana and Luis", "Ana, Luis and Sofía".
func joinNames(_ names: [String]) -> String {
    guard let last = names.last else { return "" }
    if names.count == 1 { return last }
    return L10n.t(.list_last_two, names.dropLast().joined(separator: L10n.t(.list_separator)), last)
}

/// A Material outlined text field: its label above, a helper or error text below.
struct KokoTextField<Leading: View>: View {
    var label: String
    @Binding var text: String
    var placeholder: String = ""
    var helper: String? = nil
    var error: String? = nil
    var keyboard: UIKeyboardType = .default
    var onSubmit: () -> Void = {}
    @ViewBuilder var leading: () -> Leading
    @FocusState private var focused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(.kokoCaption)
                .foregroundStyle(error != nil ? K.error : focused ? K.primary : K.onSurfaceVariant)
                .padding(.horizontal, 4)
            HStack(spacing: 12) {
                leading()
                TextField(placeholder, text: $text)
                    .font(.kokoBody)
                    .keyboardType(keyboard)
                    .focused($focused)
                    .onSubmit(onSubmit)
            }
            .padding(.horizontal, 16)
            .frame(minHeight: 56)
            .overlay(
                RoundedRectangle(cornerRadius: 4)
                    .strokeBorder(error != nil ? K.error : focused ? K.primary : K.outline, lineWidth: focused ? 2 : 1)
            )
            .contentShape(Rectangle())
            .onTapGesture { focused = true }
            if let note = error ?? helper {
                Text(note).font(.kokoCaption).foregroundStyle(error != nil ? K.error : K.onSurfaceVariant).padding(.horizontal, 16)
            }
        }
    }
}

extension KokoTextField where Leading == EmptyView {
    init(label: String, text: Binding<String>, placeholder: String = "", helper: String? = nil, error: String? = nil,
         keyboard: UIKeyboardType = .default, onSubmit: @escaping () -> Void = {}) {
        self.init(label: label, text: text, placeholder: placeholder, helper: helper, error: error, keyboard: keyboard,
                  onSubmit: onSubmit, leading: { EmptyView() })
    }
}

/// A form's labeled picker, drawn as an outlined field that opens a menu.
struct KokoMenuField<Value: Hashable>: View {
    var label: String
    var selection: Binding<Value>
    var options: [Value]
    var title: (Value) -> String

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant).padding(.horizontal, 4)
            Menu {
                Picker(label, selection: selection) {
                    ForEach(options, id: \.self) { Text(title($0)).tag($0) }
                }
            } label: {
                HStack {
                    Text(title(selection.wrappedValue)).font(.kokoBody).foregroundStyle(K.onSurface).lineLimit(1)
                    Spacer()
                    KIcon("arrow_drop_down").foregroundStyle(K.onSurfaceVariant)
                }
                .padding(.horizontal, 16)
                .frame(minHeight: 56)
                .overlay(RoundedRectangle(cornerRadius: 4).strokeBorder(K.outline))
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
    }
}

/// The forms' content: centered, at most 600 wide (`FormMaxWidth`).
struct FormColumn<Content: View>: View {
    @ViewBuilder var content: () -> Content

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24, content: content)
                .frame(maxWidth: 600)
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 32)
                .frame(maxWidth: .infinity)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(K.surface)
    }
}

/// The system share symbol, which iOS users know, in place of Material's.
struct ShareSymbol: View {
    var body: some View {
        // As tall as the Material glyphs beside it, which leave a margin in their 24 pt box.
        Image(systemName: "square.and.arrow.up")
            .resizable()
            .scaledToFit()
            .fontWeight(.medium)
            .frame(width: 24, height: 21)
            .accessibilityHidden(true)
    }
}
