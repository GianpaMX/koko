import SwiftUI

// Views shared by more than one screen: `reactApp/src/components.tsx` and Compose's
// `designsystem/component/`.

/// An SF Symbol, in the current foreground color, drawn at the weight of the system font and
/// centered in a `size` square, as Material's icons were.
struct KIcon: View {
    var name: String
    var size: CGFloat = 24

    init(_ name: String, size: CGFloat = 24) {
        self.name = name
        self.size = size
    }

    var body: some View {
        Image(systemName: name)
            .font(.system(size: size * 0.8))
            .frame(width: size, height: size)
            .accessibilityHidden(true)
    }
}

extension GroupIcon {
    var symbol: String {
        switch self {
        case .landscape: "mountain.2"
        case .home: "house"
        case .flight: "airplane"
        case .restaurant: "fork.knife"
        case .sportsTennis: "tennisball"
        case .celebration: "party.popper"
        case .directionsCar: "car"
        case .shoppingCart: "cart"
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
        case .receipt: "receipt"
        case .restaurant: "fork.knife"
        case .coffee: "cup.and.saucer"
        case .drinks: "wineglass"
        case .groceries: "cart"
        case .lodging: "bed.double"
        case .travel: "airplane"
        case .transit: "tram"
        case .taxi: "car.side"
        case .car: "car"
        case .gas: "fuelpump"
        case .parking: "parkingsign"
        case .ticket: "ticket"
        case .movies: "film"
        case .music: "music.note"
        case .party: "party.popper"
        case .sports: "tennisball"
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
    var border: Color = Color(.systemBackground)
    var borderWidth: CGFloat = 2

    init(_ participant: Participant, size: CGFloat = 28, border: Color = Color(.systemBackground), borderWidth: CGFloat = 2) {
        self.init(initials: participant.initials, color: participant.color, size: size, border: border, borderWidth: borderWidth)
    }

    init(initials: String, color: AvatarColorName, size: CGFloat = 28, border: Color = Color(.systemBackground), borderWidth: CGFloat = 2) {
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
    var border: Color = Color(.systemBackground)

    var body: some View {
        let overflow = participants.count - max
        HStack(spacing: -(size * 2 / 7).rounded()) {
            ForEach(participants.prefix(max)) { ParticipantAvatar($0, size: size, border: border) }
            if overflow > 0 {
                Text("+\(overflow)")
                    .font(.system(size: (size * 0.36).rounded(), weight: .semibold))
                    .foregroundStyle(.secondary)
                    .frame(width: size - 4, height: size - 4)
                    .background(Color(.tertiarySystemFill), in: Circle())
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
            .foregroundStyle(.secondary)
            .padding(.horizontal, 6)
            .padding(.vertical, 2)
            .background(Color(.tertiarySystemFill), in: RoundedRectangle(cornerRadius: 6, style: .continuous))
    }
}

struct SyncPendingIcon: View {
    var body: some View {
        Image(systemName: "icloud.and.arrow.up")
            .font(.footnote)
            .foregroundStyle(.secondary)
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
        if failed {
            ContentUnavailableView {
                Label(L10n.t(.error_generic), systemImage: "exclamationmark.triangle")
            } actions: {
                Button(L10n.t(.sign_in_retry), action: retry).buttonStyle(.borderedProminent)
            }
        } else {
            ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
        }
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

/// A form's navigation bar: Cancel, the title, and its action (Save, Create), as iOS's sheets have them.
struct FormToolbar: ToolbarContent {
    var title: String
    var actionLabel: String
    var actionEnabled: Bool
    var onClose: () -> Void
    var onAction: () -> Void

    var body: some ToolbarContent {
        ToolbarItem(placement: .cancellationAction) {
            Button(L10n.t(.form_cancel), action: onClose)
        }
        ToolbarItem(placement: .principal) {
            Text(title).font(.headline).lineLimit(1)
        }
        ToolbarItem(placement: .confirmationAction) {
            Button(action: onAction) { Text(actionLabel).bold() }.disabled(!actionEnabled)
        }
    }
}

extension View {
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

/// "Ana", "Ana and Luis", "Ana, Luis and Sofía".
func joinNames(_ names: [String]) -> String {
    guard let last = names.last else { return "" }
    if names.count == 1 { return last }
    return L10n.t(.list_last_two, names.dropLast().joined(separator: L10n.t(.list_separator)), last)
}

extension View {
    /// Says something went wrong, in an alert with OK, while `message` is set.
    func errorAlert(_ message: Binding<String?>) -> some View {
        alert(
            message.wrappedValue ?? "",
            isPresented: Binding(get: { message.wrappedValue != nil }, set: { if !$0 { message.wrappedValue = nil } })
        ) {
            Button(L10n.t(.form_ok), role: .cancel) {}
        }
    }
}

/// A row that picks one of several: its name, its current `value` on the right, and a chevron to a
/// list of its choices (`label`, with `detail` on the right), the chosen one checkmarked. Picking one
/// sets it and goes back, as iOS's Settings do.
struct ChoiceRow<Option: Hashable>: View {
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

struct ChoiceList<Option: Hashable>: View {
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
                    Checkmark(shown: option == selection)
                }
            }
            .accessibilityAddTraits(option == selection ? .isSelected : [])
        }
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
    }
}

/// The checkmark on a list's chosen rows; it keeps its place when hidden, so rows don't shift.
struct Checkmark: View {
    var shown: Bool

    var body: some View {
        Image(systemName: "checkmark")
            .fontWeight(.semibold)
            .foregroundStyle(.tint)
            .opacity(shown ? 1 : 0)
            .accessibilityHidden(true)
    }
}
