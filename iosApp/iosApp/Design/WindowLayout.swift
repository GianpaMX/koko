import CoreGraphics

/// Material's window size classes, as `designsystem/WindowLayout.kt` and React's `useWindowLayout`
/// pick them: height under 480 is landscape, else width from 840 is wide, from 600 tablet.
enum WindowLayout {
    case phone, landscape, tablet, wide

    init(_ size: CGSize) {
        if size.height < 480 {
            self = .landscape
        } else if size.width >= 840 {
            self = .wide
        } else if size.width >= 600 {
            self = .tablet
        } else {
            self = .phone
        }
    }
}
