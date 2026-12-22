import SwiftUI
import UIKit

/// Koko's Material 3 color roles, light and dark, as `reactApp/src/theme.ts` has them. Each one
/// follows the color scheme it's drawn in, so the theme (`ThemePreference.apply()`) and `.environment(\.colorScheme)`
/// (the receipt images' light palette) switch them all.
enum K {
    private static func role(_ light: UInt32, _ dark: UInt32) -> Color {
        Color(UIColor { $0.userInterfaceStyle == .dark ? UIColor(hex: dark) : UIColor(hex: light) })
    }

    static let primary = role(0x252B35, 0xC1B5EB)
    static let onPrimary = role(0xFFFFFF, 0x282333)
    static let primaryContainer = role(0xE5E2DD, 0x49415F)
    static let onPrimaryContainer = role(0x252B35, 0xEAE2FF)
    static let secondary = role(0xA99BDB, 0xD0C6F2)
    static let onSecondary = role(0x252B35, 0x302A40)
    static let secondaryContainer = role(0xE8E2F5, 0x48415A)
    static let onSecondaryContainer = role(0x252B35, 0xE9E1FF)
    static let tertiary = role(0xDFA58E, 0xE8B69F)
    static let onTertiary = role(0x252B35, 0x3E2720)
    static let tertiaryContainer = role(0xF4E3DA, 0x5B3D32)
    static let onTertiaryContainer = role(0x252B35, 0xFFDCCB)
    static let background = role(0xF3F0EA, 0x191D24)
    static let onBackground = role(0x252B35, 0xF3F0EA)
    static let surface = role(0xFFFFFF, 0x252B35)
    static let onSurface = role(0x252B35, 0xF3F0EA)
    static let surfaceVariant = role(0xEAE6DF, 0x343B47)
    static let onSurfaceVariant = role(0x686B70, 0xC2BEC7)
    static let surfaceContainerLowest = role(0xFFFFFF, 0x1E232B)
    static let surfaceContainerLow = role(0xF7F5F0, 0x2A303B)
    static let surfaceContainer = role(0xF3F0EA, 0x2F3641)
    static let surfaceContainerHigh = role(0xEDE9E2, 0x39404C)
    static let surfaceContainerHighest = role(0xE7E3DB, 0x444B58)
    static let outline = role(0xD8D4CC, 0x8A909B)
    static let outlineVariant = role(0xE6E1D9, 0x515865)
    static let error = role(0xB3261E, 0xFFB4AB)
    static let onError = role(0xFFFFFF, 0x690005)
    static let errorContainer = role(0xF9DEDC, 0x93000A)
    static let onErrorContainer = role(0x410E0B, 0xFFDAD6)
    static let kokoCharcoal = Color(UIColor(hex: 0x252B35))
    static let kokoLavender = Color(UIColor(hex: 0xA99BDB))
    static let kokoWarmIvory = Color(UIColor(hex: 0xF3F0EA))
}

extension UIColor {
    convenience init(hex: UInt32) {
        self.init(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: 1
        )
    }
}

extension Color {
    init(hex: UInt32) { self.init(UIColor(hex: hex)) }
}

/// The participant avatar colors: fixed, chosen by the user, not from the scheme.
extension AvatarColorName {
    var container: Color {
        switch self {
        case .pink: Color(hex: 0xFFD8E4)
        case .blue: Color(hex: 0xD3E3FD)
        case .green: Color(hex: 0xC4EED0)
        case .orange: Color(hex: 0xFFDDB3)
        case .purple: Color(hex: 0xE8DEF8)
        case .sky: Color(hex: 0xC2E7FF)
        case .red: Color(hex: 0xFFDAD6)
        case .gray: Color(hex: 0xE6E1E5)
        }
    }

    var content: Color {
        switch self {
        case .pink: Color(hex: 0x3E001D)
        case .blue: Color(hex: 0x041E49)
        case .green: Color(hex: 0x0A3818)
        case .orange: Color(hex: 0x3D2400)
        case .purple: Color(hex: 0x21005D)
        case .sky: Color(hex: 0x001D35)
        case .red: Color(hex: 0x410002)
        case .gray: Color(hex: 0x1D1B20)
        }
    }
}

extension ThemePreference {
    var interfaceStyle: UIUserInterfaceStyle {
        switch self {
        case .system: .unspecified
        case .light: .light
        case .dark: .dark
        }
    }

    /// Sets it on the app's windows, and so on everything they present (sheets, alerts, the share
    /// sheet). SwiftUI's `.preferredColorScheme(nil)` doesn't take an open sheet back to the system's.
    @MainActor
    func apply() {
        for case let scene as UIWindowScene in UIApplication.shared.connectedScenes {
            for window in scene.windows { window.overrideUserInterfaceStyle = interfaceStyle }
        }
    }
}

/// Koko's text roles, as iOS's Dynamic Type styles, so they follow the reader's text size. (The
/// receipts' printed type and the logo stay at fixed sizes.)
extension Font {
    static let kokoHeadlineLarge = Font.largeTitle.bold()
    static let kokoHeadline = Font.title2
    static let kokoTitleLarge = Font.headline
    static let kokoTitle = Font.headline
    static let kokoTitleMedium = Font.body.weight(.medium)
    static let kokoTitleSmall = Font.subheadline.weight(.semibold)
    static let kokoBody = Font.body
    static let kokoBodySmall = Font.subheadline
    static let kokoLabel = Font.subheadline.weight(.semibold)
    static let kokoCaption = Font.caption
    static let kokoCaptionMedium = Font.caption.weight(.medium)
}
